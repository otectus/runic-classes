#!/usr/bin/env python3
"""Run with Pillow to rebuild native 16x16 skills, effects and orb. --check only compares."""

import argparse
import json
import os
from pathlib import Path
from zipfile import ZipFile, ZipInfo
import sys
from PIL import Image
import generate_classes as kit
from art_skills import EFFECTS, skill_icon, aura, orb

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'runicclasses', 'textures')


def outputs():
    out = {}
    for c in kit.KIT:
        for p in c.perks:
            out[f'perk/{kit.perk_path(c, p)}.png'] = skill_icon(c, p)
        for tier, p in enumerate(c.powers, 1):
            out[f'power/{kit.power_path(c, p)}.png'] = skill_icon(c, p, tier)
    out['item/class_orb.png'] = orb()
    for name in EFFECTS:
        out[f'mob_effect/{name}.png'] = aura(name)
    return out


def same(path, icon):
    if not os.path.isfile(path):
        return False
    with Image.open(path) as shipped:
        return shipped.mode == 'RGBA' and shipped.size == icon.size and shipped.tobytes() == icon.tobytes()


def write_overlay():
    """Restore only the four paths shared with Runecraft_Textures.zip."""
    root = Path(ROOT)
    meta = json.loads((root / 'src/main/resources/pack.mcmeta').read_text(encoding='utf-8'))
    meta['pack']['description'] = 'Runic Classes – Class Orb and aura icons'
    dest = root / 'build/RunicClasses-Runecraft-icons.zip'
    dest.parent.mkdir(exist_ok=True)
    with ZipFile(dest, 'w') as pack:
        pack.writestr(ZipInfo('pack.mcmeta'), json.dumps(meta))
        for path in ['item/class_orb.png', *(f'mob_effect/{name}.png' for name in EFFECTS)]:
            pack.writestr(ZipInfo('assets/runicclasses/textures/' + path), (Path(ASSETS) / path).read_bytes())
    print(f'wrote {dest}')


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--check', action='store_true')
    mode.add_argument('--runecraft-overlay', action='store_true',
                      help='Also package the orb and auras for use above Runecraft Textures')
    args = parser.parse_args(argv)
    check = args.check
    problems = 0
    written = 0
    for rel, icon in sorted(outputs().items()):
        path = os.path.join(ASSETS, rel)
        if same(path, icon):
            continue
        if check:
            print('STALE ' + rel)
            problems += 1
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        icon.save(path)
        written += 1
    if check:
        print('check: %d stale icon(s)' % problems)
        return 1 if problems else 0
    if args.runecraft_overlay:
        write_overlay()
    print('wrote %d icon(s)' % written)
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
