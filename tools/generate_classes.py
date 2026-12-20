#!/usr/bin/env python3
"""Generate RunicClasses' class data, starter catalogs, tags, Better Combat files, lang, and docs from one source.

Usage:
    python3 tools/generate_classes.py           # write every output
    python3 tools/generate_classes.py --check   # exit 1 if any committed output differs

Sources of truth:
  - tools/generate_classes.py  (class kit stats, perk gates/magnitudes, power tiers/ICDs, perk/power icon direction)
  - tools/starter_catalog.py   (14 emblems, 70 unique starter weapons/armor, stats, Better Combat parents, lore/notes)
  - tools/equipment_catalog.py (native & legacy starter loadouts, optional extras, supplies, third-party tag members)
  - tools/class_lang.json      (English class, perk, power, UI, and command prose)

Stdlib only. Icons are separate tools (generate_icons.py imports KIT; generate_starter_assets.py imports starter_catalog).
"""

import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import equipment_catalog as EQ  # noqa: E402
import starter_catalog as SC  # noqa: E402
from dataclasses import dataclass
from typing import List, Tuple

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
MAIN = os.path.join(ROOT, 'src', 'main')
RES = os.path.join(MAIN, 'resources')
DATA = os.path.join(RES, 'data', 'runicclasses')
ASSETS = os.path.join(RES, 'assets', 'runicclasses')
JAVA_KIT = os.path.join(MAIN, 'java', 'com', 'otectus', 'runicclasses', 'data', 'ClassKit.java')
JAVA_STARTER_CATALOG = os.path.join(MAIN, 'java', 'com', 'otectus', 'runicclasses', 'item', 'starter', 'StarterCatalog.java')
JAVA_LEGACY_CATALOG = os.path.join(MAIN, 'java', 'com', 'otectus', 'runicclasses', 'equipment', 'LegacyStarterCatalog.java')
EXPECTED = os.path.join(ROOT, 'src', 'gametest', 'resources', 'runicclasses_gametest', 'expected_manifests.json')
LANG_SOURCE = os.path.join(HERE, 'class_lang.json')

NS = 'runicclasses'
START_LEVEL = 8
CAP_BONUS = 8
LADDER = [('primary', 8, True), ('secondary', 8, True), ('primary', 16, False),
          ('secondary', 16, False), ('primary', 24, False), ('secondary', 36, False)]
TIERS = ('mark', 'seal', 'crown')
VALUE_TYPES = ('PERCENT', 'AMPLIFIER', 'DURATION', 'TICKS', 'MODIFIER', 'PROBABILITY', 'BOOST')
SKILLS = ('strength', 'constitution', 'dexterity', 'endurance', 'intelligence', 'building',
          'wisdom', 'magic', 'fortune', 'tinkering')
SKILL_NAMES = {s: s.capitalize() for s in SKILLS}

CORE = [('minecraft:oak_log', 12), ('minecraft:bread', 16), ('minecraft:torch', 8), ('minecraft:string', 4)]


@dataclass
class V:
    key: str
    type: str
    value: float


@dataclass
class PerkDef:
    slug: str
    values: List[V]
    icon: Tuple[str, str, str, str]   # glyph, secondary palette, badge, badge palette


@dataclass
class PowerDef:
    slug: str
    icd_seconds: int
    icon: Tuple[str, str, str, str]


@dataclass
class ClassDef:
    id: str
    primary: str
    secondary: str
    mechanic: str
    icon_item: str
    color: str
    palette: str
    perks: List[PerkDef]
    powers: List[PowerDef]
    order: int = 0


def P(key, value):
    return V(key, 'PERCENT', value)


def A(key, value):
    return V(key, 'AMPLIFIER', value)


def D(key, seconds):
    return V(key, 'DURATION', seconds)


def T(key, value):
    return V(key, 'TICKS', value)


KIT: List[ClassDef] = [
    ClassDef('barbarian', 'strength', 'constitution', 'Fury', 'runicclasses:emblem_barbarian', '#A33A2A', 'crimson', [
        PerkDef('bloodied_resolve', [P('threshold', 50), P('bonus', 8)], ('heart_crack', 'blood', 'up', 'gold')),
        PerkDef('thick_hide', [A('health', 2)], ('chestplate', 'leather', 'plus', 'gold')),
        PerkDef('reckless_swing', [P('bonus', 12), P('knockback', 50)], ('axe', 'iron', 'arrowb', 'gold')),
        PerkDef('stubborn_renewal', [P('threshold', 30), D('duration', 6), D('cooldown', 60)], ('heart', 'nature', 'plus', 'emerald')),
        PerkDef('unstoppable', [D('duration', 5)], ('boot', 'iron', 'starb', 'gold')),
        PerkDef('titans_fury', [D('cooldown', 300), D('duration', 6)], ('crown', 'blood', 'heartb', 'crimson')),
    ], [
        PowerDef('fury_rising', 6, ('axe', 'blood', 'up', 'crimson')),
        PowerDef('blood_roar', 15, ('fang', 'blood', 'burstb', 'crimson')),
        PowerDef('unbroken', 60, ('crown', 'iron', 'shieldb', 'gold')),
    ]),

    ClassDef('fighter', 'strength', 'endurance', 'Drill', 'runicclasses:emblem_fighter', '#8C94A3', 'steel', [
        PerkDef('weapon_drill', [P('bonus', 6)], ('sword', 'iron', 'up', 'gold')),
        PerkDef('quartermaster', [P('reduction', 10)], ('chestplate', 'iron', 'shieldb', 'gold')),
        PerkDef('riposte', [D('window', 3), P('bonus', 25)], ('shield_bang', 'iron', 'arrowb', 'gold')),
        PerkDef('battle_rhythm', [P('bonus', 15)], ('dual_swords', 'iron', 'clockb', 'gold')),
        PerkDef('armor_mastery', [A('toughness', 2)], ('helmet', 'iron', 'shieldb', 'gold')),
        PerkDef('champion', [P('crit', 25)], ('crown', 'gold', 'starb', 'gold')),
    ], [
        PowerDef('measured_cut', 8, ('sword', 'iron', 'clockb', 'gold')),
        PowerDef('bulwark_call', 20, ('shield', 'iron', 'shieldb', 'gold')),
        PowerDef('last_stand', 120, ('banner', 'crimson', 'heartb', 'crimson')),
    ]),

    ClassDef('monk', 'dexterity', 'endurance', 'Breath', 'runicclasses:emblem_monk', '#D9822B', 'orange', [
        PerkDef('open_hand', [A('damage', 3), A('weapon_damage', 1)], ('fist', 'leather', 'up', 'gold')),
        PerkDef('centred_breath', [P('reduction', 30)], ('feather', 'bone', 'downb', 'gold')),
        PerkDef('flowing_step', [P('speed', 10)], ('boot', 'wood', 'arrowb', 'gold')),
        PerkDef('deflect', [P('chance', 20)], ('hand', 'iron', 'shieldb', 'gold')),
        PerkDef('flurry', [P('speed', 20)], ('fist', 'orange', 'burstb', 'gold')),
        PerkDef('stillness', [D('delay', 2)], ('hourglass', 'nature', 'heartb', 'emerald')),
    ], [
        PowerDef('opening_palm', 6, ('hand', 'orange', 'downb', 'gold')),
        PowerDef('quivering_strike', 12, ('fist', 'orange', 'burstb', 'gold')),
        PowerDef('perfect_form', 90, ('feather', 'holy', 'sparkle', 'gold')),
    ]),

    ClassDef('rogue', 'dexterity', 'fortune', 'Edgework', 'runicclasses:emblem_rogue', '#4B5263', 'shadow', [
        PerkDef('backstab', [P('bonus', 15)], ('dagger', 'iron', 'up', 'gold')),
        PerkDef('light_fingers', [A('luck', 1)], ('clover', 'emerald', 'plus', 'emerald')),
        PerkDef('evasive', [P('chance', 10)], ('smoke', 'shadow', 'arrowb', 'gold')),
        PerkDef('treasure_sense', [A('looting', 1)], ('chest', 'gold', 'coinb', 'gold')),
        PerkDef('assassinate', [P('bonus', 40)], ('mask', 'night', 'skullb', 'crimson')),
        PerkDef('lucky_strike', [P('chance', 15)], ('dice', 'gold', 'starb', 'gold')),
    ], [
        PowerDef('opening_cut', 8, ('dagger', 'crimson', 'eyeb', 'gold')),
        PowerDef('vanish', 20, ('smoke', 'night', 'moonb', 'gold')),
        PowerDef('deathmark', 45, ('skull', 'crimson', 'burstb', 'crimson')),
    ]),

    ClassDef('ranger', 'dexterity', 'wisdom', 'The Long Watch', 'runicclasses:emblem_ranger', '#4F7A3A', 'moss', [
        PerkDef('steady_draw', [P('bonus', 8)], ('bow', 'wood', 'up', 'gold')),
        PerkDef('trailwise', [P('speed', 10)], ('boot', 'nature', 'leafb', 'emerald')),
        PerkDef('quarry_brand', [D('duration', 6)], ('target', 'crimson', 'eyeb', 'gold')),
        PerkDef('field_dressing', [A('looting', 1)], ('paw', 'leather', 'coinb', 'gold')),
        PerkDef('deadeye', [P('bonus', 20)], ('arrow', 'iron', 'starb', 'gold')),
        PerkDef('warden_of_the_wild', [P('pet_bonus', 20), P('reduction', 20)], ('paw', 'nature', 'shieldb', 'emerald')),
    ], [
        PowerDef('second_arrow', 6, ('arrow', 'wood', 'arrowsb', 'gold')),
        PowerDef('pin', 15, ('arrow', 'iron', 'anchorb', 'gold')),
        PowerDef('volley_of_the_watch', 40, ('arrows3', 'wood', 'starb', 'gold')),
    ]),

    ClassDef('bard', 'intelligence', 'fortune', 'Cadence', 'runicclasses:emblem_bard', '#B25FA8', 'pink', [
        PerkDef('quick_study', [P('discount', 5)], ('book', 'wood', 'up', 'gold')),
        PerkDef('silver_tongue', [P('discount', 10)], ('coin', 'gold', 'downb', 'gold')),
        PerkDef('battle_hymn', [T('radius', 8), P('speed', 8)], ('banner', 'crimson', 'boltb', 'gold')),
        PerkDef('fortunes_chord', [A('luck', 1)], ('clover', 'emerald', 'sparkle', 'gold')),
        PerkDef('hexbreaking_hymn', [T('radius', 8), P('reduction', 30)], ('shield', 'holy', 'downb', 'gold')),
        PerkDef('crescendo', [T('radius', 8), A('heal', 2)], ('heart', 'pink', 'sparkle', 'gold')),
    ], [
        PowerDef('opening_verse', 12, ('scroll', 'pink', 'arrowb', 'gold')),
        PowerDef('dissonance', 20, ('bolt', 'pink', 'downb', 'crimson')),
        PowerDef('anthem', 90, ('banner', 'holy', 'heartb', 'crimson')),
    ]),

    ClassDef('cleric', 'wisdom', 'magic', 'Rites', 'runicclasses:emblem_cleric', '#E0C25A', 'holy', [
        PerkDef('blessed_vitality', [P('bonus', 15)], ('potion', 'holy', 'clockb', 'gold')),
        PerkDef('consecrated_weapon', [P('bonus', 15)], ('sword', 'holy', 'skullb', 'gold')),
        PerkDef('mending_touch', [P('bonus', 25)], ('flask', 'crimson', 'heartb', 'crimson')),
        PerkDef('turn_the_dead', [P('chance', 15), D('duration', 3)], ('skull', 'bone', 'no', 'gold')),
        PerkDef('sanctuary', [P('threshold', 50), D('duration', 3), D('cooldown', 10)], ('shield', 'holy', 'heartb', 'crimson')),
        PerkDef('intercession', [D('cooldown', 300), P('health', 50)], ('phoenix', 'holy', 'heartb', 'crimson')),
    ], [
        PowerDef('radiant_burst', 5, ('sun', 'holy', 'heartb', 'gold')),
        PowerDef('ward_of_light', 15, ('shield', 'holy', 'sunb', 'gold')),
        PowerDef('beacon', 60, ('torch', 'holy', 'starb', 'gold')),
    ]),

    ClassDef('druid', 'magic', 'endurance', 'The Green Covenant', 'runicclasses:emblem_druid', '#5FA03E', 'nature', [
        PerkDef('bark_skin', [A('armor', 1)], ('tree', 'darkwood', 'shieldb', 'gold')),
        PerkDef('herb_craft', [A('food', 1)], ('wheat', 'nature', 'plus', 'emerald')),
        PerkDef('thorns', [P('chance', 15), A('damage', 2)], ('thorns', 'moss', 'burstb', 'crimson')),
        PerkDef('rooted', [A('heal', 1), D('interval', 4)], ('leaf', 'darkwood', 'heartb', 'emerald')),
        PerkDef('rain_blessed', [], ('drop', 'water', 'heartb', 'emerald')),
        PerkDef('lord_of_the_grove', [D('interval', 10), T('radius', 4)], ('tree', 'nature', 'up', 'emerald')),
    ], [
        PowerDef('vine_lash', 8, ('leaf', 'moss', 'anchorb', 'emerald')),
        PowerDef('thorned_mantle', 15, ('grove_thorns', 'moss', 'burstb', 'crimson')),
        PowerDef('heart_of_the_grove', 90, ('tree', 'nature', 'heartb', 'crimson')),
    ]),

    ClassDef('sorcerer', 'magic', 'constitution', 'Wild Vein', 'runicclasses:emblem_sorcerer', '#E36C2A', 'fire', [
        PerkDef('innate_reserves', [P('bonus', 10)], ('crystal_ball', 'mana', 'up', 'gold')),
        PerkDef('hardy_vessel', [A('health', 2)], ('heart', 'fire', 'plus', 'gold')),
        PerkDef('surge', [P('chance', 10)], ('bolt', 'storm', 'sparkle', 'gold')),
        PerkDef('arcane_skin', [P('resist', 10)], ('shield', 'arcane', 'sparkle', 'amethyst')),
        PerkDef('volatile_blood', [P('threshold', 50)], ('drop', 'blood', 'up', 'crimson')),
        PerkDef('overflow', [P('heal', 5)], ('cauldron', 'fire', 'heartb', 'crimson')),
    ], [
        PowerDef('sparkvein', 6, ('bolt', 'fire', 'up', 'gold')),
        PowerDef('cascade', 15, ('drop', 'mana', 'plus', 'gold')),
        PowerDef('arcane_upwelling', 30, ('burst', 'storm', 'starb', 'gold')),
    ]),

    ClassDef('warlock', 'magic', 'fortune', 'The Bargain', 'runicclasses:emblem_warlock', '#6B3FA0', 'void', [
        PerkDef('dark_bargain', [A('food', 1)], ('drumstick', 'void', 'plus', 'gold')),
        PerkDef('night_sight', [], ('eye', 'night', 'moonb', 'gold')),
        PerkDef('hex', [D('duration', 4), D('cooldown', 8)], ('sigil', 'void', 'skullb', 'crimson')),
        PerkDef('soul_tithe', [P('chance', 15), A('xp', 3)], ('xp_orb', 'emerald', 'coinb', 'gold')),
        PerkDef('lingering_curse', [P('bonus', 30)], ('hourglass', 'void', 'clockb', 'crimson')),
        PerkDef('pact_of_the_deep', [P('threshold', 30), P('bonus', 25)], ('eldritch_eye', 'eldritch', 'up', 'crimson')),
    ], [
        PowerDef('soul_leech', 3, ('fang', 'void', 'heartb', 'crimson')),
        PowerDef('patrons_shadow', 20, ('ghost', 'night', 'eyeb', 'crimson')),
        PowerDef('the_debt_comes_due', 120, ('eldritch_eye', 'void', 'burstb', 'crimson')),
    ]),

    ClassDef('wizard', 'intelligence', 'magic', 'The Study', 'runicclasses:emblem_wizard', '#3E5FBF', 'lapis', [
        PerkDef('scholars_eye', [A('power', 1)], ('glasses', 'lapis', 'starb', 'gold')),
        PerkDef('arcane_focus', [P('bonus', 5)], ('wand', 'lapis', 'clockb', 'gold')),
        PerkDef('spell_economy', [P('reduction', 10)], ('spellbook', 'mana', 'downb', 'gold')),
        PerkDef('counter_ward', [P('resist', 15)], ('shield', 'lapis', 'sparkle', 'amethyst')),
        PerkDef('prodigy', [P('discount', 10)], ('tome', 'lapis', 'up', 'gold')),
        PerkDef('archmage', [P('bonus', 20)], ('staff', 'arcane', 'starb', 'gold')),
    ], [
        PowerDef('studied_strike', 4, ('open_book', 'lapis', 'up', 'gold')),
        PowerDef('recitation', 20, ('scroll', 'lapis', 'clockb', 'gold')),
        PowerDef('grand_working', 60, ('staff', 'arcane', 'starb', 'gold')),
    ]),

    ClassDef('artificer', 'intelligence', 'tinkering', 'Infusions', 'runicclasses:emblem_artificer', '#C8713F', 'copper', [
        PerkDef('field_notes', [P('bonus', 5)], ('quill', 'wood', 'up', 'emerald')),
        PerkDef('tinkers_eye', [P('bonus', 10)], ('anvil', 'iron', 'plus', 'gold')),
        PerkDef('steady_hands', [P('bonus', 10)], ('hand', 'copper', 'coinb', 'gold')),
        PerkDef('keen_edge', [P('bonus', 5)], ('hammer', 'iron', 'up', 'gold')),
        PerkDef('overclock', [P('bonus', 10)], ('gear', 'copper', 'boltb', 'gold')),
        PerkDef('master_infuser', [P('chance', 10)], ('rune_stone', 'amethyst', 'sparkle', 'gold')),
    ], [
        PowerDef('spring_trap', 6, ('trap', 'iron', 'up', 'gold')),
        PowerDef('field_repair', 60, ('wrench', 'iron', 'plus', 'gold')),
        PowerDef('arc_capacitor', 20, ('redstone_torch', 'storm', 'boltb', 'gold')),
    ]),

    ClassDef('paladin', 'constitution', 'wisdom', 'The Oath', 'runicclasses:emblem_paladin', '#F0D27A', 'gold', [
        PerkDef('devout_bulwark', [A('armor', 1)], ('shield', 'holy', 'plus', 'gold')),
        PerkDef('laying_of_hands', [A('heal', 4), D('cooldown', 60)], ('hand', 'holy', 'heartb', 'crimson')),
        PerkDef('valiant_presence', [T('radius', 6), A('armor', 1)], ('banner', 'gold', 'shieldb', 'gold')),
        PerkDef('smite', [P('bonus', 20)], ('warhammer', 'holy', 'sunb', 'gold')),
        PerkDef('bulwark', [A('heal', 1), D('cooldown', 3)], ('round_shield', 'gold', 'heartb', 'crimson')),
        PerkDef('oathkeeper', [D('cooldown', 300), T('radius', 8), P('health', 20)], ('phoenix', 'gold', 'heartb', 'crimson')),
    ], [
        PowerDef('righteous_blow', 8, ('warhammer', 'gold', 'up', 'gold')),
        PowerDef('aegis', 20, ('tower', 'holy', 'shieldb', 'gold')),
        PowerDef('avatar_of_the_oath', 120, ('sun', 'holy', 'heartb', 'crimson')),
    ]),
]
for _i, _c in enumerate(KIT, start=1):
    _c.order = _i

CLASSLESS = dict(id='classless', icon_item='runicclasses:emblem_classless', color='#BFA46A', order=len(KIT) + 1)


def perk_path(c, p):
    return 'cls_%s_%s' % (c.id, p.slug)


def power_path(c, p):
    return 'cls_%s_%s' % (c.id, p.slug)


def check_kit():
    errors = []
    seen = set()
    for c in KIT:
        if c.primary not in SKILLS or c.secondary not in SKILLS or c.primary == c.secondary:
            errors.append('%s: stats must be two distinct Runic Skills Aptitudes' % c.id)
        if 'building' in (c.primary, c.secondary):
            errors.append('%s: Building stays unassigned' % c.id)
        if len(c.perks) != 6:
            errors.append('%s: exactly six perks, got %d' % (c.id, len(c.perks)))
        if len(c.powers) != 3:
            errors.append('%s: exactly three powers, got %d' % (c.id, len(c.powers)))
        for p in c.perks:
            path = perk_path(c, p)
            if path in seen:
                errors.append('duplicate id ' + path)
            seen.add(path)
            for v in p.values:
                if v.type not in VALUE_TYPES:
                    errors.append('%s: bad value type %s' % (path, v.type))
        for p in c.powers:
            path = power_path(c, p)
            if path in seen:
                errors.append('duplicate id ' + path)
            seen.add(path)
    ids = [c.id for c in KIT] + ['classless']
    if [s.slug for s in SC.ALL] != ids:
        errors.append('starter_catalog.ALL order/members must match KIT + classless')
    SC.validate_catalog()
    if sorted(EQ.LOADOUTS) != sorted(ids) or sorted(EQ.LEGACY_LOADOUTS) != sorted(ids):
        errors.append('equipment_catalog LOADOUTS and LEGACY_LOADOUTS must cover all 14 choices')
    else:
        docs = {cid: EQ.loadout_json(cid, EQ.LOADOUTS[cid]) for cid in ids}
        errors.extend(EQ.check(docs, {cid: EQ.LOADOUTS[cid]['supplies'] for cid in ids}, CORE))
        legacy_docs = {cid: EQ.loadout_json(cid, EQ.LEGACY_LOADOUTS[cid]) for cid in ids}
        errors.extend(EQ.check(legacy_docs, {cid: EQ.LEGACY_LOADOUTS[cid]['supplies'] for cid in ids}, CORE))
    if errors:
        for e in errors:
            print('ERROR ' + e)
        sys.exit(1)


def read_lang_source():
    with open(LANG_SOURCE, encoding='utf-8') as f:
        return json.load(f)


def item_entry(item, count):
    entry = {'type': 'minecraft:item', 'name': item}
    if count != 1:
        entry['functions'] = [{'function': 'minecraft:set_count', 'count': count}]
    return entry


def gift_table(name, supplies):
    pools = [{'rolls': 1, 'entries': [item_entry(i, n)]} for i, n in CORE + supplies]
    pools.append({
        'name': 'class_equipment',
        'rolls': 1,
        'bonus_rolls': 0,
        'entries': [{'type': '%s:class_equipment' % NS, 'class': '%s:%s' % (NS, name)}],
    })
    return {
        'type': 'minecraft:gift',
        'random_sequence': '%s:bags/%s' % (NS, name),
        'pools': pools,
    }


def bag_type(name, color):
    return {
        'group': NS,
        'displayName': {'translate': 'bag.%s.%s_kit' % (NS, name)},
        'lootTable': '%s:bags/%s' % (NS, name),
        'rarity': 'common',
        'bagColor': color,
        'bagOverlayColor': '#2E2A22',
        'bagStringColor': '#6B4A2B',
        'visible': True,
        'dropsFromGroups': [],
    }


def fmt_number(v):
    return int(v) if float(v).is_integer() else v


def build_outputs():
    lang_src = read_lang_source()
    out = {}

    def put_json(rel, obj):
        out[rel] = json.dumps(obj, indent=2, ensure_ascii=False) + '\n'

    rel_res = os.path.relpath(RES, ROOT)
    rel_data = os.path.relpath(DATA, ROOT)
    rel_assets = os.path.relpath(ASSETS, ROOT)
    lang = {}
    texts = lang_src['classes']

    # Origin layer
    put_json(os.path.join(rel_data, 'origin_layers', 'class.json'), {
        'replace': True,
        'order': 20,
        'enabled': True,
        'origins': ['%s:%s' % (NS, c.id) for c in KIT] + ['%s:classless' % NS],
        'name': 'layer.%s.class.name' % NS,
        'missing_origin': {
            'name': 'layer.%s.class.missing_origin.name' % NS,
            'description': 'layer.%s.class.missing_origin.description' % NS,
        },
        'gui_title': {
            'choose_origin': 'layer.%s.class.choose' % NS,
            'view_origin': 'layer.%s.class.view' % NS,
        },
        'allow_random': False,
        'auto_choose': False,
    })

    for c in KIT:
        cid = '%s:%s' % (NS, c.id)
        name = texts[c.id]['name']
        perks = []
        for (gate, level, starting), p in zip(LADDER, c.perks):
            entry = {'id': '%s:%s' % (NS, perk_path(c, p)), 'gate': gate, 'level': level}
            if starting:
                entry['starting'] = True
            if p.values:
                entry['values'] = {v.key: fmt_number(v.value) for v in p.values}
            perks.append(entry)
        put_json(os.path.join(rel_data, 'classes', c.id + '.json'), {
            'id': cid,
            'origin': cid,
            'icon': {'item': c.icon_item},
            'color': c.color,
            'stats': {'primary': 'runicskills:' + c.primary, 'secondary': 'runicskills:' + c.secondary},
            'start_level': START_LEVEL,
            'cap_bonus': CAP_BONUS,
            'perks': perks,
            'powers': {t: '%s:%s' % (NS, power_path(c, p)) for t, p in zip(TIERS, c.powers)},
            'starter_bag': {'loot_table': '%s:bags/%s' % (NS, c.id), 'bag_type': '%s:%s_kit' % (NS, c.id)},
        })
        displays = ['%s:display_%s_%d' % (NS, c.id, n) for n in (1, 2, 3)]
        put_json(os.path.join(rel_data, 'origins', c.id + '.json'), {
            'icon': {'item': c.icon_item},
            'order': c.order,
            'impact': 0,
            'name': 'origin.%s.%s.name' % (NS, c.id),
            'description': 'origin.%s.%s.description' % (NS, c.id),
            'powers': displays,
        })
        for n in (1, 2, 3):
            put_json(os.path.join(rel_data, 'powers', 'display_%s_%d.json' % (c.id, n)), {
                'type': 'apoli:simple',
                'name': 'power.%s.display_%s_%d.name' % (NS, c.id, n),
                'description': 'power.%s.display_%s_%d.description' % (NS, c.id, n),
            })
        put_json(os.path.join(rel_data, 'loot_tables', 'bags', c.id + '.json'),
                 gift_table(c.id, EQ.LOADOUTS[c.id]['supplies']))
        put_json(os.path.join(rel_data, 'treasurebags_types', c.id + '_kit.json'), bag_type(c.id, c.color))

        prim, sec = SKILL_NAMES[c.primary], SKILL_NAMES[c.secondary]
        lang['origin.%s.%s.name' % (NS, c.id)] = name
        lang['origin.%s.%s.description' % (NS, c.id)] = texts[c.id]['lore']
        lang['school.%s.%s' % (NS, c.id)] = name
        lang['power.%s.display_%s_1.name' % (NS, c.id)] = 'Aptitudes & Starter Kit'
        lang['power.%s.display_%s_1.description' % (NS, c.id)] = (
            '%s and %s start at level %d (cap +%d); %s unlocks class Powers.\nStarter kit: %s'
            % (prim, sec, START_LEVEL, CAP_BONUS, prim, texts[c.id]['starter']))
        lang['power.%s.display_%s_2.name' % (NS, c.id)] = 'Class Perks'
        lang['power.%s.display_%s_2.description' % (NS, c.id)] = texts[c.id]['perks_summary']
        lang['power.%s.display_%s_3.name' % (NS, c.id)] = 'Class Powers'
        lang['power.%s.display_%s_3.description' % (NS, c.id)] = (
            'Unlocked through %s (or native class rank):\n%s'
            % (prim, texts[c.id]['powers_summary']))
        for p in c.perks:
            path = perk_path(c, p)
            pname, pdesc = lang_src['perks'][path]
            if pdesc.count('%s') != len(p.values):
                sys.exit('ERROR %s: description has %d placeholders for %d values'
                         % (path, pdesc.count('%s'), len(p.values)))
            lang['perk.%s.%s' % (NS, path)] = pname
            lang['perk.%s.%s.description' % (NS, path)] = pdesc
        for p in c.powers:
            path = power_path(c, p)
            pname, pdesc = lang_src['powers'][path]
            lang['power.%s.%s' % (NS, path)] = pname
            lang['power.%s.%s.description' % (NS, path)] = pdesc

    # Classless
    cl = CLASSLESS
    put_json(os.path.join(rel_data, 'classes', 'classless.json'), {
        'id': '%s:classless' % NS,
        'origin': '%s:classless' % NS,
        'icon': {'item': cl['icon_item']},
        'color': cl['color'],
        'starter_bag': {'loot_table': '%s:bags/classless' % NS, 'bag_type': '%s:classless_kit' % NS},
    })
    put_json(os.path.join(rel_data, 'origins', 'classless.json'), {
        'icon': {'item': cl['icon_item']},
        'order': cl['order'],
        'impact': 0,
        'name': 'origin.%s.classless.name' % NS,
        'description': 'origin.%s.classless.description' % NS,
        'powers': ['%s:display_classless_1' % NS],
    })
    put_json(os.path.join(rel_data, 'powers', 'display_classless_1.json'), {
        'type': 'apoli:simple',
        'name': 'power.%s.display_classless_1.name' % NS,
        'description': 'power.%s.display_classless_1.description' % NS,
    })
    put_json(os.path.join(rel_data, 'loot_tables', 'bags', 'classless.json'),
             gift_table('classless', EQ.LOADOUTS['classless']['supplies']))
    put_json(os.path.join(rel_data, 'treasurebags_types', 'classless_kit.json'), bag_type('classless', cl['color']))
    lang['origin.%s.classless.name' % NS] = texts['classless']['name']
    lang['origin.%s.classless.description' % NS] = texts['classless']['lore']
    lang['power.%s.display_classless_1.name' % NS] = 'No Class Grants'
    lang['power.%s.display_classless_1.description' % NS] = (
        'No starting Aptitude levels, cap bonuses, class Perks, or class Powers.\n'
        'If enabled on the server, accepting the Wayfarer kit uses your one starter grant; '
        'when disabled, your first real class later still receives its starter kit.')

    # Starter emblem, weapon, armor item names & tooltips (§3 & §4)
    for sp in SC.ALL:
        lang['item.%s.%s' % (NS, sp.emblem_id)] = sp.emblem_name
        lang['item.%s.%s' % (NS, sp.weapon_id)] = sp.weapon_name
        lang['tooltip.%s.%s.lore' % (NS, sp.slug)] = sp.lore
        lang['tooltip.%s.%s.detail' % (NS, sp.weapon_id)] = sp.weapon_detail
        for aid, aname, adetail in zip(sp.armor_ids, sp.armor_names, sp.armor_details):
            lang['item.%s.%s' % (NS, aid)] = aname
            lang['tooltip.%s.%s.detail' % (NS, aid)] = adetail

    # Better Combat 14 weapon_attributes JSONs (§4)
    for sp in SC.ALL:
        put_json(os.path.join(rel_data, 'weapon_attributes', sp.weapon_id + '.json'), {
            'parent': 'bettercombat:' + sp.bc_parent,
        })

    # Starter loadouts & expected manifests (native + legacy)
    stats_of = {c.id: (c.primary, c.secondary) for c in KIT}
    stats_of['classless'] = ()
    manifests = {p: {} for p in EQ.PROFILES}
    legacy_manifests = {p: {} for p in EQ.LEGACY_PROFILES}
    focus_manifests = {p: {} for p in EQ.MAGIC_PROFILES}
    instrument_manifests = {p: {} for p in EQ.INSTRUMENT_PROFILES}
    for cid in [c.id for c in KIT] + ['classless']:
        doc = EQ.loadout_json(cid, EQ.LOADOUTS[cid])
        put_json(os.path.join(rel_data, 'starter_loadouts', cid + '.json'), doc)
        for profile, namespaces in EQ.PROFILES.items():
            manifests[profile][cid] = EQ.expected(doc, namespaces, stats_of[cid],
                                                  roles=set(EQ.ROLES) - {'spell_focus'},
                                                  exclude_slot_ids={'instrument'})
        leg_doc = EQ.loadout_json(cid, EQ.LEGACY_LOADOUTS[cid])
        for profile, namespaces in EQ.LEGACY_PROFILES.items():
            legacy_manifests[profile][cid] = EQ.expected(leg_doc, namespaces, stats_of[cid],
                                                         roles=set(EQ.ROLES) - {'spell_focus'},
                                                         exclude_slot_ids={'instrument'})
        for profile, namespaces in EQ.MAGIC_PROFILES.items():
            focus_manifests[profile][cid] = EQ.expected(doc, namespaces, stats_of[cid], roles={'spell_focus'})
        for profile, namespaces in EQ.INSTRUMENT_PROFILES.items():
            instrument_manifests[profile][cid] = EQ.expected(doc, namespaces, stats_of[cid],
                                                             slot_ids={'instrument'})
    put_json(os.path.relpath(EXPECTED, ROOT), {
        '_comment': 'GENERATED by tools/generate_classes.py from starter_catalog.py and equipment_catalog.py.',
        'stats': {cid: list(st) for cid, st in stats_of.items()},
        'core': [[i, n] for i, n in CORE],
        'gates': {item: info.get('gate', {}) for item, info in sorted(EQ.ITEMS.items())},
        'supplies': {cid: [[i, n] for i, n in EQ.LOADOUTS[cid]['supplies']] for cid in stats_of},
        'manifests': manifests,
        'legacy_manifests': legacy_manifests,
        'focus_manifests': focus_manifests,
        'instrument_manifests': instrument_manifests,
    })

    # Owned tags (all replace:false, full runicclasses: namespace on every member)
    tag_dir = os.path.join(rel_data, 'tags', 'items')
    starter_weapons = ['%s:%s' % (NS, sp.weapon_id) for sp in SC.ALL]
    starter_armor = ['%s:%s' % (NS, aid) for sp in SC.ALL for aid in sp.armor_ids]
    all_gear_literal = starter_weapons + starter_armor

    put_json(os.path.join(tag_dir, 'starter_weapons.json'), {'replace': False, 'values': starter_weapons})
    put_json(os.path.join(tag_dir, 'starter_armor.json'), {'replace': False, 'values': starter_armor})
    put_json(os.path.join(tag_dir, 'starter_gear.json'), {'replace': False, 'values': [
        '#runicclasses:starter_weapons',
        '#runicclasses:starter_armor',
    ]})
    put_json(os.path.join(tag_dir, 'drill_weapons.json'), {'replace': False, 'values': [
        '#minecraft:swords', '#minecraft:axes',
        {'id': '#forge:tools/spears', 'required': False},
        {'id': '#spartanweaponry:spears', 'required': False},
    ] + [{'id': i, 'required': False} for i in EQ.DRILL_EXTRA] + list(EQ.NATIVE_DRILL_WEAPONS)})
    put_json(os.path.join(tag_dir, 'monk_weapons.json'), {'replace': False, 'values':
             [{'id': i, 'required': False} for i in EQ.MONK_WEAPONS] + list(EQ.NATIVE_MONK_WEAPONS)})
    put_json(os.path.join(tag_dir, 'artificer_tools.json'), {'replace': False, 'values':
             [{'id': i, 'required': False} for i in EQ.ARTIFICER_TOOLS] + list(EQ.NATIVE_ARTIFICER_TOOLS)})

    # Vanilla / Forge / Runic Skills tags (§4)
    put_json(os.path.join(rel_res, 'data', 'minecraft', 'tags', 'items', 'swords.json'), {
        'replace': False,
        'values': ['runicclasses:line_sword', 'runicclasses:vow_brand'],
    })
    put_json(os.path.join(rel_res, 'data', 'forge', 'tags', 'items', 'tools', 'bows.json'), {
        'replace': False,
        'values': ['runicclasses:hazel_bow'],
    })
    for idx, forge_slot in enumerate(('helmets', 'chestplates', 'leggings', 'boots')):
        put_json(os.path.join(rel_res, 'data', 'forge', 'tags', 'items', 'armors', forge_slot + '.json'), {
            'replace': False,
            'values': ['%s:%s' % (NS, sp.armor_ids[idx]) for sp in SC.ALL],
        })
    put_json(os.path.join(rel_res, 'data', 'runicskills', 'tags', 'items', 'auto_gate', 'excluded.json'), {
        'replace': False,
        'values': all_gear_literal,
    })

    # Legacy Epic Knights stone weapon gate rules (preserved for LEGACY mode)
    put_json(os.path.join(rel_data, 'runicskills', 'gates', 'starter_stone_weapons.json'), {
        'schema_version': 1,
        'requires_mods': [EQ.NS_EPIC],
        'rules': [
            {
                'id': 'runicclasses:starter_' + item.split(':', 1)[1],
                'target': {'kind': 'item', 'id': item},
                'actions': ['equip', 'use', 'attack', 'craft', 'take', 'mine'],
                'result': {'type': 'allow'},
            }
            for item in EQ.STARTER_STONE_WEAPONS
        ],
    })

    lang.update(lang_src['misc'])
    put_json(os.path.join(rel_assets, 'lang', 'en_us.json'), dict(sorted(lang.items())))

    out[os.path.relpath(JAVA_KIT, ROOT)] = java_kit()
    out[os.path.relpath(JAVA_STARTER_CATALOG, ROOT)] = java_starter_catalog()
    out[os.path.relpath(JAVA_LEGACY_CATALOG, ROOT)] = java_legacy_catalog()
    out[os.path.join('docs', 'classes.md')] = classes_doc(texts, manifests, focus_manifests, instrument_manifests)
    return out


def java_starter_catalog():
    lines = [
        '// GENERATED by tools/generate_classes.py from tools/starter_catalog.py; do not edit by hand.',
        'package com.otectus.runicclasses.item.starter;',
        '',
        'import net.minecraft.resources.ResourceLocation;',
        '',
        'import javax.annotation.Nullable;',
        'import java.util.Collections;',
        'import java.util.LinkedHashMap;',
        'import java.util.LinkedHashSet;',
        'import java.util.List;',
        'import java.util.Map;',
        'import java.util.Set;',
        '',
        '/**',
        ' * Authoritative immutable catalog of all 14 class emblems and 70 unique starter weapons/armor pieces.',
        ' */',
        'public final class StarterCatalog {',
        '',
        '    private StarterCatalog() {}',
        '',
        '    public static final List<StarterSpec> ALL = List.of(',
    ]
    spec_lines = []
    for sp in SC.ALL:
        wr_ns, wr_p = sp.weapon_repair.split(':', 1)
        ar_ns, ar_p = sp.armor_repair.split(':', 1)
        spec_lines.append(
            '            new StarterSpec("%s", "%s", "%s", %s, %.2fD, %.2fD, %d, new ResourceLocation("%s", "%s"), "%s", %s, '
            '"%s", "%s", "%s", "%s", "%s", %d, %d, %d, %d, %d, %d, %d, %d, new ResourceLocation("%s", "%s"))' % (
                sp.slug, sp.emblem_id, sp.weapon_id,
                'true' if sp.weapon_kind == 'bow' else 'false',
                sp.damage, sp.speed, sp.weapon_uses, wr_ns, wr_p, sp.bc_parent,
                'true' if sp.is_two_handed_bc else 'false',
                sp.set_id, sp.armor_ids[0], sp.armor_ids[1], sp.armor_ids[2], sp.armor_ids[3],
                sp.defense[0], sp.defense[1], sp.defense[2], sp.defense[3],
                sp.durability[0], sp.durability[1], sp.durability[2], sp.durability[3],
                ar_ns, ar_p,
            )
        )
    lines.append(',\n'.join(spec_lines))
    lines.extend([
        '    );',
        '',
        '    public static final Map<ResourceLocation, StarterSpec> BY_CLASS;',
        '    public static final Map<String, StarterSpec> BY_SLUG;',
        '    public static final Set<ResourceLocation> ALL_EMBLEM_IDS;',
        '    public static final Set<ResourceLocation> ALL_WEAPON_IDS;',
        '    public static final Set<ResourceLocation> ALL_ARMOR_IDS;',
        '    public static final Set<ResourceLocation> ALL_GEAR_IDS;',
        '',
        '    static {',
        '        Map<ResourceLocation, StarterSpec> byClass = new LinkedHashMap<>();',
        '        Map<String, StarterSpec> bySlug = new LinkedHashMap<>();',
        '        Set<ResourceLocation> emblems = new LinkedHashSet<>();',
        '        Set<ResourceLocation> weapons = new LinkedHashSet<>();',
        '        Set<ResourceLocation> armor = new LinkedHashSet<>();',
        '        Set<ResourceLocation> gear = new LinkedHashSet<>();',
        '        for (StarterSpec spec : ALL) {',
        '            if (byClass.put(spec.classId(), spec) != null) {',
        '                throw new IllegalStateException("Duplicate starter class: " + spec.classId());',
        '            }',
        '            bySlug.put(spec.slug(), spec);',
        '            if (!emblems.add(spec.emblemId())) {',
        '                throw new IllegalStateException("Duplicate emblem id: " + spec.emblemId());',
        '            }',
        '            if (!weapons.add(spec.weaponId()) || !gear.add(spec.weaponId())) {',
        '                throw new IllegalStateException("Duplicate weapon id: " + spec.weaponId());',
        '            }',
        '            for (ResourceLocation aid : spec.armorIds()) {',
        '                if (!armor.add(aid) || !gear.add(aid)) {',
        '                    throw new IllegalStateException("Duplicate armor id: " + aid);',
        '                }',
        '            }',
        '        }',
        '        BY_CLASS = Collections.unmodifiableMap(byClass);',
        '        BY_SLUG = Collections.unmodifiableMap(bySlug);',
        '        ALL_EMBLEM_IDS = Collections.unmodifiableSet(emblems);',
        '        ALL_WEAPON_IDS = Collections.unmodifiableSet(weapons);',
        '        ALL_ARMOR_IDS = Collections.unmodifiableSet(armor);',
        '        ALL_GEAR_IDS = Collections.unmodifiableSet(gear);',
        '    }',
        '',
        '    @Nullable',
        '    public static StarterSpec byClass(@Nullable ResourceLocation classId) {',
        '        return classId == null ? null : BY_CLASS.get(classId);',
        '    }',
        '',
        '    @Nullable',
        '    public static StarterSpec bySlug(@Nullable String slug) {',
        '        return slug == null ? null : BY_SLUG.get(slug);',
        '    }',
        '',
        '    public static boolean isStarterGear(@Nullable ResourceLocation id) {',
        '        return id != null && ALL_GEAR_IDS.contains(id);',
        '    }',
        '',
        '    public static boolean isStarterWeapon(@Nullable ResourceLocation id) {',
        '        return id != null && ALL_WEAPON_IDS.contains(id);',
        '    }',
        '',
        '    public static boolean isStarterArmor(@Nullable ResourceLocation id) {',
        '        return id != null && ALL_ARMOR_IDS.contains(id);',
        '    }',
        '',
        '    public static boolean isEmblem(@Nullable ResourceLocation id) {',
        '        return id != null && ALL_EMBLEM_IDS.contains(id);',
        '    }',
        '}',
    ])
    return '\n'.join(lines) + '\n'


def _java_str(s):
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'


def java_legacy_catalog():
    lines = [
        '// GENERATED by tools/generate_classes.py from tools/equipment_catalog.py; do not edit by hand.',
        'package com.otectus.runicclasses.equipment;',
        '',
        'import com.google.gson.JsonParser;',
        'import com.otectus.runicclasses.data.ClassIds;',
        'import net.minecraft.resources.ResourceLocation;',
        '',
        'import javax.annotation.Nullable;',
        'import java.util.Collections;',
        'import java.util.LinkedHashMap;',
        'import java.util.Map;',
        '',
        '/**',
        ' * Preserves the original schema-1 Epic Knights / Addon / Japanese Armory starter loadout definitions',
        ' * strictly for the explicit {@code starterEquipment.deliveryMode=LEGACY} operator opt-in and optional',
        ' * Fighter/Paladin legacy shield candidates (§4).',
        ' */',
        'public final class LegacyStarterCatalog {',
        '',
        '    private LegacyStarterCatalog() {}',
        '',
        '    public static final Map<ResourceLocation, String> LEGACY_JSON;',
        '    public static final Map<ResourceLocation, ResourceLocation> OPTIONAL_SHIELDS;',
        '    private static volatile Map<ResourceLocation, LoadoutDefinition> parsedCache;',
        '',
        '    static {',
        '        Map<ResourceLocation, String> json = new LinkedHashMap<>();',
    ]
    for sp in SC.ALL:
        doc = EQ.loadout_json(sp.slug, EQ.LEGACY_LOADOUTS[sp.slug])
        compact = json.dumps(doc, separators=(',', ':'), ensure_ascii=False)
        lines.append('        json.put(ClassIds.id(%s), %s);' % (_java_str(sp.slug), _java_str(compact)))
    lines.append('        LEGACY_JSON = Collections.unmodifiableMap(json);')
    lines.append('        Map<ResourceLocation, ResourceLocation> shields = new LinkedHashMap<>();')
    for slug, shield_id in sorted(EQ.OPTIONAL_LEGACY_SHIELDS.items()):
        ns, p = shield_id.split(':', 1)
        lines.append('        shields.put(ClassIds.id(%s), new ResourceLocation(%s, %s));' % (
            _java_str(slug), _java_str(ns), _java_str(p)))
    lines.extend([
        '        OPTIONAL_SHIELDS = Collections.unmodifiableMap(shields);',
        '    }',
        '',
        '    @Nullable',
        '    public static LoadoutDefinition loadoutFor(@Nullable ResourceLocation classId) {',
        '        if (classId == null) return null;',
        '        return parsed().get(classId);',
        '    }',
        '',
        '    @Nullable',
        '    public static ResourceLocation optionalShieldFor(@Nullable ResourceLocation classId) {',
        '        return classId == null ? null : OPTIONAL_SHIELDS.get(classId);',
        '    }',
        '',
        '    public static Map<ResourceLocation, LoadoutDefinition> parsed() {',
        '        Map<ResourceLocation, LoadoutDefinition> cached = parsedCache;',
        '        if (cached != null) return cached;',
        '        Map<ResourceLocation, LoadoutDefinition> built = new LinkedHashMap<>();',
        '        for (Map.Entry<ResourceLocation, String> entry : LEGACY_JSON.entrySet()) {',
        '            LoadoutDefinition def = LoadoutParser.parse(entry.getKey(), JsonParser.parseString(entry.getValue()));',
        '            if (def != null) built.put(entry.getKey(), def);',
        '        }',
        '        Map<ResourceLocation, LoadoutDefinition> immutable = Collections.unmodifiableMap(built);',
        '        parsedCache = immutable;',
        '        return immutable;',
        '    }',
        '}',
    ])
    return '\n'.join(lines) + '\n'


def classes_doc(texts, manifests, focus_manifests, instrument_manifests):
    lines = ['<!-- GENERATED by tools/generate_classes.py from tools/class_lang.json and tools/starter_catalog.py; edit those sources. -->', '',
             '# Runic Classes', '',
             'Class overviews, Perks, Powers, and unique starter equipment as they ship in the class selection screen.', '']
    for c in KIT:
        entry = texts[c.id]
        prim, sec = SKILL_NAMES[c.primary], SKILL_NAMES[c.secondary]
        lines.append('## ' + entry['name'])
        lines.append('')
        lines.append(entry['lore'])
        lines.append('')
        lines.append('- **Aptitudes:** %s and %s start at level %d (cap +%d); %s unlocks class Powers.'
                     % (prim, sec, START_LEVEL, CAP_BONUS, prim))
        lines.append('- **Starter kit:** ' + entry['starter'])
        for line in entry['perks_summary'].split('\n'):
            lines.append('- ' + line)
        for line in entry['powers_summary'].split('\n'):
            lines.append('- ' + line.lstrip('- '))
        lines.append('')
    cl_entry = texts['classless']
    lines.append('## ' + cl_entry['name'])
    lines.append('')
    lines.append(cl_entry['lore'])
    lines.append('')
    lines.extend(equipment_doc(texts, manifests, focus_manifests, instrument_manifests))
    return '\n'.join(lines)


def _item_name(item):
    return '`%s`' % item


def equipment_doc(texts, manifests, focus_manifests, instrument_manifests):
    out = ['## Starter equipment', '',
           'Generated from `tools/starter_catalog.py` and `tools/equipment_catalog.py`. Every class receives its own '
           'unique early-game weapon and coordinated four-piece armor set directly upon confirmation, plus optional '
           'provisions and pack supplies (`oak_log x12`, `bread x16`, `torch x8`, `string x4`, and class supplies). '
           'See [`equipment.md`](equipment.md) for delivery, repair, and migration rules.', '']
    for sp in SC.ALL:
        cid = sp.slug
        spec = EQ.LOADOUTS[cid]
        doc = EQ.loadout_json(cid, spec)
        out.append('### ' + texts[cid]['name'])
        out.append('')
        out.append('Weapon: **%s** (`runicclasses:%s`, %s damage, %.2f/s, %d uses, repair `%s`, Better Combat `%s`). '
                   'Armor set: **%s** (defense %d/%d/%d/%d = %d total, durability %d/%d/%d/%d, repair `%s`).%s' % (
                       sp.weapon_name, sp.weapon_id,
                       'bow x0.80' if sp.weapon_kind == 'bow' else '%.1f' % sp.damage,
                       sp.speed, sp.weapon_uses, sp.weapon_repair, sp.bc_parent,
                       sp.set_id, sp.defense[0], sp.defense[1], sp.defense[2], sp.defense[3], sp.total_defense,
                       sp.durability[0], sp.durability[1], sp.durability[2], sp.durability[3], sp.armor_repair,
                       ' Light armor required for Monk mobility.' if spec.get('constraints') else ''))
        out.append('')
        out.append('| Slot | Candidates | Fresh (full stack) |')
        out.append('|---|---|---|')
        fresh = {(r['bundle'], r['slot']): r for r in manifests['full'][cid]
                 + focus_manifests['irons_ars'][cid] + instrument_manifests['genshin_immersive'][cid]}
        for bundle, s in EQ.all_slots(doc):
            label = ('%s / %s' % (bundle, s['id'])) if bundle else s['id']
            if s['role'] == 'intentionally_empty':
                out.append('| %s | (bare by design) | - |' % label)
                continue
            names = []
            for cand in s['candidates']:
                names.append('bare hands' if cand.get('empty') else _item_name(cand['item'])
                             + (' with `%s`' % cand['nbt'] if cand.get('nbt') else ''))
            count = ' x%d' % s['count'] if s['count'] != 1 else ''
            row = fresh[(bundle, s['id'])]
            got = {'selected': lambda r: _item_name(r['item']), 'bare_hands': lambda r: 'bare hands',
                   'unresolved': lambda r: 'none (%s)' % ('reported' if r.get('required') else 'optional'),
                   'suppressed': lambda r: 'none (bundle suppressed)'}[row['outcome']](row)
            out.append('| %s%s%s | %s | %s |' % (label, count, '' if s['required'] else ' (optional)',
                                                  ' -> '.join(names), got))
        supplies = ', '.join('%s x%d' % (_item_name(i), n) for i, n in spec['supplies']) or 'none'
        out.append('')
        out.append('Class supplies: %s. Earned upgrades (never granted): %s' % (supplies, EQ.UPGRADES[cid]))
        out.append('')
    return out


def java_kit():
    lines = [
        '// GENERATED by tools/generate_classes.py from its kit table; do not edit by hand.',
        'package com.otectus.runicclasses.data;',
        '',
        'import java.util.List;',
        '',
        '/**',
        ' * The registration table: which class Perks and Powers exist, which Aptitude each belongs to, and',
        ' * the default numbers registered with them. The class JSON under {@code data/runicclasses/classes}',
        ' * is authoritative at runtime and may override every number here; these defaults only fill the',
        ' * registered entries before the first datapack load and are what the generator also wrote there.',
        ' */',
        'public final class ClassKit {',
        '',
        '    private ClassKit() {}',
        '',
        '    public static final int START_LEVEL = %d;' % START_LEVEL,
        '    public static final int CAP_BONUS = %d;' % CAP_BONUS,
        '',
        '    /** The thirteen classes in layer order. Classless is not a class. */',
        '    public static final List<String> CLASSES = List.of(%s);' % ', '.join('"%s"' % c.id for c in KIT),
        '',
        '    /** One tooltip/handler number of a Perk: its key in the class JSON, its RS value type, the default. */',
        '    public record ValueSpec(String key, String type, double value) {}',
        '',
        '    public record PerkSpec(String path, String classId, String skill, boolean primaryGate, int level,',
        '                           boolean starting, List<ValueSpec> values) {}',
        '',
        '    public record PowerSpec(String path, String classId, String tier, String skill, int icdTicks) {}',
        '',
        '    public static final List<PerkSpec> PERKS = List.of(',
    ]
    perk_lines = []
    for c in KIT:
        for (gate, level, starting), p in zip(LADDER, c.perks):
            skill = c.primary if gate == 'primary' else c.secondary
            values = ', '.join('new ValueSpec("%s", "%s", %s)' % (v.key, v.type, float(v.value)) for v in p.values)
            perk_lines.append('            new PerkSpec("%s", "%s", "%s", %s, %d, %s, List.of(%s))'
                              % (perk_path(c, p), c.id, skill, 'true' if gate == 'primary' else 'false',
                                 level, 'true' if starting else 'false', values))
    lines.append(',\n'.join(perk_lines))
    lines.append('    );')
    lines.append('')
    lines.append('    public static final List<PowerSpec> POWERS = List.of(')
    power_lines = []
    for c in KIT:
        for tier, p in zip(TIERS, c.powers):
            power_lines.append('            new PowerSpec("%s", "%s", "%s", "%s", %d)'
                               % (power_path(c, p), c.id, tier.upper(), c.primary, p.icd_seconds * 20))
    lines.append(',\n'.join(power_lines))
    lines.append('    );')
    lines.append('}')
    return '\n'.join(lines) + '\n'


def managed_dirs():
    return [os.path.join(DATA, d) for d in ('classes', 'origins', 'powers', 'origin_layers', 'starter_loadouts',
                                             'weapon_attributes',
                                             os.path.join('loot_tables', 'bags'), 'treasurebags_types',
                                             os.path.join('runicskills', 'gates'))]


def main(argv):
    check = '--check' in argv
    check_kit()
    outputs = build_outputs()
    problems = []
    for rel, text in sorted(outputs.items()):
        path = os.path.join(ROOT, rel)
        current = None
        if os.path.isfile(path):
            with open(path, encoding='utf-8') as f:
                current = f.read()
        if current == text:
            continue
        if check:
            problems.append('%s %s' % ('STALE' if current is not None else 'MISSING', rel))
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, 'w', encoding='utf-8', newline='\n') as f:
                f.write(text)
    owned = {os.path.normpath(os.path.join(ROOT, rel)) for rel in outputs}
    for d in managed_dirs():
        if not os.path.isdir(d):
            continue
        for fn in os.listdir(d):
            p = os.path.normpath(os.path.join(d, fn))
            if fn.endswith('.json') and p not in owned:
                if check:
                    problems.append('UNOWNED %s' % os.path.relpath(p, ROOT))
                else:
                    os.remove(p)
    if check:
        for p in problems:
            print(p)
        print('check: %d problem(s) across %d generated files' % (len(problems), len(outputs)))
        return 1 if problems else 0
    perks = sum(len(c.perks) for c in KIT)
    powers = sum(len(c.powers) for c in KIT)
    print('wrote %d files: %d classes + classless, %d perks, %d powers, %d starter specs' % (
        len(outputs), len(KIT), perks, powers, len(SC.ALL)))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
