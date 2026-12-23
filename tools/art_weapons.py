"""Native handheld sprites. Drawn along the vanilla grip axis."""

import starter_catalog as SC
from art_armor_icons import build_armor_palette
from pixel_art import grid


def build_weapon_palette(spec):
    return dict(
        build_armor_palette(spec),
        F=(85, 82, 98, 255),
        f=(51, 48, 62, 255),
        A=(198, 208, 215, 255),
        a=(119, 132, 147, 255),
    )


BLADES = {
    # Like the vanilla axe, the cutting edge faces upper left of the haft.
    'cleft_hatchet': """
     ......WWA .....WMMMa.TH ....AMmaMMLH ....MmaFLB
     ....AM.fBBa ...A..THSmM .....THh..Fm ....THh ...BLh ..HS .BH HB hd
 """,
    'line_sword': """
     ...........AW ..........WAM .........WMaF ........WMaF .......AMaF
     ......AMaF ..GL.WMaF ..LBGMaF ...BLGF ...THBLB ..hH..SL .Th kK
 """,
    'reed_tonfa': """
     ............T ...........LH ..........Hh .........Th ........LB .......Hh
     ......THH .....LGBTH ....THBh.Hh ...Hh.B...L ..LB..S .TH..k Hd
 """,
    'gutter_dirk': """
     .........AM ........AMf ......AMFf .....MmFF ....amFa ...GLfM G..BSF
     LGGBS..G ..HLBGL .hT GB
 """,
    'tuning_foil': """
     .............W ............A ...........A ..........A .........W
     ......K.M .....LBA..K ....LBL..L ..kBSKL.L .K..hSBL .k.hT..S ..kH .GK .k
 """,
    'vesper_mace': """
     .........K ........ILI .......IWBBI ......IIBSik .....KBGGik
     .....GKBiH ......LKk .....THK ....THh ...kH ..hT .TH Kk
 """,
    'bramble_hook': """
     ........WAMa ......AAaFmmM .....Mmf..FaA ....m......mM
     ..........FMA .....L..SBam ...GLB.BGLF ....BLTBS .....HS ....TH ...TH ..hB .TH Hd
 """,
    'cinder_rod': """
     .........L ........GL..G ........LB.GB ......G.BSGG ......L.LGLS
     .......BGL .......BS ......kF .....FH ....TH ...BF ..Hh .TH kS
 """,
    'tithe_fang': """
     ........WMAa ......AMmFFm .....aFm..F ....mBLF..m .L.aBFM .BBmFa ..LBF
     ..HBL.L .TH.SB hH GL
 """,
    'margin_staff': """
     ...........GG ..........GLBS .........GLBBS .........iLB
     ........THkL .......TH..B ......TH...SL .....TH....B ....TH ...TH ..hH .BH TH k
 """,
    'rivet_mallet': """
     .......AM .......WaF.T ......AaFLH .....AmLGLM .....fLBaMMa
     ......BmMmMF .....THfFma ....TH..ff ...TH ..kH .Hh TH h
 """,
    'vow_brand': """
     ..........WWI .........WAAM ........WAMAa .......WAMaa ......WAMaa
     ..KK.WAKaa .KBLWAKaa .k.BLGaa ....BKLB ...TH.LBK ..Hh...Bk .TH..kk KK k
 """,
    'mile_club': """
     ..........TTk ........TTtHH ........TkHhH ......THtHHh ......HtHh
     .....ITTh ....TIIh ....Hhh ...TH ..tH .Hh TH h
 """,
}


def hazel(stage):
    # Work in 16x16 item coordinates. Nocks are symmetric about the arrow.
    import PIL.ImageDraw as draw
    from PIL import Image

    buf = Image.new('L', (16, 16))
    d = draw.Draw(buf)
    nock = (2, 3, 4, 5)[stage]
    hand = (8, 9, 11, 13)[stage]
    tip = (13, 13, 12, 11)[stage]
    d.line((tip, nock, hand, hand, nock, tip), ord('i'))
    for reverse in (False, True):
        limb = [
            [
                (7, 2, 'K'),
                (8, 2, 'T'),
                (9, 1, 'T'),
                (10, 1, 'H'),
                (11, 2, 'H'),
                (12, 2, 'T'),
                (13, 2, 'I'),
                (8, 3, 'h'),
                (9, 2, 'H'),
                (10, 2, 'h'),
            ],
            [
                (7, 2, 'K'),
                (8, 2, 'T'),
                (9, 2, 'T'),
                (10, 2, 'H'),
                (11, 3, 'H'),
                (12, 3, 'T'),
                (13, 3, 'I'),
                (8, 3, 'h'),
                (9, 3, 'H'),
                (10, 3, 'h'),
            ],
            [
                (7, 2, 'K'),
                (8, 2, 'T'),
                (9, 3, 'T'),
                (10, 3, 'H'),
                (11, 4, 'T'),
                (12, 4, 'I'),
                (8, 3, 'H'),
                (9, 4, 'h'),
                (10, 4, 'h'),
            ],
            [
                (7, 2, 'K'),
                (8, 3, 'T'),
                (9, 3, 'T'),
                (10, 4, 'H'),
                (11, 5, 'I'),
                (8, 4, 'H'),
                (9, 4, 'H'),
                (10, 5, 'h'),
            ],
        ][stage]
        for x, y, ch in [(4, 5, 'H'), (5, 4, 'H'), (6, 3, 'T'), (7, 3, 'h'), *limb]:
            buf.putpixel((y, x) if reverse else (x, y), ord(ch))
    d.line((3, 6, 6, 3), ord('L'))
    if stage:
        d.line((1, 1, hand, hand), ord('T'))
        for x, y, ch in [
            (1, 1, 'W'),
            (2, 1, 'M'),
            (1, 2, 'M'),
            (2, 2, 'a'),
            (hand - 1, hand, 'I'),
            (hand, hand - 1, 'L'),
            (hand, hand + 1, 'N'),
            (hand + 1, hand, 'B'),
        ]:
            buf.putpixel((x, y), ord(ch))
    return grid(' '.join(''.join(chr(buf.getpixel((x, y)) or 46) for x in range(16)) for y in range(16)))


WEAPON_GRIDS = {name: grid(rows) for name, rows in BLADES.items()}
for i, name in enumerate(('hazel_bow', *SC.BOW_PULL_STATES)):
    WEAPON_GRIDS[name] = hazel(i)


def validate_weapons():
    assert set(WEAPON_GRIDS) == set(SC.ALL_WEAPON_IDS + SC.BOW_PULL_STATES)
