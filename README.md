# Runic Classes

The class layer of the Runic suite for Minecraft 1.20.1 Forge. After choosing a heritage and a race
(Runic Races), a player chooses one of thirteen classes, or stays Classless. A class is hard-wired into
Runic Skills:

- its two Aptitudes start at level 8, and their caps rise by 8;
- six class Perks appear under those Aptitudes in the Skills screen, for members only (two are active
  from the start, four unlock at 16, 16, 24 and 36);
- a class Runic Mark, Seal and Crown join the Powers screen, for members only, under every normal
  Runic Skills gate, slot and Power Point rule;
- the first confirmed class (Classless too, unless `classlessGetsUniversalBag` is off) grants a one-time
  starter kit: supplies, Epic Knights clothing and arms, class tools and optional caster spellbooks, as one Treasure
  Bags bag when a usable one exists and as loose items otherwise ([`docs/equipment.md`](docs/equipment.md)).

Classes are purely positive: no class has a drawback. The free starting levels extend the global level
budget by the same amount, so a class shapes where a player specialises, not how far.

## Classes

| Class | Primary (governs Powers) | Secondary | Craft |
|---|---|---|---|
| Barbarian | Strength | Constitution | Fury |
| Fighter | Strength | Endurance | Drill |
| Monk | Dexterity | Endurance | Breath |
| Rogue | Dexterity | Fortune | Edgework |
| Ranger | Dexterity | Wisdom | The Long Watch |
| Bard | Intelligence | Fortune | Cadence |
| Cleric | Wisdom | Magic | Rites |
| Druid | Magic | Endurance | The Green Covenant |
| Sorcerer | Magic | Constitution | Wild Vein |
| Warlock | Magic | Fortune | The Bargain |
| Wizard | Intelligence | Magic | The Study |
| Artificer | Intelligence | Tinkering | Infusions |
| Paladin | Constitution | Wisdom | The Oath |
| Classless | - | - | no class grants |

Lore and each class's starter kit: [`docs/classes.md`](docs/classes.md). Every Perk and Power with its
numbers: the in-game tooltips, or `data/runicclasses/classes/*.json`.

## Documentation

- [Documentation Hub](docs/README.md) — Index of all player, server-owner, and pack-author guides.
- [Getting Started](docs/GETTING_STARTED.md) — Requirements, controls, Class Orb recipe, and first-10-minutes walkthrough.
- [Playable Classes](docs/CLASSES.md) · [Perks & Powers](docs/PERKS_AND_POWERS.md) · [Starter Kits & Equipment](docs/STARTER_KITS.md) · [FAQ](docs/FAQ.md)
- [Commands](docs/COMMANDS.md) · [Configuration](docs/CONFIGURATION.md) · [Compatibility](docs/COMPATIBILITY.md) · [Pack Authors](docs/PACK_AUTHORS.md)

## Requirements

- Runic Skills 2.4.2 or later (the class hooks, and Epic Knights gear gated like its vanilla equivalent),
  Origins Forge 1.10 or later, Epic Knights 10.15 or later (with its Architectury and Cloth Config).
- Optional equipment extensions: Epic Knights: Addon 2.6+ and Epic Knights: Japanese Armory 1.6.2+, used
  by the default kits when installed. Forge still refuses an installed version below those minimums.
- Optional: Runic Races (heritage and race come first), Treasure Bags (the starter bag is a bag rather
  than loose items), Iron's Spells 'n Spellbooks 3.16.3+ (caster abilities and starting spellbooks),
  and Ars Nouveau (novice spellbooks). The default outfits and supplies work with either magic mod absent.

A Bard also uses optional instrument integrations. With Immersive Melodies installed the starting
instrument is a lute. Genshin Instruments supplies the Windsong Lyre as the next choice, and the
vanilla fallback is a Ponder goat horn. Genuine server-verified performances on these instruments
(including Immersive Melodies sheet playback and free-play) drive **Battle Hymn**, **Crescendo**,
and **Opening Verse**, while **Effective Instruments** applies configured auras, durability wear,
and broken-instrument gating. See [Bard performances](docs/equipment.md#bard-performances).

## Changing class

Use a **Class Orb**: it re-opens the class screen and nothing else (heritage and race have Runic Races'
Heritage Orb). The swap is wholesale: the old class's free levels, cap raises, Perks and Powers leave and
the new class's arrive; purchased levels stay, except that a level above the normal cap returns to it.
The starter kit is never granted again. Recipe: amethyst shards in the corners, lapis on three sides, an
ender pearl below and a book in the middle (datapack-overridable).

## Configuration and data

`runicclasses-server.toml`: `allowRepick`, `repickCooldownTicks`, `classlessGetsUniversalBag`,
`classFreeLevelsExtendGlobalCap`, `classFreeLevelsCountAsEarned`, `starterEquipment.useAddon`,
`starterEquipment.useJapaneseArmory`. `runicclasses-common.toml`:
`debugLogging`.

Every per-class number (stats, start level, cap bonus, Perk gate levels and magnitudes) and which starter
bag the class gets are in `data/runicclasses/classes/<class>.json`, validated at reload: a broken edit is rejected and the previous
data stays live. Class Power cooldowns and magnitudes use Runic Skills' Power overrides
(`data/runicclasses/powers/<power>.json`). Starter bags are `data/runicclasses/loot_tables/bags/<class>.json`
with Treasure Bags types in `data/runicclasses/treasurebags_types/<class>_kit.json`; their equipment is
`data/runicclasses/starter_loadouts/<class>.json` (see [`docs/equipment.md`](docs/equipment.md), including
how to migrate a pack's bag override).

## Commands

`/runicclasses info [player]`, and for operators `choose [player]`, `set <player> <class>`,
`reset <player>`, `bag give <player> [class] [force]`, `validate`, `diagnostics`,
`equipment explain <class> <player>`, `equipment validate`. Anyone may run
`equipment preview <class>` for themselves. `bag give` hands over the named class's kit, or without a
class the kit the player is owed (else their chosen class's); with `force` it gives an extra kit and leaves
the one-time record as it is. `info` shows whether a player's kit was given (or recorded as `legacy`), or
is still owed and why.

## Building

Build `../runic-skills` first, then `python3 tools/sync_runicskills_lib.py`; place the Origins, Apoli,
Calio and Additional Entity Attributes jars in `Dependencies/` (plus Treasure Bags and Silent Lib for
`-PtreasureBags=true`). Epic Knights and its extensions come from Curse Maven;
`-PequipmentProfile=full|base|addon|japanese|none` picks which are in the dev runtime (default `full`).
`-PtreasureBagsDisabledGroups=runicclasses` (with Treasure Bags), `-PironsSpells=true`, `-ParsNouveau=true` and
`-PrunicRaces=true` (Runic Races jar copied into `libs/`) add the other GameTest setups.
`-PinstrumentMods=genshin,melodies,effective` enables all three Bard integrations for testing.
Supply any subset of those names to exercise a particular combination.
`./gradlew build`, `./gradlew test`, `./gradlew runGameTestServer`. Class data, starter loadouts, bag
tables, lang and the registration table are generated by `tools/generate_classes.py` (equipment from
`tools/equipment_catalog.py`); icons by `tools/generate_icons.py`.
