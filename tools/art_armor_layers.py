"""Bespoke 64x32 RGBA worn armor texture builders (Layer 1 + Layer 2) for all 14 starter outfits (§4).

Exact Minecraft 1.20.1 HumanoidModel UV layout (64x32):
  Layer 1 (helmet, chestplate, boots):
    - Head (0,0):   top(8..15,0..7), right(0..7,8..15), front(8..15,8..15), left(16..23,8..15), back(24..31,8..15)
    - Hat  (32,0):  top(40..47,0..7), right(32..39,8..15), front(40..47,8..15), left(48..55,8..15), back(56..63,8..15)
    - Body (16,16): top(20..27,16..19), bottom(28..35,16..19), right(16..19,20..31), front(20..27,20..31),
                    left(28..31,20..31), back(32..39,20..31)
    - Arm  (40,16): top(44..47,16..19), outer(40..43,20..31), front(44..47,20..31), inner(48..51,20..31), back(52..55,20..31)
    - Boot (0,16):  sole(8..11,16..19), outer(0..3,y..31), front(4..7,y..31), inner(8..11,y..31), back(12..15,y..31)
  Layer 2 (waist + leggings):
    - Waist on Body (16,16): lower torso y=26..31 all 4 sides + bottom(28..35,16..19)
    - Legs on Leg (0,16):    top(4..7,16..19), outer(0..3,20..30), front(4..7,20..30), inner(8..11,20..30), back(12..15,20..30)

Every class has its own bespoke painting routine carrying its inventory motifs onto front, back, sides,
top, and soles, keeping face windows transparent and alpha strictly {0, 255}.
"""

from typing import Callable, Dict, Tuple

from PIL import Image

import starter_catalog as SC
from art_armor_icons import build_armor_palette
from art_emblems import CLEAR, mix

RGBA = Tuple[int, int, int, int]


class Canvas:
    """Thin deterministic 64x32 pixel helper with UV-region convenience methods."""

    def __init__(self, pal: Dict[str, RGBA]):
        self.img = Image.new('RGBA', (64, 32), CLEAR)
        self.px = self.img.load()
        self.pal = pal

    def c(self, key: str) -> RGBA:
        return self.pal[key]

    def pt(self, x: int, y: int, key: str) -> None:
        if 0 <= x < 64 and 0 <= y < 32:
            self.px[x, y] = self.pal[key]

    def rect(self, x0: int, y0: int, x1: int, y1: int, key: str) -> None:
        col = self.pal[key]
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if 0 <= x < 64 and 0 <= y < 32:
                    self.px[x, y] = col

    def hline(self, x0: int, x1: int, y: int, key: str) -> None:
        self.rect(x0, y, x1, y, key)

    def vline(self, x: int, y0: int, y1: int, key: str) -> None:
        self.rect(x, y0, x, y1, key)

    def clear_rect(self, x0: int, y0: int, x1: int, y1: int) -> None:
        self.rect(x0, y0, x1, y1, '.')

    def shade_band(self, x0: int, y0: int, x1: int, y1: int, top_k: str, mid_k: str, bot_k: str) -> None:
        """Fill a UV face with subtle vertical shading (top lit, mid body, bottom shadowed)."""
        for y in range(y0, y1 + 1):
            k = top_k if y == y0 else (bot_k if y == y1 else mid_k)
            for x in range(x0, x1 + 1):
                self.pt(x, y, k)

    # --- UV region helpers (exact Minecraft humanoid armor wrap) ---

    def head_band_all(self, y0: int, y1: int, key: str, hat: bool = False) -> None:
        ox = 32 if hat else 0
        self.rect(ox + 0, y0, ox + 31, y1, key)

    def head_top(self, key: str, border: str = None, hat: bool = False) -> None:
        ox = 32 if hat else 0
        self.rect(ox + 8, 0, ox + 15, 7, key)
        if border:
            self.hline(ox + 8, ox + 15, 0, border)
            self.hline(ox + 8, ox + 15, 7, border)
            self.vline(ox + 8, 0, 7, border)
            self.vline(ox + 15, 0, 7, border)

    def head_cap_open_face(self, top_k: str, body_k: str, shade_k: str, trim_k: str,
                           face_top_y: int = 10, face_bot_y: int = 15, chin_k: str = None) -> None:
        """Full cap/hood/helm covering top, sides, back, forehead, leaving player face clear."""
        self.head_top(top_k, shade_k)
        # Right (0..7), Front (8..15), Left (16..23), Back (24..31)
        self.shade_band(0, 8, 7, 15, top_k, body_k, shade_k)
        self.shade_band(16, 8, 23, 15, top_k, body_k, shade_k)
        self.shade_band(24, 8, 31, 15, top_k, body_k, shade_k)
        # Front forehead down to face_top_y - 1
        self.shade_band(8, 8, 15, face_top_y - 1, top_k, body_k, trim_k)
        # Clear face opening (x=9..14, y=face_top_y..face_bot_y) with 1px temple frame on sides
        self.vline(8, face_top_y, face_bot_y, shade_k)
        self.vline(15, face_top_y, face_bot_y, shade_k)
        self.clear_rect(9, face_top_y, 14, face_bot_y)
        if chin_k:
            self.hline(9, 14, 15, chin_k)
        # Bottom edge trim around back & sides
        self.hline(0, 7, 15, trim_k)
        self.hline(16, 31, 15, trim_k)

    def body_base(self, top_k: str, body_k: str, shade_k: str, trim_k: str,
                  y0: int = 20, y1: int = 31) -> None:
        if y0 <= 20:
            self.rect(20, 16, 27, 19, top_k)
            self.hline(20, 27, 16, shade_k)
            self.hline(20, 27, 19, top_k)
        self.rect(28, 16, 35, 19, shade_k)
        # All 4 vertical sides wrap continuously x=16..39
        self.shade_band(16, y0, 19, y1, top_k, shade_k, shade_k)  # right side
        self.shade_band(20, y0, 27, y1, top_k, body_k, shade_k)   # front
        self.shade_band(28, y0, 31, y1, top_k, shade_k, shade_k)  # left side
        self.shade_band(32, y0, 39, y1, top_k, body_k, shade_k)   # back
        # Subtle side seam lines at x=19, 28, 32
        self.hline(16, 39, y1, trim_k)

    def body_belt(self, y: int, belt_k: str, buckle_k: str, height: int = 1) -> None:
        self.rect(16, y, 39, y + height - 1, belt_k)
        # Center buckle on front (x=23..24)
        self.rect(23, y, 24, y + height - 1, buckle_k)
        # Back cinch seam
        self.pt(35, y, buckle_k)
        self.pt(36, y, buckle_k)

    def arm_sleeve(self, top_k: str, body_k: str, shade_k: str, cuff_k: str,
                   y1: int = 28, cuff_h: int = 1) -> None:
        """Paint arm shoulder cap + wrap around all 4 arm faces down to y1 (leaving hand bare below)."""
        self.rect(44, 16, 47, 19, top_k)
        self.hline(44, 47, 16, shade_k)
        # Outer (40..43), Front (44..47), Inner (48..51), Back (52..55)
        self.shade_band(40, 20, 43, y1, top_k, body_k, shade_k)
        self.shade_band(44, 20, 47, y1, top_k, body_k, shade_k)
        self.shade_band(48, 20, 51, y1, body_k, shade_k, shade_k)
        self.shade_band(52, 20, 55, y1, top_k, body_k, shade_k)
        if cuff_h > 0:
            self.rect(40, y1 - cuff_h + 1, 55, y1, cuff_k)

    def boot_base(self, y0: int, upper_k: str, body_k: str, cuff_k: str, sole_k: str) -> None:
        """Paint Layer 1 boot on leg UV box from y0..31 + solid bottom sole (8..11, 16..19)."""
        self.rect(8, 16, 11, 19, sole_k)
        self.shade_band(0, y0, 15, 30, upper_k, body_k, body_k)
        self.hline(0, 15, y0, cuff_k)
        self.hline(0, 15, 31, sole_k)

    def legs_base(self, waist_k: str, belt_k: str, buckle_k: str, leg_top_k: str, leg_k: str, leg_shade_k: str,
                  waist_y0: int = 27, leg_y1: int = 30) -> None:
        """Paint Layer 2 waistband on Body UV + full legs on Leg UV."""
        self.rect(28, 16, 35, 19, leg_shade_k)
        self.shade_band(16, waist_y0, 39, 31, belt_k, waist_k, leg_shade_k)
        self.hline(16, 39, waist_y0, belt_k)
        self.rect(23, waist_y0, 24, waist_y0, buckle_k)
        # Leg top (4..7, 16..19) + 4 faces (0..15, 20..leg_y1)
        self.rect(4, 16, 7, 19, leg_top_k)
        self.shade_band(0, 20, 3, leg_y1, leg_top_k, leg_k, leg_shade_k)
        self.shade_band(4, 20, 7, leg_y1, leg_top_k, leg_k, leg_shade_k)
        self.shade_band(8, 20, 11, leg_y1, leg_k, leg_shade_k, leg_shade_k)
        self.shade_band(12, 20, 15, leg_y1, leg_top_k, leg_k, leg_shade_k)


# =============================================================================
# 14 BESPOKE CLASS OUTFIT BUILDERS
# =============================================================================

def _barbarian(l1: Canvas, l2: Canvas) -> None:
    # Head: Red Crag Browband with ivory boar tusk clasps (open crown, band at y=9..10 + hat clasps)
    l1.head_band_all(9, 10, 'B')
    l1.head_band_all(9, 9, 'L')
    l1.hline(0, 31, 10, 'S')
    # Boar tusk clasps on front & hat overlay
    for x in (9, 14):
        l1.pt(x, 8, 'I')
        l1.pt(x, 9, 'W')
        l1.pt(x, 10, 'i')
        l1.pt(32 + x, 8, 'I')
        l1.pt(32 + x, 9, 'W')
    # Knot in back of browband
    l1.rect(27, 9, 28, 11, 'H')
    l1.pt(27, 12, 'B')
    l1.pt(28, 12, 'S')

    # Body: Hidecoat with torn fur draped asymmetrically over right shoulder (player right = front left x=20..23)
    l1.body_base('H', 'H', 'h', 'd')
    # Crimson war-hide breast panel
    l1.rect(20, 21, 27, 27, 'B')
    l1.rect(32, 21, 39, 27, 'B')
    l1.vline(20, 21, 27, 'S')
    l1.vline(27, 21, 27, 'S')
    # Diagonal torn pale fur pelt over one shoulder (front x=20..24 -> tapering, echoed on back x=36..39)
    l1.rect(20, 16, 23, 19, 'T')  # shoulder top fur
    for dy, w in enumerate((4, 4, 3, 2, 1)):
        l1.rect(20, 20 + dy, 20 + w - 1, 20 + dy, 'T' if dy % 2 == 0 else 't')
        l1.rect(39 - w + 1, 20 + dy, 39, 20 + dy, 'T' if dy % 2 == 0 else 't')
    l1.rect(16, 20, 19, 23, 'T')
    l1.hline(16, 19, 23, 't')
    # Jagged hem & heavy brass-clasped hide belt
    l1.body_belt(28, 'h', 'G', height=2)
    l1.pt(22, 31, 'd')
    l1.pt(25, 31, 'd')
    # Short hide shoulder wrap & leather bracers on arms (bare upper bicep gap)
    l1.arm_sleeve('T', 'H', 'h', 'B', y1=23, cuff_h=1)
    l1.rect(40, 27, 55, 29, 'H')
    l1.hline(40, 55, 28, 'B')
    # Boots: Cord-bound treads (criss-cross red rawhide cords on dark hide)
    l1.boot_base(26, 'H', 'h', 'B', 'c')
    for y in (27, 29):
        l1.hline(0, 15, y, 'B')
    l1.pt(5, 28, 'T')
    l1.pt(6, 28, 'T')

    # Layer 2: Wide hide tabs kilt + rugged hide wraps
    l2.legs_base('B', 'h', 'G', 'h', 'H', 'd', waist_y0=26, leg_y1=28)
    # Alternating red-dyed & dark hide kilt tabs around waist + upper thigh
    for x in range(16, 40, 2):
        l2.vline(x, 28, 31, 'B')
        l2.vline(x + 1, 28, 31, 'h')
    for x in range(0, 16, 2):
        l2.vline(x, 20, 24, 'B')
        l2.vline(x + 1, 20, 24, 'h')
    l2.hline(0, 15, 25, 'S')
    l2.hline(0, 15, 27, 'd')


def _fighter(l1: Canvas, l2: Canvas) -> None:
    # Head: Watch Line Sallet (low square steel-blue visor, cutaway neck, flared tail on hat)
    l1.head_cap_open_face('L', 'B', 'S', 'M', face_top_y=11, face_bot_y=15)
    # Square brow visor ridge & hat overhang
    l1.hline(8, 15, 10, 'M')
    l1.hline(40, 47, 10, 'L')
    l1.pt(40, 11, 'S')
    l1.pt(47, 11, 'S')
    # Back sallet lobster-tail flare
    l1.rect(56, 13, 63, 15, 'S')
    l1.hline(56, 63, 14, 'B')
    # Chin guard cheeks
    l1.pt(9, 14, 'S')
    l1.pt(14, 14, 'S')

    # Body: Watch Line Jack (3 vertical rows of blue quilting + iron shoulder buckles)
    l1.body_base('L', 'B', 'S', 'D')
    for x in (21, 23, 25, 33, 35, 37):
        l1.vline(x, 20, 27, 'S')
        l1.vline(x + 1, 20, 27, 'L')
    # Horizontal quilting stitch bars
    for y in (22, 24, 26):
        l1.hline(20, 27, y, 'B')
        l1.hline(32, 39, y, 'B')
    l1.pt(21, 18, 'M')
    l1.pt(26, 18, 'M')
    l1.body_belt(28, 'H', 'M', height=2)
    # Quilted full sleeves with leather cuffs
    l1.arm_sleeve('L', 'B', 'S', 'H', y1=29, cuff_h=2)
    l1.hline(40, 55, 23, 'S')
    l1.hline(40, 55, 26, 'S')
    # Boots: Square capped-toe sabatons (grounded medieval steel highlight)
    l1.boot_base(26, 'B', 'S', 'L', 'c')
    l1.rect(4, 29, 7, 30, 'M')
    l1.hline(4, 7, 29, 'L')
    l1.hline(0, 15, 27, 'H')

    # Layer 2: Split skirt over reinforced knee-patch chausses
    l2.legs_base('B', 'H', 'M', 'S', 'H', 'h', waist_y0=27, leg_y1=30)
    # Split skirt gap at front center
    l2.clear_rect(23, 30, 24, 31)
    l2.hline(16, 39, 31, 'S')
    # Reinforced steel-blue knee patches on front & sides
    l2.rect(4, 24, 7, 26, 'B')
    l2.rect(5, 25, 6, 25, 'M')
    l2.hline(0, 3, 25, 'S')
    l2.hline(12, 15, 25, 'S')


def _monk(l1: Canvas, l2: Canvas) -> None:
    # Head: Still Water stacked saffron wraps with hanging tail at back
    l1.head_band_all(9, 10, 'B')
    l1.head_band_all(9, 9, 'G')
    l1.hline(0, 31, 10, 'S')
    # Hat layer stacked fold & rear hanging sash tail
    l1.head_band_all(8, 9, 'L', hat=True)
    l1.clear_rect(41, 8, 46, 8)
    l1.rect(59, 10, 60, 14, 'B')
    l1.pt(59, 13, 'G')
    l1.pt(60, 14, 'S')

    # Body: Diagonal saffron chest mantle over pale linen tunic
    l1.body_base('N', 'N', 'n', 'n')
    # Diagonal wrap across front & back
    for i in range(8):
        l1.rect(20 + i, 20, 27, min(31, 20 + i + 2), 'B')
        l1.pt(20 + i, min(31, 20 + i + 2), 'G')
        l1.rect(32, 20, 39 - i, min(31, 20 + i + 2), 'B')
    # Collar trim & saffron sash belt
    l1.rect(24, 16, 27, 19, 'B')
    l1.body_belt(28, 'B', 'G', height=2)
    # Short folded sleeves + linen forearm wraps
    l1.arm_sleeve('N', 'N', 'n', 'B', y1=24, cuff_h=1)
    l1.rect(40, 27, 55, 29, 'N')
    l1.hline(40, 55, 28, 'B')
    # Boots: Open instep wrap slippers (cleanly meeting linen trouser ankle tie)
    l1.boot_base(28, 'B', 'S', 'G', 'c')
    l1.rect(5, 28, 6, 29, 'N')
    l1.hline(0, 15, 27, 'B')

    # Layer 2: Twin saffron sash ends over loose pale trousers
    l2.legs_base('N', 'B', 'G', 'N', 'N', 'n', waist_y0=27, leg_y1=30)
    # Hanging twin sash strips on front torso & upper inner thighs
    l2.vline(23, 28, 31, 'B')
    l2.vline(24, 28, 31, 'G')
    l2.vline(35, 28, 31, 'B')
    l2.vline(36, 28, 31, 'S')
    l2.rect(5, 20, 6, 24, 'B')
    l2.pt(5, 24, 'G')
    l2.hline(0, 15, 29, 'B')  # ankle tie


def _rogue(l1: Canvas, l2: Canvas) -> None:
    # Head: Gloam angular plum cowl with open eyes & high face wrap
    l1.head_cap_open_face('L', 'B', 'S', 'D', face_top_y=10, face_bot_y=12, chin_k='C')
    # Lower half-mask across mouth/chin (y=13..15) leaving eye band y=10..12 open!
    l1.rect(8, 13, 15, 15, 'S')
    l1.hline(9, 14, 13, 'B')
    l1.pt(11, 13, 'G')
    l1.pt(12, 13, 'G')
    # Angular cowl hood rim on Hat layer
    l1.head_top('S', 'D', hat=True)
    l1.hline(40, 47, 9, 'L')
    l1.pt(40, 10, 'B')
    l1.pt(47, 10, 'B')

    # Body: High cross-laced collar doublet
    l1.body_base('B', 'B', 'S', 'C')
    # Dark charcoal chest center with cross-laced mint/silver cords
    l1.rect(22, 20, 25, 27, 'C')
    for y in (21, 23, 25):
        l1.pt(23, y, 'G')
        l1.pt(24, y + 1, 'G')
    # High collar & back capelet seam
    l1.hline(20, 27, 20, 'L')
    l1.rect(33, 21, 38, 26, 'S')
    l1.body_belt(28, 'C', 'G', height=2)
    # Fitted dark sleeves with mint cuff stitch
    l1.arm_sleeve('B', 'S', 'C', 'G', y1=29, cuff_h=1)
    l1.hline(40, 55, 28, 'C')
    # Boots: Dark divided-sole footpads
    l1.boot_base(27, 'C', 'c', 'B', 'c')
    l1.pt(5, 27, 'G')
    l1.pt(6, 27, 'G')
    l1.vline(5, 30, 31, 'O')  # split-toe shadow line

    # Layer 2: Angled thigh pouch breeches
    l2.legs_base('B', 'C', 'G', 'S', 'C', 'c', waist_y0=27, leg_y1=30)
    # Angled leather thigh pouch on outer leg face (x=0..3, y=21..25)
    l2.rect(0, 22, 3, 25, 'H')
    l2.hline(0, 3, 22, 'h')
    l2.pt(1, 23, 'K')
    l2.pt(2, 23, 'K')
    l2.hline(0, 15, 27, 'S')


def _ranger(l1: Canvas, l2: Canvas) -> None:
    # Head: Pointed moss hood (deep hood framing face, pointed back fold on hat)
    l1.head_cap_open_face('L', 'B', 'S', 'H', face_top_y=10, face_bot_y=15)
    l1.head_top('B', 'S', hat=True)
    l1.rect(56, 8, 63, 14, 'S')
    l1.rect(58, 9, 61, 13, 'B')  # pointed folded hood tail at back
    l1.hline(40, 47, 9, 'G')

    # Body: Moss jerkin with pale diagonal quiver strap front & quiver/fletching on back!
    l1.body_base('L', 'B', 'S', 'H')
    # Pale rawhide diagonal strap across front
    for i in range(8):
        l1.pt(20 + i, min(28, 20 + i), 'I')
        if 20 + i + 1 <= 27:
            l1.pt(20 + i + 1, min(28, 20 + i), 'i')
    # Back quiver diagonal + feather fletching peeking near top shoulder!
    for i in range(7):
        l1.rect(33 + (6 - i) // 2, 21 + i, 35 + (6 - i) // 2, 21 + i, 'H')
    l1.pt(37, 20, 'G')
    l1.pt(38, 20, 'W')
    l1.body_belt(28, 'H', 'K', height=2)
    # Forester sleeves with leather archery bracer
    l1.arm_sleeve('B', 'B', 'S', 'H', y1=29, cuff_h=2)
    l1.hline(40, 55, 27, 'I')  # bracer lacing
    # Boots: Tall mud-brown gaiters (higher cuff y=25..31)
    l1.boot_base(25, 'T', 'H', 'T', 'c')
    l1.hline(0, 15, 26, 'B')
    l1.hline(0, 15, 29, 'h')

    # Layer 2: Leaf-shaped thigh stitching legguards
    l2.legs_base('B', 'H', 'K', 'S', 'H', 'h', waist_y0=27, leg_y1=30)
    # Moss leaf-shaped thigh panels on front & outer leg
    for ox in (0, 4):
        l2.rect(ox + 1, 21, ox + 2, 25, 'B')
        l2.pt(ox + 1, 22, 'G')
        l2.pt(ox + 2, 24, 'G')
    l2.hline(0, 15, 26, 'S')


def _bard(l1: Canvas, l2: Canvas) -> None:
    # Head: Lopsided rose cap with gold pin (slanted brim on hat layer, open face & hair)
    l1.head_top('B', 'S')
    l1.rect(0, 8, 31, 10, 'B')
    l1.hline(0, 31, 10, 'S')
    l1.clear_rect(9, 10, 14, 15)
    # Lopsided tilted crest + gold feather pin on Hat layer
    l1.rect(40, 0, 47, 7, 'L')
    l1.rect(43, 8, 47, 10, 'B')
    l1.rect(48, 8, 55, 11, 'B')
    l1.pt(45, 9, 'K')
    l1.pt(46, 8, 'G')
    l1.pt(49, 9, 'K')

    # Body: Fitted rose coat with gold frogs & cream linen trim
    l1.body_base('L', 'B', 'S', 'K')
    # Vertical linen placket with gold frogs on front
    l1.rect(23, 20, 24, 28, 'N')
    for y in (21, 23, 25, 27):
        l1.pt(22, y, 'K')
        l1.pt(25, y, 'K')
    # Back diamond coat vent
    l1.vline(35, 22, 31, 'S')
    l1.vline(36, 22, 31, 'K')
    l1.body_belt(28, 'S', 'K', height=1)
    # Slashed sleeves showing pale cream linen puffs!
    l1.arm_sleeve('L', 'B', 'S', 'N', y1=29, cuff_h=1)
    for y in (22, 24, 26):
        for x in (41, 45, 49, 53):
            l1.rect(x, y, x + 1, y, 'N')
    # Boots: Raised brass toe-tab shoes
    l1.boot_base(28, 'B', 'S', 'K', 'c')
    l1.rect(5, 29, 6, 30, 'K')
    l1.pt(5, 29, 'G')

    # Layer 2: Striped hose (alternating rose & pale cream vertical stripes!)
    l2.legs_base('B', 'S', 'K', 'B', 'B', 'S', waist_y0=27, leg_y1=30)
    for x in range(0, 16, 2):
        l2.vline(x, 20, 30, 'B')
        l2.vline(x + 1, 20, 30, 'N')
    l2.hline(0, 15, 20, 'K')


def _cleric(l1: Canvas, l2: Canvas) -> None:
    # Head: Vigil open linen coif (full pale linen hood framing face + cyan chin clasp)
    l1.head_cap_open_face('N', 'B', 'n', 'S', face_top_y=10, face_bot_y=14, chin_k='N')
    l1.pt(11, 15, 'G')
    l1.pt(12, 15, 'G')
    l1.hline(8, 15, 9, 'W')

    # Body: Vigil surcoat with bone-white vertical stole & cyan ends front and back!
    l1.body_base('L', 'B', 'S', 'n')
    # Central vertical bone-white stole
    l1.rect(23, 20, 24, 31, 'W')
    l1.rect(35, 20, 36, 31, 'W')
    # Cyan embroidered stole ends & chest emblem
    l1.rect(23, 23, 24, 24, 'G')
    l1.rect(23, 30, 24, 31, 'G')
    l1.rect(35, 30, 36, 31, 'G')
    l1.body_belt(27, 'H', 'K', height=1)
    # Keep stole over belt
    l1.rect(23, 27, 24, 27, 'W')
    # Modest linen sleeves with cyan cuff stripe
    l1.arm_sleeve('N', 'B', 'S', 'G', y1=28, cuff_h=1)
    # Boots: Vigil dark-strapped sandals over warm linen foot wraps
    l1.boot_base(28, 'H', 'h', 'H', 'c')
    l1.hline(0, 15, 27, 'h')
    l1.rect(4, 28, 7, 29, 'N')
    l1.pt(5, 28, 'H')
    l1.pt(6, 28, 'H')
    l1.hline(4, 7, 29, 'H')

    # Layer 2: Double-hem clerical skirts
    l2.legs_base('B', 'H', 'K', 'B', 'B', 'S', waist_y0=27, leg_y1=30)
    # Stole continues down center & double-bordered hem (cyan + bright linen)
    l2.rect(23, 27, 24, 31, 'W')
    l2.hline(0, 15, 28, 'G')
    l2.hline(0, 15, 29, 'W')
    l2.hline(0, 15, 30, 'n')


def _druid(l1: Canvas, l2: Canvas) -> None:
    # Head: Fen Bark forked leaf circlet (bark band + sprouting bright leaves on hat)
    l1.head_band_all(9, 10, 'H')
    l1.hline(0, 31, 9, 'B')
    # Forked green leaf crown on hat overlay
    for x in (40, 42, 45, 47):
        l1.pt(x, 8, 'G')
        l1.pt(x, 9, 'B')
    l1.pt(43, 9, 'G')
    l1.pt(44, 9, 'G')
    l1.hline(32, 63, 10, 'S')

    # Body: Overlapping willow-scale smock
    l1.body_base('B', 'B', 'S', 'H')
    for y in range(20, 31):
        for x in range(16, 40):
            if (x + y) % 3 == 0:
                l1.pt(x, y, 'L')
            elif (x + y) % 3 == 2:
                l1.pt(x, y, 'H')
    l1.body_belt(28, 'H', 'G', height=1)
    # Bark-trimmed mid sleeves
    l1.arm_sleeve('B', 'B', 'S', 'H', y1=26, cuff_h=1)
    l1.hline(40, 55, 23, 'L')
    # Boots: Root-colored toe-cap moccasins
    l1.boot_base(27, 'H', 'h', 'B', 'd')
    l1.rect(4, 29, 7, 30, 'd')
    l1.hline(4, 7, 29, 'h')

    # Layer 2: Reed crosswrap legwraps
    l2.legs_base('H', 'H', 'G', 'B', 'H', 'h', waist_y0=27, leg_y1=30)
    # Diagonal green reed crosswraps down all leg faces
    for y in range(20, 30):
        for x in range(0, 16):
            if (x + y) % 3 == 0 or (x - y) % 4 == 0:
                l2.pt(x, y, 'B')
            elif (x + y) % 6 == 1:
                l2.pt(x, y, 'G')


def _sorcerer(l1: Canvas, l2: Canvas) -> None:
    # Head: Wild Spark bright split brow diadem
    l1.head_band_all(9, 10, 'S')
    l1.hline(8, 15, 9, 'B')
    # Split blazing horns on front hat overlay
    l1.pt(42, 7, 'G')
    l1.pt(45, 7, 'G')
    l1.rect(42, 8, 43, 9, 'G')
    l1.rect(44, 8, 45, 9, 'G')
    l1.clear_rect(43, 8, 44, 8)  # split center notch!
    l1.hline(32, 63, 10, 'B')

    # Body: Asymmetric burnt-orange collar over charcoal vest
    l1.body_base('B', 'C', 'c', 'S')
    # High asymmetric orange-ember lapel sweeping across upper right chest & shoulder
    l1.rect(20, 16, 24, 19, 'B')
    l1.rect(20, 20, 25, 23, 'B')
    l1.rect(20, 20, 23, 21, 'G')
    l1.rect(20, 24, 22, 27, 'S')
    # Echo ember crack on back
    l1.rect(35, 21, 37, 23, 'B')
    l1.pt(36, 22, 'G')
    l1.rect(34, 24, 36, 26, 'B')
    l1.pt(35, 25, 'G')
    l1.body_belt(28, 'S', 'G', height=1)
    l1.hline(32, 39, 31, 'B')  # echo ember trim on back hem
    # Sleeveless-style charcoal arm wraps with ember trim
    l1.arm_sleeve('B', 'C', 'c', 'G', y1=26, cuff_h=1)
    # Boots: Ember-cuff anklets
    l1.boot_base(27, 'C', 'c', 'G', 'c')
    l1.hline(0, 15, 28, 'B')

    # Layer 2: Broken zigzag trousers
    l2.legs_base('C', 'S', 'G', 'C', 'C', 'c', waist_y0=27, leg_y1=30)
    # Broken orange/gold zigzag bolt running down front and outer leg
    zig = (1, 2, 1, 2, 1, 2, 1, 2, 1, 2)
    for i, dx in enumerate(zig):
        y = 20 + i
        l2.pt(4 + dx, y, 'B')
        l2.pt(4 + dx + (1 if dx == 1 else -1), y, 'G' if i % 3 == 0 else 'S')
        l2.pt(dx, y, 'B')


def _warlock(l1: Canvas, l2: Canvas) -> None:
    # Head: Dusk Pact notched violet veil (open face with notched overhang & sour-green brow pips)
    l1.head_cap_open_face('L', 'B', 'S', 'D', face_top_y=10, face_bot_y=15)
    l1.pt(10, 9, 'G')
    l1.pt(13, 9, 'G')
    # Notched veil edges on Hat layer
    l1.head_top('S', 'D', hat=True)
    l1.hline(40, 47, 9, 'B')
    l1.clear_rect(43, 9, 44, 9)  # center brow notch
    l1.vline(32, 10, 14, 'S')
    l1.vline(55, 10, 14, 'S')

    # Body: Wax-sealed diagonal straps hauberk
    l1.body_base('B', 'S', 'D', 'C')
    # Diagonal dark-hide binding strap with sour-green wax seal center
    for i in range(8):
        l1.pt(20 + i, min(29, 20 + i), 'H')
        l1.pt(39 - i, min(29, 20 + i), 'H')
    l1.rect(23, 23, 24, 24, 'G')  # wax seal on chest
    l1.rect(35, 23, 36, 24, 'G')  # wax seal echo on back
    l1.body_belt(28, 'C', 'G', height=1)
    # Dark violet sleeves with notched cuff
    l1.arm_sleeve('B', 'S', 'D', 'G', y1=29, cuff_h=1)
    l1.pt(45, 29, 'S')
    # Boots: Narrow turned-up stalkers
    l1.boot_base(27, 'B', 'S', 'D', 'c')
    l1.pt(5, 29, 'G')
    l1.pt(6, 29, 'G')

    # Layer 2: Chain-pattern cloth strip bindings
    l2.legs_base('S', 'C', 'G', 'S', 'D', 'C', waist_y0=27, leg_y1=30)
    # Alternating metallic chain-link pattern down leg strips
    for y in range(20, 30):
        for ox in (1, 5, 9, 13):
            l2.pt(ox + (y % 2), y, 'M' if y % 2 == 0 else 'B')
    l2.hline(16, 39, 31, 'G')


def _wizard(l1: Canvas, l2: Canvas) -> None:
    # Head: Inkward flat folded scholar bonnet
    l1.head_top('L', 'G')
    l1.rect(0, 8, 31, 10, 'B')
    l1.hline(0, 31, 10, 'G')
    l1.clear_rect(9, 10, 14, 15)
    # Flat folded mortar/bonnet rim on Hat layer
    l1.head_top('B', 'L', hat=True)
    l1.hline(32, 63, 8, 'G')
    l1.hline(32, 63, 9, 'S')

    # Body: Indigo robe with cyan page-edge trim & parchment lining
    l1.body_base('L', 'B', 'S', 'G')
    # Front vertical parchment column flanked by cyan page-edge trim
    l1.rect(23, 20, 24, 31, 'N')
    l1.vline(22, 20, 31, 'G')
    l1.vline(25, 20, 31, 'G')
    # Back cyan bookmark stripe
    l1.vline(35, 20, 30, 'G')
    l1.vline(36, 20, 30, 'L')
    l1.body_belt(27, 'S', 'K', height=1)
    # Wide scholar sleeves with cyan-trimmed cuffs
    l1.arm_sleeve('L', 'B', 'S', 'G', y1=29, cuff_h=1)
    l1.hline(40, 55, 28, 'N')
    # Boots: Ink-dark ankle-fold buskins
    l1.boot_base(26, 'S', 'D', 'G', 'c')
    l1.hline(0, 15, 28, 'B')

    # Layer 2: Twin column pleats braies
    l2.legs_base('B', 'S', 'G', 'B', 'B', 'S', waist_y0=27, leg_y1=30)
    # Twin vertical cyan pleat columns down front & back of legs
    for x in (5, 6, 13, 14):
        l2.vline(x, 20, 30, 'G' if x in (5, 13) else 'L')
    l2.hline(0, 15, 30, 'G')


def _artificer(l1: Canvas, l2: Canvas) -> None:
    # Head: Kiln Hand teal-rimmed brow goggles on leather strap
    l1.head_band_all(9, 10, 'H')
    l1.hline(0, 31, 9, 'h')
    # Raised twin teal goggle frames with pale lenses on Hat layer forehead (y=8..10)
    l1.rect(40, 8, 42, 10, 'G')
    l1.pt(41, 9, 'W')
    l1.rect(45, 8, 47, 10, 'G')
    l1.pt(46, 9, 'W')
    l1.rect(43, 9, 44, 9, 'H')  # nose bridge
    l1.hline(32, 39, 9, 'H')
    l1.hline(48, 63, 9, 'H')

    # Body: Brown split smith apron over pale work shirt
    l1.body_base('N', 'N', 'n', 'n')
    # Copper-brown leather smith apron bib & lower flap on front (deep edge shading)
    l1.rect(21, 21, 26, 31, 'B')
    l1.hline(21, 26, 21, 'K')  # brass rivet top
    l1.vline(21, 21, 31, 'h')
    l1.vline(26, 21, 31, 'h')
    l1.hline(21, 26, 31, 'h')
    l1.pt(22, 24, 'G')  # teal tool clip
    l1.pt(25, 24, 'G')
    # Apron shoulder straps & back cross-ties
    l1.vline(21, 16, 19, 'H')
    l1.vline(26, 16, 19, 'H')
    for i in range(6):
        l1.pt(33 + i, 21 + i, 'H')
        l1.pt(38 - i, 21 + i, 'H')
    l1.body_belt(27, 'H', 'K', height=1)
    # Rolled work sleeves + heavy smith gloves/cuffs
    l1.arm_sleeve('N', 'N', 'n', 'H', y1=25, cuff_h=1)
    l1.rect(40, 27, 55, 29, 'H')
    l1.hline(40, 55, 28, 'B')
    # Boots: Squared wooden clogs
    l1.boot_base(28, 'T', 'T', 'H', 'h')
    l1.rect(4, 28, 7, 30, 'T')
    l1.hline(4, 7, 30, 't')

    # Layer 2: Tool loops on reinforced knees overalls
    l2.legs_base('B', 'H', 'K', 'B', 'H', 'h', waist_y0=27, leg_y1=30)
    # Teal/brass tool loop on outer hip
    l2.rect(1, 21, 2, 22, 'G')
    # Reinforced iron-riveted knee pads on front
    l2.rect(4, 24, 7, 26, 'M')
    l2.hline(4, 7, 26, 'm')


def _paladin(l1: Canvas, l2: Canvas) -> None:
    # Head: Sun Gate ivory open helm with golden central ridge
    l1.head_cap_open_face('W', 'I', 'i', 'B', face_top_y=10, face_bot_y=15)
    # Gold ridge running front brow -> top crown -> back
    l1.vline(11, 8, 9, 'K')
    l1.vline(12, 8, 9, 'G')
    l1.rect(11, 0, 12, 7, 'K')
    l1.vline(27, 8, 14, 'K')
    l1.vline(28, 8, 14, 'B')
    # Raised golden crest on Hat layer
    l1.rect(43, 0, 44, 7, 'G')
    l1.rect(43, 8, 44, 9, 'K')

    # Body: Rising sun on long ivory tabard
    l1.body_base('W', 'I', 'i', 'B')
    # Golden rising half-sun + bright doorway arch on front chest
    l1.rect(22, 22, 25, 26, 'B')
    l1.rect(23, 21, 24, 21, 'K')
    l1.rect(23, 24, 24, 26, 'W')  # white sun-gate doorway
    l1.pt(21, 23, 'K')
    l1.pt(26, 23, 'K')
    # Echo golden sun-pillar on back
    l1.rect(35, 21, 36, 29, 'B')
    l1.rect(35, 22, 36, 23, 'K')
    l1.body_belt(28, 'H', 'K', height=1)
    # Ivory & gold shoulder guards over linen arms
    l1.arm_sleeve('K', 'I', 'i', 'B', y1=29, cuff_h=2)
    l1.hline(40, 55, 21, 'B')
    # Boots: Pale ivory greaves (tall shin coverage y=25..31)
    l1.boot_base(25, 'W', 'I', 'K', 'c')
    l1.hline(0, 15, 27, 'B')
    l1.pt(5, 26, 'K')
    l1.pt(6, 26, 'K')

    # Layer 2: Divided gold knee-band cuisses
    l2.legs_base('I', 'B', 'K', 'I', 'I', 'i', waist_y0=27, leg_y1=30)
    # Divided golden knee bands on all 4 leg faces
    l2.hline(0, 15, 24, 'K')
    l2.hline(0, 15, 25, 'B')
    l2.clear_rect(23, 30, 24, 31)  # split front tabard skirt


def _classless(l1: Canvas, l2: Canvas) -> None:
    # Head: Wayfarer weathered neutral brim hat
    l1.head_top('B', 'S')
    l1.rect(0, 8, 31, 10, 'B')
    l1.hline(0, 31, 9, 'H')  # leather hatband
    l1.clear_rect(9, 10, 14, 15)
    # Wide weathered brim on Hat layer with grounded underside shadow
    l1.head_top('L', 'S', hat=True)
    l1.hline(32, 63, 9, 'H')
    l1.hline(32, 63, 10, 'S')
    l1.pt(42, 9, 'G')  # small chalk pin

    # Body: Gray-brown travel coat with stitched patch on chest & elbow
    l1.body_base('L', 'B', 'S', 'h')
    # Front coat lapel & stitched warm-tan patch on lower right front (x=24..26, y=24..26)
    l1.vline(23, 20, 31, 'S')
    l1.rect(24, 24, 26, 26, 'T')
    l1.pt(24, 24, 'G')
    l1.pt(26, 26, 'G')
    # Back yoke seam & travel collar
    l1.hline(32, 39, 22, 'S')
    l1.body_belt(28, 'H', 'm', height=1)
    # Travel sleeves with patched elbow
    l1.arm_sleeve('B', 'B', 'S', 'N', y1=28, cuff_h=1)
    l1.rect(53, 24, 54, 25, 'T')
    # Boots: Mismatched stitched-cuff boots
    l1.boot_base(26, 'H', 'h', 'T', 'c')
    l1.hline(0, 15, 27, 'B')
    l1.pt(4, 26, 'G')
    l1.pt(7, 27, 'G')

    # Layer 2: Rolled canvas legs
    l2.legs_base('B', 'H', 'm', 'N', 'N', 'n', waist_y0=27, leg_y1=29)
    # Thick rolled canvas cuffs at calf (y=28..29)
    l2.hline(0, 15, 28, 'B')
    l2.hline(0, 15, 29, 'G')


BUILDERS: Dict[str, Callable[[Canvas, Canvas], None]] = {
    'barbarian': _barbarian,
    'fighter': _fighter,
    'monk': _monk,
    'rogue': _rogue,
    'ranger': _ranger,
    'bard': _bard,
    'cleric': _cleric,
    'druid': _druid,
    'sorcerer': _sorcerer,
    'warlock': _warlock,
    'wizard': _wizard,
    'artificer': _artificer,
    'paladin': _paladin,
    'classless': _classless,
}


def render_armor_layers(spec: SC.StarterClassSpec) -> Tuple[Image.Image, Image.Image]:
    pal = build_armor_palette(spec)
    l1 = Canvas(pal)
    l2 = Canvas(pal)
    BUILDERS[spec.slug](l1, l2)
    return l1.img, l2.img


def validate_armor_layers() -> None:
    assert set(BUILDERS.keys()) == set(SC.ALL_SLUGS), 'Missing armor layer builders'
