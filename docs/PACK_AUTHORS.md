# Pack Authors & Datapacks

Runic Classes is heavily datapack-driven. Class starting levels, cap bonuses, Perk gate levels and numeric magnitudes, Power cooldowns and magnitudes, starter equipment loadouts, bag loot tables, Treasure Bags definitions, block/item tags, Origins layers, and the Class Orb recipe can all be customized via standard datapacks (**`pack_format`: `15`** for Minecraft `1.20.1`).

---

## Datapack & Resource Pack Paths

| Path (`data/<namespace>/...` or `assets/<namespace>/...`) | Loader | Reload Behavior |
| :--- | :--- | :--- |
| `data/runicclasses/classes/<class>.json` | `ClassDefinitionLoader` | **Fail-closed** on `/reload`: any error aborts and keeps the previous snapshot live |
| `data/runicclasses/powers/cls_<class>_<slug>.json` | Runic Skills `PowerOverridesReloadListener` | Per-file try/catch; ignores `display_*.json` Apoli files |
| `data/runicclasses/starter_loadouts/<class>.json` | `LoadoutManager` | **Fail-closed** on `/reload`: keeps previous snapshot, or falls back to jar defaults on first load; normalized at runtime by `StarterPolicy` |
| `data/runicclasses/loot_tables/bags/<class>.json` | Minecraft Loot Tables | Standard `minecraft:gift` table containing survival supplies + at most one `runicclasses:class_equipment` entry (`SupplyPlan` validated) |
| `data/runicclasses/treasurebags_types/<class>_kit.json` | Treasure Bags `BagTypeManager` | Must keep `"lootTable"` pointing to the class's bag loot table |
| `data/runicclasses/tags/blocks/*.json` & `tags/items/*.json` | Vanilla Tag Reload | Read live at use time (no restart needed); 2 block tags + 7 item tags |
| `data/runicskills/tags/items/auto_gate/excluded.json` | Runic Skills / Vanilla Tags | Literal Level-1 auto-gate exclusions for all 70 native starter items |
| `data/runicclasses/runicskills/gates/starter_stone_weapons.json` | Runic Skills Gate Loader | Allows legacy Epic Knights stone weapons when `magistuarmory` is installed (`deliveryMode = LEGACY`) |
| `data/runicclasses/weapon_attributes/<weapon>.json` | Better Combat (optional) | Data-only weapon swing presets for all 14 starter weapons |
| `data/runicclasses/origin_layers/class.json` | Origins Forge (optional) | Layer order `20` |
| `data/runicclasses/origins/<class>.json` & `powers/display_*.json` | Origins / Apoli (optional) | Display panels shown in **Choose your Class** |
| `data/runicclasses/recipes/class_orb.json` | Vanilla Recipe Manager | Shaped crafting recipe for `runicclasses:class_orb` |
| `assets/runicclasses/lang/en_us.json` | Client Resource Pack | Localization keys (`origin.*`, `perk.*`, `power.*`, `school.*`, `bag.*`, `item.*`, `screen.*`) |

> [!TIP]
> After editing datapacks and running `/reload`, always run **`/runicclasses validate`** and **`/runicclasses equipment validate`** as an operator to confirm zero errors or broken bag routes.

---

## 1. Overriding Class Definitions (`classes/<class>.json`)

Class definitions live at `data/runicclasses/classes/<class>.json`. Registered Perk and Power IDs are fixed in Java (`cls_<class>_<slug>`), while each JSON file binds them, sets starting levels and cap bonuses, sets Perk unlock levels, and overrides Perk `values`.

### Complete Inline Examples

**Standard Class (`data/runicclasses/classes/fighter.json`):**

```json
{
  "id": "runicclasses:fighter",
  "origin": "runicclasses:fighter",
  "icon": {
    "item": "runicclasses:emblem_fighter"
  },
  "color": "#8C94A3",
  "stats": {
    "primary": "runicskills:strength",
    "secondary": "runicskills:endurance"
  },
  "start_level": 8,
  "cap_bonus": 8,
  "perks": [
    {
      "id": "runicclasses:cls_fighter_weapon_drill",
      "gate": "primary",
      "level": 8,
      "starting": true,
      "values": { "bonus": 6 }
    },
    {
      "id": "runicclasses:cls_fighter_quartermaster",
      "gate": "secondary",
      "level": 8,
      "starting": true,
      "values": { "reduction": 10 }
    },
    {
      "id": "runicclasses:cls_fighter_riposte",
      "gate": "primary",
      "level": 16,
      "values": { "window": 3, "bonus": 25 }
    },
    {
      "id": "runicclasses:cls_fighter_battle_rhythm",
      "gate": "secondary",
      "level": 16,
      "values": { "bonus": 15 }
    },
    {
      "id": "runicclasses:cls_fighter_armor_mastery",
      "gate": "primary",
      "level": 24,
      "values": { "toughness": 2 }
    },
    {
      "id": "runicclasses:cls_fighter_champion",
      "gate": "secondary",
      "level": 36,
      "values": { "crit": 25 }
    }
  ],
  "powers": {
    "mark": "runicclasses:cls_fighter_measured_cut",
    "seal": "runicclasses:cls_fighter_bulwark_call",
    "crown": "runicclasses:cls_fighter_last_stand"
  },
  "starter_bag": {
    "loot_table": "runicclasses:bags/fighter",
    "bag_type": "runicclasses:fighter_kit"
  }
}
```

**Classless (`data/runicclasses/classes/classless.json`):**

```json
{
  "id": "runicclasses:classless",
  "origin": "runicclasses:classless",
  "icon": {
    "item": "runicclasses:emblem_classless"
  },
  "color": "#BFA46A",
  "starter_bag": {
    "loot_table": "runicclasses:bags/classless",
    "bag_type": "runicclasses:classless_kit"
  }
}
```

### Strict Validation Rules (`ClassDefinitionValidator`)

- `id` must match the file path (`runicclasses:<class>`), and `color` (if given) must be `#RRGGBB`.
- `starter_bag` is mandatory on all 14 definitions (`bag_type` is optional).
- `classless.json` **must omit** `stats`, `perks`, and `powers`; all 13 other classes **must include** all three.
- `stats.primary` and `stats.secondary` must be two distinct registered `runicskills` Aptitudes.
- `start_level` must be `>= 1` (defaults to `8` if omitted), and `cap_bonus` must be `>= 0` (defaults to `8` if omitted).
- `perks` must list **exactly 6** unique registered Perks belonging to that class, with `gate` (`"primary"` or `"secondary"`) matching the Perk's registered Aptitude and `level` in `1..(skillMaxLevel + cap_bonus)`. Unknown `values` keys emit a warning; absent keys fall back to `ClassKit` defaults.
- **Numeric bounds (`ClassDefinitionValidator`):** Every Perk value must be finite and nonnegative (`>= 0`). Radii must be whole numbers in `0..16` (`0..4` for `cls_druid_lord_of_the_grove`); `cls_druid_lord_of_the_grove`'s `interval` must be `10..600s`; `duration`, `cooldown`, `window`, `delay`, and `interval` values cap at `600s`; `chance`, `reduction`, `threshold`, and `discount` cap at `100%`; `hits` must be whole numbers in `1..64`.
- `powers` must supply one Mark, Seal, and Crown matching that class's school (`runicclasses:<class>`) and governed by `stats.primary`.
- If a loaded class definition is missing for a player's active class, Runic Classes quarantines live effects and transient modifiers for that player without stripping persisted bookkeeping until the definition is repaired.

### Complete Perk `values` Keys Reference

Every tunable key supported inside each Perk's `"values": { ... }` object:

| Class | Perk Path (`runicclasses:cls_<class>_...`) | `values` Keys (Default, Type) |
| :--- | :--- | :--- |
| **Barbarian** | `cls_barbarian_bloodied_resolve` | `threshold` (`50`, `%`), `bonus` (`8`, `%`) |
| | `cls_barbarian_thick_hide` | `health` (`2`, flat) |
| | `cls_barbarian_reckless_swing` | `bonus` (`12`, `%`), `knockback` (`50`, `%`) |
| | `cls_barbarian_stubborn_renewal` | `threshold` (`30`, `%`), `duration` (`6`, `s`), `cooldown` (`60`, `s`) |
| | `cls_barbarian_unstoppable` | `duration` (`5`, `s`) |
| | `cls_barbarian_titans_fury` | `cooldown` (`300`, `s`), `duration` (`6`, `s`) |
| **Fighter** | `cls_fighter_weapon_drill` | `bonus` (`6`, `%`) |
| | `cls_fighter_quartermaster` | `reduction` (`10`, `%`) |
| | `cls_fighter_riposte` | `window` (`3`, `s`), `bonus` (`25`, `%`) |
| | `cls_fighter_battle_rhythm` | `bonus` (`15`, `%`) |
| | `cls_fighter_armor_mastery` | `toughness` (`2`, flat) |
| | `cls_fighter_champion` | `crit` (`25`, `%`) |
| **Monk** | `cls_monk_open_hand` | `damage` (`3`, flat), `weapon_damage` (`1`, flat) |
| | `cls_monk_centred_breath` | `reduction` (`30`, `%`) |
| | `cls_monk_flowing_step` | `speed` (`10`, `%`) |
| | `cls_monk_deflect` | `chance` (`20`, `%`) |
| | `cls_monk_flurry` | `speed` (`20`, `%`) |
| | `cls_monk_stillness` | `delay` (`2`, `s`) |
| **Rogue** | `cls_rogue_backstab` | `bonus` (`15`, `%`) |
| | `cls_rogue_light_fingers` | `luck` (`1`, flat) |
| | `cls_rogue_evasive` | `chance` (`10`, `%`) |
| | `cls_rogue_treasure_sense` | `looting` (`1`, flat) |
| | `cls_rogue_assassinate` | `bonus` (`40`, `%`) |
| | `cls_rogue_lucky_strike` | `chance` (`15`, `%`) |
| **Ranger** | `cls_ranger_steady_draw` | `bonus` (`8`, `%`) |
| | `cls_ranger_trailwise` | `speed` (`10`, `%`) |
| | `cls_ranger_quarry_brand` | `duration` (`6`, `s`) |
| | `cls_ranger_field_dressing` | `looting` (`1`, flat) |
| | `cls_ranger_deadeye` | `bonus` (`20`, `%`) |
| | `cls_ranger_warden_of_the_wild` | `pet_bonus` (`20`, `%`), `reduction` (`20`, `%`) |
| **Bard** | `cls_bard_quick_study` | `discount` (`5`, `%`) |
| | `cls_bard_silver_tongue` | `discount` (`10`, `%`) |
| | `cls_bard_battle_hymn` | `radius` (`8`, blocks), `speed` (`8`, `%`) |
| | `cls_bard_fortunes_chord` | `luck` (`1`, flat) |
| | `cls_bard_hexbreaking_hymn` | `radius` (`8`, blocks), `reduction` (`30`, `%`) |
| | `cls_bard_crescendo` | `radius` (`8`, blocks), `heal` (`2`, flat) |
| **Cleric** | `cls_cleric_blessed_vitality` | `bonus` (`15`, `%`) |
| | `cls_cleric_consecrated_weapon` | `bonus` (`15`, `%`) |
| | `cls_cleric_mending_touch` | `bonus` (`25`, `%`) |
| | `cls_cleric_turn_the_dead` | `chance` (`15`, `%`), `duration` (`3`, `s`) |
| | `cls_cleric_sanctuary` | `threshold` (`50`, `%`), `duration` (`3`, `s`), `cooldown` (`10`, `s`) |
| | `cls_cleric_intercession` | `cooldown` (`300`, `s`), `health` (`50`, `%`) |
| **Druid** | `cls_druid_bark_skin` | `armor` (`1`, flat) |
| | `cls_druid_herb_craft` | `food` (`1`, flat) |
| | `cls_druid_thorns` | `chance` (`15`, `%`), `damage` (`2`, flat) |
| | `cls_druid_rooted` | `heal` (`1`, flat), `interval` (`4`, `s`) |
| | `cls_druid_rain_blessed` | *(no tunable values)* |
| | `cls_druid_lord_of_the_grove` | `interval` (`10`, `s`), `radius` (`4`, blocks) |
| **Sorcerer** | `cls_sorcerer_innate_reserves` | `bonus` (`10`, `%`) |
| | `cls_sorcerer_hardy_vessel` | `health` (`2`, flat) |
| | `cls_sorcerer_surge` | `chance` (`10`, `%`) |
| | `cls_sorcerer_arcane_skin` | `resist` (`10`, `%`) |
| | `cls_sorcerer_volatile_blood` | `threshold` (`50`, `%`) |
| | `cls_sorcerer_overflow` | `heal` (`5`, `%`) |
| **Warlock** | `cls_warlock_dark_bargain` | `food` (`1`, flat) |
| | `cls_warlock_night_sight` | *(no tunable values)* |
| | `cls_warlock_hex` | `duration` (`4`, `s`), `cooldown` (`8`, `s`) |
| | `cls_warlock_soul_tithe` | `chance` (`15`, `%`), `xp` (`3`, flat) |
| | `cls_warlock_lingering_curse` | `bonus` (`30`, `%`) |
| | `cls_warlock_pact_of_the_deep` | `threshold` (`30`, `%`), `bonus` (`25`, `%`) |
| **Wizard** | `cls_wizard_scholars_eye` | `power` (`1`, flat) |
| | `cls_wizard_arcane_focus` | `bonus` (`5`, `%`) |
| | `cls_wizard_spell_economy` | `reduction` (`10`, `%`) |
| | `cls_wizard_counter_ward` | `resist` (`15`, `%`) |
| | `cls_wizard_prodigy` | `discount` (`10`, `%`) |
| | `cls_wizard_archmage` | `bonus` (`20`, `%` — vanilla magic-damage branch) |
| **Artificer** | `cls_artificer_field_notes` | `bonus` (`5`, `%`) |
| | `cls_artificer_tinkers_eye` | `bonus` (`10`, flat) |
| | `cls_artificer_steady_hands` | `bonus` (`10`, flat) |
| | `cls_artificer_keen_edge` | `bonus` (`5`, `%`) |
| | `cls_artificer_overclock` | `bonus` (`10`, `%`) |
| | `cls_artificer_master_infuser` | `chance` (`10`, `%`) |
| **Paladin** | `cls_paladin_devout_bulwark` | `armor` (`1`, flat) |
| | `cls_paladin_laying_of_hands` | `heal` (`4`, flat), `cooldown` (`60`, `s`) |
| | `cls_paladin_valiant_presence` | `radius` (`6`, blocks), `armor` (`1`, flat) |
| | `cls_paladin_smite` | `bonus` (`20`, `%`) |
| | `cls_paladin_bulwark` | `heal` (`1`, flat), `cooldown` (`3`, `s`) |
| | `cls_paladin_oathkeeper` | `cooldown` (`300`, `s`), `radius` (`8`, blocks), `health` (`20`, `%`) |

---

## 2. Overriding Class Powers (`powers/cls_<class>_<slug>.json`)

Class Powers use **Runic Skills'** `PowerOverridesReloadListener`, which scans `data/<namespace>/powers/*.json` across every namespace and applies files whose IDs match a registered Power (ignoring Apoli display powers such as `display_fighter_1.json`).

### Inline Power Override Example

`data/runicclasses/powers/cls_fighter_measured_cut.json`:

```json
{
  "required_skill_level": 13,
  "icd_ticks": 160,
  "values": {
    "idle_ticks": 100,
    "damage_bonus": 0.30
  }
}
```

- All top-level fields are optional (`required_skill_level`: `0..1000`, `icd_ticks`: `0..1728000`, `values`: number map where `radius_blocks` clamps to `0..64` and `*_ticks` clamps to `0..1728000`).

### Complete Power `values` Keys Reference

| Power ID (`runicclasses:...`) | Default `icd_ticks` | `values` Keys (Default) |
| :--- | :---: | :--- |
| `cls_barbarian_fury_rising` | `120` (`6s`) | `health_threshold` (`0.5`), `window_ticks` (`80`), `damage_bonus` (`0.20`) |
| `cls_barbarian_blood_roar` | `300` (`15s`) | `health_threshold` (`0.5`), `heal_fraction` (`0.10`), `radius_blocks` (`3.0`) |
| `cls_barbarian_unbroken` | `1200` (`60s`) | `hit_fraction` (`0.30`), `duration_ticks` (`120`) |
| `cls_fighter_measured_cut` | `160` (`8s`) | `idle_ticks` (`100`), `damage_bonus` (`0.30`) |
| `cls_fighter_bulwark_call` | `400` (`20s`) | `duration_ticks` (`80`), `radius_blocks` (`4.0`) |
| `cls_fighter_last_stand` | `2400` (`120s`) | `health_threshold` (`0.25`), `duration_ticks` (`200`), `heal_per_hit` (`1.0`) |
| `cls_monk_opening_palm` | `120` (`6s`) | `fresh_ticks` (`100`), `duration_ticks` (`60`) |
| `cls_monk_quivering_strike` | `240` (`12s`) | `hits` (`5`), `damage_cap` (`20.0`), `health_fraction` (`0.10`) |
| `cls_monk_perfect_form` | `1800` (`90s`) | `hit_fraction` (`0.40`), `duration_ticks` (`80`) |
| `cls_rogue_opening_cut` | `160` (`8s`) | `duration_ticks` (`80`) |
| `cls_rogue_vanish` | `400` (`20s`) | `duration_ticks` (`80`) |
| `cls_rogue_deathmark` | `900` (`45s`) | `window_ticks` (`100`), `hits` (`4`), `damage_cap` (`20.0`), `fraction` (`0.25`) |
| `cls_ranger_second_arrow` | `120` (`6s`) | `min_distance_blocks` (`12.0`), `damage_fraction` (`0.5`) |
| `cls_ranger_pin` | `300` (`15s`) | `duration_ticks` (`40`) |
| `cls_ranger_volley_of_the_watch` | `800` (`40s`) | `window_ticks` (`80`), `hits` (`3`), `spread_degrees` (`10.0`) |
| `cls_bard_opening_verse` | `240` (`12s`) | `idle_ticks` (`200`), `duration_ticks` (`80`), `radius_blocks` (`8.0`) |
| `cls_bard_dissonance` | `400` (`20s`) | `duration_ticks` (`80`), `radius_blocks` (`4.0`) |
| `cls_bard_anthem` | `1800` (`90s`) | `radius_blocks` (`10.0`), `health_threshold` (`0.30`), `duration_ticks` (`120`) |
| `cls_cleric_radiant_burst` | `100` (`5s`) | `self_heal` (`2.0`), `ally_heal` (`1.0`), `radius_blocks` (`4.0`) |
| `cls_cleric_ward_of_light` | `300` (`15s`) | `radius_blocks` (`8.0`), `hit_fraction` (`0.20`), `duration_ticks` (`100`) |
| `cls_cleric_beacon` | `1200` (`60s`) | `duration_ticks` (`160`), `radius_blocks` (`8.0`), `damage_bonus` (`0.15`) |
| `cls_druid_vine_lash` | `160` (`8s`) | `duration_ticks` (`60`) |
| `cls_druid_thorned_mantle` | `300` (`15s`) | `hit_fraction` (`0.15`), `damage` (`4.0`), `duration_ticks` (`60`), `radius_blocks` (`3.0`) |
| `cls_druid_heart_of_the_grove` | `1800` (`90s`) | `health_threshold` (`0.30`), `duration_ticks` (`100`), `root_ticks` (`40`), `radius_blocks` (`5.0`) |
| `cls_sorcerer_sparkvein` | `120` (`6s`) | `damage_bonus` (`0.15`) |
| `cls_sorcerer_cascade` | `300` (`15s`) | `mana_fraction` (`0.20`), `duration_ticks` (`80`) |
| `cls_sorcerer_arcane_upwelling` | `600` (`30s`) | `every` (`6`), `lightning_damage` (`6.0`), `heal` (`4.0`), `radius_blocks` (`4.0`) |
| `cls_warlock_soul_leech` | `60` (`3s`) | `heal` (`1.0`) |
| `cls_warlock_patrons_shadow` | `400` (`20s`) | `duration_ticks` (`60`), `radius_blocks` (`5.0`) |
| `cls_warlock_the_debt_comes_due` | `2400` (`120s`) | `health_threshold` (`0.20`), `damage` (`6.0`), `heal_per_enemy` (`3.0`), `radius_blocks` (`8.0`) |
| `cls_wizard_studied_strike` | `80` (`4s`) | `damage_bonus` (`0.15`) |
| `cls_wizard_recitation` | `400` (`20s`) | `refund_fraction` (`0.5`), `duration_ticks` (`100`) |
| `cls_wizard_grand_working` | `1200` (`60s`) | `levels` (`2`), `window_ticks` (`300`), `casts` (`5`) |
| `cls_artificer_spring_trap` | `120` (`6s`) | `damage_bonus` (`0.20`) |
| `cls_artificer_field_repair` | `1200` (`60s`) | `durability_threshold` (`0.10`), `repair_fraction` (`0.15`) |
| `cls_artificer_arc_capacitor` | `400` (`20s`) | `every` (`8`), `damage` (`5.0`), `targets` (`3`), `radius_blocks` (`5.0`) |
| `cls_paladin_righteous_blow` | `160` (`8s`) | `window_ticks` (`100`), `damage_bonus` (`0.25`) |
| `cls_paladin_aegis` | `400` (`20s`) | `window_ticks` (`100`), `blocks` (`3`), `duration_ticks` (`80`), `radius_blocks` (`6.0`) |
| `cls_paladin_avatar_of_the_oath` | `2400` (`120s`) | `health_threshold` (`0.25`), `duration_ticks` (`160`), `heal` (`2.0`), `radius_blocks` (`8.0`) |

---

## 3. Overriding Starter Loadouts (`starter_loadouts/<class>.json`)

`LoadoutParser` enforces strict schema version `1` (`"schema_version": 1`). Every rejection names the exact file and field path; if any file fails on `/reload`, the previous loadout snapshot stays live (on first server startup, bundled defaults load from the mod jar).

At runtime, **`StarterPolicy`** normalizes the parsed snapshot according to `starterEquipment.deliveryMode`:
- **`NATIVE` (default):** Essential slots (`primary` weapon, `head`/`chest`/`legs`/`feet` armor, and Ranger's `ranged` bundle with 16 arrows) resolve to Runic Classes' 70 unique starter items and deliver **directly** via `StarterGrantService`. Pack-authored functional extras (tools such as Runecraft Core's flint pickaxe/hoe, spell focuses, potions, instruments, custom utilities) are preserved and delivered via `runicclasses:class_equipment` inside `bags/<class>.json`.
- **`LEGACY`:** Resolves the preserved schema-1 Epic Knights armory catalog (`LegacyStarterCatalog`) — or your custom non-native override candidates — while still delivering essential slots directly and extras through the bag table.

### Inline Loadout Examples

**Native Melee + 4-Piece Armor (`data/runicclasses/starter_loadouts/fighter.json`):**

```json
{
  "schema_version": 1,
  "class": "runicclasses:fighter",
  "slots": [
    {
      "id": "primary",
      "role": "melee",
      "count": 1,
      "required": true,
      "actions": ["ATTACK", "USE", "TAKE"],
      "candidates": [
        { "item": "runicclasses:line_sword" }
      ]
    },
    {
      "id": "offhand",
      "role": "intentionally_empty"
    },
    {
      "id": "head",
      "role": "armor",
      "count": 1,
      "required": true,
      "actions": ["EQUIP", "USE", "TAKE"],
      "equipment_slot": "head",
      "candidates": [
        { "item": "runicclasses:watch_line_helmet" }
      ]
    },
    {
      "id": "chest",
      "role": "armor",
      "count": 1,
      "required": true,
      "actions": ["EQUIP", "USE", "TAKE"],
      "equipment_slot": "chest",
      "candidates": [
        { "item": "runicclasses:watch_line_chestplate" }
      ]
    },
    {
      "id": "legs",
      "role": "armor",
      "count": 1,
      "required": true,
      "actions": ["EQUIP", "USE", "TAKE"],
      "equipment_slot": "legs",
      "candidates": [
        { "item": "runicclasses:watch_line_leggings" }
      ]
    },
    {
      "id": "feet",
      "role": "armor",
      "count": 1,
      "required": true,
      "actions": ["EQUIP", "USE", "TAKE"],
      "equipment_slot": "feet",
      "candidates": [
        { "item": "runicclasses:watch_line_boots" }
      ]
    }
  ],
  "bundles": []
}
```

**Optional Spell Focus, Light Armor Constraint & Ranged Bundle (`wizard.json` / `monk.json` / `ranger.json` snippets):**

```json
{
  "id": "spell_focus",
  "role": "spell_focus",
  "count": 1,
  "required": false,
  "actions": ["USE", "EQUIP"],
  "candidates": [
    {
      "item": "irons_spellbooks:copper_spell_book",
      "irons_spells": [
        { "id": "irons_spellbooks:magic_missile", "level": 1 }
      ]
    },
    {
      "item": "ars_nouveau:novice_spell_book",
      "ars_spell": {
        "name": "Arcane Excavation",
        "recipe": ["ars_nouveau:glyph_projectile", "ars_nouveau:glyph_break"]
      }
    }
  ]
}
```

```json
{
  "constraints": ["light_armor"],
  "slots": [
    {
      "id": "primary",
      "role": "melee",
      "count": 1,
      "required": true,
      "actions": ["ATTACK", "USE", "TAKE"],
      "candidates": [
        { "item": "runicclasses:reed_tonfa" }
      ]
    }
  ],
  "bundles": [
    {
      "id": "ranged",
      "slots": [
        {
          "id": "primary",
          "role": "ranged",
          "count": 1,
          "required": true,
          "actions": ["USE", "ATTACK", "TAKE"],
          "candidates": [{ "item": "runicclasses:hazel_bow" }]
        },
        {
          "id": "ammunition",
          "role": "utility",
          "count": 16,
          "required": true,
          "actions": ["USE", "TAKE"],
          "candidates": [{ "item": "minecraft:arrow" }]
        }
      ]
    }
  ]
}
```

### Schema & Parser Constraints

- **Allowed `role` values and minimum `actions`:**
  - `melee` (`ATTACK`), `ranged` (`USE`), `shield` (`USE`, `EQUIP`), `armor` (`EQUIP`, requires `equipment_slot` in `head`/`chest`/`legs`/`feet`), `tool` (`MINE`), `utility` (`USE`), `spell_focus` (`USE`, `EQUIP`), `intentionally_empty` (only `id` and `role`).
- **Counts:** `1..256`; only `utility` slots may have `count > 1`.
- **Candidates:** Full `namespace:path` item IDs (`minecraft:air` is rejected). `{"empty": true}` is allowed **only** as the final candidate of `monk`'s `primary` slot.
- **SNBT & Magic Presets:** `"nbt"` max length `1024`, max nesting depth `8`. `"ars_spell"` (`name` 1–64 chars, `recipe` 2–10 `ars_nouveau:glyph_*` IDs) requires an `ars_nouveau` item in a `spell_focus` slot; `"irons_spells"` (`1..6` entries, `level` `1..10`) requires an `irons_spellbooks` item in a `spell_focus` slot. Magic presets cannot also specify `"nbt"`.
- **Shield & Handedness Rule:** At most one `shield` slot per loadout; a `melee` weapon whose Epic Knights config reports `two_handed > 0` is skipped if the loadout has a `shield` slot.

---

## 4. Starter Bags, Loot Tables & Default Spawn Bag Overrides

### Class Gift Loot Table (`data/runicclasses/loot_tables/bags/fighter.json`)

```json
{
  "type": "minecraft:gift",
  "random_sequence": "runicclasses:bags/fighter",
  "pools": [
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:oak_log",
          "functions": [{ "function": "minecraft:set_count", "count": 12 }]
        }
      ]
    },
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:bread",
          "functions": [{ "function": "minecraft:set_count", "count": 16 }]
        }
      ]
    },
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:torch",
          "functions": [{ "function": "minecraft:set_count", "count": 8 }]
        }
      ]
    },
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:string",
          "functions": [{ "function": "minecraft:set_count", "count": 4 }]
        }
      ]
    },
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:cooked_beef",
          "functions": [{ "function": "minecraft:set_count", "count": 6 }]
        }
      ]
    },
    {
      "name": "class_equipment",
      "rolls": 1,
      "bonus_rolls": 0,
      "entries": [
        {
          "type": "runicclasses:class_equipment",
          "class": "runicclasses:fighter"
        }
      ]
    }
  ]
}
```

### Treasure Bags Type (`data/runicclasses/treasurebags_types/fighter_kit.json`)

```json
{
  "group": "runicclasses",
  "displayName": {
    "translate": "bag.runicclasses.fighter_kit"
  },
  "lootTable": "runicclasses:bags/fighter",
  "rarity": "common",
  "bagColor": "#8C94A3",
  "bagOverlayColor": "#2E2A22",
  "bagStringColor": "#6B4A2B",
  "visible": true,
  "dropsFromGroups": []
}
```

> [!IMPORTANT]
> **One Equipment Route & `SupplyPlan` validation:** Since `0.2.0`, `runicclasses:class_equipment` emits **only eligible optional extras** (tools, spell focuses, potions, instruments, optional legacy shields) and never emits the core 5 pieces or Ranger arrows. `SupplyPlan` structurally validates every `bags/<class>.json` before delivery and **rejects** any table containing more than one `runicclasses:class_equipment` entry or directly injecting any `runicclasses` starter gear item or class emblem via `minecraft:item`. Keep your survival supply pools, include at most one `runicclasses:class_equipment` entry, and verify with `/runicclasses equipment validate` and `/runicclasses equipment verify`.

### Disabling Treasure Bags' Default Spawn Bag

To avoid giving players both Treasure Bags' universal spawn bag at login and Runic Classes' class bag at confirmation, override `data/treasurebags/loot_tables/starting_inventory.json` with an empty loot table (do not omit it—omitting exposes Treasure Bags' built-in jar loot table):

```json
{
  "type": "minecraft:gift",
  "pools": []
}
```

---

## 5. Block & Item Tags

Packs can extend any of Runic Classes' **9 tags** (`2` block tags + `7` item tags) via `"replace": false`, plus Runic Skills' Level-1 auto-gate exclusion tag:

### Block Tags

- **`data/runicclasses/tags/blocks/natural_ground.json`** (Druid *Bark Skin*, *Rooted*, *Vine Lash*):

```json
{
  "replace": false,
  "values": [
    "#minecraft:dirt",
    "#minecraft:leaves",
    "#minecraft:logs",
    "#minecraft:planks"
  ]
}
```

- **`data/runicclasses/tags/blocks/grove_crops.json`** (Druid *Lord of the Grove*):

```json
{
  "replace": false,
  "values": [
    "#minecraft:crops",
    "minecraft:sweet_berry_bush",
    "minecraft:cocoa"
  ]
}
```

### Item Tags

- **`data/runicclasses/tags/items/herb_foods.json`** (Druid *Herb Craft*):

```json
{
  "replace": false,
  "values": [
    "minecraft:apple",
    "minecraft:carrot",
    "minecraft:potato",
    "minecraft:baked_potato",
    "minecraft:beetroot",
    "minecraft:melon_slice",
    "minecraft:sweet_berries",
    "minecraft:glow_berries",
    "minecraft:chorus_fruit",
    { "id": "#forge:fruits", "required": false },
    { "id": "#forge:vegetables", "required": false },
    { "id": "#forge:berries", "required": false }
  ]
}
```

- **`data/runicclasses/tags/items/monk_weapons.json`** (Monk techniques with empty off hand):

```json
{
  "replace": false,
  "values": [
    { "id": "epic_knights__japanese_armory:wood_tonfa", "required": false },
    "runicclasses:reed_tonfa"
  ]
}
```

- **`data/runicclasses/tags/items/artificer_tools.json`** (Artificer *Spring Trap* hammers & standalone *Steady Hands*):

```json
{
  "replace": false,
  "values": [
    { "id": "magistuarmory:wood_heavywarhammer", "required": false },
    { "id": "magistuarmory:stone_heavywarhammer", "required": false },
    { "id": "magistuarmory:blacksmith_hammer", "required": false },
    "runicclasses:rivet_mallet"
  ]
}
```

- **`data/runicclasses/tags/items/drill_weapons.json`** (Fighter *Weapon Drill*):

```json
{
  "replace": false,
  "values": [
    "#minecraft:swords",
    "#minecraft:axes",
    { "id": "#forge:tools/spears", "required": false },
    { "id": "#spartanweaponry:spears", "required": false },
    { "id": "magistuarmory:wood_shortsword", "required": false },
    { "id": "magistuarmory:stone_shortsword", "required": false },
    { "id": "magistuarmoryaddon:steel_arming_sword_type_xiii", "required": false },
    { "id": "epic_knights__japanese_armory:wood_katana", "required": false },
    { "id": "epic_knights__japanese_armory:iron_katana", "required": false },
    "runicclasses:line_sword",
    "runicclasses:vow_brand",
    "runicclasses:cleft_hatchet"
  ]
}
```

- **Starter Gear Classification & Level-1 Exclusions:**
  - `data/runicclasses/tags/items/starter_weapons.json`: all `14` unique starter weapons (`cleft_hatchet` through `mile_club`).
  - `data/runicclasses/tags/items/starter_armor.json`: all `56` unique starter armor pieces (`red_crag_*` through `wayfarer_*`).
  - `data/runicclasses/tags/items/starter_gear.json`: union of `#runicclasses:starter_weapons` and `#runicclasses:starter_armor` (used to exclude starter gear from Artificer craft durability/Unbreaking bonuses and standalone wear avoidance).
  - `data/runicskills/tags/items/auto_gate/excluded.json`: literal list of all `70` native starter item IDs so Runic Skills keeps them usable at genuine Level 1 without relaxing global auto-gate rules.

---

## 6. Origins Layer, Display Powers, Better Combat & Class Orb Recipe

- **Origins Layer (`data/runicclasses/origin_layers/class.json`):**

```json
{
  "replace": true,
  "order": 20,
  "enabled": true,
  "origins": [
    "runicclasses:barbarian",
    "runicclasses:fighter",
    "runicclasses:monk",
    "runicclasses:rogue",
    "runicclasses:ranger",
    "runicclasses:bard",
    "runicclasses:cleric",
    "runicclasses:druid",
    "runicclasses:sorcerer",
    "runicclasses:warlock",
    "runicclasses:wizard",
    "runicclasses:artificer",
    "runicclasses:paladin",
    "runicclasses:classless"
  ],
  "name": "layer.runicclasses.class.name",
  "missing_origin": {
    "name": "layer.runicclasses.class.missing_origin.name",
    "description": "layer.runicclasses.class.missing_origin.description"
  },
  "gui_title": {
    "choose_origin": "layer.runicclasses.class.choose",
    "view_origin": "layer.runicclasses.class.view"
  },
  "allow_random": false,
  "auto_choose": false
}
```

- **Class Origin (`data/runicclasses/origins/fighter.json`) & Display Power (`data/runicclasses/powers/display_fighter_1.json`):**

```json
{
  "icon": { "item": "runicclasses:emblem_fighter" },
  "order": 2,
  "impact": 0,
  "name": "origin.runicclasses.fighter.name",
  "description": "origin.runicclasses.fighter.description",
  "powers": [
    "runicclasses:display_fighter_1",
    "runicclasses:display_fighter_2",
    "runicclasses:display_fighter_3"
  ]
}
```

```json
{
  "type": "apoli:simple",
  "name": "power.runicclasses.display_fighter_1.name",
  "description": "power.runicclasses.display_fighter_1.description"
}
```

- **Better Combat Weapon Attributes (`data/runicclasses/weapon_attributes/cleft_hatchet.json`):** All 14 starter weapons ship data-only parent definitions (e.g., `{"parent": "bettercombat:axe"}`, `sword`, `wand`, `dagger`, `bow_two_handed_light`, `rapier`, `mace`, `sickle`, `staff`, `hammer`).

- **Class Orb Recipe (`data/runicclasses/recipes/class_orb.json`):**

```json
{
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "pattern": [
    "ALA",
    "LBL",
    "APA"
  ],
  "key": {
    "A": { "item": "minecraft:amethyst_shard" },
    "L": { "item": "minecraft:lapis_lazuli" },
    "B": { "item": "minecraft:book" },
    "P": { "item": "minecraft:ender_pearl" }
  },
  "result": { "item": "runicclasses:class_orb" }
}
```

---

## 7. Existing Worlds, Upgrades & Uninstalling

- **Adding to an Existing World:** Existing players who already received Treasure Bags' default spawn bag (`treasurebags.starting_inventory`) before Runic Classes was installed are marked `LEGACY` automatically so they don't receive duplicate bags. Operators can still hand a specific player extra supplies with `/runicclasses bag give <player> <class> force`.
- **Upgrading from `0.1.x` to `0.2.x`:** Schema `3` and the overworld `runicclasses_grants` journal migrate Schema `1` and `2` saves automatically with zero manual commands (spent saves settle as `LEGACY`; unpaid Schema 2 `pendingBagClass` maps to `owedClass`; unknown future schemas quarantine as `REVIEW`). Upgrading `0.2.0` to `0.2.1` is drop-in with zero item ID or schema changes. See [Starter Migration & Recovery Guide](starter-migration.md) for legacy unopened bag conversion, audited recovery, and backup/rollback rules.
- **Uninstalling / Downgrading:** All attribute modifiers applied by Runic Classes (`PerkAttributes`) are transient and disappear automatically when the mod is removed. Runic Skills safely preserves unrecognized `cls_*` Perk/Power entries in `orphanTags` without corrupting player saves, though any Aptitude levels already applied to `SkillCapability` remain at their numeric level unless players run `/respec` beforehand. Do **not** downgrade an active `0.2.x` save back to `0.1.x` in place: removing the 84 registered item IDs (14 emblems + 70 starter gear items) strips those items from inventories and containers. Restore a full backup unit instead.
