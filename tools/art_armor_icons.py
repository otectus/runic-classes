"""Hand-authored 16x16 pixel grids for all 56 unique starter armor inventory sprites (14 classes x H/C/L/B).

Material and dye keys are shared with the worn panels.
"""


import starter_catalog as SC
from art_emblems import CLEAR, GOLD, GOLD_SHADE, OUTLINE, PARCH_SHADE, PARCHMENT, WHITE_PURE, hex_rgba, mix
from pixel_art import grid

# Shared early-game cloth/hide/leather/fur/fastener material tones.
ARMOR_COMMON: dict[str, tuple[int, int, int, int]] = {
    '.': CLEAR,
    'O': OUTLINE,
    # Weathered hide / dark brown leather
    'H': (136, 92, 62, 255),
    'h': (96, 62, 42, 255),
    'd': (62, 38, 26, 255),
    # Warm tan leather / raw fur / wooden clog
    'T': (184, 144, 102, 255),
    't': (138, 104, 72, 255),
    # Undyed linen / pale canvas / shirt lining
    'N': (212, 202, 182, 255),
    'n': (162, 152, 134, 255),
    # Shadowed charcoal cloth / boot sole
    'C': (74, 72, 82, 255),
    'c': (46, 44, 52, 255),
    # Restrained brass / gold clasp / pin
    'K': GOLD,
    'k': GOLD_SHADE,
    # Forged iron buckle / steel trim
    'M': (158, 166, 178, 255),
    'm': (106, 114, 126, 255),
    # Ivory / tusk / chalk / bone
    'I': PARCHMENT,
    'i': PARCH_SHADE,
    'W': WHITE_PURE,
}


def build_armor_palette(spec: SC.StarterClassSpec) -> dict[str, tuple[int, int, int, int]]:
    body = hex_rgba(spec.body_hex)
    shade = hex_rgba(spec.shade_hex)
    glint = hex_rgba(spec.glint_hex)
    pal = dict(ARMOR_COMMON)
    pal.update(
        {
            'B': body,
            'L': mix(body, glint, 0.40),
            'S': shade,
            'D': mix(shade, OUTLINE, 0.35),
            'G': glint,
        }
    )
    return pal


def tailoring_palette(spec):
    """Intermediate folds for broad cloth planes. Keep weapon materials independent."""
    pal = build_armor_palette(spec)
    pal.update(
        {
            'b': mix(pal['B'], pal['S'], 0.48),
            'w': hex_rgba('#CB545A'),
            'o': hex_rgba('#81293C'),
        }
    )
    return pal


# Each row is authored at display size. A leading '=' reflects a half-pattern,
# with the inner seam and leg gap explicitly included in the drawing.

OUTFITS = {
    'barbarian': (
        '...hHHhhh .Ih......hI .I........I BNI......INB LBNIBBBBIBBb bBBiNBBNiBBb .bbbBBBBbbb',
        '.NNt.....HH NINTT...HBBH TNTtTn.hBBbH tTtNtthBBbhh .tt.tHBBbhh ...hHBBbhH ...HLBbhHh ...LBbhHHh ...bhHHHhh ...hhHKKHh ...ddhkkhd ...BbSSbbd ...bS..Sb',
        '= HHtkk dhhKK LBBbb BBBbS BBbbS bbSSS SSdh. .HHh. .Hhh. .hhd.',
        '= TNTtT tTHHh .HhtT .hTTh .TtHh .Hhth tTTHh HHHhh ddddd',
    ),
    'fighter': (
        '...LLLBBB ..LGBBBBBb .LGBBBBBBBb .LBBBBBBBBb MLLLLBBBBBBm mccccccccccC .B........B .B........B .b........b .S........S',
        '= .LLB..h LLLBBhM GBbLBbh BBBBLBb bbb.bbS SSS.LBB .H.BBBb .h.bbbS ...LBBb ...BBBb ...HHHM ...dhhm ...bbbS',
        '= tHHMM hhhmm LBBbb BBBbb bbbSS .SSS. .mMMm .GLBM .mBBb .CmmC .CmmC',
        '= .HhHH .hhdh .mMMm .MLLB .MBBb .CCCC MLLBB mMBBb ccccc',
    ),
    'monk': (
        '...bBBbb ..b....bb .B......bB .L......BB LBLBBBBLLBb bBBLLLLBBbb .bbbbbbbBb ........bBB ........B.b .......b..S',
        '.IN.....BLB INNN...BLLBb NINNn.BLBBbb NNNNnBLBBbnn nn.NBLBBb.BB BB.BLBBbN ...LBBbNN ...BBbNNn ...bbbbbb ...BBLLBB ...bbBBbb ...NnBBnN .....bB',
        '= BBBLL bbbBb INNbB INNbB NNNbb NNnbB .INnB .NNn. .NNn. .nnn. .BBB.',
        '= .B..B .bBBb .HBBH tBHHB HHBBH ddddd',
    ),
    'rogue': (
        '....BB ....LBB ...LBBbb ..LBBBBbb .BBLbbLBBb .BbSSSSSbb bB........b b.........b S.........S .bBbbbbBBb ..bBBBBBb ...SbbbS',
        '.BBb....bBB BBBBb..bBBBB bbbBBGGBBbbb SSSbbbbbbSSS bS.bhNNhb.Sb bS.ShhhhS.Sb hh.ShNNhS.hh Hh.bhddhb.hH ...HHHhhh ...hhhhKk ...SbSSbS ...bS..Sb',
        '= HHHhk hhdhk bSSSS HhbSS TTHhS hkSS. hdSS. ddSS. .bSS. .bSS. .SSS.',
        '= .bbbb .Sbbb .SSbS .SSbS .SbbS bbbSS bSSSS ccccc',
    ),
    'ranger': (
        '.....L ....BLB ...BLBBb ..BLBBBBb .BLBBbbBBb LLBBb..bBBb BB.......BB Bb.......bB bb.......bb b.........b b.........b .S.......S',
        '.NIB....BBB BNIBB..BBBBb BBNIBbbBBBBb BBBNIBBBBBbb bb.bNIbbb.bb HH.hHNIhh.HH hh.HHHNIH.hh ...HHHHNI ...HHHHhN ...HHhHHH ...hhKKhh ...bbSSbb',
        '= HHTKK hhhkk BBBbb BLBBb bLBBb .bBBb .bbb. .HHh. .HHh. .hhh.',
        '= TTTtT tHHHH hhhhh .THHh .THHh .tHHh .HHHh .HHHh TTHHh Hhhhd ddddd',
    ),
    'bard': (
        '........BBB ..I...LLLBBB .IN..LLBBBBBb .II.BBBBBBBbb INKLLLLLBBBb .Kbbbbbbbbb ...SSSSSS',
        '= .BB..iN BLLB.BL BBBBLBN BNBBbBI BNB.bBK BBB.bBB bbb.bBk .BB.bBB .kk.bBk .IN.BBb ....BBb ....Bb ....b',
        '= LBBBB bbbbb BBbBB BLbBB .LbB. .BbB. .BbB. .bbb. .BbB. .bbb.',
        '= ..hHH ..hHh ..hHh .HKKh HHkkh hhhhd ddd.d',
    ),
    'cleric': (
        '...IIIII ..INNNNNI .INNNNNNNI INII...IINI IN.......Ni IN.......Ni iN.......ni nN.......ni In.......nI n.........n',
        '= .IN..II INNN.IIB INNnbIIK INNnbNIb INn.bNIB INn.bNIB INn.bNIB INn.bNIB kkk.tNIt III.bNIB ....bGGb ....bKKb',
        '= ttttt bBBBb bBBBb bBBBb bBBBb bIBBb bIBBb kkkkk INNNI .bbb. .NNn.',
        '= .HHHh ..hh. .HHHh tHHHh Hhhhd ddddd',
    ),
    'druid': (
        '..B.......B .LB..hhh..BL BLbHh...hHbLB bBB.......BBb .bLBL...LBLb ..bBLG.GLBb ....bBGBb ......b',
        '.LBL.....BLB LBBBB...LBBBB BBBBLB.BLBBbb bbbBBBLBBBbbb ttt.bBBBb.ttt hhh.BBbbB.hhh ...bBLBBBb ...tbBBBbt ...ttbbttt ...hhtHhhh ...tttTttt ...htt.htt',
        '= tttHT thhHt tttth tttth .Htt. .tHt. .ttt. .TtT. .tTt. .ttt. .hhh.',
        '= .BLBB .bBBb .hhhh .HHHh .tTTh tTTHh HHhhh dhhhd',
    ),
    'sorcerer': (
        '...bbbbbb .bB......Bb LLB......BLL bBLLBBBBLLBb .bbBLGGLBbb ....bBBb .....bb',
        '.LBB.....BBB LLLBBb..bBBBb BBBLLBBBBBBBB bbbbBLBBBBbbb ...bBBLBbS ...SbBBLbc ...ScbBBLB ...ScCcbBL ...Sccc.bb ...bbbbbBB ...BBBBBBb ...SSSSSSS',
        '= BBBBB bbbbb BBCcc CBCCc BbCCc .BBC. .bBC. .bCC. .CCC. .CCc. .ccc.',
        '= .SSSS .BBBb .LGGL .bBbb .SSSS CCCCc ccccc',
    ),
    'warlock': (
        '...BBbbb ..BbbbbbbB .BbbBBBBbbB BbbBBbbBBbbb bBBBGGBBBBbb bS...bb...Sb bS........Sb bbbbbbbbbbbb .bBBBBBBBBb ..SbbbbbbS ....SSSS',
        '.BBb....bBB BBBBb..bBBBB bbBbbBBbbBbb SS.hbbbbS.SS bS.HhSSSS.Sb bS.SHhSbS.Sb bS.SBGoSS.Sb bb.SbowHb.bb BB.SSSSHh.BB bS.SSSSbH.Sb S..bbbbbb..S ...BbbbbB',
        '= bbbbb bSSSD bSSSD bSbSD bSbS. bbSS. bbSS. bSbS. bSbS. bSSD. .SSD.',
        '= .bbbb .BBBb .bSSS .bSSS .bSSS bBBbb BbbSS ccccc',
    ),
    'wizard': (
        '....BBBBBB ..BBLLLLBBBB LLLLLLLLLLLLLL bSSSSSSSSSSSSk ..bbbbbbbb...k ..SSSSSSSS...k ............BB ............bb',
        '= .LL..BL LBBB.BG LBBBBBG LBB.BbG BBB.bkK BBB.bGn BBb.BGn BBb.BGn bbb.bGn LLL.bGn SSS.BLG ....BLG ....BL',
        '= bbbbb BBBbb BBBGn BBBGn BBBGn BBBGn BBBGn BBBGn LLLGn SSSS. .bSS.',
        '= .LLBb .bbbb .bBSS .bBSS .bBBb bBBBb bbSSS ccccc',
    ),
    'artificer': (
        '...hHHHHhh .HHh......hH BBBBb....BBBB BIGGBbHHBIGGB bGCGBBBBbGCGb bCCGb...bGCCb .bbb.....bbb',
        '= .IN.H.n INNNH.N INNkTTT nnn.hHH III.hHH nnn.hTH ....hHh .HH.HHH .hh.hhk ....ddk ....HHh ....Hh',
        '= tHHkk hhhkk HHhhh HHhhh Hhhh. CMmC. HHHh. THHh. hhhh. CmmC. CmmC.',
        '= .hHhh .tHHH .tHHH .HHHh TTTTT ttttt hhhhh',
    ),
    'paladin': (
        '....IBBI ...IIBBII ..INIKKINI .INNIBBINNI IIN..BB..NII IN...BB...NI IN........NI IIN......NII iN........Ni B..........B',
        '= .WI..iN IIIIiIN INNInII NNn.nIk BBb.nIk mmm.nIB MMm.nBK hhh.nkk INn.iIN inn.hHK ....nIN ....nIN',
        '= hhHkk nINNN nINNN nINNN bBBBB .MMm. .KKB. .mMM. .mMM. .mMM.',
        '= .WIII .IINi .INNi .INNi .hhhh IIINi INNNi mmmmc',
    ),
    'classless': (
        '...LLBBB ..LBBBBBBb ..BBBBBBBb ..hhhkhhhh .BLLLLLLBBB BBBBBBBBBBbb .bbbbbbbbbb',
        '.LBL.....LBB LBBBn...HTBBb BBBBn..HTBBBb BBB.BbHTB.BBb BBB.BHTBB.BBb BBb.HTBbB.BBb bbb.HTtTT.bbb NNN.HBtTi.NNN ...hhhMMhh ...BBBbbBB ...BBb..bB ...bb....b',
        '= hHHMM hhhmm bBBbb BBBbb BLBbb .BBb. .BBb. .nnn. .NNN. .bbb.',
        '= THTHH hHHhh .HHHh .HHHh .HHHh .tHHh tTTHh HHHhh ddddd',
    ),
}


def garment(pattern, boots):
    if pattern.startswith('='):
        rows = pattern[1:].split()
        width = max(map(len, rows)) + int(boots)
        pattern = ' '.join(row.ljust(width, '.') + row.ljust(width, '.')[::-1] for row in rows)
    return grid(pattern)


ARMOR_ICON_GRIDS = {
    aid: garment(pattern, aid.endswith('_boots'))
    for spec in SC.ALL
    for aid, pattern in zip(spec.armor_ids, OUTFITS[spec.slug], strict=True)
}


def validate_armor_icons():
    assert set(ARMOR_ICON_GRIDS) == set(SC.ALL_ARMOR_IDS)
