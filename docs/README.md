# Runic Classes Documentation

Welcome to the documentation for **Runic Classes** (`0.2.0` for **Minecraft 1.20.1 Forge**).

## For players

Read these roughly in order when starting out; each page also stands on its own as a reference.

| Guide | What it covers |
| :--- | :--- |
| [Getting Started](GETTING_STARTED.md) | Overview, standalone mode & optional integrations, controls, Class Orb crafting recipe, and a first-10-minutes walkthrough. |
| [Playable Classes](CLASSES.md) | All 13 classes and Classless, starting Aptitudes and +8 caps, wholesale Class Orb swaps, and every class's 6 Perks and 3 Powers. |
| [Perks, Powers & Mechanics](PERKS_AND_POWERS.md) | Perk ladder rules, Power prerequisites, combat math, shared 60s lethal-save lockout, auras, tags, and Bard performances. |
| [Starter Kits & Equipment](STARTER_KITS.md) | One-time starter kit delivery, unique starter weapons and outfits, Treasure Bags vs direct items, Runic Skills locks, and starting spells. |
| [FAQ & Troubleshooting](FAQ.md) | Common questions on missing kits, Class Orb level clamps, Power locks, Bard music, datapack reloads, and bug reports. |

## For server owners and pack makers

| Guide | What it covers |
| :--- | :--- |
| [Commands](COMMANDS.md) | Complete reference for `/runicclasses` player and operator subcommands, permissions, and equipment diagnostics. |
| [Configuration](CONFIGURATION.md) | Server and common TOML file locations, client sync, reload timing, and every config key with defaults and ranges. |
| [Compatibility & Integrations](COMPATIBILITY.md) | Dependency pins, network protocol, Runic Skills hooks, Runic Races layering, Epic Knights, magic mods, and Bard instruments. |
| [Pack Authors & Datapacks](PACK_AUTHORS.md) | Inline JSON schemas for class definitions, Power overrides, starter loadouts, bag tables, tags, Origins, recipes, and upgrades. |

## Reference

| Guide | What it covers |
| :--- | :--- |
| [Class & Kit Data Reference](classes.md) | Generated class overviews and full slot-by-slot candidate and fresh-character starter equipment tables. |
| [Starter Equipment Specification](equipment.md) | Technical rules for unique starter gear, `StarterPolicy`, `runicclasses:class_equipment` extras, delivery guarantees, and pack overrides. |
| [Starter Migration & Recovery Guide](starter-migration.md) | Schema 3 migration from `0.1.x`, overworld grant journal, legacy unopened bag conversion, overflow claim, audited recovery, and rollback. |
| [Release Verification Report](release-verification.md) | Executed build, test, GameTest profile matrix, Runecraft Core binary contract checks, and visual/runtime sign-off evidence. |
