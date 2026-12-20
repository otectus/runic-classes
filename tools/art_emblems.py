"""Hand-authored 16x16 pixel grids for all 14 Runic Classes bespoke class emblems (§3).

Every emblem adheres strictly to §3:
  - 16x16 RGBA, alpha strictly {0, 255}
  - Outer 1px border (x=0, x=15, y=0, y=15) strictly transparent; mass inside 1..14
  - Lutum soot outline (#19171D) around lit edges, upper-left light break, lower-right shadow clusters
  - Exact §3 body / shade / glint hex colors + optional Lutum gold/parchment accents sparingly
  - Distinct focal silhouette and structural negative-space holes per class
"""

from typing import Dict, List, Tuple

import starter_catalog as SC


def hex_rgba(h: str) -> Tuple[int, int, int, int]:
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mix(c1: Tuple[int, int, int, int], c2: Tuple[int, int, int, int], t: float) -> Tuple[int, int, int, int]:
    return (
        int(round(c1[0] * (1.0 - t) + c2[0] * t)),
        int(round(c1[1] * (1.0 - t) + c2[1] * t)),
        int(round(c1[2] * (1.0 - t) + c2[2] * t)),
        255,
    )


OUTLINE = hex_rgba(SC.LUTUM_OUTLINE)      # #19171D
GOLD = hex_rgba(SC.LUTUM_GOLD)            # #F2D27A
GOLD_SHADE = (164, 126, 56, 255)
PARCHMENT = hex_rgba(SC.LUTUM_PARCHMENT)  # #EAE2D0
PARCH_SHADE = (182, 169, 144, 255)
MUTED = hex_rgba(SC.LUTUM_MUTED)          # #B8AC94
HIDE_MID = (122, 78, 52, 255)
HIDE_DARK = (74, 44, 30, 255)
WHITE_PURE = (248, 245, 236, 255)
CLEAR = (0, 0, 0, 0)

EMBLEM_GRIDS: Dict[str, List[str]] = {
    # 1. Barbarian — Broken boar tusk: heavy C curving (3,3)->(8,14)->(14,5), two chips in top, hide-bound root
    'barbarian': [
        '................',
        '................',
        '..OOO...........',
        '.OHLhO......OO..',
        '.OHhBO.....OGWO.',
        '.OHBBO.....OLGO.',
        '.OOBSO....OLBSO.',
        '.OOBSO...OOBBSO.',
        '..OBBSO.OOBBSO..',
        '..OLBB.O.OBBSO..',
        '..OOBBB.BBBSSO..',
        '...OOBBBBBSSO...',
        '....OOBBBSSO....',
        '.....OOBSSO.....',
        '......OOOO......',
        '................',
    ],

    # 2. Fighter — Visored helm in profile: dome x3-12, slit y6, jutting nose (14,8), 3 squared chin teeth
    'fighter': [
        '................',
        '....OOOOOO......',
        '...OGLLLLBO.....',
        '..OGLBBBBBSO....',
        '..OLBBBBBBBSO...',
        '..OBBBOOOOOOO...',
        '..OBBO..OOOOO...',
        '..OBBBOOOLLBBO..',
        '..OBBBBBBBBLGGO.',
        '..OBBBSSSBBBBBO.',
        '..OOBBSOOBBSSO..',
        '...OBBO.OB.BO...',
        '...O.O..O..O....',
        '................',
        '................',
        '................',
    ],

    # 3. Monk — Knotted prayer cord: 10px open bead circle with 4x4 clear center above 3x3 knot & twin hanging ends
    'monk': [
        '................',
        '.....OOOOOO.....',
        '...OOLGLLBBOO...',
        '..OLGSOOOOSBBO..',
        '..OBSO....OSBO..',
        '..OLBO....OBSO..',
        '..OBSO....OSBO..',
        '..OLBO....OBSO..',
        '..OOBSOOOOSBOO..',
        '...OOOBBBBOOO...',
        '.....OOLBSO.....',
        '.....OOBSSO.....',
        '....OOBOOBOO....',
        '...OLBO..OBSO...',
        '...OOO....OOO...',
        '................',
    ],

    # 4. Rogue — Folded half-mask: sharp outer corners (1,4) & (14,2), two clear rising eye slots, point at (8,13)
    'rogue': [
        '................',
        '...........OOO..',
        '.........OOGLO..',
        '.OOO....OLBBBO..',
        '.OGLO..OLBBBBO..',
        '.OLBBOOOLBBBBBO.',
        '.OOBBLBBBBBBBSO.',
        '..OB..OBBB..BSO.',
        '..OB..OBBB..BSO.',
        '..OOBBBBBBBBSO..',
        '...OOBBBBBSSO...',
        '....OOBBBSSO....',
        '.....OOBSSO.....',
        '......OBSO......',
        '.......OO.......',
        '................',
    ],

    # 5. Ranger — Barbed flight feather: diagonal spine (2,14)->(12,1), right vane split twice, pale nock at foot
    'ranger': [
        '................',
        '..........OOO...',
        '.........OGGLO..',
        '........OLBBBO..',
        '.......OLBGBSO..',
        '......OLBBBSO...',
        '.....OLBBBS..O..',
        '....OLBBGB.OBO..',
        '....OBBBB.OBSO..',
        '...OLBBBSOBSO...',
        '...OBBGB.OSO....',
        '..OOBBB.OOO.....',
        '..OPGBOO........',
        '.OWPPO..........',
        '.OOWO...........',
        '................',
    ],

    # 6. Bard — Lyre: flared tips x2 & x13 rising to y2, round lower bout y13, 3 clean vertical strings & gold bridge
    'bard': [
        '................',
        '.OOO........OOO.',
        '.OGLO......OLGO.',
        '.OLBOOOOOOOOBSO.',
        '.OOBO.G.G.G.BSO.',
        '..OBO.G.G.G.BO..',
        '..OLB.G.G.G.BO..',
        '..OBO.G.G.G.BO..',
        '..OLBOOOOOOOBO..',
        '..OBBKKKKKKBBO..',
        '..OLBBBBBBBBSO..',
        '...OBBBBBBBSSO..',
        '....OOBBBBSSO...',
        '.....OOOOOOO....',
        '................',
        '................',
    ],

    # 7. Cleric — Hanging censer: tall triangular suspension gap over stepped bowl y8-11, single cyan coal, drop y14
    'cleric': [
        '................',
        '......OOOO......',
        '......OKKO......',
        '.....OO..OO.....',
        '....OOK..KOO....',
        '...OOK....KOO...',
        '..OOK......KOO..',
        '..OOOOOGGOOOOO..',
        '.OLBBBBGGBBBBSO.',
        '.OOBBBBBBBBBSSO.',
        '..OOBBBBBBBSSO..',
        '...OOBBBBBSSO...',
        '....OOOOOOOO....',
        '......OKSO......',
        '......OOOO......',
        '................',
    ],

    # 8. Druid — Split acorn: forked green shoot opening to upper corners, tilted scalloped cap y6, pointed nut (8,14)
    'druid': [
        '................',
        '.OOO........OOO.',
        '.OGLO......OLGO.',
        '..OBGO....OGBO..',
        '..OOBBO..OBBOO..',
        '...OOHBHHBHOO...',
        '..OHHhHhHhHhHO..',
        '..OHHHhHHhHHhO..',
        '...OOLBBBBSSO...',
        '...OLBBBBBBSSO..',
        '....OBBBBBSSO...',
        '....OOBBBBSSO...',
        '.....OOBBSSO....',
        '......OOBSO.....',
        '.......OOO......',
        '................',
    ],

    # 9. Sorcerer — Fractured ember bolt: wide 3-step crown x7-14, shears left to (3,9), bright elbow, ends (5,14)
    'sorcerer': [
        '................',
        '......OOOOOOOO..',
        '.....OGGLLBBBGO.',
        '.....OLBBBBBSOO.',
        '....OLBBBBSSOO..',
        '....OBBBBSSO....',
        '...OLBBBGSO.....',
        '..OLBBGGSO......',
        '..OBBGGLLBBO....',
        '.OOBBGGGBBSSO...',
        '..OOOBBGGSSO....',
        '.....OBGSSO.....',
        '....OLBGSO......',
        '....OBBSO.......',
        '....OOOO........',
        '................',
    ],

    # 10. Warlock — Contract eye: single vertical sour-green slit in almond eye, two horn tips y2, wax drip x9
    'warlock': [
        '................',
        '...OO......OO...',
        '..OGBO....OBGO..',
        '...OBBOOOOBBO...',
        '..OLBBBBBBBBSO..',
        '.OLBBOOGGOOBBSO.',
        '.OBBO.OGGO.OBSO.',
        '.OBBO.OGGO.OBSO.',
        '..OBBOOGGOOBSO..',
        '...OOBBBBBSSO...',
        '.....OOOOBBSO...',
        '........OBSO....',
        '........OBSO....',
        '........OGSO....',
        '.........OO.....',
        '................',
    ],

    # 11. Wizard — Open folio: cyan spine x7, staggered page tops, center cut y4, folded light corner (13,9), broad W-bottom
    'wizard': [
        '................',
        '........OOOO....',
        '..OOOO.OPPPPO...',
        '.OPPPPOOPPPPSO..',
        '.OPPPP.OPPPPPO..',
        '.OBPPBOGOPPPPO..',
        '.OBBBBOOGOBBBO..',
        '.OLBBBOOGOBBSO..',
        '.OBBBBOOGOBPPGO.',
        '.OLBBBOOGOBPGGO.',
        '.OBBBBOOGOBBBO..',
        '.OOBBBOOGOBSSO..',
        '..OOBBOOGOBSO...',
        '...OOO.OO.OO....',
        '................',
        '................',
    ],

    # 12. Artificer — Offset escapement: 6 stub teeth in stepped brass disk, 3x3 transparent axle hole, teal lever to (14,3)
    'artificer': [
        '................',
        '.....OOO........',
        '.....OLBO...OOO.',
        '...OOOBBOO.OGGO.',
        '..OLBBBBBOOGGO..',
        '..OOBBBOOOGSO...',
        '..OLBO...OBSO...',
        '.OOBBO...OBBBO..',
        '.OLBBO...OBBBBO.',
        '.OOBBOOO.OBBSSO.',
        '..OBBBBBBBBSSO..',
        '..OOBBBSSBBSOO..',
        '..OOOBBOOBBBO...',
        '.....OOO.OOO....',
        '................',
        '................',
    ],

    # 13. Paladin — Sun gate: white upright rectangular doorway in golden rising half-sun, 5 separated rays, squared feet y13
    'paladin': [
        '................',
        '.......OO.......',
        '...OO..OG..OO...',
        '..OGGO.OO.OGGO..',
        '...OO.OOOO.OO...',
        '....OGLLLLGO....',
        '.OO.OLBWWBBO.OO.',
        '.OGOOBBWWBBSOGO.',
        '.OO.OLBWWBBSOOO.',
        '...OLBBWWBBBSO..',
        '...OBBBWWBBBSSO.',
        '...OBBBWWBBBSSO.',
        '...OBBBOOBBBSSO.',
        '...OOBBO.OOBSSO.',
        '....OOO...OOOO..',
        '................',
    ],

    # 14. Classless — Forked road marker: two opposing broken-end planks on off-center post, 2px gap, chalk nail each
    'classless': [
        '................',
        '.....OOO........',
        '.....OLBO.......',
        '..OOOOOBOOOOO...',
        '.OLBBGBBBBBBSO..',
        '..OOBBBBBBBSSO..',
        '.....OBSO.......',
        '.....OLBO.......',
        '..OOOOOBOOOO....',
        '.OLBBBBBGBBSO...',
        '..OOBBBBBBBSSO..',
        '.....OBSO.......',
        '.....OLBO.......',
        '.....OBSO.......',
        '.....OOOO.......',
        '................',
    ],
}


def build_emblem_palette(spec: SC.StarterClassSpec) -> Dict[str, Tuple[int, int, int, int]]:
    body = hex_rgba(spec.body_hex)
    shade = hex_rgba(spec.shade_hex)
    glint = hex_rgba(spec.glint_hex)
    lit = mix(body, glint, 0.42)
    deep = mix(shade, OUTLINE, 0.35)
    return {
        '.': CLEAR,
        'O': OUTLINE,
        'B': body,
        'L': lit,
        'S': shade,
        'D': deep,
        'G': glint,
        'H': HIDE_MID,
        'h': HIDE_DARK,
        'P': PARCHMENT,
        'p': PARCH_SHADE,
        'K': GOLD,
        'k': GOLD_SHADE,
        'W': WHITE_PURE,
    }


def validate_emblems() -> None:
    assert set(EMBLEM_GRIDS.keys()) == set(SC.ALL_SLUGS), 'Missing emblem grids'
    for slug, rows in EMBLEM_GRIDS.items():
        assert len(rows) == 16, f'{slug}: expected 16 rows'
        for y, row in enumerate(rows):
            assert len(row) == 16, f'{slug}: row {y} length {len(row)} != 16'
            if y in (0, 15):
                assert row == '.' * 16, f'{slug}: row {y} violates transparent outer border'
            assert row[0] == '.' and row[15] == '.', f'{slug}: row {y} touches x=0 or x=15 outer border'
        opaque = sum(1 for r in rows for ch in r if ch != '.')
        assert 55 <= opaque <= 170, f'{slug}: opaque count {opaque} out of visual bounds'
