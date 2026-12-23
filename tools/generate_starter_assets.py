#!/usr/bin/env python3
"""Generate Runic Classes' 115 bespoke PNG textures and 87 item model JSONs.

Usage:
    python3 tools/generate_starter_assets.py             # write all 115 PNGs & 87 models
    python3 tools/generate_starter_assets.py --check     # read-only parity check (exits 1 if stale/missing)
    python3 tools/generate_starter_assets.py --review [--before-ref REV]  # compare with Git in build/art_review/

Assets managed under src/main/resources/assets/runicclasses/:
  - textures/item/emblem_<class>.png               (14)
  - textures/item/<weapon>.png                     (14)
  - textures/item/hazel_bow_pulling_{0,1,2}.png    (3)
  - textures/item/<set>_{helmet,chestplate,leggings,boots}.png (56)
  - textures/models/armor/<set>_layer_{1,2}.png    (28)
  - models/item/<87 stems>.json                    (87)

Preserves existing class_orb, perk/*, power/*, and mob_effect/* textures untouched.
"""

import argparse
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'runicclasses')
TEX_DIR = os.path.join(ASSETS, 'textures')
MODEL_DIR = os.path.join(ASSETS, 'models', 'item')
REVIEW_DIR = os.path.join(ROOT, 'build', 'art_review')

sys.path.insert(0, HERE)
import class_art as ART  # noqa: E402


def png_matches(path: str, img: Image.Image) -> bool:
    if not os.path.isfile(path):
        return False
    with Image.open(path) as existing:
        return existing.mode == 'RGBA' and existing.size == img.size and existing.tobytes() == img.tobytes()


def main(argv) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--check', action='store_true')
    mode.add_argument('--review', action='store_true')
    parser.add_argument('--before-ref', default='1cd93e90e219d626a46abb798d0a754593abd4f1')
    args = parser.parse_args(argv)
    check, review = args.check, args.review

    textures = ART.build_all_textures()
    models = ART.build_all_models()

    problems = []
    written_png = 0
    written_json = 0

    for rel, img in sorted(textures.items()):
        path = os.path.join(TEX_DIR, rel)
        if png_matches(path, img):
            continue
        if check:
            problems.append(('STALE ' if os.path.isfile(path) else 'MISSING ') + 'textures/' + rel)
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            img.save(path, format='PNG')
            written_png += 1

    for rel, text in sorted(models.items()):
        path = os.path.join(MODEL_DIR, rel)
        current = None
        if os.path.isfile(path):
            with open(path, encoding='utf-8') as f:
                current = f.read()
        if current == text:
            continue
        if check:
            problems.append(('STALE ' if current is not None else 'MISSING ') + 'models/item/' + rel)
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, 'w', encoding='utf-8', newline='\n') as f:
                f.write(text)
            written_json += 1

    # Check for unowned armor textures in textures/models/armor/
    armor_dir = os.path.join(TEX_DIR, 'models', 'armor')
    owned_armor = {os.path.basename(rel) for rel in textures if rel.startswith('models/armor/')}
    if os.path.isdir(armor_dir):
        for fn in os.listdir(armor_dir):
            if fn.endswith('.png') and fn not in owned_armor:
                if check:
                    problems.append('UNOWNED textures/models/armor/' + fn)
                else:
                    print('Preserving unowned armor texture: ' + fn)

    if check:
        for p in problems:
            print(p)
        print(f'check: {len(problems)} problem(s) across {len(textures)} PNGs and {len(models)} models')
        return 1 if problems else 0

    print(f'starter assets synced: {len(textures)} PNGs ({written_png} written), '
          f'{len(models)} item models ({written_json} written)')

    if review:
        import art_review
        import generate_icons
        icons = generate_icons.outputs()
        if any(not png_matches(os.path.join(TEX_DIR, path), im) for path, im in icons.items()):
            parser.error('Run python3 tools/generate_icons.py to sync the icons before review.')
        sheets = ART.generate_review_sheets(textures, REVIEW_DIR)
        sheets += art_review.compare(ROOT, REVIEW_DIR, textures | icons, args.before_ref)
        print(f'wrote {len(sheets)} visual review sheets to {os.path.relpath(REVIEW_DIR, ROOT)}:')
        for s in sheets:
            print('  ' + os.path.relpath(s, ROOT))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
