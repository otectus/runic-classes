"""One glyph per texel. Whitespace separates rows, dots indent or reserve holes."""

from PIL import Image


def grid(pattern, margin=0, offset=None):
    rows = pattern.split()
    w, h = max(map(len, rows)), len(rows)
    left, top = offset if offset is not None else ((16 - w) // 2, (16 - h) // 2)
    if min(left, top, 16 - left - w, 16 - top - h) < margin:
        raise ValueError(f'pattern exceeds canvas: {w}x{h} at {left},{top} {pattern}')
    data = [['.'] * 16 for _ in range(16)]
    for y, row in enumerate(rows, top):
        for x, ch in enumerate(row, left):
            if ch not in '.-':
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    i, j = x + dx, y + dy
                    if margin <= i < 16 - margin and margin <= j < 16 - margin and data[j][i] == '.':
                        data[j][i] = 'O'
                data[y][x] = ch
            elif ch == '-':
                data[y][x] = '-'
    return [''.join(row).replace('-', '.') for row in data]


def render_grid_16(rows, palette):
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError('expected 16 rows of 16 pixels')
    im = Image.new('RGBA', (16, 16))
    im.putdata([palette[c] for row in rows for c in row])
    return im
