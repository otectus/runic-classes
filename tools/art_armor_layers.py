"""Pack the tailored panels into Forge 1.20.1's two 64x32 humanoid armor maps."""

import starter_catalog as SC
from art_armor_icons import tailoring_palette
from art_emblems import CLEAR, OUTLINE, mix
from art_tailoring import OUTFITS
from PIL import Image


def render_armor_layers(spec):
    suit = OUTFITS[spec.slug]
    pal = tailoring_palette(spec)
    outer = Image.new('RGBA', (64, 32), CLEAR)
    inner = outer.copy()

    def paint(layer, x, y, rows, width, height, shade=0):
        if len(rows) != height or any(len(row) != width for row in rows):
            raise ValueError(f'{spec.slug} at UV {x},{y}: expected {width}x{height}, got {rows}')
        for j, row in enumerate(rows):
            for i, key in enumerate(row):
                color = pal[key]
                if shade and key != '.':
                    color = mix(color, OUTLINE, shade)
                layer.putpixel((x + i, y + j), color)

    def strip(layer, x, y, drawing, kind, min_rows, max_rows):
        rows = []
        for line in drawing.strip().splitlines():
            fields = line.split()
            if kind == 'limb':
                widths = (4, 4, 4, 4)
            else:
                if len(fields) not in (3, 4):
                    raise ValueError(f'{spec.slug} {kind}: expected three or four faces, got {line}')
                if kind == 'coat':
                    front, right, rear, *left = fields
                    widths = (4, 8, 4, 8)
                else:
                    right, front, rear, *left = fields
                    widths = (8, 8, 8, 8)
                fields = [right, front, left[0] if left else right[::-1], rear]
            if tuple(map(len, fields)) != widths:
                raise ValueError(f'{spec.slug} {kind}: malformed panel {line}')
            rows.append(fields)
        if not min_rows <= len(rows) <= max_rows:
            raise ValueError(f'{spec.slug} {kind}: unexpected height {len(rows)}')
        for face, column in enumerate(zip(*rows)):
            # Reduce reflected light inside the elbow and between the legs.
            shade = 0.16 if kind == 'limb' and face == 2 else 0
            paint(layer, x, y, column, len(column[0]), len(rows), shade)
            x += len(column[0])
        return rows

    if suit.crown:
        paint(outer, 8, 0, suit.crown.split(), 8, 8)
    strip(outer, 0, 8, suit.head, 'head', 1, 8)
    if suit.brim:
        strip(outer, 32, 8, suit.brim.replace('/', '\n'), 'head', 1, 8)

    coat = strip(outer, 16, 20, suit.coat, 'coat', 11, 12)
    # Wrap the top face from nape to collar. A baldric or apron strap
    # crosses the yoke at the same x as its front and rear attachment.
    _, front, _, rear = coat[0]
    roof = [rear[::-1], *suit.yoke.split(), front]
    paint(outer, 20, 16, roof, 8, 4)
    if len(coat) == 12:
        paint(outer, 28, 16, [coat[-1][1]] * 4, 8, 4, 0.32)
    paint(outer, 44, 16, suit.shoulders.split(), 4, 4)
    strip(outer, 40, 20, suit.sleeve, 'limb', 1, 12)

    # The waist remains visible without the coat and through split skirts.
    waist = suit.waist.split()
    paint(inner, 20, 28, waist, 8, 4)
    for x, width in ((16, 4), (28, 4), (32, 8)):
        paint(inner, x, 28, [row[0] * width for row in waist], width, 4)
    paint(inner, 28, 16, [waist[-1]] * 4, 8, 4, 0.24)
    legs = strip(inner, 0, 20, suit.leg, 'limb', 11, 11)
    paint(inner, 4, 16, [legs[0][1]] * 4, 4, 4, 0.18)
    strip(outer, 0, 32 - len(suit.boot.strip().splitlines()), suit.boot, 'limb', 1, 12)
    paint(outer, 8, 16, suit.sole.split(), 4, 4, 0.12)
    return outer, inner


def validate_armor_layers():
    assert set(OUTFITS) == {spec.slug for spec in SC.ALL}
