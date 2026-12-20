"""Hand-authored 16x16 pixel grids for all 14 starter weapons + 3 Ranger Hazel Bow pull states (§4).

Design rules:
  - Grip anchored SW around (3,12), striking edge / tip NE around (12,3) for handheld diagonal pose.
  - Hazel Bow keeps grip stationary across default + pulling_0/1/2 while string draws 1/3/5 px and
    hazel limb tips flex inward, with a nocked wooden arrow appearing during draw states.
  - Every weapon has a distinct archetype silhouette (hatchet, straight sword, side-grip tonfa,
    slim flint dirk, recurve bow, tuning-fork rapier, bell mace, inward sickle, forked ember rod,
    curved pact fang, long bookmark staff, squared rivet mallet, broad arch-guard sword, knotted club).
  - Alpha strictly {0, 255}; Lutum soot outline (#19171D) and early-game handcrafted material tones.
"""

from typing import Dict, List, Tuple

import starter_catalog as SC
from art_emblems import CLEAR, GOLD, GOLD_SHADE, OUTLINE, PARCHMENT, PARCH_SHADE, WHITE_PURE, hex_rgba, mix

# Shared medieval material ramps (early-game stone, flint, weathered oak/ash/hazel, rawhide, linen, bronze).
MAT_COMMON: Dict[str, Tuple[int, int, int, int]] = {
    '.': CLEAR,
    'O': OUTLINE,
    # Weathered wood haft/shaft
    'W': (146, 108, 68, 255),
    'w': (102, 72, 44, 255),
    'u': (68, 46, 28, 255),
    # Pale ash / hazel / bamboo light wood
    'A': (194, 166, 118, 255),
    'a': (148, 122, 82, 255),
    # Knapped stone / forged iron early metal
    'M': (158, 164, 174, 255),
    'm': (112, 118, 128, 255),
    'n': (74, 78, 88, 255),
    'E': (214, 220, 228, 255),  # crisp specular edge
    # Dark flint
    'F': (88, 92, 104, 255),
    'f': (54, 56, 66, 255),
    # Rawhide / leather wrap
    'R': (138, 76, 52, 255),
    'r': (92, 48, 34, 255),
    # Ivory / pale bone / chalk / feather / bowstring
    'I': PARCHMENT,
    'i': PARCH_SHADE,
    'Q': WHITE_PURE,
    # Warm brass / copper rivet / gold accent
    'K': GOLD,
    'k': GOLD_SHADE,
    'C': (196, 122, 74, 255),
    'c': (138, 76, 44, 255),
}


def build_weapon_palette(spec: SC.StarterClassSpec) -> Dict[str, Tuple[int, int, int, int]]:
    body = hex_rgba(spec.body_hex)
    shade = hex_rgba(spec.shade_hex)
    glint = hex_rgba(spec.glint_hex)
    pal = dict(MAT_COMMON)
    pal.update({
        'B': body,
        'L': mix(body, glint, 0.45),
        'S': shade,
        'G': glint,
    })
    return pal


# 14 weapon grids keyed by item_id + 3 bow draw state grids
WEAPON_GRIDS: Dict[str, List[str]] = {
    # 1. Barbarian — Cleft Hatchet: broad stone crescent blade on red rawhide-wrapped haft
    'cleft_hatchet': [
        '................',
        '........OOO.....',
        '.......OEMMO....',
        '......OEMmmMO...',
        '.....OEMmnOOBO..',
        '....OEMmnOOBSO..',
        '....OEmnOOBWO...',
        '.....OOOOLWO....',
        '.......OBWO.....',
        '......OBwO......',
        '.....OWwO.......',
        '....OBwO........',
        '...ORrO.........',
        '..OBrO..........',
        '..OOO...........',
        '................',
    ],

    # 2. Fighter — Line Sword: short double-edged straight blade with square blue-steel guard
    'line_sword': [
        '................',
        '............OO..',
        '...........OEO..',
        '..........OEMO..',
        '.........OEMmO..',
        '........OEMmO...',
        '.......OEMmO....',
        '...OO.OEMmO.....',
        '..OLBOEMmO......',
        '...OBBBBO.......',
        '....OSBBBO......',
        '...ORrOOBSO.....',
        '..ORrO..OO......',
        '.OGrO...........',
        '.OOO............',
        '................',
    ],

    # 3. Monk — Reed Tonfa: dark bamboo baton with perpendicular side grip and amber cord knot
    'reed_tonfa': [
        '................',
        '.............OO.',
        '............OAO.',
        '...........OAaO.',
        '..........OAaO..',
        '.........OAaO...',
        '........OAaO....',
        '.......OBBO.....',
        '......OBGAO.....',
        '.....OAaGBO.....',
        '....OAaOOBLO....',
        '...OAaO..OBSO...',
        '..OAaO....OO....',
        '.OauO...........',
        '.OOO............',
        '................',
    ],

    # 4. Rogue — Gutter Dirk: narrow dark knapped-flint point with pale edge highlight & offset mint guard
    'gutter_dirk': [
        '................',
        '................',
        '............OO..',
        '...........OEO..',
        '..........OEFO..',
        '.........OEFfO..',
        '........OEFfO...',
        '.......OEFfO....',
        '....OOOEFfO.....',
        '...OGBOFO.......',
        '....OOBBO.......',
        '...OSBO.........',
        '..OSBO..........',
        '..OGO...........',
        '................',
        '................',
    ],

    # 5. Ranger — Hazel Bow (idle): exact minecraft:item/bow diagonal orientation (upper-left arch, SE taut string)
    'hazel_bow': [
        '................',
        '...........OOO..',
        '........OOOAAaO.',
        '......OOAAaaOIO.',
        '.....OAAaOOOIO..',
        '....OBBaO..IO...',
        '...OGBO...IO....',
        '...OBBO..IO.....',
        '..OAAO..IO......',
        '..OAaO.IO.......',
        '..OAaOIO........',
        '.OAaOIO.........',
        '.OAaIO..........',
        '.OAAO...........',
        '.OOO............',
        '................',
    ],

    # 5a. Hazel Bow pulling_0 (stationary grip, arrow nocked pointing NW, string pulled 1px SE)
    'hazel_bow_pulling_0': [
        '................',
        '.OO........OOO..',
        '.OEO....OOOAAaO.',
        '..OWO.OOAAaaOIO.',
        '...OAAWAAOO..IO.',
        '....OBBWO....IO.',
        '...OGBOWO...IO..',
        '...OBBO.WO.IO...',
        '..OAAO..OWIO....',
        '..OAaO..OIQO....',
        '..OAaO.IOQQO....',
        '.OAaO.IO.OO.....',
        '.OAaOIO.........',
        '.OAAO...........',
        '.OOO............',
        '................',
    ],

    # 5b. Hazel Bow pulling_1 (limbs flex inward, arrow drawn 3px SE, string bends cleanly)
    'hazel_bow_pulling_1': [
        '................',
        '................',
        '..OO......OOOO..',
        '..OEO..OOOAAaOO.',
        '...OWOOAAaOO.IO.',
        '....OBBWO.....IO',
        '...OGBOWO.....IO',
        '...OBBO.WO...IO.',
        '..OAAO...WO..IO.',
        '..OAaO....WOIO..',
        '..OAaO....OIQO..',
        '..OAaO...IOQQO..',
        '..OAAO..IO.OO...',
        '..OOAAOIO.......',
        '...OOOO.........',
        '................',
    ],

    # 5c. Hazel Bow pulling_2 (full draw: limbs pulled tight, gleaming arrowhead, string pulled 5px SE)
    'hazel_bow_pulling_2': [
        '................',
        '................',
        '................',
        '...OO...OOOOO...',
        '...OEOOOAAaOOO..',
        '....OBBWO...OIO.',
        '...OGBOWO.....IO',
        '...OBBO.WO....IO',
        '...OAAO..WO...IO',
        '...OAaO...WO..IO',
        '...OAaO....WOIO.',
        '...OAaO....OIQO.',
        '...OAAO...IOQQO.',
        '....OOAAOIO.OO..',
        '.....OOOO.......',
        '................',
    ],

    # 6. Bard — Tuning Foil: needle rapier blade with rose tuning-fork guard & gold pommel
    'tuning_foil': [
        '................',
        '.............OO.',
        '............OEO.',
        '...........OEO..',
        '..........OEMO..',
        '.........OEmO...',
        '....OO..OEmO....',
        '...OLBOOEMO.....',
        '....OBBOmO..OO..',
        '.....OBBBO.OLBO.',
        '....OSBOOBBBBO..',
        '...OSBO..OSSO...',
        '..OKKO..........',
        '.OGKO...........',
        '.OOO............',
        '................',
    ],

    # 7. Cleric — Vesper Mace: ivory bell-shaped stone head with cyan inset on dark oak shaft
    'vesper_mace': [
        '................',
        '..........OOO...',
        '........OOIIIO..',
        '.......OIIBBIIO.',
        '......OIBGGBBIO.',
        '......OIBGGIIO..',
        '.......OIIISO...',
        '......OOWSSO....',
        '.....OOWwO......',
        '....OOWwO.......',
        '...OOWwO........',
        '..OOWwO.........',
        '..OKwO..........',
        '.OOKKO..........',
        '..OOO...........',
        '................',
    ],

    # 8. Druid — Bramble Hook: inward knapped flint sickle hook bound in green willow withes
    'bramble_hook': [
        '................',
        '......OOOOO.....',
        '....OOEFFFMO....',
        '...OEFffOOFMO...',
        '..OEFfO...OFMO..',
        '..OFfO....OFfO..',
        '...OO....OBBO...',
        '........OLGSO...',
        '.......OBwBO....',
        '......OWwSO.....',
        '.....OBwO.......',
        '....OWwO........',
        '...OBwO.........',
        '..OwuO..........',
        '..OOO...........',
        '................',
    ],

    # 9. Sorcerer — Cinder Rod: charred rod (warm charcoal wood contrast) ending in red-ember lightning fork
    'cinder_rod': [
        '................',
        '..........OO....',
        '.........OGBO...',
        '........OBSO..OO',
        '.......OBGO..OGO',
        '........OBBOOBSO',
        '........OGGBBSO.',
        '.......OOBLBO...',
        '......OwuO......',
        '.....OwuO.......',
        '....OBuO........',
        '...OwuO.........',
        '..OwuO..........',
        '.OGuO...........',
        '.OOO............',
        '................',
    ],

    # 10. Warlock — Tithe Fang: hooked flint fang blade with crisp edge glint & sour-green wax pommel
    'tithe_fang': [
        '................',
        '...........OOO..',
        '.........OOEEO..',
        '........OEFfEO..',
        '.........OOFfO..',
        '........OEFfO...',
        '.......OEFfO....',
        '......OBFfO.....',
        '.....OBBBO......',
        '....OSBBO.......',
        '...ORrO.........',
        '..OGrO..........',
        '.OGGO...........',
        '.OGGO...........',
        '..OO............',
        '................',
    ],

    # 11. Wizard — Margin Staff: long ash pole (1px bright core in 3px shaft) + indigo bookmark & folded cap finial
    'margin_staff': [
        '................',
        '...........OOO..',
        '..........OGBBO.',
        '.........OGBBBO.',
        '........OAOOBSO.',
        '.......OAAaOOBO.',
        '......OAAaO.OBO.',
        '.....OAAaO..OGO.',
        '....OAAaO.......',
        '...OAAaO........',
        '..OAAaO.........',
        '.OAAaO..........',
        '.OAaO...........',
        '.OaO............',
        '..O.............',
        '................',
    ],

    # 12. Artificer — Rivet Mallet: heavy squared stone mallet head with copper rivet band
    'rivet_mallet': [
        '................',
        '........OOO.....',
        '.......OMMMO....',
        '......OMMCmMO...',
        '.....OMMCcMmMO..',
        '.....OMCcMmMO...',
        '......OCcMmO....',
        '......OOWmO.....',
        '.....OOWwO......',
        '....OOWwO.......',
        '...OOWwO........',
        '..OOWwO.........',
        '.OOCwO..........',
        '.OOGCO..........',
        '..OOO...........',
        '................',
    ],

    # 13. Paladin — Vow Brand: broad blunt-tipped sword with golden rising-arch guard & ivory wrap
    'vow_brand': [
        '................',
        '...........OOO..',
        '..........OEEMO.',
        '.........OEMmMO.',
        '........OEMmMO..',
        '.......OEMmMO...',
        '......OEMmMO....',
        '...OOOOMmMO.....',
        '..OGKKBMmO......',
        '..OKKBBBO.......',
        '...OOBBKKO......',
        '...OIIOOBKO.....',
        '..OIIO..OO......',
        '.OGIO...........',
        '.OOO............',
        '................',
    ],

    # 14. Classless — Mile Club: rough knotted walking club with pale chalk notch & leather thong
    'mile_club': [
        '................',
        '..........OOO...',
        '.........OWWWO..',
        '........OWwWwO..',
        '.......OWWQQwO..',
        '......OWwwWwO...',
        '.....OWWwWwO....',
        '....OWwwwO......',
        '....OwwWO.......',
        '...OwwO.........',
        '..OwwO..........',
        '..OrO...........',
        '.ORrO...........',
        '.O.O............',
        '..O.............',
        '................',
    ],
}


def validate_weapons() -> None:
    expected = set(SC.ALL_WEAPON_IDS) | set(SC.BOW_PULL_STATES)
    assert set(WEAPON_GRIDS.keys()) == expected, f'Weapon grid keys mismatch: {set(WEAPON_GRIDS) ^ expected}'
    for wid, rows in WEAPON_GRIDS.items():
        assert len(rows) == 16, f'{wid}: expected 16 rows'
        for y, row in enumerate(rows):
            assert len(row) == 16, f'{wid}: row {y} length {len(row)} != 16'
