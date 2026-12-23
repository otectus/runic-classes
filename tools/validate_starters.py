#!/usr/bin/env python3
"""Strict offline validator for all Runic Classes starter equipment, emblems, models, textures,
Better Combat files, tags, manifests, and localization (§4 & §7).

Usage:
    python3 tools/validate_starters.py [--strict]

Rejects:
  - duplicate JSON keys anywhere under src/main/resources
  - missing/illegal paths or one-sided registrations
  - missing models, textures, translations, or tooltips
  - model parent cycles or bad layer0 references
  - tag cycles, missing required members, or wrong auto_gate exclusions
  - duplicate PNG content across emblems, weapons, or armor icons
  - invalid image dimensions, alpha, covered eyes or gaps between worn layers
  - divergence from generated starter pixels in --strict mode
  - invalid Better Combat parents or unsupported action combinations
  - defense/budget violations or Monk light-armor violations
"""

import hashlib
import json
import sys
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
RES = ROOT / 'src' / 'main' / 'resources'
DATA = RES / 'data' / 'runicclasses'
ASSETS = RES / 'assets' / 'runicclasses'

sys.path.insert(0, str(HERE))
import class_art  # noqa: E402
import generate_icons  # noqa: E402
import starter_catalog as SC  # noqa: E402


def parse_json_unique(path: Path, errors: list):
    def hook(pairs):
        out = {}
        for k, v in pairs:
            if k in out:
                errors.append(f'duplicate JSON key {k!r} in {path.relative_to(ROOT)}')
            out[k] = v
        return out
    try:
        return json.loads(path.read_text(encoding='utf-8'), object_pairs_hook=hook)
    except Exception as e:
        errors.append(f'invalid JSON {path.relative_to(ROOT)}: {e}')
        return None


def main(argv) -> int:
    strict = '--strict' in argv
    errors = []

    # 1. Parse every JSON file in src/main/resources with duplicate-key rejection
    all_json_count = 0
    for jf in sorted(RES.rglob('*.json')):
        all_json_count += 1
        parse_json_unique(jf, errors)

    # 2. Catalog self-check
    errors.extend(SC.self_check())

    # 3. Origin layer & 14 choices
    layer = parse_json_unique(DATA / 'origin_layers' / 'class.json', errors)
    slugs = []
    if layer:
        origins = layer.get('origins', [])
        slugs = [o.split(':', 1)[1] for o in origins if isinstance(o, str) and ':' in o]
        if len(slugs) != 14 or len(set(slugs)) != 14:
            errors.append(f'origin_layers/class.json must list 14 unique choices, got {len(slugs)}')
        if tuple(slugs) != SC.ALL_SLUGS:
            errors.append('origin_layers/class.json order/members diverge from starter_catalog')

    # 4. Tags: starter_weapons, starter_armor, starter_gear, auto_gate/excluded, vanilla & forge tags
    def check_tag(path: Path, expected_values: list, exact: bool = True):
        doc = parse_json_unique(path, errors)
        if not doc:
            return
        if doc.get('replace') is not False:
            errors.append(f'{path.relative_to(ROOT)}: replace must be false')
        vals = doc.get('values', [])
        if exact and set(vals) != set(expected_values):
            errors.append(f'{path.relative_to(ROOT)}: values mismatch (got {len(vals)}, expected {len(expected_values)})')
        elif not exact:
            raw_ids = {v if isinstance(v, str) else v.get('id') for v in vals}
            for ev in expected_values:
                if ev not in raw_ids:
                    errors.append(f'{path.relative_to(ROOT)}: missing required member {ev}')
        # Cycle check for tag references
        self_ref = '#' + path.parts[path.parts.index('data') + 1] + ':' + '/'.join(path.parts[path.parts.index('items') + 1:])[:-5]
        for v in vals:
            ref = v if isinstance(v, str) else v.get('id', '')
            if ref == self_ref:
                errors.append(f'{path.relative_to(ROOT)}: direct tag self-cycle {ref}')

    expected_weapons = [f'runicclasses:{w}' for w in SC.ALL_WEAPON_IDS]
    expected_armor = [f'runicclasses:{a}' for a in SC.ALL_ARMOR_IDS]
    expected_gear = expected_weapons + expected_armor

    check_tag(DATA / 'tags' / 'items' / 'starter_weapons.json', expected_weapons, exact=True)
    check_tag(DATA / 'tags' / 'items' / 'starter_armor.json', expected_armor, exact=True)
    check_tag(DATA / 'tags' / 'items' / 'starter_gear.json', ['#runicclasses:starter_weapons', '#runicclasses:starter_armor'], exact=True)
    check_tag(DATA / 'tags' / 'items' / 'drill_weapons.json', list(SC.NATIVE_DRILL_WEAPONS), exact=False)
    check_tag(DATA / 'tags' / 'items' / 'monk_weapons.json', list(SC.NATIVE_MONK_WEAPONS), exact=False)
    check_tag(DATA / 'tags' / 'items' / 'artificer_tools.json', list(SC.NATIVE_ARTIFICER_TOOLS), exact=False)
    check_tag(RES / 'data' / 'minecraft' / 'tags' / 'items' / 'swords.json', list(SC.MINECRAFT_SWORDS), exact=True)
    check_tag(RES / 'data' / 'forge' / 'tags' / 'items' / 'tools' / 'bows.json', list(SC.FORGE_BOWS), exact=True)
    for idx, slot_name in enumerate(('helmets', 'chestplates', 'leggings', 'boots')):
        check_tag(RES / 'data' / 'forge' / 'tags' / 'items' / 'armors' / f'{slot_name}.json',
                  [f'runicclasses:{sp.armor_ids[idx]}' for sp in SC.ALL], exact=True)
    check_tag(RES / 'data' / 'runicskills' / 'tags' / 'items' / 'auto_gate' / 'excluded.json', expected_gear, exact=True)

    # Ensure no emblem appears in starter_gear or auto_gate exclusions
    emblem_full = {f'runicclasses:{e}' for e in SC.ALL_EMBLEM_IDS}
    if emblem_full & set(expected_gear):
        errors.append('emblem ID leaked into starter gear')

    # 5. Class JSON + Origin JSON icon parity
    for sp in SC.ALL:
        expected_icon = f'runicclasses:{sp.emblem_id}'
        for family in ('classes', 'origins'):
            doc = parse_json_unique(DATA / family / f'{sp.slug}.json', errors)
            if doc and doc.get('icon', {}).get('item') != expected_icon:
                errors.append(f'{family}/{sp.slug}.json icon.item != {expected_icon}')

    # 6. Better Combat 14 weapon_attributes files
    bc_dir = DATA / 'weapon_attributes'
    bc_files = sorted(bc_dir.glob('*.json')) if bc_dir.is_dir() else []
    if len(bc_files) != 14:
        errors.append(f'weapon_attributes: expected 14 files, found {len(bc_files)}')
    for sp in SC.ALL:
        p = bc_dir / f'{sp.weapon_id}.json'
        if not p.is_file():
            errors.append(f'missing weapon_attributes/{sp.weapon_id}.json')
            continue
        doc = parse_json_unique(p, errors)
        if doc:
            expected_parent = f'bettercombat:{sp.bc_parent}'
            if doc.get('parent') != expected_parent or len(doc) != 1:
                errors.append(f'weapon_attributes/{sp.weapon_id}.json must be exactly {{"parent":"{expected_parent}"}}')

    # 7. Localization completeness (all 84 items + 14 lore + 70 detail tooltips + starter labels)
    lang = parse_json_unique(ASSETS / 'lang' / 'en_us.json', errors) or {}
    for sp in SC.ALL:
        for key in (
            f'item.runicclasses.{sp.emblem_id}',
            f'item.runicclasses.{sp.weapon_id}',
            f'tooltip.runicclasses.{sp.slug}.lore',
            f'tooltip.runicclasses.{sp.weapon_id}.detail',
        ):
            if not str(lang.get(key, '')).strip():
                errors.append(f'missing or blank lang key: {key}')
        for aid in sp.armor_ids:
            for key in (f'item.runicclasses.{aid}', f'tooltip.runicclasses.{aid}.detail'):
                if not str(lang.get(key, '')).strip():
                    errors.append(f'missing or blank lang key: {key}')
    for key in ('tooltip.runicclasses.starter', 'tooltip.runicclasses.starter.no_salvage'):
        if not str(lang.get(key, '')).strip():
            errors.append(f'missing or blank lang key: {key}')

    # 8. All 87 item models & 16x16 item PNGs + uniqueness hashes + bow override validation
    stems = list(SC.ALL_EMBLEM_IDS) + list(SC.ALL_GEAR_IDS) + list(SC.BOW_PULL_STATES)
    assert len(stems) == 87
    rendered = class_art.build_all_textures() if strict else {}
    seen_hashes = {}
    for stem in stems:
        mpath = ASSETS / 'models' / 'item' / f'{stem}.json'
        tpath = ASSETS / 'textures' / 'item' / f'{stem}.png'
        if not mpath.is_file():
            errors.append(f'missing item model: {mpath.relative_to(ROOT)}')
        else:
            mdoc = parse_json_unique(mpath, errors)
            if mdoc:
                parent = mdoc.get('parent', '')
                if parent == f'runicclasses:item/{stem}':
                    errors.append(f'model parent cycle in {mpath.relative_to(ROOT)}')
                if mdoc.get('textures', {}).get('layer0') != f'runicclasses:item/{stem}':
                    errors.append(f'{mpath.relative_to(ROOT)}: bad layer0 texture reference')
                if stem == 'hazel_bow':
                    overrides = mdoc.get('overrides', [])
                    if len(overrides) != 3:
                        errors.append('hazel_bow.json must define exactly 3 pulling overrides')
                    elif [o.get('model') for o in overrides] != [f'runicclasses:item/{s}' for s in SC.BOW_PULL_STATES]:
                        errors.append('hazel_bow.json pulling override models out of order/wrong')
                    elif [o.get('predicate') for o in overrides] != [
                            {'pulling': 1}, {'pulling': 1, 'pull': .65}, {'pulling': 1, 'pull': .9}]:
                        errors.append('Hazel Bow pull thresholds must be 0, 0.65 and 0.9 while pulling')
                elif stem in SC.BOW_PULL_STATES and 'overrides' in mdoc:
                    errors.append(f'{stem}.json must not declare recursive overrides')
        if not tpath.is_file():
            errors.append(f'missing item texture: {tpath.relative_to(ROOT)}')
        else:
            with Image.open(tpath) as im:
                if im.mode != 'RGBA' or im.size != (16, 16):
                    errors.append(f'{tpath.relative_to(ROOT)}: expected 16x16 RGBA, got {im.size} {im.mode}')
                    continue
                alphas = set(im.getchannel('A').tobytes())
                if alphas != {0, 255}:
                    errors.append(f'{tpath.relative_to(ROOT)}: alpha must be strictly {{0, 255}}, got {alphas}')
                digest = hashlib.sha256(im.tobytes()).hexdigest()
                if strict and im.tobytes() != rendered[f'item/{stem}.png'].tobytes():
                    errors.append(f'{stem}.png: stale item pixels')
                if digest in seen_hashes:
                    errors.append(f'duplicate item texture pixel content: {stem}.png == {seen_hashes[digest]}.png')
                seen_hashes[digest] = stem

    # Abilities share the native item resolution. Include the orb and mob effect atlas.
    icons = generate_icons.outputs()
    if len(icons) != 121:
        errors.append(f'expected 121 class icons, got {len(icons)}')
    for rel, expected in icons.items():
        path = ASSETS / 'textures' / rel
        if not path.is_file():
            errors.append(f'missing icon {rel}')
            continue
        with Image.open(path) as im:
            if im.mode != 'RGBA' or im.size != (16, 16):
                errors.append(f'{rel}: expected 16x16 RGBA')
                continue
            if set(im.getchannel('A').tobytes()) != {0, 255}:
                errors.append(f'{rel}: expected binary alpha and clear space')
            if im.tobytes() != expected.tobytes():
                errors.append(f'{rel}: stale pixels')
            digest = hashlib.sha256(im.tobytes()).hexdigest()
            if digest in seen_hashes:
                errors.append(f'{rel}: identical to {seen_hashes[digest]}')
            seen_hashes[digest] = rel

    # 9. All 28 worn armor layer textures (64x32 RGBA, alpha {0,255}, non-empty, distinct)
    seen_armor_hashes = {}
    for sp in SC.ALL:
        layers = {}
        for layer_idx in (1, 2):
            apath = ASSETS / 'textures' / 'models' / 'armor' / f'{sp.set_id}_layer_{layer_idx}.png'
            if not apath.is_file():
                errors.append(f'missing worn armor texture: {apath.relative_to(ROOT)}')
                continue
            with Image.open(apath) as im:
                if im.mode != 'RGBA' or im.size != (64, 32):
                    errors.append(f'{apath.relative_to(ROOT)}: expected 64x32 RGBA, got {im.size} {im.mode}')
                    continue
                alphas = set(im.getchannel('A').tobytes())
                alpha = im.getchannel('A')
                layers[layer_idx] = alpha
                if layer_idx == 1:
                    for x in (10, 13):
                        if alpha.getpixel((x, 12)) or alpha.getpixel((x + 32, 12)):
                            errors.append(f'{sp.set_id}: covered eye at x={x}')
                    regions = [(x, 8, x + 8, 16) for x in range(0, 32, 8)]
                    regions.extend((x, 20, x + 4, 32) for x in range(40, 56, 4))
                    regions.extend((x, 27, x + 4, 32) for x in range(0, 16, 4))
                    for box in ((8, 16, 12, 20), (44, 16, 48, 20)):
                        if alpha.crop(box).getextrema()[0] != 255:
                            errors.append(f'{sp.set_id}: hole in sole or shoulder at {box}')
                else:
                    regions = [(x, 20, x + 4, 31) for x in range(0, 16, 4)]
                    if alpha.crop((0, 0, 64, 16)).getbbox() or alpha.crop((40, 16, 64, 32)).getbbox():
                        errors.append(f'{sp.set_id}: leggings spill into head or arms')
                for box in [*regions, (20, 20, 28, 32), (32, 20, 40, 32)]:
                    if not alpha.crop(box).getbbox():
                        errors.append(f'{sp.set_id} layer {layer_idx}: empty UV face {box}')
                if alphas != {0, 255}:
                    errors.append(f'{apath.relative_to(ROOT)}: bad alpha set {alphas}')
                digest = hashlib.sha256(im.tobytes()).hexdigest()
                key = f'{sp.set_id}_layer_{layer_idx}'
                if strict and im.tobytes() != rendered[f'models/armor/{key}.png'].tobytes():
                    errors.append(f'{key}.png: stale armor pixels')
                if digest in seen_armor_hashes:
                    errors.append(f'duplicate worn armor texture: {key}.png == {seen_armor_hashes[digest]}.png')
                seen_armor_hashes[digest] = key

        if len(layers) == 2:
            # The neckline, sleeves and head may expose skin. Boots and
            # leggings must meet even on the insides of the moving legs.
            combined = ImageChops.lighter(layers[1], layers[2])
            for box in ((0, 20, 16, 32), (16, 21, 40, 32)):
                gap = ImageChops.invert(combined.crop(box)).getbbox()
                if gap:
                    errors.append(f'{sp.set_id}: exposed skin at UV {box[0]+gap[0]},{box[1]+gap[1]}')

    # 10. Verify StarterCatalog.java & RCItems.java exist and reference all 14 slugs
    cat_java = ROOT / 'src' / 'main' / 'java' / 'com' / 'otectus' / 'runicclasses' / 'item' / 'starter' / 'StarterCatalog.java'
    if not cat_java.is_file():
        errors.append('missing generated StarterCatalog.java')
    else:
        txt = cat_java.read_text(encoding='utf-8')
        for sp in SC.ALL:
            for literal in (sp.emblem_id, sp.weapon_id) + sp.armor_ids:
                if f'"{literal}"' not in txt:
                    errors.append(f'StarterCatalog.java missing literal {literal}')

    # 11. Verify no starter gear or emblem appears in any bundled bag loot table directly
    bags_dir = DATA / 'loot_tables' / 'bags'
    for bf in sorted(bags_dir.glob('*.json')):
        btxt = bf.read_text(encoding='utf-8')
        for gid in SC.ALL_GEAR_IDS + SC.ALL_EMBLEM_IDS:
            if f'"runicclasses:{gid}"' in btxt:
                errors.append(f'{bf.relative_to(ROOT)} directly references starter/emblem item runicclasses:{gid}')

    if errors:
        for e in errors:
            print('FAIL:', e)
        print(f'validate_starters{" --strict" if strict else ""}: {len(errors)} error(s)')
        return 1

    print(f'validate_starters{" --strict" if strict else ""}: PASS '
          f'(14 classes, 14 emblems, 70 gear items, 236 PNGs, 87 starter models, 14 BC files, {all_json_count} JSONs checked)')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
