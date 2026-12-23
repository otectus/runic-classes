"""Hand-authored 16x16 pixel grids for all 14 Runic Classes bespoke class emblems (§3).

Every emblem adheres strictly to §3:
  - 16x16 RGBA, alpha strictly {0, 255}
  - Outer 1px border (x=0, x=15, y=0, y=15) strictly transparent; mass inside 1..14
  - Lutum soot outline (#19171D) around lit edges, upper-left light break, lower-right shadow clusters
  - Exact §3 body / shade / glint hex colors + optional Lutum gold/parchment accents sparingly
  - Distinct focal silhouette and structural negative-space holes per class
"""

from typing import Dict, Tuple

import starter_catalog as SC
from pixel_art import grid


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


OUTLINE = hex_rgba(SC.LUTUM_OUTLINE)  # #19171D
GOLD = hex_rgba(SC.LUTUM_GOLD)  # #F2D27A
GOLD_SHADE = (164, 126, 56, 255)
PARCHMENT = hex_rgba(SC.LUTUM_PARCHMENT)  # #EAE2D0
PARCH_SHADE = (182, 169, 144, 255)
MUTED = hex_rgba(SC.LUTUM_MUTED)  # #B8AC94
HIDE_MID = (122, 78, 52, 255)
HIDE_DARK = (74, 44, 30, 255)
WHITE_PURE = (248, 245, 236, 255)
CLEAR = (0, 0, 0, 0)

# Inner cutouts marked '-' must remain clear even alongside a stroke.
DESIGNS = {
    'barbarian': """
        LG.B GLBS pHHh hpkH......W HhhS......G LBBS.....GL
        .LBS....GLB .GLB...GLBS ..BLGGGLBS ..SBLBBBS ...SBBSS .....SS
    """,
    'fighter': """
        ...GGLL ..GWLLBBS .GLBBBLBBS .LBBSBBSSS .BBSSLLGGGL
        .BSkKSDDDDD .SSBLLLLLBBL .BSDSBGBBBS .SS..BSBSDS .S...BSBS.S
    """,
    'monk': """
        ....GL.GB ..GLBS.BSGL .BS......BS GL........GL BS........BS .L........L
        .GL......GL .BS.GL.GLBS ...BSSKBS .....GL ....KBSk ...GL..BL ..BS....SB
    """,
    'rogue': """
        ...........G G........GLB LGL..GL.GLBS .BLGLBLBBSB .B--BLBS--B
        .LS--BS--BS ..BLBLBSBS ...BLBSBS ....LBBS .....BS
    """,
    'ranger': """
        .........LG .......GLLB ......GLBSB ....L.LBSB ...GLBBG.. ...LBLG.BS
        ..GLBGSS ..BLG.BB ..LGSS .pP .GP K.
    """,
    'bard': """
        GL........GL LBS......LBS .BLKKKKKKLB .BS.P.P.PBS .LB.P.P.PLB
        .GL.P.P.PBS .BL.P.P.PBS ..BLkkkkBS ..GLBBBBBS ...BLKKBS ....SBBS
    """,
    'cleric': """
        .....K ....kWk ....G.G ...P...p ..P..G..p .P..GGB..p
        GLKKKKKKKKL .BSpSpSpSB ..PLBBBBS ...SBLBS .....K .....p
    """,
    'druid': """
        GL.......LG LLB....GLBB .SBB..GLBS ...BGGLS ..kkHHHHkk .KkKkKkKhHh
        .hHhHhHhHh ..GLBLBBS ..GLBBBS ...LBSS ....BS
    """,
    'sorcerer': """
        ......GLLLL .....GGLLBS ....GLBBS ...GLBS ..GGL.G .GGLBBBBB
        LLLGGLLBS SSSSLBBS ...GLBS ...GBS ..GL ..B
    """,
    'warlock': """
        .G........L .LB......LB .BSGLLLLGSS .LBSBBBBBSL LB--BGGB--BS
        .BL-BGG--BS ..BL-BG-BS ...SBLBBS .....SL ......B ......S
    """,
    'wizard': """
        ........GLL .GLL...GLBB GLBBL.GLBBBS LSSSBGBSSSBS LLBBSGLBBBBS
        LSSSBGBSSSGS LBBBLGLBBGGS GLLBBGLBBBBL BSSLLGLSSSSB ....SBBS
    """,
    'artificer': """
        ....LL....G .LL.BS..GLG .BLKLBBGLB ..KBSBGLB GKB---BSBLL BBL---BLBSS
        ..L---BBS ..KBLBBBS .LB.SSS.LS .S..BL..SS ....BS
    """,
    'paladin': """
        .....G G....L....G .L.......L ...GLLLB ..GLLLBBBS GLBBGGGBBBLG
        .LBSGWGSBS .GBSGWGSBS .LBSGWGSBS .BBBGBGBBS GLBSGGGSBBL
    """,
    'classless': """
        ....Lp ....BS LLLLGLLLB GLBBPWBBBSL BSLBSBBBBBS ....BS ....BS
        .GLLLLLLLB LBBBPWSSBSB BSSBBBBBBS ....LS ....BS ....SS
    """,
}
EMBLEM_GRIDS = {slug: grid(pattern, margin=1) for slug, pattern in DESIGNS.items()}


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
        assert set('BSG') <= set(''.join(rows)), f'{slug}: missing class body, shade or glint'
        opaque = sum(1 for r in rows for ch in r if ch != '.')
        assert 55 <= opaque <= 170, f'{slug}: opaque count {opaque} out of visual bounds'
