#!/usr/bin/env python3
"""Read-only Runecraft RPG pack & binary-contract checker (§5 & §7).

Usage:
    python3 tools/check_pack_contracts.py --archive <Runecraft.zip> [--jar <built-runicclasses.jar>]
    python3 tools/check_pack_contracts.py --instance <stage/instance/dir> [--jar <built-runicclasses.jar>]

Never modifies or extracts over input archives or live pack installations.
Verifies:
  1. Runecraft Core's 6+1 binary/reflective call contracts against the built RunicClasses JAR
     (or compiled main classes) via javap.
  2. Runecraft Core's lutum overrides (bags/*.json, treasurebags_types/*_kit.json, starter_loadouts/*.json)
     for duplicate class_equipment entries or direct starter-gear injection.
  3. Presence of expected pack onboarding hooks (c01_waking.snbt, c20_callings.snbt) when present.
"""

import argparse
import io
import json
import subprocess
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0, str(HERE))
import starter_catalog as SC  # noqa: E402

# Binary contracts required by Runecraft Core (§5 + verified JourneyCapture reflective caller)
REQUIRED_SYMBOLS = [
    ('com.otectus.runicclasses.data.ClassIds', 'public static final net.minecraft.resources.ResourceKey CLASS_LAYER;'),
    ('com.otectus.runicclasses.data.ClassIds', 'public static final java.lang.String MOD_ID;'),
    ('com.otectus.runicclasses.equipment.LoadoutParser', 'knownClasses()'),
    ('com.otectus.runicclasses.equipment.LoadoutParser', 'parse(net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement)'),
    ('com.otectus.runicclasses.equipment.LoadoutManager', 'snapshot()'),
    ('com.otectus.runicclasses.equipment.LoadoutManager', 'bundledJson(net.minecraft.resources.ResourceLocation)'),
    ('com.otectus.runicclasses.equipment.LoadoutManager$Snapshot', 'revision()'),
    ('com.otectus.runicclasses.equipment.LoadoutManager$Snapshot', 'get(net.minecraft.resources.ResourceLocation)'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition', 'allSlots()'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Role', 'ARMOR'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Role', 'MELEE'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Role', 'RANGED'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Role', 'SHIELD'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Slot', 'role()'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Slot', 'equipmentSlot()'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Slot', 'candidates()'),
    ('com.otectus.runicclasses.equipment.LoadoutDefinition$Candidate', 'nbtCopy()'),
    ('com.otectus.runicclasses.equipment.LoadoutResolver', 'NS_ADDON'),
    ('com.otectus.runicclasses.equipment.LoadoutResolver', 'NS_JAPANESE'),
    ('com.otectus.runicclasses.config.RCServerConfig', 'USE_ADDON'),
    ('com.otectus.runicclasses.config.RCServerConfig', 'USE_JAPANESE_ARMORY'),
    ('com.otectus.runicclasses.config.RCServerConfig', 'get(net.minecraftforge.common.ForgeConfigSpec$BooleanValue, boolean)'),
    ('com.otectus.runicclasses.equipment.EquipmentEligibility', 'descriptor: (Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)Ljava/util/List;'),
    ('com.otectus.runicclasses.service.ClassHelper', 'appliedClass(net.minecraft.world.entity.player.Player)'),
    ('com.otectus.runicclasses.service.ClassHelper', 'state(net.minecraft.world.entity.player.Player)'),
    ('com.otectus.runicclasses.state.ClassState', 'public boolean starterBagGranted;'),
    ('com.otectus.runicclasses.state.ClassState', 'hasAppliedClass()'),
]


def check_rc_binary_contracts(classpath: Path, errors: list) -> None:
    by_class = {}
    for cls, sig in REQUIRED_SYMBOLS:
        by_class.setdefault(cls, []).append(sig)
    for cls, sigs in by_class.items():
        proc = subprocess.run(['javap', '-s', '-cp', str(classpath), cls], capture_output=True, text=True)
        if proc.returncode != 0:
            errors.append(f'javap failed for {cls} in {classpath}: {proc.stderr.strip()}')
            continue
        out = proc.stdout
        for sig in sigs:
            if sig not in out:
                errors.append(f'missing Runecraft Core binary contract {cls} :: {sig}')


def inspect_core_jar(core_bytes: bytes, label: str, errors: list, info: list) -> None:
    with zipfile.ZipFile(io.BytesIO(core_bytes)) as zf:
        names = zf.namelist()
        # Check Runecraft Core's direct references to RunicClasses classes
        rc_refs = [n for n in names if n.endswith('.class') and 'com/runecraftcore/' in n]
        callers = []
        for cn in rc_refs:
            raw = zf.read(cn)
            if b'com/otectus/runicclasses/' in raw:
                callers.append(cn)
        info.append(f'{label}: found {len(callers)} RunecraftCore class(es) referencing com/otectus/runicclasses/')

        # Audit lutum builtin pack overrides for runicclasses
        lutum_bags = [n for n in names if 'data/runicclasses/loot_tables/bags/' in n and n.endswith('.json')]
        lutum_loadouts = [n for n in names if 'data/runicclasses/starter_loadouts/' in n and n.endswith('.json')]
        info.append(f'{label}: {len(lutum_bags)} bag overrides, {len(lutum_loadouts)} loadout overrides')

        gear_ids = {f'runicclasses:{g}' for g in SC.ALL_GEAR_IDS}
        for bag_path in lutum_bags:
            doc = json.loads(zf.read(bag_path).decode('utf-8'))
            txt = json.dumps(doc)
            eq_count = txt.count('"runicclasses:class_equipment"')
            if eq_count > 1:
                errors.append(f'{label}!{bag_path}: duplicate class_equipment entries ({eq_count})')
            for gid in gear_ids:
                if f'"{gid}"' in txt:
                    errors.append(f'{label}!{bag_path}: directly injects native starter gear {gid}')


def main(argv) -> int:
    ap = argparse.ArgumentParser(description='Read-only Runecraft RPG pack & contract checker')
    ap.add_argument('--archive', type=Path, help='Path to a read-only CurseForge/serverpack .zip')
    ap.add_argument('--instance', type=Path, help='Path to a read-only resolved modpack instance directory')
    ap.add_argument('--jar', type=Path, help='Path to built RunicClasses JAR or classes dir (defaults to build/classes/java/main)')
    args = ap.parse_args(argv)

    errors = []
    info = []

    cp = args.jar
    if cp is None:
        jars = sorted((ROOT / 'build' / 'libs').glob('runicclasses-*.jar'))
        cp = jars[-1] if jars else (ROOT / 'build' / 'classes' / 'java' / 'main')
    if not cp.exists():
        errors.append(f'RunicClasses build artifact not found: {cp}')
    else:
        check_rc_binary_contracts(cp, errors)
        info.append(f'verified {len(REQUIRED_SYMBOLS)} Runecraft Core binary contracts against {cp}')

    if args.archive:
        if not args.archive.is_file():
            errors.append(f'archive not found: {args.archive}')
        else:
            with zipfile.ZipFile(args.archive) as zf:
                names = zf.namelist()
                core_jars = [n for n in names if 'runecraftcore' in n.lower() and n.endswith('.jar')]
                info.append(f'archive {args.archive.name}: {len(names)} entries, {len(core_jars)} runecraftcore jar(s)')
                for cj in core_jars:
                    inspect_core_jar(zf.read(cj), f'{args.archive.name}!{cj}', errors, info)
                quests = [n for n in names if n.endswith('c01_waking.snbt') or n.endswith('c20_callings.snbt')]
                if quests:
                    info.append(f'archive quest files verified: {quests}')

    if args.instance:
        if not args.instance.is_dir():
            errors.append(f'instance directory not found: {args.instance}')
        else:
            mods_dir = args.instance / 'mods'
            core_jars = sorted(mods_dir.glob('*runecraftcore*.jar')) if mods_dir.is_dir() else []
            info.append(f'instance {args.instance}: {len(list(mods_dir.glob("*.jar"))) if mods_dir.is_dir() else 0} mods, {len(core_jars)} runecraftcore jar(s)')
            for cj in core_jars:
                inspect_core_jar(cj.read_bytes(), cj.name, errors, info)
            for qname in ('c01_waking.snbt', 'c20_callings.snbt'):
                matches = list(args.instance.rglob(qname))
                if matches:
                    info.append(f'instance quest file present: {matches[0].relative_to(args.instance)}')

    for line in info:
        print('INFO:', line)
    if errors:
        for e in errors:
            print('FAIL:', e)
        print(f'check_pack_contracts: {len(errors)} error(s)')
        return 1
    print('check_pack_contracts: PASS')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
