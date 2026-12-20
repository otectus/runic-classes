"""Authoritative specification for Runic Classes' 14 class emblems and 70 unique starter items.

Single source of truth imported by:
  - tools/generate_classes.py       (StarterCatalog.java, loadouts, tags, lang, Better Combat JSONs)
  - tools/generate_starter_assets.py (115 PNGs, 87 item models, visual contact sheets & 3D armor previews)
  - tools/validate_starters.py      (--strict validation of all assets, manifests, budgets, tags & BC files)

Stdlib only. Matches Sections 3 & 4 of RUNIC_CLASSES_AUDIT_AND_PLAN.md literally.
"""

from dataclasses import dataclass
from typing import Tuple

NS = 'runicclasses'
ENCHANTABILITY = 5
TOUGHNESS = 0.0
KNOCKBACK_RESISTANCE = 0.0
BOW_ARROW_DAMAGE_SCALE = 0.80
RANGER_ARROW_COUNT = 16
MAX_STARTER_DEFENSE = 8

# Better Combat parents permitted by the specification (§4).
BC_PARENTS = {
    'axe',
    'bow_two_handed_light',
    'dagger',
    'hammer',
    'mace',
    'rapier',
    'sickle',
    'staff',
    'sword',
    'wand',
}

# Lutum / Stoneborn UI anchor colors (§3).
LUTUM_OUTLINE = '#19171D'
LUTUM_GOLD = '#F2D27A'
LUTUM_PARCHMENT = '#EAE2D0'
LUTUM_MUTED = '#B8AC94'


@dataclass(frozen=True)
class StarterClassSpec:
    slug: str
    display_name: str
    # §3 emblem
    emblem_id: str
    emblem_name: str
    body_hex: str
    shade_hex: str
    glint_hex: str
    # §4 weapon
    weapon_id: str
    weapon_name: str
    weapon_kind: str  # 'melee' or 'bow'
    damage: float     # neutral fully charged hit damage (player base 1.0)
    speed: float      # attacks per second (player base 4.0)
    weapon_uses: int
    weapon_repair: str
    bc_parent: str
    # §4 armor set
    set_id: str
    armor_ids: Tuple[str, str, str, str]          # head, chest, legs, feet
    armor_names: Tuple[str, str, str, str]        # head, chest, legs, feet
    defense: Tuple[int, int, int, int]            # H, C, L, B
    durability: Tuple[int, int, int, int]         # H, C, L, B
    armor_repair: str
    # §4 prose
    lore: str
    weapon_detail: str
    armor_details: Tuple[str, str, str, str]      # H, C, L, B

    @property
    def delta_damage(self) -> float:
        return round(self.damage - 1.0, 4)

    @property
    def delta_speed(self) -> float:
        return round(self.speed - 4.0, 4)

    @property
    def total_defense(self) -> int:
        return sum(self.defense)

    @property
    def all_gear_ids(self) -> Tuple[str, ...]:
        return (self.weapon_id,) + self.armor_ids

    @property
    def is_two_handed_bc(self) -> bool:
        return self.bc_parent in ('bow_two_handed_light', 'hammer', 'staff')


def _spec(
    slug: str,
    display_name: str,
    body_hex: str,
    shade_hex: str,
    glint_hex: str,
    weapon_id: str,
    weapon_name: str,
    weapon_kind: str,
    damage: float,
    speed: float,
    weapon_uses: int,
    weapon_repair: str,
    bc_parent: str,
    set_id: str,
    armor_names: Tuple[str, str, str, str],
    defense: Tuple[int, int, int, int],
    durability: Tuple[int, int, int, int],
    armor_repair: str,
    lore: str,
    weapon_detail: str,
    armor_details: Tuple[str, str, str, str],
) -> StarterClassSpec:
    armor_ids = (
        f'{set_id}_helmet',
        f'{set_id}_chestplate',
        f'{set_id}_leggings',
        f'{set_id}_boots',
    )
    return StarterClassSpec(
        slug=slug,
        display_name=display_name,
        emblem_id=f'emblem_{slug}',
        emblem_name=f'{display_name} Emblem',
        body_hex=body_hex,
        shade_hex=shade_hex,
        glint_hex=glint_hex,
        weapon_id=weapon_id,
        weapon_name=weapon_name,
        weapon_kind=weapon_kind,
        damage=damage,
        speed=speed,
        weapon_uses=weapon_uses,
        weapon_repair=weapon_repair,
        bc_parent=bc_parent,
        set_id=set_id,
        armor_ids=armor_ids,
        armor_names=armor_names,
        defense=defense,
        durability=durability,
        armor_repair=armor_repair,
        lore=lore,
        weapon_detail=weapon_detail,
        armor_details=armor_details,
    )


STARTERS: Tuple[StarterClassSpec, ...] = (
    _spec(
        slug='barbarian',
        display_name='Barbarian',
        body_hex='#C6553A',
        shade_hex='#6A2B27',
        glint_hex='#FFB257',
        weapon_id='cleft_hatchet',
        weapon_name='Cleft Hatchet',
        weapon_kind='melee',
        damage=5.0,
        speed=1.20,
        weapon_uses=86,
        weapon_repair='minecraft:cobblestone',
        bc_parent='axe',
        set_id='red_crag',
        armor_names=('Red Crag Browband', 'Red Crag Hidecoat', 'Red Crag Kilt', 'Red Crag Treads'),
        defense=(1, 3, 2, 1),
        durability=(47, 70, 63, 53),
        armor_repair='minecraft:leather',
        lore='The ridge keeps a tally of every winter.',
        weapon_detail='A broad stone crescent on a red rawhide haft. Close with a sprint.',
        armor_details=(
            'Boar clasps on a red browband.',
            'Torn fur over one shoulder.',
            'Wide hide tabs.',
            'Cord-bound soles.',
        ),
    ),
    _spec(
        slug='fighter',
        display_name='Fighter',
        body_hex='#92ACC7',
        shade_hex='#384860',
        glint_hex='#ECF8FF',
        weapon_id='line_sword',
        weapon_name='Line Sword',
        weapon_kind='melee',
        damage=4.5,
        speed=1.50,
        weapon_uses=96,
        weapon_repair='minecraft:cobblestone',
        bc_parent='sword',
        set_id='watch_line',
        armor_names=('Watch Line Sallet', 'Watch Line Jack', 'Watch Line Chausses', 'Watch Line Sabatons'),
        defense=(1, 3, 2, 2),
        durability=(60, 88, 80, 68),
        armor_repair='minecraft:leather',
        lore='A straight edge for the last place in the line.',
        weapon_detail='Short double edge with a square blue guard. Works with Weapon Drill.',
        armor_details=(
            'Low square visor.',
            'Three rows of blue quilting.',
            'Split skirt over knee patches.',
            'Square capped toes.',
        ),
    ),
    _spec(
        slug='monk',
        display_name='Monk',
        body_hex='#DE9235',
        shade_hex='#844734',
        glint_hex='#F8EAC0',
        weapon_id='reed_tonfa',
        weapon_name='Reed Tonfa',
        weapon_kind='melee',
        damage=3.0,
        speed=1.65,
        weapon_uses=76,
        weapon_repair='minecraft:bamboo',
        bc_parent='wand',
        set_id='still_water',
        armor_names=('Still Water Wrap', 'Still Water Mantle', 'Still Water Sashes', 'Still Water Slippers'),
        defense=(1, 2, 2, 1),
        durability=(38, 60, 55, 44),
        armor_repair='minecraft:string',
        lore='The quietest step leaves the clearest mark.',
        weapon_detail='Dark bamboo baton with a side grip and amber knot. Keep the other hand free.',
        armor_details=(
            'Stacked saffron wraps.',
            'Diagonal chest fold.',
            'Twin sash ends over loose legs.',
            'Open instep wraps.',
        ),
    ),
    _spec(
        slug='rogue',
        display_name='Rogue',
        body_hex='#8C78B8',
        shade_hex='#372850',
        glint_hex='#91E8CA',
        weapon_id='gutter_dirk',
        weapon_name='Gutter Dirk',
        weapon_kind='melee',
        damage=3.5,
        speed=1.85,
        weapon_uses=68,
        weapon_repair='minecraft:flint',
        bc_parent='dagger',
        set_id='gloam',
        armor_names=('Gloam Cowl', 'Gloam Doublet', 'Gloam Breeches', 'Gloam Footpads'),
        defense=(1, 2, 2, 1),
        durability=(40, 62, 55, 46),
        armor_repair='minecraft:leather',
        lore='Keep the buckle where the moon cannot find it.',
        weapon_detail='Narrow black flint point with an offset mint guard. Strike from behind.',
        armor_details=(
            'Angular plum cowl with open eyes.',
            'High cross-laced collar.',
            'Angled thigh pouch.',
            'Dark divided soles.',
        ),
    ),
    _spec(
        slug='ranger',
        display_name='Ranger',
        body_hex='#749D50',
        shade_hex='#334C32',
        glint_hex='#FFE19A',
        weapon_id='hazel_bow',
        weapon_name='Hazel Bow',
        weapon_kind='bow',
        damage=1.0,
        speed=4.00,
        weapon_uses=90,
        weapon_repair='minecraft:string',
        bc_parent='bow_two_handed_light',
        set_id='hedge_watch',
        armor_names=('Hedge Watch Hood', 'Hedge Watch Jerkin', 'Hedge Watch Legguards', 'Hedge Watch Gaiters'),
        defense=(1, 3, 2, 1),
        durability=(44, 72, 66, 51),
        armor_repair='minecraft:leather',
        lore='One pale feather marks the way home.',
        weapon_detail='Short recurved hazel limbs with a pale fletching notch. Uses arrows.',
        armor_details=(
            'Pointed moss hood.',
            'Pale diagonal quiver strap.',
            'Leaf-shaped thigh stitching.',
            'Tall mud-brown cuffs.',
        ),
    ),
    _spec(
        slug='bard',
        display_name='Bard',
        body_hex='#DD7894',
        shade_hex='#693343',
        glint_hex='#FFDE77',
        weapon_id='tuning_foil',
        weapon_name='Tuning Foil',
        weapon_kind='melee',
        damage=3.5,
        speed=1.65,
        weapon_uses=72,
        weapon_repair='minecraft:flint',
        bc_parent='rapier',
        set_id='waysong',
        armor_names=('Waysong Cap', 'Waysong Coat', 'Waysong Hose', 'Waysong Shoes'),
        defense=(1, 2, 2, 1),
        durability=(38, 58, 52, 42),
        armor_repair='minecraft:string',
        lore='The road remembers a tune longer than a name.',
        weapon_detail='Needle blade with a rose tuning-fork guard. Hits can build Crescendo.',
        armor_details=(
            'Lopsided rose cap with gold pin.',
            'Slashed sleeves over a fitted coat.',
            'Striped hose.',
            'Raised brass toe tabs.',
        ),
    ),
    _spec(
        slug='cleric',
        display_name='Cleric',
        body_hex='#EBD9A6',
        shade_hex='#786341',
        glint_hex='#79D8F1',
        weapon_id='vesper_mace',
        weapon_name='Vesper Mace',
        weapon_kind='melee',
        damage=4.5,
        speed=1.30,
        weapon_uses=88,
        weapon_repair='minecraft:cobblestone',
        bc_parent='mace',
        set_id='vigil',
        armor_names=('Vigil Coif', 'Vigil Surcoat', 'Vigil Skirts', 'Vigil Sandals'),
        defense=(1, 3, 2, 1),
        durability=(46, 74, 66, 54),
        armor_repair='minecraft:leather',
        lore='A small bell for the hour before dawn.',
        weapon_detail='Ivory bell-shaped stone head with a blue inset. Consecrated Weapon favors undead.',
        armor_details=(
            'Open linen coif.',
            'Bone-white vertical stole with cyan ends.',
            'Double hem.',
            'Dark sandal straps.',
        ),
    ),
    _spec(
        slug='druid',
        display_name='Druid',
        body_hex='#63B58C',
        shade_hex='#245348',
        glint_hex='#E7EE81',
        weapon_id='bramble_hook',
        weapon_name='Bramble Hook',
        weapon_kind='melee',
        damage=4.0,
        speed=1.45,
        weapon_uses=74,
        weapon_repair='minecraft:flint',
        bc_parent='sickle',
        set_id='fen_bark',
        armor_names=('Fen Bark Wreath', 'Fen Bark Smock', 'Fen Bark Legwraps', 'Fen Bark Moccasins'),
        defense=(1, 2, 2, 1),
        durability=(40, 62, 57, 45),
        armor_repair='minecraft:string',
        lore='A seed can sleep beneath a hundred footsteps.',
        weapon_detail='Inward flint hook bound in green willow. Fight on natural ground.',
        armor_details=(
            'Small forked leaf circlet.',
            'Overlapping willow scales.',
            'Reed crosswraps.',
            'Root-colored toe caps.',
        ),
    ),
    _spec(
        slug='sorcerer',
        display_name='Sorcerer',
        body_hex='#F3794D',
        shade_hex='#8D2442',
        glint_hex='#FFE8AE',
        weapon_id='cinder_rod',
        weapon_name='Cinder Rod',
        weapon_kind='melee',
        damage=3.5,
        speed=1.60,
        weapon_uses=68,
        weapon_repair='minecraft:stick',
        bc_parent='wand',
        set_id='wild_spark',
        armor_names=('Wild Spark Diadem', 'Wild Spark Vest', 'Wild Spark Trousers', 'Wild Spark Anklets'),
        defense=(1, 2, 1, 1),
        durability=(36, 56, 49, 40),
        armor_repair='minecraft:string',
        lore='A flicker is enough to start a storm.',
        weapon_detail='A charred rod ends in a red lightning fork. Physical sidearm only.',
        armor_details=(
            'Bright split brow.',
            'Asymmetric burnt-orange collar.',
            'Broken zigzag down the legs.',
            'Ember cuffs.',
        ),
    ),
    _spec(
        slug='warlock',
        display_name='Warlock',
        body_hex='#B056A6',
        shade_hex='#481F43',
        glint_hex='#DFFD73',
        weapon_id='tithe_fang',
        weapon_name='Tithe Fang',
        weapon_kind='melee',
        damage=3.5,
        speed=1.75,
        weapon_uses=71,
        weapon_repair='minecraft:flint',
        bc_parent='dagger',
        set_id='dusk_pact',
        armor_names=('Dusk Pact Veil', 'Dusk Pact Hauberk', 'Dusk Pact Bindings', 'Dusk Pact Stalkers'),
        defense=(1, 2, 2, 1),
        durability=(41, 65, 57, 47),
        armor_repair='minecraft:leather',
        lore='Every promise leaves a little wax behind.',
        weapon_detail='Hooked flint fang with a sour-green pommel. Pair with Hex once learned.',
        armor_details=(
            'Notched violet veil.',
            'Wax-sealed diagonal straps.',
            'Chain-pattern cloth strips.',
            'Narrow turned-up tips.',
        ),
    ),
    _spec(
        slug='wizard',
        display_name='Wizard',
        body_hex='#7276CE',
        shade_hex='#2F3569',
        glint_hex='#9FE7FF',
        weapon_id='margin_staff',
        weapon_name='Margin Staff',
        weapon_kind='melee',
        damage=4.0,
        speed=1.30,
        weapon_uses=70,
        weapon_repair='minecraft:stick',
        bc_parent='staff',
        set_id='inkward',
        armor_names=('Inkward Bonnet', 'Inkward Robe', 'Inkward Braies', 'Inkward Buskins'),
        defense=(1, 2, 1, 1),
        durability=(36, 56, 50, 41),
        armor_repair='minecraft:string',
        lore='The first lesson is written in the margin.',
        weapon_detail='Long ash pole with an indigo bookmark and folded cap. A physical staff.',
        armor_details=(
            'Flat folded scholar cap.',
            'Cyan page-edge trim on indigo.',
            'Twin column pleats.',
            'Ink-dark ankle folds.',
        ),
    ),
    _spec(
        slug='artificer',
        display_name='Artificer',
        body_hex='#BD7F4E',
        shade_hex='#693D34',
        glint_hex='#80E2CF',
        weapon_id='rivet_mallet',
        weapon_name='Rivet Mallet',
        weapon_kind='melee',
        damage=5.0,
        speed=1.15,
        weapon_uses=96,
        weapon_repair='minecraft:cobblestone',
        bc_parent='hammer',
        set_id='kiln_hand',
        armor_names=('Kiln Hand Goggles', 'Kiln Hand Apron', 'Kiln Hand Overalls', 'Kiln Hand Clogs'),
        defense=(1, 3, 2, 1),
        durability=(49, 76, 68, 55),
        armor_repair='minecraft:leather',
        lore='Measure twice before the metal cools.',
        weapon_detail='Squared stone mallet with a copper-colored band. Supports Spring Trap. Cannot mine.',
        armor_details=(
            'Teal goggle rims on the brow.',
            'Brown split smith apron.',
            'Tool loops on reinforced knees.',
            'Squared wooden clogs.',
        ),
    ),
    _spec(
        slug='paladin',
        display_name='Paladin',
        body_hex='#E6BA48',
        shade_hex='#73502B',
        glint_hex='#FFF9E9',
        weapon_id='vow_brand',
        weapon_name='Vow Brand',
        weapon_kind='melee',
        damage=4.5,
        speed=1.35,
        weapon_uses=92,
        weapon_repair='minecraft:cobblestone',
        bc_parent='sword',
        set_id='sun_gate',
        armor_names=('Sun Gate Helm', 'Sun Gate Tabard', 'Sun Gate Cuisses', 'Sun Gate Greaves'),
        defense=(1, 3, 2, 1),
        durability=(51, 78, 70, 58),
        armor_repair='minecraft:leather',
        lore='Stand where the light reaches the next traveler.',
        weapon_detail='Broad blunt-tipped sword with a golden arch guard. Leaves the off hand free.',
        armor_details=(
            'Ivory open helm with a gold ridge.',
            'Rising sun on a long tabard.',
            'Divided gold knee bands.',
            'Pale greaves.',
        ),
    ),
    _spec(
        slug='classless',
        display_name='Classless',
        body_hex='#ADA493',
        shade_hex='#524942',
        glint_hex='#E1E2D8',
        weapon_id='mile_club',
        weapon_name='Mile Club',
        weapon_kind='melee',
        damage=4.0,
        speed=1.30,
        weapon_uses=64,
        weapon_repair='minecraft:stick',
        bc_parent='mace',
        set_id='wayfarer',
        armor_names=('Wayfarer Hat', 'Wayfarer Coat', 'Wayfarer Leggings', 'Wayfarer Boots'),
        defense=(1, 2, 1, 1),
        durability=(33, 50, 45, 37),
        armor_repair='minecraft:string',
        lore='The next turning is yours to choose.',
        weapon_detail='Knotted walking club with a chalk notch. No class requirement.',
        armor_details=(
            'Weathered neutral brim.',
            'Gray-brown travel coat with a patch.',
            'Rolled canvas legs.',
            'Mismatched stitched cuffs.',
        ),
    ),
)

ALL = STARTERS
BY_SLUG = {s.slug: s for s in STARTERS}
ALL_SLUGS = tuple(s.slug for s in STARTERS)
ALL_EMBLEM_IDS = tuple(s.emblem_id for s in STARTERS)
ALL_WEAPON_IDS = tuple(s.weapon_id for s in STARTERS)
ALL_ARMOR_IDS = tuple(aid for s in STARTERS for aid in s.armor_ids)
ALL_GEAR_IDS = ALL_WEAPON_IDS + ALL_ARMOR_IDS
BOW_PULL_STATES = ('hazel_bow_pulling_0', 'hazel_bow_pulling_1', 'hazel_bow_pulling_2')

# Tag membership from §4 Combat inheritance and tags.
NATIVE_DRILL_WEAPONS = ('runicclasses:line_sword', 'runicclasses:vow_brand', 'runicclasses:cleft_hatchet')
NATIVE_MONK_WEAPONS = ('runicclasses:reed_tonfa',)
NATIVE_ARTIFICER_TOOLS = ('runicclasses:rivet_mallet',)
MINECRAFT_SWORDS = ('runicclasses:line_sword', 'runicclasses:vow_brand')
FORGE_BOWS = ('runicclasses:hazel_bow',)


def self_check():
    errors = []
    if len(STARTERS) != 14:
        errors.append(f'Expected 14 starters, got {len(STARTERS)}')
    if len(set(ALL_EMBLEM_IDS)) != 14:
        errors.append('Duplicate emblem IDs')
    if len(set(ALL_WEAPON_IDS)) != 14:
        errors.append('Duplicate weapon IDs')
    if len(set(ALL_ARMOR_IDS)) != 56:
        errors.append('Duplicate armor IDs')
    if len(set(ALL_GEAR_IDS + ALL_EMBLEM_IDS)) != 84:
        errors.append('Item ID collision between emblems, weapons, and armor')
    for s in STARTERS:
        if s.total_defense > MAX_STARTER_DEFENSE:
            errors.append(f'{s.slug}: defense {s.total_defense} > {MAX_STARTER_DEFENSE}')
        if s.bc_parent not in BC_PARENTS:
            errors.append(f'{s.slug}: invalid BC parent {s.bc_parent}')
        if s.slug == 'monk':
            # Must stay strictly below iron (2, 6, 5, 2) per slot for Flowing Step & Perfect Form.
            limits = (2, 6, 5, 2)
            for slot_name, d, lim in zip(('head', 'chest', 'legs', 'feet'), s.defense, limits):
                if d >= lim:
                    errors.append(f'monk/{slot_name}: defense {d} >= iron limit {lim}')
    return errors


def validate_catalog():
    errs = self_check()
    if errs:
        raise ValueError('; '.join(errs))


if __name__ == '__main__':
    errs = self_check()
    if errs:
        for e in errs:
            print('ERROR:', e)
        raise SystemExit(1)
    print(f'starter_catalog OK: {len(STARTERS)} classes, {len(ALL_EMBLEM_IDS)} emblems, '
          f'{len(ALL_WEAPON_IDS)} weapons, {len(ALL_ARMOR_IDS)} armor pieces ({len(ALL_GEAR_IDS) + len(ALL_EMBLEM_IDS)} total items)')
