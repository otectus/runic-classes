# Runic Classes Documentation

Welcome to the documentation for **Runic Classes** (`0.2.1` for **Minecraft 1.20.1 Forge**, Java `17`).

## For players

Read these roughly in order when starting out; each page also stands on its own as a reference.

| Guide | What it covers |
| :--- | :--- |
| [Getting Started](GETTING_STARTED.md) | Overview, standalone Forge mode & optional integrations, Class Orb crafting recipe, and a first-10-minutes walkthrough. |
| [Playable Classes](CLASSES.md) | All 13 classes and Classless, starting Aptitudes and +8 caps, wholesale Class Orb swaps, and every class's 6 Perks and 3 Powers. |
| [Perks, Powers & Mechanics](PERKS_AND_POWERS.md) | Runic Skills & standalone Perk/Power ladders, combat math, `AllyPolicy` (including MCA Reborn villagers), HIGH-priority lethal-save lockout, auras, tags, and Bard performances. |
| [Starter Kits & Equipment](STARTER_KITS.md) | One-time starter kit delivery, 70 unique starter weapons and outfits, Treasure Bags vs direct items, Level-1 exclusions, and starting spells/instruments. |
| [FAQ & Troubleshooting](FAQ.md) | Common questions on missing kits, overflow claims, standalone progression, Class Orb swaps, MCA Reborn allies, Bard music, datapack reloads, and bug reports. |

## For server owners and pack makers

| Guide | What it covers |
| :--- | :--- |
| [Commands](COMMANDS.md) | Complete reference for every `/runicclasses` player (level `0`), operator (level `2`), and senior operator (level `3`) subcommand. |
| [Configuration](CONFIGURATION.md) | Server and common TOML file locations, client sync, reload timing, and every config key with defaults and ranges. |
| [Compatibility & Integrations](COMPATIBILITY.md) | Dependency matrix, Protocol `2` sync, Runic Skills hooks, Runic Races layering, MCA Reborn allies, Numismatic Overhaul deferral, Epic Knights, magic mods, and Bard instruments. |
| [Pack Authors & Datapacks](PACK_AUTHORS.md) | Inline JSON schemas for class definitions, Power overrides, starter loadouts, bag tables, tags, Origins, Better Combat, recipes, and upgrades. |

## Reference

| Guide | What it covers |
| :--- | :--- |
| [Class & Kit Data Reference](classes.md) | Class overviews and full slot-by-slot candidate and fresh-character starter equipment tables. |
| [Starter Equipment Specification](equipment.md) | Technical rules for unique starter gear, `StarterPolicy`, `StarterGrantService`, `SupplyPlan`, `runicclasses:class_equipment` extras, delivery guarantees, and pack overrides. |
| [Starter Migration & Recovery Guide](starter-migration.md) | Schema 3 migration from `0.1.x` to `0.2.x`, overworld grant journal, legacy unopened bag conversion, overflow claim, audited recovery, and rollback. |
| [Release Verification Report](release-verification.md) | Executed `0.2.0` build/GameTest/serverpack verification record and the `0.2.1` 236-texture visual asset verification guide. |
