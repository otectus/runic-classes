"""Original 16-pixel Runic Skills drawings. Each entry pairs the KIT symbol
with the precise ability it illustrates. Uppercase light, lowercase shadow.
"""

from pixel_art import grid, render_grid_16
from art_emblems import OUTLINE, CLEAR, GOLD, WHITE_PURE, mix, hex_rgba

# Per-class light ramps and material accents in Runic Skills palette order.
RAMPS = {
    'amethyst': '682e8c aa64d6 e0aafc',
    'arcane': '52207a 9852d4 d4a2fa',
    'blood': '46060e 8c101e c82c3a',
    'bone': '8c8c80 c8c8be f5f5ee',
    'copper': '8c4628 c87048 f2a27a',
    'crimson': '600e14 b7242e eb5c5c',
    'darkwood': '302012 54391e 7d562c',
    'eldritch': '123e48 2a7a84 68caca',
    'emerald': '105c34 2ab666 7af2ac',
    'fire': '962e0a e87016 ffc840',
    'gold': '926211 e0a525 fcde60',
    'holy': 'ac842a f0d470 fffad6',
    'iron': '606068 a0a0a8 dedee4',
    'lapis': '162a70 2c54c0 6890f2',
    'leather': '56371e 875a34 b98758',
    'mana': '1a3484 3e70de 8eb6fc',
    'moss': '1a421e 347032 64aa58',
    'nature': '205c20 48a23e 8ede70',
    'night': '2c355e 51639e 94a6df',
    'orange': 'a0520e e28422 fcba5c',
    'pink': '96325a dc6496 faaacd',
    'shadow': '3b404f 697184 b3bbcd',
    'steel': '494f5c 8c94a3 cdd4e0',
    'storm': 'a0800c f0d234 fff696',
    'void': '302146 593c7a 9870bb',
    'water': '143e8e 347ade 7ac0fc',
    'wood': '4a3219 7d562c b0804b',
}
# A/L/B/b/S are primary highlights to shadow, I/M/m/s secondary,
# W and K are pinpoint ivory and gold, O is a deliberately inked line.
ART = {
    'barbarian': {
        'bloodied_resolve': (
            'heart_crack',
            '.ALL.B.LBB AWLBS.BBBBS LLBBS.BBmBS BBBB.SBmmBS .BBBb.SmmS ..BBbs.mS ...Bbs.S ....bSs',
        ),
        'thick_hide': (
            'chestplate',
            'II....IM IMI..IIMm MmIIMIMMs ssLBKBBss ..BBSBB ..LBmBb ..mmMmm ..sKKss ..BB.Bb',
        ),
        'reckless_swing': (
            'axe',
            '......IL ..W...LB ....IMBb ..AIIMMBM .A.MmBBmI ...BbsMsmW ..Bb...mI .Lb....M Bs....I',
        ),
        'stubborn_renewal': (
            'heart',
            '.ALL..LBB AWLBILBBBS LBBBIIBBBS BBBIIIIMBS .BBBIIBbS ..BBIMbS ...BbbS ....bS',
        ),
        'unstoppable': ('boot', '..ALLB .ABBBb ..LBBS ILBBBS ..BKBb .MBBLb ...BMIMMM ..BBmMMMMM ..ssSsssss'),
        'titans_fury': (
            'crown',
            '.....K L...ALB...L AL..LBb..BL LBLBBBBBBLS .BLmLmLmBb .BBmBmBmBS .SKKKKKKKs ..BBbBbbS',
        ),
        'fury_rising': (
            'axe',
            '.....LB..L ..A..BL.BB .LLBBLBBB ..BmmBBBS ...sBLBmB ...LB.sMB ..LB...sM .LB.....I LB',
        ),
        'blood_roar': ('fang', 'ILLBBBBBBBL .MIImmsBbmS ..MIms.MsS ...IM..Is ...Mm..M ...Is.M ..Ms .I'),
        'unbroken': (
            'crown',
            'M...AW...M MI..LL..IM IMIBLLBIMm .mLBIIBLB .IMBLABMm .mMBLLBMm ..sMBBMs ...sMMs ....ss',
        ),
    },
    'fighter': {
        'weapon_drill': (
            'sword',
            '........IW .......IIM ......IIMm .....IIMm ....IIMm A..IIMm LBIIMm .LKBm ..mLB .Bm.L Ls',
        ),
        'quartermaster': (
            'chestplate',
            '.IL....LI IMLB..BLMI LMLBmmBLMb smLIKMILms ..BLmMLB ..LBmmBb ..BMIMMb ..mmsmmm ..BB.SSb',
        ),
        'riposte': (
            'shield_bang',
            '.......A.I .ILLB..W IMBBbB...A ILBMIMB.M MBLIWIM.IL mbBMIbS..I .bBBBB ..bBb ...S',
        ),
        'battle_rhythm': (
            'dual_swords',
            'IW........L .IM......LB ..IM....LB ...IM..LB ....IMLB .L...MB..I ..B.LBIMI ...K...K ..m.B.I.m .m.......m',
        ),
        'armor_mastery': (
            'helmet',
            '...IILL ..IWLLLB .ILBLBBSB .IMLBBSBB ILLLIMMMMm IMsssssssm .LB.I..Bm .Bb.I..BS .m..M..m',
        ),
        'champion': (
            'crown',
            '....I.IM I..IMKMM..I LM.MBBBb.ML .LLBIBBLLB .BIILLLImS ..MBKKBMm ..ILLBBBS ..mmMMmm',
        ),
        'measured_cut': (
            'sword',
            '.....W..IA ......IIM .A...IMm ..L.IMm ...KIM ..m.LB....I .MB..B..IM Ls....IMm ...IImm',
        ),
        'bulwark_call': (
            'shield',
            '..IILLL .IWLLBBBm IMMBIMMBm IMMBIMMBm MMIBMImBm mMBMIMBbs .mBMIMbs ..mBIbs ...mMs ....s',
        ),
        'last_stand': (
            'banner',
            '..A ILKLLLLLL .BmMMmMMb .BIIWMMMs .BmMIIMm .BmMMsMs .BmIMsMm .BIMsmM .BMm.M .b',
        ),
    },
    'monk': {
        'open_hand': (
            'fist',
            '..AL.AL .ALLBLLBL ALBBLBBBLB LBmbBmbBBb BBBSmmmSBb .LBIIMMMb ..BmmmsB ..LBBbS ..MMMm',
        ),
        'centred_breath': (
            'feather',
            '.......IW .....IIIM ....IMmIM ..M.IMIM ..IMMLm .IMMLM .MMLm .ILmm .L A',
        ),
        'flowing_step': ('boot', '..ALBB ...LBB ..LBmb ....LBb .I.BBBbM ..M.BBBBM I..M.mMMMm .M..sssss ...s'),
        'deflect': (
            'hand',
            '...I..A ...I.LB .I.M.LB.B .M.M.BB.B .MLBLBBLB B.LLBmBBb LBLBBmBb .BLBMmBS ..LBmmb ...MMM',
        ),
        'flurry': ('fist', '...ALAL A.ALBBBL ..LBbBBbB ALBLBmmBBb .BLBLLBbbS ..BbBBbS .L.bbs B'),
        'stillness': (
            'hourglass',
            'IIMMMMMMI .LBBLLLB .BLMMBb ..BLMB ...BB ...MB ..MLBB .MLBLLB .MBBBBb IIMMMMMMI',
        ),
        'opening_palm': (
            'hand',
            '..L.A.L L.B.L.B A.B.L.B.B L.B.B.B.B .BLBLBLBB .LBLmBBB .BLBBmBbBL ..BBLBbLB ...BBbBS ....mm',
        ),
        'quivering_strike': (
            'fist',
            'A...AL....A .L.ALBLL.L ..LBLBLBB L.LBmBmBBS .LLKWBmBb ..BLBLBBb .L.BBbbS L..sbs...L',
        ),
        'perfect_form': (
            'feather',
            '..A......I ......IWI ..L..IMIM ....IIMm .I.ILLM ..ILBM..I .ILBm..I .LBm.IM .L.IM A',
        ),
    },
    'rogue': {
        'backstab': (
            'dagger',
            '.......I ......IM .....IMm ....IMm ....IM ...IM ...Im L..M .LKBLL ..m.B .B L',
        ),
        'light_fingers': (
            'clover',
            '..IM..IL .IWMIILB .MLB.LBS ..BMIMB .ILMIMMB ILBB.LMMB BLB.B.Bb ....B ...B ..L',
        ),
        'evasive': ('smoke', '...LLBB ..LBBBS .LBBMBbLL .LBmmsBLBS ..bbBLBBBS LB.BBS.Bb B.Ss..Sb .S..sB'),
        'treasure_sense': (
            'chest',
            '..IL.....K .ALLBBBL ILLBBLLBB MBBIIIBBS mssIKMssS IMLsMsBMB MBLLLLBMB mBBBBBBms .sssssSs',
        ),
        'assassinate': (
            'mask',
            '.........L L.......LB ALBL..LLBB BLLBBLBbBS .B--BBS-BB .bB--B--BS ..bLBMBBb ...bBMBb ....sMs',
        ),
        'lucky_strike': (
            'dice',
            '....I ...IIML ..IIMmBL .IIMILBBL IIMILBKBbS .MLBBbBBbS ..mKBBbKB ...mBBbB ....mbS',
        ),
        'opening_cut': (
            'dagger',
            '........IL .......IMs ......IMs ...L.MMB..I ....LMB..M ..BLKB..M .LB..L.M LB....m ..IIMm',
        ),
        'vanish': ('smoke', '...LLBLB ..LMBMBBb .LMs..sBM .Bs.LL.Bb ..S.LBMmS L..s.mbS .LB.BS...b ...S..ss'),
        'deathmark': (
            'skull',
            '...LLBBB ..ALLBBBS .LBLLBBbBS .BLssBBssB .BMs.LB.MB ..LmBssBb ...BMBMB ....S.S',
        ),
    },
    'ranger': {
        'steady_draw': ('bow', '......IIMMI ....IIMM.s ...IM..s ..LB..s .LB..I .B..I M..I M.I Is'),
        'trailwise': ('boot', '..ALLB ..LBLB .BBIMB ..LBLB ..BIIM .BMBbb ...BLBBI ...BMMBML ..msssssS'),
        'quarry_brand': (
            'target',
            '...IMMM ..MBLLBM .MBMmmMBM IBLmBLmLBm ILLmWImLBm MBLmBLmBBs .MBMmmMBs ..mBBBBs ...ssss',
        ),
        'field_dressing': (
            'paw',
            '...LI.IM .L.IB.LM.L LB..b..b.BM .b..LLL..m ...LBLMB ..LBMIMMB .LBLBMBBB .BBb..bBS',
        ),
        'deadeye': ('arrow', '.......IIW .......IMM ......IMm .....M..m ....M ...M .LB .Lb LLBB ..BS'),
        'warden_of_the_wild': (
            'paw',
            '...AL..AL .LBb..LBb L.S.LB.S.L LB.LIIL.BB ..LBMMBL ..BLMIMB ..BBBbBB ...Lb.bS',
        ),
        'second_arrow': (
            'arrow',
            '......ALL ......LBS .....I..S ....I..LBB ...M...LB ..M...I LL...M LBB.M .B.LB ....B',
        ),
        'pin': ('arrow', '.......WII .......MIM ...I..M.B ....IM ...IM..L ..M..LB .M..LB .LBB .BBB BB'),
        'volley_of_the_watch': (
            'arrows3',
            '.....A .A..ILI..A ALI..M..ILA .IM..I..MI ..M..I..M ..I..M..I ...MBLBM ...LILIL ....BBB',
        ),
    },
    'bard': {
        'quick_study': (
            'book',
            '..IIIIIM .ILLBBBMs IMBAKABMs MBbAABbMs MBLKBBbMm MBbbbbBms MIIMIIIm MLMmmBBb .ssssss',
        ),
        'silver_tongue': (
            'coin',
            '...III ..IWMMIM .IMMBBMMM IMBLALLBMm IIBmBBmBMs IMMBBMMBMs .MMBAABMs ..mMMMms ...sss',
        ),
        'battle_hymn': (
            'banner',
            '..I MIKIIIIIII .MLLBmBLB .MLBLKKKB .MLBBKBKB .MLKKKBKB .MBKBBKBB .MLBBS.Bb .MBS....B .s',
        ),
        'fortunes_chord': (
            'clover',
            '..AL..AL .LBBLLBB .LIMBMIB .BMMKMMB .LMMBMMB .LBLLBLB ...BL ...BIIM ...M',
        ),
        'hexbreaking_hymn': (
            'shield',
            '....L .ILLBLLI IMBLKLBBI MBKBBKKBI MBBKKBKBI .MBKBBBM ..mBKBB ...mBM ....m',
        ),
        'crescendo': (
            'heart',
            '.ALB..LLB AWLBLBBLBB LBLBIIBBBB BBIIIIBIBB .BBLBBIBb ..LBBIIb ...BBBb ....Bb',
        ),
        'opening_verse': (
            'scroll',
            '.IILLLLLBL IMLBBLLBBB mIMKBBBKKs ..BLLLBB ...KBBBKB ...BLLLBB ...BLBBKB ..IILLLBB .IMBBBBS ..sSSSs',
        ),
        'dissonance': ('bolt', '.....L .I..LL...I ...LBL..I ..LBLB .BLBBBLBL ..ssLBBS I..LBB ..LBL...I ..L'),
        'anthem': (
            'banner',
            '..I IIKIIIIIII .MLBBIBBB .MLBIIIBB .MLIWIWIB .MLBIIIBB .MBBBIbBB .MBBS.SBB .MB....BS .m',
        ),
    },
    'cleric': {
        'blessed_vitality': (
            'potion',
            '...MMMI ...IBBm ...IMBm ..IMLBBS .ILBLIIBB ILLIWIWIBB ILBLIWIBBb .BBLLIBBS ..mBBBbs',
        ),
        'consecrated_weapon': (
            'sword',
            '.....I..AW .....I.LL .I.L..LB ...ILAL .I..ILI.I ...LKI.I ..IB.IB .IL..B Im',
        ),
        'mending_touch': (
            'flask',
            '....III .....IM ....LBB ....LIB ...LLBBB ..LIMMMBB .LIMIIMMB .LBMIIIMB ..BMmmms',
        ),
        'turn_the_dead': (
            'skull',
            '...IIMMI ..IWIIMMm .IILLBBIMm .IMOOIMOOm .ImOOIMOOm ..IMIOOMm ...LsIsL ....s.s',
        ),
        'sanctuary': (
            'shield',
            '..ALLLLA .LIIBBIIL LBbbIIbbBL LBbBWWBbBs LbIIWWIIbs .BbBIIbBs ..BbIIbs ...bIIs ....bs',
        ),
        'intercession': (
            'phoenix',
            'I....A....I IL..LI...LI IIL.LIB.LII .ILBIIBBLI ..ILWWILI .L.BIIB.L ...LILB ..IBIB .IL.B.I',
        ),
        'radiant_burst': ('sun', '....A .I..L..I ..LbbbL .LbIWIbL ALbWKWbLA .LbIWIbL ..LbbbL .I..B..I ....B'),
        'ward_of_light': (
            'shield',
            '....I ..IILII .ILLLBBI ILbBBIBbI ILbBLIbBI IBbIWWLbI .IbBIIbI ..IbBBs ...Ibs ....s',
        ),
        'beacon': ('torch', '....I ..I.LB .ILLIIL .ILWWIB ..IIIB ..mKKm ...LB ...BL ..IBL .I.LB'),
    },
    'druid': {
        'bark_skin': (
            'tree',
            '....LLL ..LLALBB .LBLBLBBB ALBBBBBBSB .BBMBBBBS ..sIMMs ....IM ...mIMm ..MI..mm',
        ),
        'herb_craft': ('wheat', '....I .L..L..L .BL.B.LB ..LLMLB .I.BMB.I .BL.M.LB ..LBMB ....M ...M ..I'),
        'thorns': ('thorns', '........L ..I...LLB ..B..B .BLBB..I ....BB.L .I..BBLBB .BLBB ..LB IBB .B'),
        'rooted': ('leaf', '.......AL ...LLLBBL ..LBLBMBb .LBMBBMB .LBBMIMB .BLMMBB .BMIIB .IMss MI'),
        'rain_blessed': ('drop', '....L ....IL ...ILM ..IILMM ..ILBMWM .ILBMWMMm .ILBBMMM ..BBBMm ...bbm'),
        'lord_of_the_grove': (
            'tree',
            '....AL .LL.LB.LL LBLBBBBBLB .BBLMILBB .BLIMIMLB LB.MIB..BL ...IMM ...BIM ..IMMML .LB..BBL',
        ),
        'vine_lash': ('leaf', '......LBL ....LB..BL ...LB.LL.B ..LB..BLB .LBB ...BBLLL ..LIMMB .LIMM .IMM L'),
        'thorned_mantle': (
            'grove_thorns',
            'L....L....L BL...L...LB .BL.LIL.LB .BILIBLIBB .LBBMIMBBL IB.BL.LB.BI ...BL.LB ..IB...BI',
        ),
        'heart_of_the_grove': (
            'tree',
            '...LLAL ..LBLBBB .ALBLBLBL LBBBLLBBBS .BIMLBIMB ...MIIM ..I.MI.I ...IMM ..IIMMML .LBB..BBL',
        ),
    },
    'sorcerer': {
        'innate_reserves': (
            'crystal_ball',
            '...ALLL ..AWLLBM .AWLBIMMM .LLBIMMIM .LBBMIMMm ..BBmMMm ...BBbm ..KBBBK .sKBBBKS',
        ),
        'hardy_vessel': (
            'heart',
            '.ALL..LBB AWLLBLBBBS LBLILBBLBB BBIIILILBB .BLILILBB ..BBILBB ...BBBB ....Bb',
        ),
        'surge': ('bolt', '.....III ....IWIM ...IIM ..ILM IILBBBLB ....ILB ...ILB ..IM .I'),
        'arcane_skin': (
            'shield',
            '...ILLL .IIBBBBMI IBLLIMMBMI ILBIWWIBMI MBILWWIMBm .BMMIILbM ..BBMIBB ...BBLS ....BM',
        ),
        'volatile_blood': ('drop', '....A ...AL.B ...LB.B ..LBILB .LLIIIMB .LIBLMMM .BBLBIIM ..BBLIm ...bbs'),
        'overflow': (
            'cauldron',
            '..L...A ....LB .I.L..B.I IMIIIIIMMM .sLLLLBBs .MBIIBBBm .MLBBBBBm ..mBBbms ..m...s',
        ),
        'sparkvein': ('bolt', '......LLL .L...ALB .BL..LB..I ..BLLI..I ...IWIIL .....ILB ....ILB ...LB ...L'),
        'cascade': ('drop', '...L....I ..LBB..IM .LLIBB..m .LMMIBB .BMIIMb.L ..mMms.LB .M....IIM IM.....m'),
        'arcane_upwelling': (
            'burst',
            '....I L...I..L.I .IL.L.L.I ..LIWIIIL IILWWWWLII ..IIWIL .IL.IB.L I..BLB..L ...L.B',
        ),
    },
    'warlock': {
        'dark_bargain': (
            'drumstick',
            '.....IILL ....IWILBB ...ILMBMBB ...IMBMBBb ...MMBBBS ....mms ..IL IIIm I.M',
        ),
        'night_sight': ('eye', '...LLBB .BLBMIMBB LLBMIWIMBL BBLMOssMBB .BBMIssMB ...BBMB'),
        'hex': (
            'sigil',
            '....IL ..LL..BB .L..LL..B L..LBBL..B L.B.IM.B.B B..LIML..B .B..MM..B ..BB..Bb ....Bb',
        ),
        'soul_tithe': (
            'xp_orb',
            '....L ..LLILB .LLIMIMB .LIMWIMBB .LBMIMMBb ..BBIMBb ...BBBB .B..BB..B ....B',
        ),
        'lingering_curse': (
            'hourglass',
            'LLLIIILLL .BMMIMMB .BLMIMLB ..BLMLB ...BMB ....M ...MIM ..MIWIM .BLIIIIB LLBBBBBLL',
        ),
        'pact_of_the_deep': (
            'eldritch_eye',
            'L....I....L BL..IMI..LB .BBBBBBBBB LBMIIWIIMBL .BBMISIIMB ..BBMIMBB .LB.BBB.BL .B..LB...B ....S',
        ),
        'soul_leech': ('fang', '..LLBBBBBB .LB.MIMBBS .B..IMLBb ....IMBB ...IILB ..IILB ..MLB .MLB .LB L'),
        'patrons_shadow': (
            'ghost',
            '...LLL ..LILBB .LIBMBBB .BBMOOBB .BIMBBMB .LIBBBBM LBIMB.BMM LBBM..B.M .BS...S',
        ),
        'the_debt_comes_due': (
            'eldritch_eye',
            '..L..A..L L.B.LBB.B.L .BLLBBBBLB LBIIMLMIIBL .BMMSLSMMB .LBIMLMIBL L.BBLLLBB.L ..B..LB.B .....B',
        ),
    },
    'wizard': {
        'scholars_eye': ('glasses', 'I........I .L......L .LLL..LLL ILIMLIILIB ILMIB..IMB .BIB...BB'),
        'arcane_focus': ('wand', '.......L .....L.AL.L ......LWI .....K.L..L ....IB ...IB ..IB .IB LB'),
        'spell_economy': (
            'spellbook',
            '..IIIIII .ILLBBBLB .LBMILIMB .LBLMIMBB .LBIIWIIB .LBLMIMBB .LBMILIMB .LBLLBBBS .IIMMMMMs .BBBbbbbs',
        ),
        'counter_ward': (
            'shield',
            '.ILLBBLI ILBBBBBLM IBIIWIIBM IBLILILBM MBIIWIIBM .MBILIIB ..MBIIB ...MBB ....M',
        ),
        'prodigy': (
            'tome',
            '..IILLLBL .LLBMMBBS .LBLILBBS .LBLBIBBS .LBIMIBBS .LBLBLBBS .LBMBLBBS .IIIIMMMm .BLBBBBS',
        ),
        'archmage': ('staff', '......LLL .....LIMBL .....LIWMB ......BML .....KBB ...IB..B ..IB...L .IB LB'),
        'studied_strike': (
            'open_book',
            '.LI....IL ILLIL.LLBI ILBBLILLBI ILILBIBIMI ILBBLILBBI ILIIBIBILI ILBBBILBBI ILLBLILLLI .BBBLIBBB ....BS',
        ),
        'recitation': (
            'scroll',
            '..IILLLLLLI .IIMBBBBBM ..ILIIIMB ..ILBIBBB ..ILIIIMB ..ILBBBBB .IIMMMMMI ILLBBBBB .sssssss',
        ),
        'grand_working': (
            'staff',
            '...I...L ....L.AL.I ..IL.LWIIL ....I.LL.I ...BMB.L ..IB.MB ..LB..B .LB IB',
        ),
    },
    'artificer': {
        'field_notes': (
            'quill',
            '.......ILB .....IILBB ....ILLMB ....ILMB ...ILM.B ..ILMLB .ILMB .LM ILLBBL',
        ),
        'tinkers_eye': (
            'anvil',
            '....IIIIM IIIIILBIMM .IMMMMLMms ..ssMLMss ....LBL ....MIM ...MMIMM .IMMMMMMM',
        ),
        'steady_hands': (
            'hand',
            '....I ..I.I.I I.L.L.L.I L.L.L.L.L LBLBLBLBL .LBBLBBB .BLIMMBBLL ..BBBLBBB ...BLBBB ...mMMm',
        ),
        'keen_edge': ('hammer', '...IW ..IWMm .IWMmMm .mMBMmMm ..LBBmMIM ..LB.mIMs .LB...ms LB'),
        'overclock': (
            'gear',
            '....I .IL.IM.LI .LILBBIL ..IB--BL ILB---BBLI .LBB--BL .LBIMBIL .I..M..I ....B',
        ),
        'master_infuser': (
            'rune_stone',
            '...IILL ..ILLLBB .ILMLIMBB .LBMIIMBb .LIMIWMBB .LBBIIMBB .LBBIMIBB .MBBBBBBm .mmmmmmms',
        ),
        'spring_trap': (
            'trap',
            'L..M...M..L BILM...MLIB .MMBL.LBMM ..mmIIMmm ....BL ...IIMI ....BL .IMMMMMMI',
        ),
        'field_repair': ('wrench', '..IM...IM .IM....IM .MMI..IMm .mMIIIMm ..mMMIM ...IBM ..IBM .IBM LB'),
        'arc_capacitor': (
            'redstone_torch',
            '...ILL .I.LWL.I ..ILWLI ...BLB ..IMMMI ...LB ...IL..I ..IL..I ..IBII .LB',
        ),
    },
    'paladin': {
        'devout_bulwark': (
            'shield',
            '...IWII ..ILLBBI ILLBIIIBLI ILBBIWIBBI IBIWWWWWBI IBBBIIIBBI .IBBIIIBI ..IBIIIB ...IBBI ....II',
        ),
        'laying_of_hands': (
            'hand',
            'I..I.I.I IL.I.I.I.L IL.L.L.L.L .LLLLBLLBL .BLBIWIBBB .LBIWWWIBL .BBBIWIBBL ..BBBIIBB ...BBBLB',
        ),
        'valiant_presence': (
            'banner',
            '..W ILKLLLLLLL .IBIIILLI .IBLKWKLI .IBBWWWBI .IBLKWKLI .IBBLLLBI .IBBBIBBI .IBB..BB .M',
        ),
        'smite': ('warhammer', '...I ....LL ..ILWWL .ILBWWBL .MLBBILBM ..MBBLIMM ..IB.MIM ..LB..m .LB IL'),
        'bulwark': (
            'round_shield',
            '...ILLL ..ILBBBL .ILLIIILL ILBILBLIBL ILBIWWLIBL ILBILBLIBL .IBBIIIBB ..IBBBBB ...mBBm',
        ),
        'oathkeeper': (
            'phoenix',
            'L...II...L IL..IL..LI IBI.bI.IBI .IBbWWbBI .BIBWWBIb ..LbWWbL ...IBBI ..LILBIL .IL.LB.LI',
        ),
        'righteous_blow': (
            'warhammer',
            '......I ...LLL..I ..IWLBBI .IBIWLBBI .mBLBWLBBI ..mIBBLBIM ...L.mBIM ..LB..mm .LB IB',
        ),
        'aegis': (
            'tower',
            'II..I..II ILBBLBBLI .ILLLBLI .IBIBIBI .LBIBIBL .LBIBIBL .LBBIBBL .IBBIBBI ILBBIBBLI',
        ),
        'avatar_of_the_oath': (
            'sun',
            '....I .I..I..I ..ILWLI ..bWIWb IILWIWLII ..bWIWb ..IbBbI .I.BBB.I ....I',
        ),
    },
}

BADGES = {
    'up': '..A .ALA A.L.A ..B ..B',
    'plus': '..A ..L ALLLB ..B ..B',
    'downb': '..A ..L A.L.B .BLB ..B',
    'arrowb': '..A ...L ALLLB ...B ..B',
    'starb': '..W .ALA ALWLA .BLB B...B',
    'shieldb': 'ALLLA LbBbL LbBbB .BBB ..b',
    'heartb': 'LA.LA ALLLB LBBBL .BBB ..B',
    'burstb': 'A.L.A .LBL LBWBL .LBL B.L.B',
    'clockb': '.ALA L.L.B L.LLB B...B .BBB',
    'coinb': '.ALA LA.LB LA.LB LB.BB .BBB',
    'skullb': '.ALA ALLLB B.B.B .LLB .B.B',
    'eyeb': '..A .LLL L.W.B .BBB ..B',
    'moonb': '..AL .AL.. LB..A .BLB ..B',
    'leafb': '...AL .ALBL .LBBB .LBL B',
    'arrowsb': 'A.A .L.L ..B.B .B.B B.B',
    'anchorb': '..A .LLL ..L B.L.B .BBB',
    'boltb': '..AL .LL ALLLB ..BB .B',
    'sparkle': '..A ..L ALWLA ..L ..B',
    'no': '.ALA L..AB B.L.B BL..B .BBB',
    'sunb': 'A.A.A .LLL ALWLA .BBB B.B.B',
}

EFFECTS = {
    'battle_hymn': (
        'pink',
        'gold',
        '..I IIKIIIIIIIII .MALLBBLLLB .MLBBIIIIIb .MLBBIBBIBb .MLBBIBBIBb .MLIIIBIIBb .MLIIBBIBBb .MLBBBLLBBb .MLBBb.bBBb .MLB....bB .M',
    ),
    'beacon': (
        'holy',
        'gold',
        '.....A .I...L...I ..I.LLL.I ...LIWIL ..LIWWWIL ALIWWWWWILA ..LIWWWIL ...LIWIL ..I.BBB.I .I...B...I .....B',
    ),
    'valiant_presence': (
        'gold',
        'holy',
        '.....A ...ALLLL .AALLBBLLA ILLBBIIBBLLI ILBBIWWIBBBI ILBIWWWWIBBI IBBBIWWIBBBI .IBBBIIBBBI .IBBBIIBBBI ..IBBIIBBI ...IBBBBb ....IBBI .....IB',
    ),
}


def palette(primary, secondary):
    s, b, l = [hex_rgba(h) for h in RAMPS[primary].split()]
    d, m, i = [hex_rgba(h) for h in RAMPS[secondary].split()]
    return dict(
        zip(
            '.OALBbSIMmsWK',
            (
                CLEAR,
                OUTLINE,
                mix(l, WHITE_PURE, 0.5),
                l,
                b,
                mix(b, s, 0.5),
                s,
                i,
                m,
                mix(m, d, 0.5),
                d,
                WHITE_PURE,
                GOLD,
            ),
            strict=True,
        )
    )


def skill_icon(c, p, tier=0):
    glyph, secondary, badge, accent = p.icon
    symbol, pattern = ART[c.id][p.slug]
    if symbol != glyph:
        raise ValueError(f'{p.slug} requires {glyph}, found {symbol}')
    pal = palette(c.palette, secondary)
    rows = pattern.split()
    x = (15 - max(map(len, rows))) // 2
    y = (15 - len(rows)) // 2
    im = render_grid_16(grid(pattern, offset=(x, y)), pal)
    badge_im = render_grid_16(grid(BADGES[badge], offset=(10, 10)), palette(accent, accent))
    im.alpha_composite(badge_im)
    if tier:
        for x in range(1, 8):
            im.putpixel((x, 15), pal['L'] if x % 2 == 0 and x <= 2 * tier else OUTLINE)
    return im


def aura(name):
    primary, secondary, pattern = EFFECTS[name]
    return render_grid_16(grid(pattern), palette(primary, secondary))


def orb():
    pattern = """....LLBB ..ALLLBBBB .AWLLBBBBBb .LLLBBbBBbS ALBBLBbbBbSS
               LBBbBBbBSsMI BBBbBSsMIWKs BBssMIWKssBS MIWKssBBBbSS
               sssBBbBBbSS ..bBBBBbSS ....bSSS"""
    return render_grid_16(grid(pattern), palette('amethyst', 'gold'))
