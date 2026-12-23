"""Native size and enlarged comparisons against a local Git revision."""

import io
import subprocess
import zipfile
from pathlib import Path
from PIL import Image, ImageDraw
import generate_classes as kit
import starter_catalog as sc
from class_art import render_humanoid_views

PREFIX = 'src/main/resources/assets/runicclasses/textures/'
BG = '#201e26'
INK = '#f2d27a'
PAPER = '#eae2d0'


def baseline(root, ref):
    revision = subprocess.check_output(
        ['git', 'rev-parse', '--verify', '--end-of-options', ref + '^{commit}'], cwd=root, text=True
    ).strip()
    data = subprocess.check_output(['git', 'archive', '--format=zip', revision, PREFIX], cwd=root)
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        return {
            p[len(PREFIX) :]: Image.open(io.BytesIO(z.read(p))).convert('RGBA')
            for p in z.namelist()
            if p.endswith('.png')
        }


def collections():
    abilities = {
        c.id: [f'perk/{kit.perk_path(c, p)}.png' for p in c.perks]
        + [f'power/{kit.power_path(c, p)}.png' for p in c.powers]
        for c in kit.KIT
    }
    for spec in sc.ALL:
        items = [f'item/{name}.png' for name in (spec.emblem_id, spec.weapon_id, *spec.armor_ids)]
        yield spec.display_name, items + abilities.get(spec.slug, [])
    yield (
        'Bow / orb / auras',
        [f'item/{w}.png' for w in ('hazel_bow', *sc.BOW_PULL_STATES, 'class_orb')]
        + [f'mob_effect/{name}.png' for name in ('battle_hymn', 'beacon', 'valiant_presence')],
    )


def compare(root, out_dir, images, ref):
    old = baseline(root, ref)
    written = []

    def save(sheet, name):
        path = Path(out_dir) / name
        sheet.save(path)
        written.append(str(path))

    def insert(sheet, img, x, y, scale=1):
        if scale != 1:
            img = img.resize((img.width * scale, img.height * scale), Image.Resampling.NEAREST)
        sheet.paste(img, (x, y), img)

    groups = list(collections())
    for part, rows in enumerate((groups[:7], groups[7:]), 1):
        sheet = Image.new('RGB', (1250, 48 + len(rows) * 164), BG)
        d = ImageDraw.Draw(sheet)
        d.text(
            (15, 12),
            'RUNIC CLASSES   /   INVENTORY AND ABILITIES     4x     |     BEFORE  '
            + ref[:10]
            + '   /   AFTER',
            INK,
        )
        for col, name in enumerate(
            (
                'Emblem',
                'Weapon',
                'Head',
                'Chest',
                'Legs',
                'Feet',
                'Perk 1',
                'Perk 2',
                'Perk 3',
                'Perk 4',
                'Perk 5',
                'Perk 6',
                'Mark',
                'Seal',
                'Crown',
            )
        ):
            d.text((121 + col * 75, 31), name, PAPER)
        for row, (name, keys) in enumerate(rows):
            y = 48 + 164 * row
            if name == 'Bow / orb / auras':
                for col, label in enumerate(
                    ('Idle', 'Draw 1', 'Draw 2', 'Draw 3', 'Orb', 'Hymn', 'Beacon', 'Presence')
                ):
                    d.text((121 + col * 75, y - 13), label, INK)
            d.text((12, y + 9), name, INK)
            for n, collection in enumerate((old, images)):
                yy = y + n * 73
                d.text((12, yy + 37), ('Before', 'After')[n], PAPER)
                for col, key in enumerate(keys):
                    img = collection[key]
                    x = 115 + col * 75
                    d.rectangle(
                        (x, yy, x + 72, yy + 71),
                        fill=('#514953', '#39353e', '#494451')[0 if col < 6 else 1 if col < 12 else 2],
                    )
                    insert(sheet, img, x + 36 - img.width * 2, yy + 36 - img.height * 2, 4)
        save(sheet, f'06_before_after_classes_{part}.png')
    sheet = Image.new('RGB', (1040, 14 * 153 + 38), BG)
    d = ImageDraw.Draw(sheet)
    for x, name in (
        (12, 'BEFORE   /   Equipped'),
        (305, 'AFTER   /   Equipped'),
        (640, 'BEFORE   /   Layers'),
        (838, 'AFTER   /   Layers'),
    ):
        d.text((x, 10), name, INK)
    for row, spec in enumerate(sc.ALL):
        y = 32 + row * 153
        d.rectangle((8, y, 1030, y + 148), fill='#45414c')
        d.text((12, y + 2), spec.display_name, INK)
        for col, collection in enumerate((old, images)):
            layers = [collection[f'models/armor/{spec.set_id}_layer_{i}.png'] for i in (1, 2)]
            insert(sheet, render_humanoid_views(*layers, scale=4), 12 + col * 293, y + 17)
            for n, layer in enumerate(layers):
                insert(sheet, layer, 640 + col * 198, y + 13 + n * 66, 2)
    save(sheet, '07_before_after_equipped.png')
    sheet = Image.new('RGB', (734, 38 + len(groups) * 26), BG)
    d = ImageDraw.Draw(sheet)
    for x, name in ((10, 'NATIVE 16 px'), (110, 'DARK'), (425, 'PARCHMENT')):
        d.text((x, 9), name, INK)
    for i, (name, keys) in enumerate(groups):
        y = 31 + i * 26
        d.text((10, y + 4), name, INK)
        d.rectangle((419, y - 2, 727, y + 20), fill=PAPER)
        for col, key in enumerate(keys):
            for x in (110, 425):
                insert(sheet, images[key], x + col * 20, y + 1)
    save(sheet, '08_native_readability.png')
    return written
