"""Worn panels, drawn in cuboid strips at native Minecraft UV density.

Each line is one texel high. Head rows are right, front, back (optional left).
Torso rows are front, right, back (optional left). Limb rows are outer,
front, inner, rear. Minecraft mirrors the entire limb for the opposite side.
Crown, yoke, shoulders and soles are horizontal faces with space-separated rows.
Waist is the front of the leggings panel. Brim rows are separated by slashes.
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Outfit:
    crown: str
    head: str
    shoulders: str
    yoke: str
    coat: str
    sleeve: str
    waist: str
    leg: str
    boot: str
    sole: str
    brim: str = ''


OUTFITS = {
    # One tawny pelt draped from the right shoulder. The red diagonal is
    # the hide baldric holding it down. Strips at the hip hang free.
    'barbarian': Outfit(
        crown='',
        head="""
        ........ .I....I. ........
        bBBBBBLL LILBBBNB BBBBbbBB
        Sbbbbbbb bBNbbNBb bbbhhbbb
        ........ ........ ...Bb...
        ........ ........ ...b....
        """,
        shoulders='NTTT NNTT TNTt Tttt',
        yoke='NTNTnhhH TNTTnhhH',
        coat="""
        TNTTnhhH ttTT HhhNTNTT hhhh
        NTNttHHB tTTN bhhHTTTN bbbB
        TtNTtHBb tttT bbhHtNTT bbbB
        thTtBBbh hhtt hbbHhtTt hhhH
        HhhLBbhh hhhH hhbbHhth hhhh
        tHLBbhHh hhhH Hhhbbhhh hhhh
        HLBbhHhh hhhH HhhhbbhH hhhh
        LBbhHHhh hhhb HhhhhbbH hhhh
        hhdhhhdh dhhh hhhdhhhd hhhh
        THHKKHHh HHHt hHHHHHHh HHHH
        dhHkkHhd hhhh dhhhhhhd hhhh
        dbbSSbbd Sbbd dbbSSbbd dbbS
        """,
        sleeve="""
        TNTT NTNT tttt TNTT
        TtNT TNtt hhtt TTtN
        tTt. t.Tt ...t t.tt
        .t.. .... .... ...t
        .... .... .... ....
        .... .... .... ....
        .... .... .... ....
        HHHH THHh hhhh HHHH
        hhhh HHhh hhhh hHhh
        bBBb bBBb bbbb bBBb
        dddd dddd dddd dddd
        """,
        waist='HHHkKHHH hhhhhhhh hhhhhhhh dddddddd',
        leg="""
        bbSd bbSd dSSd bbSS
        bbSd LBBb dSSd bbbS
        bbSd BBBb dSSd bBbS
        SSdd BBbS dSSd bBbS
        hhdh bbSS dhhd bbbS
        hhhh HHHh hhhh hhhh
        hhhh HHhh hhhh hhhh
        hhhh hhhh hhhh hhhh
        hhhh hHHh hhhh hhhh
        hhhh HHHh hhhh hhhh
        dhhd hhhh hhhh hhhh
        """,
        boot="""
        TttT TtTt tttt TttT
        hHHh HHHh hhhh hHHh
        hHtT thhT tHHh hHTh
        tThh HTTh hhtt Tthh
        hhhH tHHt hhhh hhhh
        HHHH tTTH hhhh hHHH
        dddd dddd dddd dddd
        """,
        sole='dhhd hhhh dhhd dddd',
    ),
    # Sallet with sliding visor, padded jack with three quilt channels,
    # steel knee cops and lapped toe plates. Keep the visor line level.
    'fighter': Outfit(
        crown='bBBBBBBb BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB bBBBBBBb',
        head="""
        bBBBBBBB BLLLLLLB bBBBBBBb
        BBBBLLLL LLLLBBBB BBBBBBBB
        bbSbMMLL BBBBBBBB bbbbbbbb
        bbbbcccc cccccccc bbBBBBbb
        bbBBbbbB B......B BBbbbbBB
        bBBBBbbB B......B BBBBBBBB
        SSSSbbBb B......B SSSSSSSS
        bbbS...b b......b bbbbbbbb
        """,
        shoulders='bBBB BLLB BLLB bBBB',
        yoke='BBbSSbBB LBbSSbBL',
        coat="""
        bbhmmhbb bbbb bbBBBBbb
        LBBhhBBL bbbB bBBBBBBb
        BLLbbLLB bbbB bbbbbbbb
        bbbSSbbb bbbb BBBbbBBB
        LBBbbBBL bbbB BBBbbBBB
        BBBbbBBB bbbB bbbSSbbb
        bbbSSbbb bbbb bBBBBBBb
        BBBbbBBB bbbB bBBBBBBb
        bBBbbBBb bbbB bbbbbbbb
        hHTMMTHh hhhh hhhhhhhh
        ddhmmhdd dddd dddddddd
        bbbSSbbb bbbb bbbbbbbb
        """,
        sleeve="""
        bBBB LLLB bbbb BBBB
        BLLL GLBB bbbb BBBB
        BBBB BBBb bbbb BBBB
        bMMb bbbb SSSS bbbb
        SSSS SSSS SSSS SSSS
        bLLb LBBb bbbb bBBb
        bBBb BBBb bbbb bBBb
        bbbb bbbb bbbb bbbb
        hHHh tHHh hhhh hHHh
        hhhh hhhh hhhh hhhh
        """,
        waist='HHHMMHHH hhhhhhhh bbbbbbbb bbbSSbbb',
        leg="""
        bbbb BBBb SSSS bbbb
        bbbb BBBb SSSS bbbb
        SSSS bbbS SSSS bbbb
        CCCC SSSS CCCC SSSS
        hhhh mMMm hhhh hhhh
        CmMm GLBM mmCC CCCC
        Cmmm MBBb mmCC CCCC
        CCCC mmmm CCCC CCCC
        CCCC CmmC CCCC CCCC
        CCCC CmmC CCCC CCCC
        CCCC CmmC CCCC CCCC
        """,
        boot="""
        hhhh HHHH hhhh hhhh
        CmmC bLLb CmmC CCCC
        Cmmm GLBM mmmC CCCC
        mmmM Bbbm Mmmm CmmC
        CCCC cccc CCCC CCCC
        """,
        sole='CmmC CCCC CmmC cccc',
        brim='........ ........ ........ / ........ ........ ........ / .....mMM MLLLLLLM ........ / ......cc cccccccc ........',
    ),
    # A single wrap crosses a pale undershirt and tucks into the knotted
    # waist. No metal. Two ends fall inside the trouser folds.
    'monk': Outfit(
        crown='',
        head="""
        BBBBBBLL LLLLBBBB BBBBBBBB
        bbbBBBBB BBBBLLLL BBBBbbBB
        Sbbbbbbb bbbbbbbb bbbBBbbb
        ........ ........ ...LB...
        ........ ........ ...Bb...
        ........ ........ ...b.b..
        """,
        shoulders='INNN INNN INNN NNNN',
        yoke='NNn..nBB NNn..nBL',
        coat="""
        NNn..nBL nnnN BBBBBBNn bbbb
        NINnnBLB nnnN BBBBBNIN bbbb
        NNInBLBB nnnN BBBBNINN bbbb
        NNNBLBBb nnnN BBBNINNN bbbb
        NNBLBBbN nnnN BBNINNNn nnnN
        NBLBBbNN nnnN BNINNNNn nnnN
        BLBBbNNn nnnB NINNNNNn nnnN
        LBBbNNNn nnnB NNNNNNnn nnnN
        bbbbbbbb bbbb bbbbbbbb bbbb
        BBBLLBBb BBBB BBBBBBBB BBBB
        bbbBBbbb bbbb bbbbbbbb bbbb
        nNbBBbNn nnnN NNNNNNNN nnnN
        """,
        sleeve="""
        NNNN INNN nnnn NNNN
        NNNN INNN nnnn NNNN
        NNNN NNNN nnnn NNNN
        nnnn nnnn nnnn nnnn
        BBBB BBBB bbbb BBBB
        .... .... .... ....
        .... .... .... ....
        .... .... .... ....
        NNNN INNN nnnn NNNN
        nnnN NNnn nnnn nNNn
        NNNN NNNN nnnn NNNN
        """,
        waist='BBBBBBBB bbbBBbbb NNNBBNNN NNbBBbNN',
        leg="""
        nNNN nNBb nnnn NNnn
        nNNN NNBb nnnn NNnn
        nNNN INBb nnnn NNNn
        nNNN INLB nnnn NNNn
        nNNN NNbB nnnn NNNn
        nNNN NNnn nnnn NNnn
        nNNN INNn nnnn nnnn
        nnnN NNnn nnnn NNNn
        bbbb BBBB bbbb bbbb
        nnnn NNNn nnnn NNNn
        nnnn NNNn nnnn NNNn
        """,
        boot="""
        bBBB B..B BBBb BBBB
        hhhB .LL. Bhhh hhhh
        hhHH BHhB HHhh hhhh
        dddd dddd dddd dddd
        """,
        sole='hhhh hddd hhhh hhhh',
    ),
    # A fitted, near-black suit under a plum hood. Reserve the pale mint
    # for the throat pin. The thigh pouch opens on the outside only.
    'rogue': Outfit(
        crown='SbbbbbbS bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb SbbbbbbS',
        head="""
        SbbbbbbB BBBBBBBB bbbbbbbb
        bBBBBBLB BBLBBLBB bBBBBBBb
        bBBBBBBb BLbSSbLB BBBBBBBB
        bBBBBBbS b......b BBBBBBBB
        bBBBBbSS S......S bBBBBBBb
        bbBBbSSS S......S bbBBBBbb
        SbbbSSSS bBbbbbBb SbbbbbbS
        SSbSSSSS SbBBBBbS SSbbbbSS
        """,
        shoulders='bbbb bBBb bBBb SbbS',
        yoke='BBbSSbBB BBbSSbBB',
        coat="""
        BBBSSBBB bbbb BBBBBBBB
        bBBBBBBb bbbb bBBBBBBb
        SbBGGBbS Sbbb bbBBBBbb
        SSbbbbSS SSSS SbbbbbbS
        bShInhSb SSSb SSbbbbSS
        bSdhhdSb SSSb SSSbbSSS
        bShInhSb SSSb bSSSSSSb
        bSSddSSb SSSb bSSSSSSb
        hHHhhhHh hhhh HHHHHHHH
        dhhhhKkd hhhh hhhhhhhh
        SSbSSbSS SSSS SSSSSSSS
        SbS..SbS SSSS SSSSSSSS
        """,
        sleeve="""
        bBBb BBbb bbbb bbbb
        bBBb BBbb bbbb bbbb
        Sbbb bbbb SSSS bbbb
        SSSS SSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        hhhh hhhh hhhh hhhh
        dHhd Hhhd dddd dhhd
        dHhd Hhhd dddd dhhd
        dHhd Hhhd dddd dhhd
        SSSS SSSS SSSS SSSS
        """,
        waist='hhhhhkKh dddddddd SSSSSSSS SSSSSSSS',
        leg="""
        SSSS bSSS SSSS SSSS
        hhHH HhSS SSSS SShh
        HTTT HHHh hhhh hhhH
        Hhkh hSSS SSSS SSSS
        hhhh bSSS SSSS SSSS
        dddd bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS SSSS SSSS SSSS
        """,
        boot="""
        bBBb bBBb bbbb bbbb
        SSSb SbbS SSSS SSSS
        SSSb SSbS SSSS SSSS
        SSbb SbbS SSSS SSSS
        Sbbb bbbS SSSS SSSS
        cccc cccc cccc cccc
        """,
        sole='CCCC cccc cccc cccc',
    ),
    # A short hooded cape over a leather jerkin. The pale strap continues
    # over the shoulder onto the quiver. Tall gaiters protect the shin.
    'ranger': Outfit(
        crown='bbbbbbbb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBLLBBb bBBBBBBb',
        head="""
        bbbbbBBB BBBBBBBB bbbbbbbb
        bBBBBBLL LLBBBBLL bBBBBBBb
        bBBBBBLL BBLbbLBB BBBBBBBB
        bBBBBBbB B..bb..B BBBBBBBB
        bBBBBBbB b......b BBBBBBBB
        bbBBBBbB b......b bBBBBBBb
        SbbBBbbB b......b bbbBBbbb
        SSbbbbBb b......b SSbbbbSS
        """,
        shoulders='bBBB BBBB BBBB BBBb',
        yoke='NIBbbBBB NIBbbBBB',
        coat="""
        NIBbbBBB bbbb bBBbbBIN bbbb
        BNIBBBBb bbbb bBnBbINB bbbb
        BBNIBBBb bbbb bbINIINb bbbb
        bbbNIbbb bbbb bbbTThbb bbbb
        hhHhNIhh hhhh hhTTTThh hhhh
        htHHhNIh hhhh hHTHdhhh hhhh
        hHHHHhNI hhhh hTHdhhhH hhhh
        hHHHHhhN hhhh HHdhhhHH Nnhh
        dddhhddd dddd dddhhddd dddd
        HHHKKHHh HHHH HHhHHHHH HHHH
        dhhhhhhd hhhh hhhhhhhh hhhh
        bbSSSSbb bbbb bbbbbbbb bbbb
        """,
        sleeve="""
        BLBB BLLB bbbb BBBB
        BBBB BBBB bbbb BBBB
        bBBB BBBb bbbb BBBb
        Sbbb bbbS SSSS bbbS
        HHHh HHHh hhhh HHHh
        hhhh HHHh hhhh HHHh
        .... .... .... ....
        HHhh HHHH hhhh HHHH
        htHh THHh hhhh hHHh
        hHHh THHh hhhh hHHh
        hhhh hhhh hhhh hhhh
        """,
        waist='HHHKKHHH hhhhhhhh bbbbbbbb SSSSSSSS',
        leg="""
        bbbb bBbS hhhh bbbb
        bbLb BLBb hhhh bbbb
        bBLb bLBb hhhh bbbb
        bBbb bbBb hhhh bbbb
        bbbb bbbb hhhh bbbb
        hhhh HHHh hhhh HHHh
        hhhh HHHh hhhh HHHh
        hhhh HHHh hhhh HHHh
        hhhh HHhh hhhh hhhh
        hhhh HHhh hhhh hhhh
        hhhh hhhh hhhh hhhh
        """,
        boot="""
        TTTT TTTT HHHH TTTT
        tHHH HHHH HHHH tHHH
        hhhh hhhh hhhh hhhh
        hHht THHh hhhh hHhh
        hHhk THHh hhhh hHhh
        hHhh HHHh hhhh hHhh
        hhhH TTHH Hhhh hhhh
        dddd dddd dddd dddd
        """,
        sole='dhhd hhhh dhhd dhhd',
    ),
    # Rose jacket with a cream cravat, slashed sleeves and tailored tails.
    # The feather and hat pin sit on one temple only.
    'bard': Outfit(
        crown='bbbbBBBB bBBBBBBB BBBBBLLL BBBBLLLL BBBBLLLL bBBBBLLL bBBBBBBB bbbbbbbb',
        head="""
        bBBBBBBB BBLLLLBB BBBBBBBb BBBBBBBb
        BBBBLLIK LBBBBBBB BBBBBBBB BBBBBBBB
        bbbBNIKb bbbbbbbb bbbbbbbb bbbbbbbb
        ....bK.. ........ ........ ........
        """,
        shoulders='BBBB BLLB BLLB BBBB',
        yoke='BBinniBB BBiNNiBB',
        coat="""
        bBiNNiBb bbbb bBBBBBBb
        BLBNNBLB bbbb BbBBBBbB
        BBLINLBB bbbb BBbbbbBB
        bBBIIBBb bbbb BBBbbBBB
        bBBKKBBb bbbb bBBbbBBb
        bBBbbBBb bbbb bBBbbBBb
        bBBkkBBb bbbb bBBbbBBb
        bBBbbBBb bbbb bBBbbBBb
        bBBkkBBb bbbb bBBbbBBb
        BBBbbBBB bbbb BBBbbBBB
        BBb..bBB bbbb BBbSSbBB
        Bb....bB bbbb BBb..bBB
        """,
        sleeve="""
        BBBB BBBB bbbb BBBB
        BLLB LLLB bbbb BBBB
        BNBN BNBB bbbb BBNB
        BNBN BNBB bbbb BBNB
        BNBN BNBB bbbb BBNB
        bBBb BBBb bbbb bBBb
        bbbb bbbb bbbb bbbb
        bbbb BBBb bbbb bbbb
        bbbb BBBb bbbb bbbb
        kkkk KKKK kkkk kkkk
        NNNN INNI nnnn NNNN
        """,
        waist='bbbbbbbb bbbbbbbb BBBbbBBB BBBbbBBB',
        leg="""
        bbbb bbbS bbbb bbbb
        bBbb BBbB bbbb BbBB
        bBbb BLbB bbbb BbBB
        bBbb BLbB bbbb BbBB
        bBbb BBbB bbbb BbBB
        bBbb BBbB bbbb BbBB
        bbbb bBbB bbbb BbBB
        bbbb bbbb bbbb bbbb
        bBbb BBbB bbbb BbBB
        bBbb BBbB bbbb BbBB
        bbbb bbbb bbbb bbbb
        """,
        boot="""
        hhhh hhhh hhhh hhhh
        dhhh hHHh hhhh hhhh
        hhhk kKKk khhh hhhh
        dddd dddd dddd dddd
        """,
        sole='hhhh hhhh dddd dddd',
        brim='.......I ........ ........ ........ / ......I. ........ ........ ........ / ........ bbbbbbbb bbbbbbbb bbbbbbbb',
    ),
    # A quiet linen coif and paired ivory stole. Two blue ends hang over
    # the cincture. Wide skirt hems and straps share a warm umber edge.
    'cleric': Outfit(
        crown='niiiiiin iNNNNNNi iNNNNNNi iNNNNNNi iNNNNNNi iNNNNNNi iNNNNNNi iIIIIIIi',
        head="""
        nNNNNNNI IIIIIIII NNNNNNNN
        iNNNNNNI INNNNNNI NNNNNNNN
        iNNNNNNI II....II NNNNNNNN
        iNNNNNNI I......I NNNNNNNN
        nNNNNNNI I......I iNNNNNNi
        nNNNNNiI I......I iNNNNNNi
        nNNNNniI I......I niNNNNin
        nnnnnnnn n......n nnnnnnnn
        """,
        shoulders='INNI INNI INNI INNI',
        yoke='bIInnIIb bIInnIIb',
        coat="""
        bINnnNIb bbbb bIIbbIIb
        bIIBBIIb bbbb bIIbbIIb
        bIIKKIIb bbbb bIIbbIIb
        bNIbbINb bbbb bIIIIIIb
        bNIBBINb bbbb bbbbbbbb
        bNIBBINb bbbb bBBbbBBb
        bNIBBINb bbbb bBBbbBBb
        bNIBBINb bbbb bBBbbBBb
        tNIttINt tttt tttttttt
        bNIBBINb bbbb bBBbbBBb
        bGGbbGGb bbbb bBBbbBBb
        bkkbbkkb bbbb bBBbbBBb
        """,
        sleeve="""
        INNN IINN nnnn NNNN
        INNN INNN nnnn NNNN
        INNn INNN nnnn NNNN
        INNn INNn nnnn nNNN
        NNNn INNn nnnn nNNN
        NNNn INNn nnnn nNNN
        nNNn iNNn nnnn nNNN
        nNNn iNNn nnnn nNNN
        nNNn nNNn nnnn nNNN
        kkkk kkkk kkkk kkkk
        IIII IIII NNNN IIII
        """,
        waist='tttttttt bBBBBBBb bBBBBBBb bBBBBBBb',
        leg="""
        bBBb bBBb bbbb bBBb
        bBBb bBBb bbbb bBBb
        bBBb bBBb bbbb bBBb
        bBBb bBBb bbbb bBBb
        bBBb bIBb bbbb bBBb
        bBBb bIBb bbbb bBBb
        kkkk kkkk kkkk kkkk
        IIII INNI NNNN IIII
        bbbb bbbb bbbb bbbb
        nnnn NNNN nnnn NNNN
        nnnn NNNN nnnn NNNN
        """,
        boot="""
        hhhh HHHH hhhh hhhh
        .h.. .hh. ..h. h..h
        hhhh hHHh hhhh hhhh
        dddd dddd dddd dddd
        """,
        sole='hhhh hhhh hhhh dddd',
    ),
    # Leaf circlet and overlapping willow lames. A single reed tie
    # crosses each shin. The smock underneath is undyed bark cloth.
    'druid': Outfit(
        crown='',
        head="""
        ..B...L. .B....B. ..B..B..
        .BLb.BLB BLB..BLB bBLbbLBb
        hhhBhbbb bBBLLBBb hhhbbhhh
        ........ ...GG... ...bb...
        """,
        shoulders='bBBb BBBB BBBB bBBb',
        yoke='BLBbbBLB BBBbbBBB',
        coat="""
        bBBbbBBb bbbb BBBBBBBB
        BBBBBLBB bbbb BBBBBBBB
        bBBLLBBb bbbb bBBBBBBb
        SbbBBbbS bbbb bbbBBbbb
        BLBSSBBB bbbb BBBbbBBB
        bBLBBLBB bbbb bBBBBBBb
        tbbBBbbt hhhh tbbBBbbt
        tttbbttt hhhh tttbbttt
        hhhTHhhh hhhh hhhhhhhh
        tttHtHtt hhhh htttttth
        hTttttTh hhhh htTttTth
        htthhtth hhhh htthhtth
        """,
        sleeve="""
        BBBB BLLB bbbb BBBB
        BLBB BBBB bbbb BBBB
        bBBb BBBb bbbb bBBB
        tbbt bbbt hhhh tbbb
        ttth ttth hhhh httt
        hhhh hhhh hhhh hhhh
        .... .... .... ....
        .... .... .... ....
        bbbb LBBB bbbb bbbb
        bbBB BBBb bbbb bBBB
        bbbb bbbb bbbb bbbb
        """,
        waist='hhhhHhhh tttttttt tttttttt htthhtth',
        leg="""
        hhht hhtH hhhh httt
        hhht ttth hhhh httt
        hhhh httH hhhh httt
        hhhh Httt hhhh hhtt
        hhhT tTtt hhhh tthh
        HHTt TttT tthh HHHH
        ttth tTTt hhhh hhtt
        hhtt TttT tthh hhhh
        hhhh tttt hhhh tthh
        hhhh tttt hhhh hhhh
        hhhh hhhh hhhh hhhh
        """,
        boot="""
        bBLB BLLb bbbb bbbb
        hbBh hhhh hhhh hhhh
        hhhh HHhh hhhh hhhh
        hhhH tTTH Hhhh hhhh
        hhhH HHHh Hhhh hhhh
        dddd dddd dddd dddd
        """,
        sole='hHhh HHHH HHHH hhhh',
    ),
    # One burnt-orange fold breaks over the charcoal vest. Repeat the
    # angle at the outer trouser seam, with the brightest heat at the cuffs.
    'sorcerer': Outfit(
        crown='',
        head="""
        .......B B......B ........
        bbbbbbbL LLBBBBLL bbbbbbbb
        SSSSSSSb bbLGGLbb SSSSSSSS
        ........ ...BB... ........
        """,
        shoulders='LBBB LBBB BBBb BBBb',
        yoke='LBBb..bb LBBb..bb',
        coat="""
        LBBb..bb bbbb bbbBBBBL bbbb
        BLBBbbBB bbbb bbBBBBLB bbbb
        BBLBBBBb bbbb BBBBBLBB bbbb
        bBBLBBbc SSbb bBBBLBBb SSSS
        SbBBLbcC SSSS bbbbBBbS SSSS
        ScbBBLBC SSSS SSSbbbbS SSSS
        ScCCbBLB SSSS SSSSSSSS SSSB
        ScCCCbbb SSSS SSSSSSSS SSSb
        bbbbbBBB bbbb bbbbbbbb bbbb
        BBLBBBBb BBBB BBBBBBBB BBBB
        SSSSSSSS SSSS SSSSSSSS SSSS
        """,
        sleeve="""
        BBBB BBBB bbbb BBBB
        BLBB LBBB bbbb BBBB
        bbbb bbbb SSSS bbbb
        .... .... .... ....
        .... .... .... ....
        .... .... .... ....
        .... .... .... ....
        .... .... .... ....
        bbbb bbbb bbbb bbbb
        BBBB BBBB bbbb BBBB
        SSSS SSSS SSSS SSSS
        """,
        waist='BBBBBBBB bbbbbbbb CCCCCCCC CCCCCCCC',
        leg="""
        CCBb CCCc cccc cCCC
        CCBb CCCc cccc cCCC
        CBbC CmCc cccc cCCC
        CBBB CmCc cccc cCCC
        CCBb CCCc cccc cCCC
        CBbC CCCc cccc cCCC
        CbCC cCCc cccc cCCC
        CCCC CCCc cccc cCCC
        CCCC CCCc cccc cCCC
        CCCC CCCc cccc cCCC
        CCCC CCCc cccc cCCC
        """,
        boot="""
        SSSS SSSS SSSS SSSS
        bBBB BBBb bbbb bBBB
        BBLL LGGL LBBB BBBB
        SSSS SSSS SSSS SSSS
        cccc CCCC cccc cccc
        cccc cccc cccc cccc
        """,
        sole='cccc CCcc CCCC cccc',
    ),
    # The violet veil hides the jaw. A leather sling runs to the wax
    # seal. Its acid glint is repeated at the brow, nowhere else.
    'warlock': Outfit(
        crown='SSSSSSSS SbbbbbbS SbbbbbbS SbbbbbbS SbbbbbbS SbbbbbbS SbbbbbbS bbbBBbbb',
        head="""
        Sbbbbbbb bbBBBBbb bbbbbbbb
        SbbbbbbB BBBbbBBB bBBBBBBb
        SbbbbbbB bBBGGBBb bbBBBBbb
        SbbbbbbS S..bb..S bbbbbbbb
        SbbbbbSS S......S SbbbbbbS
        SbbbbSSb bbbbbbbb SSbbbbSS
        SSbbSSbB bBBBBBBb DSSbbSSD
        DSSSSSSb SbbbbbbS DDSSSSDD
        """,
        shoulders='bbbb bBBb bBBb bbbb',
        yoke='BbbSSbbB BBbSSbBB',
        coat="""
        BbbSSbbB bbbb bbbbbbbb
        bBbbbbBb bbbb bBBBBBBb
        hbbbBBbb bbbh bbBBBBbb
        HhbbbbSS SSSh SbbBBbbh
        SHhSSSSS SSSS SSbbbbhH
        SbHhSSbS SSSS SSSSShHS
        SbBGoSbS SSSS SSSShHSS
        SbBowHbS SSSS SSShHSSS
        SbSSSHhS SSSS SShHSSSS
        SbSSSbHh hSSS hHHSSSSS
        bbbbbbbb bbbb bbbbbbbb
        bBbbbbbB bbbb bBbbbbBb
        """,
        sleeve="""
        bbbb BBBb bbbb bbbb
        bBBb BBBb bbbb bBBb
        Sbbb bbbb SSSS bbbb
        SSSS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        SSSS bSSD SSSS SSSS
        SSSS bSSD SSSS SSSS
        SSSS bSSD SSSS SSSS
        bbbb bbbb bbbb bbbb
        bBBb BBBb bbbb bbbb
        SbbS bbbb SSSS SbbS
        .SS. .... .... .SS.
        """,
        waist='bbbbbbbb SSSSSSSS SSSSSSSS SSSSSSSS',
        leg="""
        SSbS SSSD SSSS SSSS
        SSbS bSSD SSSS SSSS
        SbSS bSSD SSSS SSSS
        SbSS bSSD SSSS SSSS
        SSbS bSSD SSSS SSSS
        SSbS bSSD SSSS SSSS
        SbSS SSSD SSSS SSSS
        SbSS bSSS SSSS SSSS
        SSbS bSSS SSSS SSSS
        SSbS bSSS SSSS SSSS
        SSSS bSSS SSSS SSSS
        """,
        boot="""
        bbbb bbbb bbbb bbbb
        SbBS BBBb SSSS bbbS
        SSSS bSSD SSSS SSSS
        SSSS bSSD SSSS SSSS
        SSSb BBbb bSSS SSSS
        cccc cccc cccc cccc
        """,
        sole='cCCc cccc cccc cccc',
    ),
    # Indigo academic gown. Cyan is confined to the page edges of the
    # open robe and the square cap. Gold clasp, dark pleats, soft buskins.
    'wizard': Outfit(
        crown='BBBBBBBB BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB BLLLLLLB BBBBBBBB',
        head="""
        BBBBBBBB LLBBBBBB BBBBBBBB
        bbbbbbbb bbbbbbbb bbbbbbbb
        SSSSSSSS SSSSSSSS SSSSSSSS
        """,
        shoulders='bBBB BBBB BBBB BBBb',
        yoke='BBbSSbBB BBLnnLBB',
        coat="""
        bbLnnLbb bbbb BBBbbBBB
        BBGnnGBB bbbb BLBBBBLB
        BBGNNGBB bbbb bBLBBLBb
        BbGNNGbB bbbb bbBLLBbb
        bbkKKkbb bbbb bbbbbbbb
        bbGnnGbb bbbb bBBbbBBb
        bBGnnGBb bbbb bBBbbBBb
        bBGnnGBb bbbb bBBbbBBb
        bBGnnGBb bbbb bBBbbBBb
        bBGnnGBb bbbb bBBbbBBb
        bLGnnGLb bbbb bBBbbBBb
        bLGnnGLb bbbb bBBbbBBb
        """,
        sleeve="""
        BLLB LLBB bbbb BBBB
        BLBB LBBB bbbb BBBB
        BBBB LBBb bbbb BBBB
        BBBB BBBb bbbb bBBB
        bBBB BBBb bbbb bBBB
        bBBB BBbb bbbb bBBB
        bbBB BBbb bbbb bBBB
        bbBB BBbb bbbb bBBB
        bbbb bbbb bbbb bbbb
        LLLL LLLL bbbb LLLL
        SSSS SSSS SSSS SSSS
        """,
        waist='bbbbbbbb BBBbbBBB BBBbbBBB BBBbbBBB',
        leg="""
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        bBBB bBGn nbbb bBBb
        LLLL LLGn nLLL LLLL
        SSSS SSSS SSSS SSSS
        SSSS SSSS SSSS SSSS
        SSSS SSSS SSSS SSSS
        """,
        boot="""
        bbbb bBBb bbbb bbbb
        SbbS bbSS SSSS bbSS
        SbSS bbbS SSSS SSSS
        SbbS BBbS SSSS SSSS
        cccc cccc cccc cccc
        """,
        sole='SSSS SSSS cccc cccc',
        brim='LLLLLLLL LLLLLLLL LLLLLLLL LLLLLLLL / SSSSkSSS SSSSSSSS SSSSSSSS SSSSSSSS / ....k... ........ ........ ........ / ....k... ........ ........ ........ / ....B... ........ ........ ........ / ....b... ........ ........ ........',
    ),
    # Copper-framed lenses and broad, heat-darkened split apron over
    # rolled canvas sleeves. Tool loop lies on the outside of the knee.
    'artificer': Outfit(
        crown='',
        head="""
        hhhhhhhh BBBhhBBB hhhhhhhh
        HHHHHHBB BIGbbGIB HHHHMMHH
        hhhhhhbb bCGBBGCb hhhhmmhh
        ........ .bb..bb. ........
        """,
        shoulders='INNI INNI NNNN nNNn',
        yoke='NHNnnNHN NHNnnNHN',
        coat="""
        NHNnnNHN nnnn NHNnnNHN
        NHNNNNHN nnnn NNHNNHNN
        NkTTTTkN nnnn NNNHHNNN
        NhHHHHhN nnnn NNNHHNNN
        nhHHHHhn nnnn NNHNNHNN
        nhTTHHhn nnnn NHNNNNHN
        nhHhHHhn nnnn HNNNNNNH
        HHhhHHHH HHHH HHHHHHHH
        hhHKKHhh hhhh hHhhhhhH
        dddkkddd dddd dddddddd
        tHHhhHHt hhhh hHHhhHHh
        HHh..hHH hhhh hHh..hHh
        """,
        sleeve="""
        NNNN INNN nnnn NNNN
        NNNN INNn nnnn NNNN
        NNNN NNNn nnnn NNNN
        nnnn nnnn nnnn nnnn
        IIII IIII NNNN IIII
        nnnn nnnn nnnn nnnn
        .... .... .... ....
        .... .... .... ....
        HHHH HHHh hhhh HHHH
        hHHh THHh hhhh hHHh
        hhhh hhhh hhhh hhhh
        """,
        waist='HHHkkHHH hhhhhhhh HHHhhHHH HHhCChHH',
        leg="""
        hHHH tHHh hhhh hhHH
        hHHH HHhh hhhh hhHH
        HhHH HHhh hhhh hhHH
        MHMh hhhh hhhh hhhh
        MMMC CCCC CCCC CCCC
        CCCC tHHh hhhh hhhh
        CCCC hHHh CCCC CCCC
        CCCC hhhh CCCC CCCC
        CCCC CmmC CCCC CCCC
        CCCC CmmC CCCC CCCC
        CCCC CmmC CCCC CCCC
        """,
        boot="""
        hhhh hhhh hhhh hhhh
        hhhH tHHH Hhhh hhhh
        HTTT TTTT TTTH HHHH
        Httt tttt tttH HHHH
        hhhh hhhh hhhh hhhh
        """,
        sole='tTTt tttt hhhh tttt',
    ),
    # The tabard bears one rising sun. Ivory mail and steel straps sit
    # below the cloth. Only the helm ridge and knee bands repeat the gold.
    'paladin': Outfit(
        crown='iNNBBNNi INNKKNNI INNKKNNI INNKKNNI INNKKNNI INNKKNNI INNKKNNI iNNBBNNi',
        head="""
        nNNNNNNI IIIBBIII NNIBBINN
        NIIIIINI INIKKINI NNIBBINN
        NNNNNNiI InIBBInI nNIBBINn
        nnNiNNiI I..BB..I nNIBBINn
        mmmmmmiI I......I nNIBBINn
        nNNNNNiI IN....NI nNIBBINn
        nnnnnNiI iN....Ni nnIBBInn
        bbbbbbBB B......B BBBBBBBB
        """,
        shoulders='NNNI NIII NIII NNNI',
        yoke='iINnnNIi iINnnNIi',
        coat="""
        iINnnNIi nnnn iINNNNIi
        iIINNIIi nnnn iINNNNIi
        nIIIIIIn nnnn iINNNNIi
        nIIkkIIn nnnn iINnnNIi
        nIkIIkIn nnnn iINnnNIi
        nIBKKBIn nnnn iINnnNIi
        nBKKKKBn nnnn iINnnNIi
        nkkkkkkn nnnn iINnnNIi
        iINNNNIi nnnn iINnnNIi
        hhHKKHhh hhhh hhhhhhhh
        nINNNNIn nnnn nINNNNIn
        nINNNNIn nnnn nINNNNIn
        """,
        sleeve="""
        IIII WIII NNNN IIII
        INNI IINN nnnn INNI
        NNNN NNNn nnnn NNNN
        BBBB BBBb bbbb BBBB
        mmmm mmmm CCCC mmmm
        mMMm MMMm CCCC mMMm
        hhhh hhhh hhhh hhhh
        NNNN IINn nnnn NNNN
        NNNN INNn nnnn NNNN
        nnnn nnnn nnnn nnnn
        """,
        waist='hhhkkhhh nINNNNIn nINNNNIn nINNNNIn',
        leg="""
        nnnn nINN Nnnn NNIn
        nnnn nINN Nnnn NNIn
        nnnn nINN Nnnn NNIn
        bbbb bBBB Bbbb BBBb
        mmmm MMMm mmmm mmmm
        BBBB KKKB BBBB BBBB
        CCCC mMMm CCCC CCCC
        CCCC mMMm CCCC CCCC
        CCCC mMMm CCCC CCCC
        CCCC mMMm CCCC CCCC
        CCCC mMMm CCCC CCCC
        """,
        boot="""
        NNNN WIII nnnn NNNN
        iNNN IINn nnnn iNNi
        iNNN INNn nnnn iNNi
        hhhh hhhh hhhh hhhh
        NNNI IINN INNN NNNN
        mmmm mmmm mmmm mmmm
        """,
        sole='mMMm mmmm CCCC mmmm',
    ),
    # Canvas duster, mended pocket and small traveller's satchel. The
    # shoulder strap runs in the opposite direction to the ranger's.
    'classless': Outfit(
        crown='bbbbbbbb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bBBBBBBb bbbbbbbb',
        head="""
        BBBBBBBB LLLLBBBB BBBBBBBB
        hhhhhhhh hhhhhkhh hhhhhhhh
        bbbbbbbb bbbbbbbb bbbbbbbb
        """,
        shoulders='bBBB BBBB BBBB bBBB',
        yoke='BBLnnLHT BBLnnLHT',
        coat="""
        BBLnnLHT bbbb THBBBBBB
        BBBnnHTB bbbb BTHBBBBB
        BBBbHTBB bbbb BBTHBBBB
        BBBHTBBB bbbb bbbTHbbb
        bBHTbBBb bbbb BBBBTHBB
        bHTBbBBb bbbb BBBBBTHB
        HTBbtTTb bbbH BBBhHHHh
        hBBBtTib bbbh BBBTTTTT
        hHHMMHhh hhhh hhhHhkHh
        BBBbbBBB bbbb BBBhhhhh
        BBb..bBB bbbb BBbbbbBB
        bb....bb bbbb bb....bb
        """,
        sleeve="""
        BBBB LLBB bbbb BBBB
        BBBB LBBB bbbb BBBB
        BBBB BBBb bbbb BBBB
        BBBB BBBb bbbb BBBB
        Bbtt BBBb bbbb ttBB
        Bbtt BBbb bbbb ttBB
        Bbtt BBbb bbbb tiBB
        bbbb bbbb bbbb bbbb
        NNNN INNN nnnn NNNN
        """,
        waist='hhhMMhhh bbbbbbbb BBBbbBBB BBBbbBBB',
        leg="""
        bbbb bBbb bbbb bBBB
        bbbb BBBb bbbb bBBB
        bbbb BLBb bbbb bBBB
        bbbb BBBb bbbb bBBB
        bbbb BBBb bbbb bBBB
        bbbb bBBb bbbb bBBB
        nnnn nnnn nnnn nnnn
        NNNN INNN nnnn NNNN
        bbbb bbbb bbbb bbbb
        bbbb bbbb bbbb bbbb
        bbbb bbbb bbbb bbbb
        """,
        boot="""
        HTHT THTH HHHH HHHH
        HHHH HHHh hhhh hhhh
        hHHh tHHh hhhh hHHh
        hHHh HHHh hhhh hHHh
        hhhH tHHh Hhhh hhhh
        dddd dddd dddd dddd
        """,
        sole='dhhd dhhd dddd dhhd',
        brim='........ ........ ........ / ........ ........ ........ / BBBBBBBB BLLLLLLB BBBBBBBB',
    ),
}
