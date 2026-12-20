"""Unified pixel-art synthesizer & offline UV-mapped Minecraft humanoid armor preview renderer.

Imports hand-authored grids and builders from:
  - tools/art_emblems.py      (14 bespoke class emblems, 16x16 RGBA)
  - tools/art_weapons.py      (14 starter weapons + 3 Hazel Bow pull states, 16x16 RGBA)
  - tools/art_armor_icons.py  (56 starter armor inventory sprites, 16x16 RGBA)
  - tools/art_armor_layers.py (28 worn humanoid armor textures, 64x32 RGBA)

Also produces labeled contact sheets and accurately UV-mapped Front/Back/Left/Right humanoid armor
previews for art-direction inspection (written strictly outside src/main/resources/).
"""

import json
import math
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

import starter_catalog as SC
import art_emblems as AE
import art_weapons as AW
import art_armor_icons as AI
import art_armor_layers as AL

RGBA = Tuple[int, int, int, int]


def render_grid_16(rows: List[str], palette: Dict[str, RGBA]) -> Image.Image:
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            col = palette.get(ch)
            if col is None:
                raise KeyError(f'Unknown palette char {ch!r} at ({x},{y})')
            px[x, y] = col
    return img


def build_all_textures() -> Dict[str, Image.Image]:
    """Return relative paths under assets/runicclasses/textures/ -> RGBA Image (115 PNGs total)."""
    AE.validate_emblems()
    AW.validate_weapons()
    AI.validate_armor_icons()
    AL.validate_armor_layers()

    out: Dict[str, Image.Image] = {}
    for spec in SC.ALL:
        # 1. Emblem
        epal = AE.build_emblem_palette(spec)
        out[f'item/{spec.emblem_id}.png'] = render_grid_16(AE.EMBLEM_GRIDS[spec.slug], epal)

        # 2. Weapon (+ 3 bow pull states for Ranger)
        wpal = AW.build_weapon_palette(spec)
        out[f'item/{spec.weapon_id}.png'] = render_grid_16(AW.WEAPON_GRIDS[spec.weapon_id], wpal)
        if spec.weapon_kind == 'bow':
            for st in SC.BOW_PULL_STATES:
                out[f'item/{st}.png'] = render_grid_16(AW.WEAPON_GRIDS[st], wpal)

        # 3. 4 Armor inventory sprites
        apal = AI.build_armor_palette(spec)
        for aid in spec.armor_ids:
            out[f'item/{aid}.png'] = render_grid_16(AI.ARMOR_ICON_GRIDS[aid], apal)

        # 4. 2 Worn armor layers (64x32)
        l1, l2 = AL.render_armor_layers(spec)
        out[f'models/armor/{spec.set_id}_layer_1.png'] = l1
        out[f'models/armor/{spec.set_id}_layer_2.png'] = l2

    # Sanity-check exact counts & alpha invariants
    assert len(out) == 115, f'Expected 115 textures, got {len(out)}'
    for rel, im in out.items():
        assert im.mode == 'RGBA', f'{rel}: expected RGBA'
        alphas = set(im.getchannel('A').getdata())
        assert alphas.issubset({0, 255}), f'{rel}: disallowed semi-transparent alpha values {alphas}'
        if rel.startswith('item/'):
            assert im.size == (16, 16), f'{rel}: expected 16x16'
            assert alphas == {0, 255}, f'{rel}: item sprite must have both transparent and opaque pixels'
        else:
            assert im.size == (64, 32), f'{rel}: expected 64x32'
            assert 255 in alphas, f'{rel}: armor layer is completely empty'
    return out


def build_all_models() -> Dict[str, str]:
    """Return relative paths under assets/runicclasses/models/item/ -> JSON string (87 models total)."""
    out: Dict[str, str] = {}

    def dump(obj) -> str:
        return json.dumps(obj, indent=2, ensure_ascii=False) + '\n'

    for spec in SC.ALL:
        # Emblem model
        out[f'{spec.emblem_id}.json'] = dump({
            'parent': 'minecraft:item/generated',
            'textures': {'layer0': f'runicclasses:item/{spec.emblem_id}'},
        })
        # Weapon model
        if spec.weapon_kind == 'bow':
            out[f'{spec.weapon_id}.json'] = dump({
                'parent': 'minecraft:item/bow',
                'textures': {'layer0': f'runicclasses:item/{spec.weapon_id}'},
                'overrides': [
                    {'predicate': {'pulling': 1}, 'model': 'runicclasses:item/hazel_bow_pulling_0'},
                    {'predicate': {'pulling': 1, 'pull': 0.65}, 'model': 'runicclasses:item/hazel_bow_pulling_1'},
                    {'predicate': {'pulling': 1, 'pull': 0.9}, 'model': 'runicclasses:item/hazel_bow_pulling_2'},
                ],
            })
            for st in SC.BOW_PULL_STATES:
                out[f'{st}.json'] = dump({
                    'parent': 'minecraft:item/bow',
                    'textures': {'layer0': f'runicclasses:item/{st}'},
                })
        else:
            out[f'{spec.weapon_id}.json'] = dump({
                'parent': 'minecraft:item/handheld',
                'textures': {'layer0': f'runicclasses:item/{spec.weapon_id}'},
            })
        # 4 Armor item models
        for aid in spec.armor_ids:
            out[f'{aid}.json'] = dump({
                'parent': 'minecraft:item/generated',
                'textures': {'layer0': f'runicclasses:item/{aid}'},
            })

    assert len(out) == 87, f'Expected 87 item models, got {len(out)}'
    return out


# =============================================================================
# OFFLINE UV-MAPPED MINECRAFT HUMANOID ARMOR RENDERER & VISUAL CONTACT SHEETS
# =============================================================================

def _make_base_mannequin() -> Image.Image:
    """Create a neutral 64x32 classic-proportion mannequin texture (skin + subtle eyes/hair/undershirt)
    so face windows, bare arms, and transparent gaps are unmistakable in visual armor review."""
    im = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    skin = (206, 174, 146, 255)
    skin_s = (182, 150, 124, 255)
    hair = (92, 74, 62, 255)
    eye = (54, 64, 82, 255)
    under = (116, 112, 108, 255)
    under_s = (92, 88, 86, 255)

    # Head
    d.rectangle((8, 0, 15, 7), fill=hair)
    d.rectangle((16, 0, 23, 7), fill=skin_s)
    d.rectangle((0, 8, 7, 15), fill=skin_s)
    d.rectangle((8, 8, 15, 15), fill=skin)
    d.rectangle((16, 8, 23, 15), fill=skin_s)
    d.rectangle((24, 8, 31, 15), fill=hair)
    # Hairline & face cues (eyes at y=11, mouth at y=14)
    d.rectangle((0, 8, 31, 9), fill=hair)
    d.point((10, 11), fill=eye)
    d.point((13, 11), fill=eye)
    d.rectangle((11, 13, 12, 13), fill=skin_s)
    # Body (neutral dark undershirt)
    d.rectangle((20, 16, 35, 19), fill=under_s)
    d.rectangle((16, 20, 39, 31), fill=under)
    # Arms (bare skin)
    d.rectangle((44, 16, 51, 19), fill=skin_s)
    d.rectangle((40, 20, 55, 31), fill=skin)
    # Legs (neutral dark trousers)
    d.rectangle((4, 16, 11, 19), fill=under_s)
    d.rectangle((0, 20, 15, 31), fill=under_s)
    return im


def _crop_face(tex: Image.Image, box: Tuple[int, int, int, int], flip_x: bool = False) -> Image.Image:
    crop = tex.crop((box[0], box[1], box[2] + 1, box[3] + 1))
    return crop.transpose(Image.FLIP_LEFT_RIGHT) if flip_x else crop


def render_humanoid_views(l1: Image.Image, l2: Image.Image, scale: int = 4) -> Image.Image:
    """Render accurate UV-mapped Front, Back, Left, and Right orthographic views of a Minecraft
    humanoid wearing Layer 2 (leggings) + Layer 1 (helmet/hat/chest/arms/boots) over a neutral mannequin.

    Each view canvas is 16x32 logical Minecraft pixels (scaled by `scale` using nearest-neighbor).
    Layout: [Front | Back | Right Side | Left Side] in one strip.
    """
    skin = _make_base_mannequin()

    # Minecraft UV boxes (inclusive x0, y0, x1, y1):
    HEAD = {
        'front': (8, 8, 15, 15), 'back': (24, 8, 31, 15),
        'right': (0, 8, 7, 15),  'left': (16, 8, 23, 15),
    }
    HAT = {
        'front': (40, 8, 47, 15), 'back': (56, 8, 63, 15),
        'right': (32, 8, 39, 15), 'left': (48, 8, 55, 15),
    }
    BODY = {
        'front': (20, 20, 27, 31), 'back': (32, 20, 39, 31),
        'right': (16, 20, 19, 31), 'left': (28, 20, 31, 31),
    }
    ARM = {
        'front': (44, 20, 47, 31), 'back': (52, 20, 55, 31),
        'outer': (40, 20, 43, 31), 'inner': (48, 20, 51, 31),
    }
    LEG = {
        'front': (4, 20, 7, 31), 'back': (12, 20, 15, 31),
        'outer': (0, 20, 3, 31), 'inner': (8, 20, 11, 31),
    }

    def paste_over(dst: Image.Image, tex: Image.Image, uv: Tuple[int, int, int, int],
                   dx: int, dy: int, flip_x: bool = False) -> None:
        patch = _crop_face(tex, uv, flip_x=flip_x)
        dst.alpha_composite(patch, (dx, dy))

    def render_view(view: str) -> Image.Image:
        # 16x32 logical pixel humanoid canvas (head y=0..7, torso/arms y=8..19, legs y=20..31)
        c = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
        if view == 'front':
            # Player facing viewer: viewer-left = player-right; viewer-right = player-left (mirrored UV!)
            for tex, is_l1, is_l2 in ((skin, True, True), (l2, False, True), (l1, True, False)):
                if is_l2:
                    paste_over(c, tex, LEG['front'], 4, 20, flip_x=False)
                    paste_over(c, tex, LEG['front'], 8, 20, flip_x=True)
                    paste_over(c, tex, BODY['front'], 4, 8, flip_x=False)
                if is_l1:
                    paste_over(c, tex, LEG['front'], 4, 20, flip_x=False)
                    paste_over(c, tex, LEG['front'], 8, 20, flip_x=True)
                    paste_over(c, tex, BODY['front'], 4, 8, flip_x=False)
                    paste_over(c, tex, ARM['front'], 0, 8, flip_x=False)
                    paste_over(c, tex, ARM['front'], 12, 8, flip_x=True)
                    paste_over(c, tex, HEAD['front'], 4, 0, flip_x=False)
                    paste_over(c, tex, HAT['front'], 4, 0, flip_x=False)
        elif view == 'back':
            # Viewer looking at player's back: viewer-left = player-left (mirrored), viewer-right = player-right
            for tex, is_l1, is_l2 in ((skin, True, True), (l2, False, True), (l1, True, False)):
                if is_l2:
                    paste_over(c, tex, LEG['back'], 4, 20, flip_x=True)
                    paste_over(c, tex, LEG['back'], 8, 20, flip_x=False)
                    paste_over(c, tex, BODY['back'], 4, 8, flip_x=False)
                if is_l1:
                    paste_over(c, tex, LEG['back'], 4, 20, flip_x=True)
                    paste_over(c, tex, LEG['back'], 8, 20, flip_x=False)
                    paste_over(c, tex, BODY['back'], 4, 8, flip_x=False)
                    paste_over(c, tex, ARM['back'], 0, 8, flip_x=True)
                    paste_over(c, tex, ARM['back'], 12, 8, flip_x=False)
                    paste_over(c, tex, HEAD['back'], 4, 0, flip_x=False)
                    paste_over(c, tex, HAT['back'], 4, 0, flip_x=False)
        elif view == 'right':
            # Viewer looking at player's right side (-X): player faces right
            for tex, is_l1, is_l2 in ((skin, True, True), (l2, False, True), (l1, True, False)):
                if is_l2:
                    paste_over(c, tex, LEG['outer'], 6, 20, flip_x=False)
                    paste_over(c, tex, BODY['right'], 6, 8, flip_x=False)
                if is_l1:
                    paste_over(c, tex, LEG['outer'], 6, 20, flip_x=False)
                    paste_over(c, tex, BODY['right'], 6, 8, flip_x=False)
                    paste_over(c, tex, ARM['outer'], 6, 8, flip_x=False)
                    paste_over(c, tex, HEAD['right'], 4, 0, flip_x=False)
                    paste_over(c, tex, HAT['right'], 4, 0, flip_x=False)
        elif view == 'left':
            # Viewer looking at player's left side (+X): player faces left, arm/leg outer mirrored
            for tex, is_l1, is_l2 in ((skin, True, True), (l2, False, True), (l1, True, False)):
                if is_l2:
                    paste_over(c, tex, LEG['outer'], 6, 20, flip_x=True)
                    paste_over(c, tex, BODY['left'], 6, 8, flip_x=False)
                if is_l1:
                    paste_over(c, tex, LEG['outer'], 6, 20, flip_x=True)
                    paste_over(c, tex, BODY['left'], 6, 8, flip_x=False)
                    paste_over(c, tex, ARM['outer'], 6, 8, flip_x=True)
                    paste_over(c, tex, HEAD['left'], 4, 0, flip_x=False)
                    paste_over(c, tex, HAT['left'], 4, 0, flip_x=False)
        return c.resize((16 * scale, 32 * scale), Image.NEAREST)

    pad = 8
    vw, vh = 16 * scale, 32 * scale
    strip = Image.new('RGBA', (vw * 4 + pad * 3, vh), (0, 0, 0, 0))
    for i, name in enumerate(('front', 'back', 'right', 'left')):
        v = render_view(name)
        strip.alpha_composite(v, (i * (vw + pad), 0))
    return strip


def generate_review_sheets(textures: Dict[str, Image.Image], out_dir: str) -> List[str]:
    """Generate labeled visual contact sheets & humanoid armor previews in `out_dir` (outside resources)."""
    import os
    os.makedirs(out_dir, exist_ok=True)
    written: List[str] = []

    BG_DARK = (28, 26, 33, 255)
    BG_PARCH = (234, 226, 208, 255)
    BG_CELL = (42, 39, 49, 255)
    TXT = (238, 232, 218, 255)
    TXT_DARK = (32, 28, 36, 255)

    def scale_nn(im: Image.Image, factor: int) -> Image.Image:
        return im.resize((im.width * factor, im.height * factor), Image.NEAREST)

    # 1. Emblems contact sheet (1x & 6x on dark + 6x on Lutum parchment)
    cols = 7
    cw, ch = 152, 226
    sheet1 = Image.new('RGBA', (cols * cw + 20, 2 * ch + 40), BG_DARK)
    d = ImageDraw.Draw(sheet1)
    d.text((12, 10), 'RUNIC CLASSES - 14 BESPOKE CLASS EMBLEMS (1x, 6x Dark, 6x Parchment)', fill=TXT)
    for idx, sp in enumerate(SC.ALL):
        r, c = divmod(idx, cols)
        x0, y0 = 10 + c * cw, 34 + r * ch
        d.rectangle((x0, y0, x0 + cw - 8, y0 + ch - 8), fill=BG_CELL, outline=(72, 66, 82, 255))
        im = textures[f'item/{sp.emblem_id}.png']
        d.text((x0 + 6, y0 + 5), f'{sp.display_name}', fill=TXT)
        # 1x native on dark & parchment
        d.rectangle((x0 + 100, y0 + 4, x0 + 119, y0 + 23), fill=(18, 16, 22, 255))
        sheet1.alpha_composite(im, (x0 + 102, y0 + 6))
        d.rectangle((x0 + 122, y0 + 4, x0 + 141, y0 + 23), fill=BG_PARCH)
        sheet1.alpha_composite(im, (x0 + 124, y0 + 6))
        # 6x on dark
        d.rectangle((x0 + 22, y0 + 28, x0 + 122, y0 + 128), fill=(18, 16, 22, 255))
        sheet1.alpha_composite(scale_nn(im, 6), (x0 + 24, y0 + 30))
        # 5x on parchment
        d.rectangle((x0 + 28, y0 + 134, x0 + 114, y0 + 216), fill=BG_PARCH)
        sheet1.alpha_composite(scale_nn(im, 5), (x0 + 31, y0 + 136))
    p1 = os.path.join(out_dir, '01_emblems_contact_sheet.png')
    sheet1.save(p1)
    written.append(p1)

    # 2. Weapons + 3 Bow draw states contact sheet
    cw, ch = 148, 146
    w_items = [(sp.display_name, sp.weapon_name, f'item/{sp.weapon_id}.png') for sp in SC.ALL] + [
        ('Ranger', 'Hazel Bow Pull 0', 'item/hazel_bow_pulling_0.png'),
        ('Ranger', 'Hazel Bow Pull 1', 'item/hazel_bow_pulling_1.png'),
        ('Ranger', 'Hazel Bow Pull 2', 'item/hazel_bow_pulling_2.png'),
    ]
    cols = 6
    rows_n = math.ceil(len(w_items) / cols)
    sheet2 = Image.new('RGBA', (cols * cw + 20, rows_n * ch + 40), BG_DARK)
    d = ImageDraw.Draw(sheet2)
    d.text((12, 10), 'RUNIC CLASSES - 14 STARTER WEAPONS + 3 HAZEL BOW DRAW STATES (1x & 6x)', fill=TXT)
    for idx, (cname, wname, key) in enumerate(w_items):
        r, c = divmod(idx, cols)
        x0, y0 = 10 + c * cw, 34 + r * ch
        d.rectangle((x0, y0, x0 + cw - 8, y0 + ch - 8), fill=BG_CELL, outline=(72, 66, 82, 255))
        im = textures[key]
        d.text((x0 + 6, y0 + 5), f'{cname}', fill=(242, 210, 122, 255))
        d.text((x0 + 6, y0 + 18), f'{wname[:18]}', fill=TXT)
        sheet2.alpha_composite(im, (x0 + 118, y0 + 6))
        d.rectangle((x0 + 20, y0 + 36, x0 + 120, y0 + 136), fill=(18, 16, 22, 255))
        sheet2.alpha_composite(scale_nn(im, 6), (x0 + 22, y0 + 38))
    p2 = os.path.join(out_dir, '02_weapons_and_bow_states.png')
    sheet2.save(p2)
    written.append(p2)

    # 3. Complete per-class equipment collection (Emblem + Weapon + H/C/L/B = 6 sprites/row for all 14 classes)
    row_h = 84
    sheet3 = Image.new('RGBA', (660, len(SC.ALL) * row_h + 44), BG_DARK)
    d = ImageDraw.Draw(sheet3)
    d.text((12, 10), 'RUNIC CLASSES - ALL 14 CLASS COLLECTIONS (EMBLEM, WEAPON, HELM, CHEST, LEGS, BOOTS @ 4x + 1x)', fill=TXT)
    for idx, sp in enumerate(SC.ALL):
        y0 = 36 + idx * row_h
        d.rectangle((8, y0, 650, y0 + row_h - 6), fill=BG_CELL, outline=(66, 62, 76, 255))
        d.text((14, y0 + 8), f'{sp.display_name}', fill=(242, 210, 122, 255))
        d.text((14, y0 + 24), f'{sp.weapon_name}', fill=TXT)
        d.text((14, y0 + 40), f'Set: {sp.set_id}', fill=(184, 172, 148, 255))
        d.text((14, y0 + 56), f'Def {sp.defense} ({sp.total_defense})', fill=(184, 172, 148, 255))
        keys = [f'item/{sp.emblem_id}.png', f'item/{sp.weapon_id}.png'] + [f'item/{a}.png' for a in sp.armor_ids]
        for j, k in enumerate(keys):
            im = textures[k]
            bx = 160 + j * 80
            d.rectangle((bx, y0 + 6, bx + 68, y0 + 74), fill=(18, 16, 22, 255))
            sheet3.alpha_composite(scale_nn(im, 4), (bx + 2, y0 + 8))
            sheet3.alpha_composite(im, (bx + 50, y0 + 56))
    p3 = os.path.join(out_dir, '03_full_equipment_collections.png')
    sheet3.save(p3)
    written.append(p3)

    # 4. Both wearable 64x32 armor texture layers for all 14 sets (2x nearest)
    row_h = 84
    sheet4 = Image.new('RGBA', (580, len(SC.ALL) * row_h + 44), BG_DARK)
    d = ImageDraw.Draw(sheet4)
    d.text((12, 10), 'RUNIC CLASSES - 28 WORN ARMOR LAYER TEXTURES (64x32 @ 2x: LAYER 1 LEFT, LAYER 2 RIGHT)', fill=TXT)
    for idx, sp in enumerate(SC.ALL):
        y0 = 36 + idx * row_h
        d.rectangle((8, y0, 570, y0 + row_h - 6), fill=BG_CELL, outline=(66, 62, 76, 255))
        d.text((14, y0 + 28), f'{sp.display_name}\n{sp.set_id}', fill=TXT)
        l1 = textures[f'models/armor/{sp.set_id}_layer_1.png']
        l2 = textures[f'models/armor/{sp.set_id}_layer_2.png']
        d.rectangle((140, y0 + 6, 140 + 130, y0 + 72), fill=(18, 16, 22, 255))
        sheet4.alpha_composite(scale_nn(l1, 2), (141, y0 + 7))
        d.rectangle((290, y0 + 6, 290 + 130, y0 + 72), fill=(18, 16, 22, 255))
        sheet4.alpha_composite(scale_nn(l2, 2), (291, y0 + 7))
        d.text((438, y0 + 28), 'L1 / L2\n64x32', fill=(184, 172, 148, 255))
    p4 = os.path.join(out_dir, '04_worn_armor_uv_sheets.png')
    sheet4.save(p4)
    written.append(p4)

    # 5. UV-mapped Humanoid Armor Previews (Front, Back, Right, Left) split into 2 readable sheets (7 classes each)
    for half_idx, chunk in enumerate((SC.ALL[:7], SC.ALL[7:]), start=1):
        row_h = 152
        sheet = Image.new('RGBA', (620, len(chunk) * row_h + 44), BG_DARK)
        d = ImageDraw.Draw(sheet)
        d.text((12, 10), f'RUNIC CLASSES - UV-MAPPED HUMANOID ARMOR PREVIEWS (PART {half_idx}/2: FRONT | BACK | RIGHT | LEFT)', fill=TXT)
        for i, sp in enumerate(chunk):
            y0 = 36 + i * row_h
            d.rectangle((8, y0, 610, y0 + row_h - 6), fill=BG_CELL, outline=(66, 62, 76, 255))
            d.text((14, y0 + 12), f'{sp.display_name}', fill=(242, 210, 122, 255))
            d.text((14, y0 + 28), f'{sp.set_id}', fill=TXT)
            # Small inventory icon column beside preview
            for j, aid in enumerate(sp.armor_ids):
                im = textures[f'item/{aid}.png']
                sheet.alpha_composite(scale_nn(im, 2), (14 + (j % 2) * 38, y0 + 54 + (j // 2) * 38))
            l1 = textures[f'models/armor/{sp.set_id}_layer_1.png']
            l2 = textures[f'models/armor/{sp.set_id}_layer_2.png']
            views = render_humanoid_views(l1, l2, scale=4)
            d.rectangle((112, y0 + 8, 112 + views.width + 16, y0 + 8 + views.height + 8), fill=(52, 54, 62, 255))
            sheet.alpha_composite(views, (120, y0 + 12))
        px_path = os.path.join(out_dir, f'05_humanoid_armor_previews_part{half_idx}.png')
        sheet.save(px_path)
        written.append(px_path)

    return written
