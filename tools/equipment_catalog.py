"""The starter-equipment catalog: one source for the loadout JSON, the equipment tags this mod owns,
the generated documentation, LegacyStarterCatalog.java, and the expected default manifests the
GameTests compare against.

Imported by generate_classes.py; stdlib only. Native starter items come from tools/starter_catalog.py.
Legacy Epic Knights / Addon / Japanese Armory entries are preserved under LEGACY_LOADOUTS for the
explicit starterEquipment.deliveryMode=LEGACY operator opt-in and legacy profile tests.
"""

import starter_catalog as SC

R = 'runicclasses:'
E = 'magistuarmory:'
A = 'magistuarmoryaddon:'
J = 'epic_knights__japanese_armory:'
M = 'minecraft:'
I = 'irons_spellbooks:'
N = 'ars_nouveau:'
G = 'genshinstrument:'
IM = 'immersive_melodies:'

NS_RC = 'runicclasses'
NS_EPIC = 'magistuarmory'
NS_ADDON = 'magistuarmoryaddon'
NS_JAPANESE = 'epic_knights__japanese_armory'
NS_IRONS = 'irons_spellbooks'
NS_ARS = 'ars_nouveau'
NS_GENSHIN = 'genshinstrument'
NS_IMMERSIVE_MELODIES = 'immersive_melodies'

SCHEMA_VERSION = 1

# The Runic Skills actions each role checks (LockAction names). A slot may list more, never fewer.
ROLE_ACTIONS = {
    'melee': ['ATTACK'],
    'ranged': ['USE'],
    'shield': ['USE', 'EQUIP'],
    'armor': ['EQUIP'],
    'tool': ['MINE'],
    'utility': ['USE'],
    'spell_focus': ['USE', 'EQUIP'],
}
ROLES = tuple(ROLE_ACTIONS) + ('intentionally_empty',)
TIER_ORDER = {'starter': 0, 'wood': 0, 'cloth': 0, 'stone': 1, 'copper': 2, 'iron': 2, 'none': 0}

ITEMS = {
    # Legacy Epic Knights weapons (used in LEGACY mode & optional shield).
    E + 'stone_lochaberaxe': dict(kind='melee', tier='stone', two_handed=1),
    E + 'wood_lochaberaxe': dict(kind='melee', tier='wood', two_handed=1),
    E + 'stone_shortsword': dict(kind='melee', tier='stone'),
    E + 'wood_shortsword': dict(kind='melee', tier='wood'),
    E + 'stone_stylet': dict(kind='melee', tier='stone'),
    E + 'wood_stylet': dict(kind='melee', tier='wood'),
    E + 'stone_heavymace': dict(kind='melee', tier='stone'),
    E + 'wood_heavymace': dict(kind='melee', tier='wood'),
    E + 'stone_guisarme': dict(kind='melee', tier='stone', two_handed=1),
    E + 'wood_guisarme': dict(kind='melee', tier='wood', two_handed=1),
    E + 'stone_heavywarhammer': dict(kind='melee', tier='stone'),
    E + 'wood_heavywarhammer': dict(kind='melee', tier='wood'),
    E + 'longbow': dict(kind='ranged', tier='wood'),
    E + 'wood_heatershield': dict(kind='shield', tier='wood'),
    E + 'wood_kiteshield': dict(kind='shield', tier='wood'),
    # Legacy Japanese Armory.
    J + 'wood_tonfa': dict(kind='melee', tier='wood'),
    J + 'iron_kunai': dict(kind='melee', tier='iron', gate={'strength': 8, 'dexterity': 6}),
    J + 'iron_kama': dict(kind='melee', tier='iron', gate={'strength': 4}),
    # Legacy clothing.
    E + 'coif': dict(kind='armor', slot='head', tier='cloth', defense=1),
    E + 'gambeson_chestplate': dict(kind='armor', slot='chest', tier='cloth', defense=3),
    E + 'pantyhose': dict(kind='armor', slot='legs', tier='cloth', defense=1),
    E + 'gambeson_boots': dict(kind='armor', slot='feet', tier='cloth', defense=1),
    A + 'tunic': dict(kind='armor', slot='chest', tier='cloth', defense=1),
    A + 'tunic_boots': dict(kind='armor', slot='feet', tier='cloth', defense=1),
    A + 'chained_gambeson': dict(kind='armor', slot='chest', tier='cloth', defense=4, toughness=0.2,
                                 gate={'endurance': 7}),
    A + 'chained_gambeson_boots': dict(kind='armor', slot='feet', tier='cloth', defense=2, toughness=0.2,
                                       gate={'endurance': 16, 'constitution': 11}),
    A + 'straw_hat': dict(kind='armor', slot='head', tier='cloth', defense=1),
    A + 'fancy_hat': dict(kind='armor', slot='head', tier='cloth', defense=1),
    A + 'purple_puff_and_slash_chestplate': dict(kind='armor', slot='chest', tier='cloth', defense=2),
    A + 'purple_puff_and_slash_leggings': dict(kind='armor', slot='legs', tier='cloth', defense=1),
    A + 'puff_and_slash_boots': dict(kind='armor', slot='feet', tier='cloth', defense=1),
    J + 'kimono_chestplate': dict(kind='armor', slot='chest', tier='cloth', defense=1),
    J + 'kimono_leggings': dict(kind='armor', slot='legs', tier='cloth', defense=1),
    J + 'kimono_boots': dict(kind='armor', slot='feet', tier='cloth', defense=1),
    # Vanilla functional equipment.
    M + 'stone_hoe': dict(kind='tool', tier='stone'),
    M + 'stone_pickaxe': dict(kind='tool', tier='stone'),
    M + 'goat_horn': dict(kind='utility', tier='none'),
    # Portable wooden instruments.
    IM + 'lute': dict(kind='utility', tier='wood'),
    G + 'windsong_lyre': dict(kind='utility', tier='wood'),
    M + 'potion': dict(kind='utility', tier='none', gate={'fortune': 4}),
    M + 'arrow': dict(kind='utility', tier='none'),
    # Entry magic implements.
    I + 'copper_spell_book': dict(kind='spell_focus', tier='copper', gate={'magic': 8, 'intelligence': 5}),
    I + 'scroll': dict(kind='spell_focus', tier='none', gate={'magic': 6}),
    N + 'novice_spell_book': dict(kind='spell_focus', tier='none'),
}

# Register all 70 native Runic Classes starter items (zero gate: excluded in runicskills auto_gate).
for _sp in SC.ALL:
    ITEMS[R + _sp.weapon_id] = dict(
        kind='ranged' if _sp.weapon_kind == 'bow' else 'melee',
        tier='starter',
        two_handed=1 if _sp.is_two_handed_bc else 0,
    )
    for _slot_name, _aid, _def in zip(('head', 'chest', 'legs', 'feet'), _sp.armor_ids, _sp.defense):
        ITEMS[R + _aid] = dict(kind='armor', slot=_slot_name, tier='starter', defense=_def)

FORBIDDEN_FRAGMENTS = ('steel_', 'diamond', 'netherite', 'shinobi', 'samurai', 'tetsubo')
MAX_DEFAULT_DEFENSE = 8

HORN_NBT = '{instrument:"minecraft:ponder_goat_horn"}'
HEALING_NBT = '{Potion:"minecraft:healing"}'


def c(item, nbt=None, ars_spell=None, irons_spells=None):
    out = {'item': item}
    if nbt:
        out['nbt'] = nbt
    if ars_spell:
        out['ars_spell'] = ars_spell
    if irons_spells:
        out['irons_spells'] = irons_spells
    return out


EMPTY_HANDS = {'empty': True}


def slot(sid, role, candidates, count=1, required=True, actions=None, equipment_slot=None, color=None):
    out = {'id': sid, 'role': role, 'count': count, 'required': required,
           'actions': list(actions or ROLE_ACTIONS[role])}
    if equipment_slot:
        out['equipment_slot'] = equipment_slot
    if color:
        out['color'] = color
    out['candidates'] = list(candidates)
    return out


def empty(sid):
    return {'id': sid, 'role': 'intentionally_empty'}


def melee(*items):
    return slot('primary', 'melee', [c(i) for i in items])


def shield(item, required=True):
    return slot('shield', 'shield', [c(item)], required=required)


def ars_focus(name, *recipe):
    return c(N + 'novice_spell_book', ars_spell={'name': name, 'recipe': list(recipe)})


def irons_focus(spell, level=1):
    return c(I + 'copper_spell_book', irons_spells=[{'id': spell, 'level': level}])


def irons_scroll(spell, level=1):
    return c(I + 'scroll', irons_spells=[{'id': spell, 'level': level}])


# Legacy Epic Knights clothing sets (preserved for LEGACY mode).
SETS = {
    'padded': ([E + 'coif'], [E + 'gambeson_chestplate'], [E + 'pantyhose'], [E + 'gambeson_boots']),
    'traveler': ([E + 'coif'], [A + 'tunic', E + 'gambeson_chestplate'], [E + 'pantyhose'],
                 [A + 'tunic_boots', E + 'gambeson_boots']),
    'field_mail': ([E + 'coif'], [A + 'chained_gambeson', E + 'gambeson_chestplate'], [E + 'pantyhose'],
                   [A + 'chained_gambeson_boots', E + 'gambeson_boots']),
    'martial_traveler': ([A + 'straw_hat', E + 'coif'],
                         [J + 'kimono_chestplate', A + 'tunic', E + 'gambeson_chestplate'],
                         [J + 'kimono_leggings', E + 'pantyhose'],
                         [J + 'kimono_boots', A + 'tunic_boots', E + 'gambeson_boots']),
    'performer': ([A + 'fancy_hat', E + 'coif'],
                  [A + 'purple_puff_and_slash_chestplate', A + 'tunic', E + 'gambeson_chestplate'],
                  [A + 'purple_puff_and_slash_leggings', E + 'pantyhose'],
                  [A + 'puff_and_slash_boots', E + 'gambeson_boots']),
    'wild_traveler': ([A + 'straw_hat', E + 'coif'], [A + 'tunic', E + 'gambeson_chestplate'], [E + 'pantyhose'],
                      [A + 'tunic_boots', E + 'gambeson_boots']),
    'barbarian': (None, None, [E + 'pantyhose'], [E + 'gambeson_boots']),
    'classless_traveler': (None, [A + 'tunic', E + 'gambeson_chestplate'], [E + 'pantyhose'],
                           [A + 'tunic_boots', E + 'gambeson_boots']),
}
SET_NAMES = {'padded': 'Padded', 'traveler': 'Traveler', 'field_mail': 'Field mail',
             'martial_traveler': 'Martial traveler', 'performer': 'Performer', 'wild_traveler': 'Wild traveler',
             'barbarian': 'Barbarian', 'classless_traveler': 'Classless traveler'}


def outfit(set_name, color):
    out = []
    for sid, pieces in zip(('head', 'chest', 'legs', 'feet'), SETS[set_name]):
        if pieces is None:
            out.append(empty(sid))
        else:
            out.append(slot(sid, 'armor', [c(i) for i in pieces], equipment_slot=sid, color=color))
    return out


# Starter stone weapons exempted via data/runicclasses/runicskills/gates/starter_stone_weapons.json (legacy opt-in).
STARTER_STONE_WEAPONS = [
    E + 'stone_lochaberaxe',
    E + 'stone_shortsword',
    E + 'stone_stylet',
    E + 'stone_heavymace',
    E + 'stone_guisarme',
    E + 'stone_heavywarhammer',
]

# Legacy schema-1 Epic Knights armory loadouts (used when starterEquipment.deliveryMode=LEGACY).
LEGACY_LOADOUTS = {
    'barbarian': dict(slots=[melee(E + 'stone_lochaberaxe', E + 'wood_lochaberaxe'), empty('offhand')],
                      set='barbarian', color='#6B4935', supplies=[(M + 'cooked_beef', 6)]),
    'fighter': dict(slots=[melee(E + 'stone_shortsword', E + 'wood_shortsword'), shield(E + 'wood_heatershield')],
                    set='field_mail', color='#596775', supplies=[(M + 'cooked_beef', 6)]),
    'monk': dict(slots=[slot('primary', 'melee', [c(J + 'wood_tonfa'), EMPTY_HANDS]), empty('offhand')],
                 set='martial_traveler', color='#B97732', constraints=['light_armor'],
                 supplies=[(M + 'cooked_chicken', 8)]),
    'rogue': dict(slots=[melee(J + 'iron_kunai', E + 'stone_stylet', E + 'wood_stylet'), empty('offhand')],
                  set='traveler', color='#34343E', supplies=[(M + 'string', 8)]),
    'ranger': dict(slots=[empty('offhand')], set='wild_traveler', color='#405C36',
                   bundles=[{'id': 'ranged', 'slots': [
                       slot('primary', 'ranged', [c(E + 'longbow')]),
                       slot('ammunition', 'utility', [c(M + 'arrow')], count=16)]}],
                   supplies=[]),
    'bard': dict(slots=[melee(E + 'stone_shortsword', E + 'wood_shortsword'), empty('offhand')], set='performer', color='#E6D7BA',
                 functional=[slot('instrument', 'utility', [c(IM + 'lute'), c(G + 'windsong_lyre'),
                                                            c(M + 'goat_horn', HORN_NBT)], required=False)],
                 supplies=[(M + 'cookie', 8)]),
    'cleric': dict(slots=[melee(E + 'stone_heavymace', E + 'wood_heavymace'), empty('offhand')],
                   set='field_mail', color='#DDD3AD',
                   functional=[slot('spell_focus', 'spell_focus', [ars_focus('Guiding Light',
                       N + 'glyph_projectile', N + 'glyph_light'), irons_scroll(I + 'heal')], required=False),
                       slot('potion', 'utility', [c(M + 'potion', HEALING_NBT)], required=False)],
                   supplies=[(M + 'candle', 2)]),
    'druid': dict(slots=[melee(J + 'iron_kama', E + 'stone_guisarme', E + 'wood_guisarme'), empty('offhand')],
                  set='wild_traveler', color='#657A42',
                  functional=[slot('spell_focus', 'spell_focus', [ars_focus('Bountiful Touch',
                      N + 'glyph_touch', N + 'glyph_harvest'), irons_scroll(I + 'root')], required=False),
                      slot('hoe', 'tool', [c(M + 'stone_hoe')], actions=['MINE', 'USE'])],
                  supplies=[(M + 'wheat_seeds', 8), (M + 'bone_meal', 4)]),
    'sorcerer': dict(slots=[melee(E + 'stone_stylet', E + 'wood_stylet'), empty('offhand')], set='traveler', color='#983E38',
                     functional=[slot('spell_focus', 'spell_focus', [ars_focus('Arcane Bolt',
                         N + 'glyph_projectile', N + 'glyph_harm'), irons_scroll(I + 'firebolt')], required=False)],
                     supplies=[(M + 'redstone', 8), (M + 'glass_bottle', 4)]),
    'warlock': dict(slots=[melee(E + 'stone_stylet', E + 'wood_stylet'), empty('offhand')], set='traveler',
                    color='#443153', functional=[slot('spell_focus', 'spell_focus', [ars_focus("Patron's Grasp",
                        N + 'glyph_projectile', N + 'glyph_snare'), irons_scroll(I + 'shadow_slash')], required=False)],
                    supplies=[(M + 'bone', 8), (M + 'black_candle', 2)]),
    'wizard': dict(slots=[melee(E + 'stone_stylet', E + 'wood_stylet'), empty('offhand')], set='traveler', color='#354C82',
                   functional=[slot('spell_focus', 'spell_focus', [irons_focus(I + 'magic_missile'),
                       ars_focus('Arcane Excavation', N + 'glyph_projectile', N + 'glyph_break')], required=False)],
                   supplies=[(M + 'book', 3), (M + 'lapis_lazuli', 8)]),
    'artificer': dict(slots=[melee(E + 'stone_heavywarhammer', E + 'wood_heavywarhammer'), empty('offhand')], set='padded', color='#8D5C3A',
                      functional=[slot('pickaxe', 'tool', [c(M + 'stone_pickaxe')])],
                      supplies=[(M + 'copper_ingot', 4), (M + 'redstone', 8)]),
    'paladin': dict(slots=[melee(E + 'stone_heavywarhammer', E + 'wood_heavywarhammer'), shield(E + 'wood_kiteshield')],
                    set='field_mail', color='#CDBB83', supplies=[(M + 'candle', 2)]),
    'classless': dict(slots=[melee(E + 'stone_shortsword', E + 'wood_shortsword'), empty('offhand')], set='classless_traveler',
                      color='#A28B65', supplies=[]),
}

# Optional legacy shields permitted for Fighter / Paladin only when starterEquipment.includeLegacyShield=true.
OPTIONAL_LEGACY_SHIELDS = {
    'fighter': E + 'wood_heatershield',
    'paladin': E + 'wood_kiteshield',
}


def _build_native_loadouts():
    native = {}
    for sp in SC.ALL:
        leg = LEGACY_LOADOUTS[sp.slug]
        if sp.weapon_kind == 'bow':
            primary_slots = [empty('offhand')]
            bundles = [{
                'id': 'ranged',
                'slots': [
                    slot('primary', 'ranged', [c(R + sp.weapon_id)], actions=['USE', 'ATTACK', 'TAKE']),
                    slot('ammunition', 'utility', [c(M + 'arrow')], count=SC.RANGER_ARROW_COUNT, actions=['USE', 'TAKE']),
                ],
            }]
        else:
            primary_slots = [
                slot('primary', 'melee', [c(R + sp.weapon_id)], actions=['ATTACK', 'USE', 'TAKE']),
                empty('offhand'),
            ]
            bundles = []
        armor_slots = [
            slot(sid, 'armor', [c(R + aid)], equipment_slot=sid, actions=['EQUIP', 'USE', 'TAKE'])
            for sid, aid in zip(('head', 'chest', 'legs', 'feet'), sp.armor_ids)
        ]
        native[sp.slug] = dict(
            slots=primary_slots + armor_slots,
            functional=list(leg.get('functional', [])),
            bundles=bundles,
            constraints=list(leg.get('constraints', [])),
            supplies=list(leg['supplies']),
            set_id=sp.set_id,
            native=True,
        )
    return native


# Default bundled loadouts: native unique starter weapon + 4-piece armor set + optional extras.
LOADOUTS = _build_native_loadouts()

# Earned upgrades and datapack alternatives, documented only: never granted on level-up or re-pick.
UPGRADES = {
    'barbarian': "Immersive Smithing / Epic Knights iron & steel axes, or Japanese Armory `iron_tetsubo`.",
    'fighter': "Crafted arming swords with a shield, or a Japanese Armory katana with an empty off hand.",
    'monk': "Light crafted clothing and Monk-tagged weapons. A katana is not a Monk weapon.",
    'rogue': "Crafted daggers / Japanese Armory `iron_wakizashi` and tanned light armor.",
    'ranger': "Crafted longbows, fletched arrows, and weatherproof travel gear.",
    'bard': "Crafted rapiers, tailored performer coats, and upgraded musical instruments.",
    'cleric': "Crafted maces, consecrated iron/steel armor, and earned spellbooks.",
    'druid': "Crafted sickles or kamas, real gathering tools, and earned nature focuses.",
    'sorcerer': "Earned spellbooks, scrolls, and arcane robes through the installed magic mod.",
    'warlock': "Earned pact spellbooks, scrolls, and dark tanned armor.",
    'wizard': "Upgraded Iron's spellbooks or Ars Nouveau spellbooks through native progression.",
    'artificer': "Epic Knights `blacksmith_hammer` (in `runicclasses:artificer_tools`) and smithed tools.",
    'paladin': "Crafted warhammers or longswords with a shield and earned plate armor.",
    'classless': "No set path.",
}

# Tags this mod owns. Required native Runic Classes entries + optional third-party entries.
NATIVE_MONK_WEAPONS = [R + 'reed_tonfa']
NATIVE_ARTIFICER_TOOLS = [R + 'rivet_mallet']
NATIVE_DRILL_WEAPONS = [R + 'line_sword', R + 'vow_brand', R + 'cleft_hatchet']

MONK_WEAPONS = [J + 'wood_tonfa']
ARTIFICER_TOOLS = [E + 'wood_heavywarhammer', E + 'stone_heavywarhammer', E + 'blacksmith_hammer']
DRILL_EXTRA = [E + 'wood_shortsword', E + 'stone_shortsword', A + 'steel_arming_sword_type_xiii',
               J + 'wood_katana', J + 'iron_katana']

EQUIPMENT_PROFILES = {
    'none': {NS_RC},
    'base': {NS_RC, NS_EPIC},
    'addon': {NS_RC, NS_EPIC, NS_ADDON},
    'japanese': {NS_RC, NS_EPIC, NS_JAPANESE},
    'full': {NS_RC, NS_EPIC, NS_ADDON, NS_JAPANESE},
}
PROFILES = EQUIPMENT_PROFILES
LEGACY_PROFILES = {
    'base': {NS_EPIC},
    'addon': {NS_EPIC, NS_ADDON},
    'japanese': {NS_EPIC, NS_JAPANESE},
    'full': {NS_EPIC, NS_ADDON, NS_JAPANESE},
}
MAGIC_PROFILES = {
    'none': set(),
    'irons': {NS_IRONS},
    'ars': {NS_ARS},
    'irons_ars': {NS_IRONS, NS_ARS},
}
INSTRUMENT_PROFILES = {
    'none': set(),
    'genshin': {NS_GENSHIN},
    'immersive': {NS_IMMERSIVE_MELODIES},
    'genshin_immersive': {NS_GENSHIN, NS_IMMERSIVE_MELODIES},
}


def namespace(item):
    return item.split(':', 1)[0]


def loadout_json(cid, spec):
    if spec.get('native'):
        slots = list(spec['slots']) + list(spec.get('functional', []))
    else:
        slots = list(spec['slots']) + outfit(spec['set'], spec['color']) + list(spec.get('functional', []))
    out = {'schema_version': SCHEMA_VERSION, 'class': 'runicclasses:' + cid}
    if spec.get('constraints'):
        out['constraints'] = list(spec['constraints'])
    out['slots'] = slots
    out['bundles'] = list(spec.get('bundles', []))
    return out


def all_slots(doc):
    for s in doc['slots']:
        yield None, s
    for b in doc['bundles']:
        for s in b['slots']:
            yield b['id'], s


def fresh_levels(stats):
    """A fresh class member: the class stats at the start level, every other Aptitude at 1."""
    return lambda skill: 8 if skill in stats else 1


def expected(doc, present, stats, roles=None, slot_ids=None, exclude_slot_ids=None):
    """The slot -> selected candidate a fresh member gets under the default configuration."""
    level = fresh_levels(stats)
    rows = []
    for bundle, s in all_slots(doc):
        if roles is not None and s['role'] not in roles:
            continue
        if slot_ids is not None and s['id'] not in slot_ids:
            continue
        if exclude_slot_ids is not None and s['id'] in exclude_slot_ids:
            continue
        if s['role'] == 'intentionally_empty':
            rows.append({'slot': s['id'], 'bundle': bundle, 'item': None, 'outcome': 'empty'})
            continue
        chosen = None
        for cand in s['candidates']:
            if cand.get('empty'):
                chosen = 'bare'
                break
            item = cand['item']
            if namespace(item) != 'minecraft' and namespace(item) not in present:
                continue
            gate = ITEMS[item].get('gate', {})
            if all(level(k) >= v for k, v in gate.items()):
                chosen = cand
                break
        if chosen == 'bare':
            rows.append({'slot': s['id'], 'bundle': bundle, 'item': None, 'outcome': 'bare_hands'})
        elif chosen is None:
            rows.append({'slot': s['id'], 'bundle': bundle, 'item': None, 'outcome': 'unresolved',
                         'required': s['required']})
        else:
            rows.append({'slot': s['id'], 'bundle': bundle, 'item': chosen['item'], 'count': s['count'],
                         'outcome': 'selected', 'nbt': chosen.get('nbt'), 'color': s.get('color'),
                         'ars_spell': chosen.get('ars_spell'), 'irons_spells': chosen.get('irons_spells')})
    dead = {r['bundle'] for r in rows if r['bundle'] and r['outcome'] == 'unresolved' and r.get('required')}
    for r in rows:
        if r['bundle'] in dead and r['outcome'] == 'selected':
            r['outcome'] = 'suppressed'
            r['item'] = None
    return rows


def check(docs, supplies_by_class, core):
    """Transparent starter-scope checks for both native and legacy loadouts."""
    errors = []
    for item, _ in core:
        if any(item in {cand.get('item') for _, s in all_slots(d) for cand in s.get('candidates', [])} for d in docs.values()):
            errors.append('%s is both a common supply and equipment' % item)
    for cid, doc in docs.items():
        ids = [s['id'] for _, s in all_slots(doc)]
        if len(ids) != len(set(ids)):
            errors.append('%s: slot ids repeat across slots and bundles' % cid)
        primaries = [s for _, s in all_slots(doc) if s['id'] == 'primary']
        if len(primaries) != 1 or primaries[0]['role'] not in ('melee', 'ranged'):
            errors.append('%s: exactly one primary weapon slot' % cid)
        has_shield = any(s['role'] == 'shield' for _, s in all_slots(doc))
        shields = [s for _, s in all_slots(doc) if s['role'] == 'shield']
        if len(shields) > 1:
            errors.append('%s: at most one shield' % cid)
        armor_slots = [s.get('equipment_slot') for _, s in all_slots(doc) if s['role'] == 'armor']
        if len(armor_slots) != len(set(armor_slots)):
            errors.append('%s: at most one item per armour slot' % cid)
        equipment_items = set()
        max_defense = 0
        for _, s in all_slots(doc):
            if s['role'] == 'intentionally_empty':
                continue
            tiers = []
            slot_defense = 0
            for cand in s['candidates']:
                if cand.get('empty'):
                    if not (cid == 'monk' and s['id'] == 'primary' and cand is s['candidates'][-1]):
                        errors.append('%s/%s: the empty-hands candidate is only the Monk primary\'s last' % (cid, s['id']))
                    continue
                item = cand['item']
                equipment_items.add(item)
                info = ITEMS.get(item)
                if info is None:
                    errors.append('%s/%s: %s has no reviewed entry in ITEMS' % (cid, s['id'], item))
                    continue
                if any(f in item for f in FORBIDDEN_FRAGMENTS):
                    errors.append('%s/%s: %s is an earned upgrade, not a starter item' % (cid, s['id'], item))
                role_kind = {'melee': 'melee', 'ranged': 'ranged', 'shield': 'shield', 'armor': 'armor',
                             'tool': 'tool', 'utility': 'utility', 'spell_focus': 'spell_focus'}[s['role']]
                if info['kind'] != role_kind:
                    errors.append('%s/%s: %s is a %s in a %s slot' % (cid, s['id'], item, info['kind'], s['role']))
                if s['role'] == 'armor' and info['slot'] != s.get('equipment_slot'):
                    errors.append('%s/%s: %s is worn on %s' % (cid, s['id'], item, info['slot']))
                if s['role'] == 'melee' and has_shield and info.get('two_handed', 0) > 0:
                    errors.append('%s/%s: %s is two-handed but the kit has a shield' % (cid, s['id'], item))
                tiers.append(TIER_ORDER[info['tier']])
                slot_defense = max(slot_defense, info.get('defense', 0))
            if tiers != sorted(tiers, reverse=True):
                errors.append('%s/%s: a fallback raises the equipment tier' % (cid, s['id']))
            max_defense += slot_defense
            if s['count'] < 1 or (s['role'] not in ('utility',) and s['count'] != 1):
                errors.append('%s/%s: equipment grants one item per slot' % (cid, s['id']))
        if max_defense > MAX_DEFAULT_DEFENSE:
            errors.append('%s: worst-case default armour %d exceeds %d' % (cid, max_defense, MAX_DEFAULT_DEFENSE))
        supplies = [i for i, _ in supplies_by_class[cid]]
        if len(supplies) != len(set(supplies)):
            errors.append('%s: a class supply repeats' % cid)
        for item in supplies:
            if item in equipment_items:
                errors.append('%s: %s is both a supply and equipment' % (cid, item))
    return errors


def armor_total(rows):
    return sum(ITEMS[r['item']].get('defense', 0) for r in rows
               if r['outcome'] == 'selected' and ITEMS[r['item']]['kind'] == 'armor')
