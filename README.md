# Runic Classes

Standalone-capable Forge 1.20.1 RPG class mod and the class layer of the Runecraft RPG / Runic suite.
Choose one of **thirteen playable classes**, or stay **Classless**, with bespoke class emblems, unique
early-game starter weapons and four-piece armor sets, 78 class Perks, and 39 class Powers.

## Standalone Forge vs. Runic Suite

Runic Classes operates cleanly in **every host combination** (`origins`, `runicskills`, and `magistuarmory`
are all optional dependencies):

- **Full Runic Suite (Origins + Runic Skills)**:
  - Registers the `runicclasses:class` Origins layer (order 20, after Runic Races' heritage and race layers).
  - Wires directly into Runic Skills: primary & secondary Aptitudes start at level 8 (+8 caps), 6 class Perks
    appear under those Aptitudes (2 starting, 4 unlocking at 16/16/24/36), and 3 class Powers (Mark, Seal,
    Crown) follow normal Runic Skills gates, slots, and Power Points.
- **Standalone Bare Forge (no Origins, no Runic Skills)**:
  - Opens a native Forge class chooser on first eligible login (reopenable via `/runicclasses select` while
    unchosen, `/runicclasses choose`, or a Class Orb).
  - Runs a single-track class progression (`/runicclasses progress`): permanent earned rank starts at 1
    (effective rank 8 for a playable class, capped at 36), promotions cost 2 vanilla XP levels with
    hundredths-of-a-level Bard/Wizard discount credit, perks unlock at 8/8/16/16/24/36, and Mark/Seal/Crown
    unlock in order at 13/21/29.
- **Mixed Hosts (Origins-only or Runic Skills-only)**:
  - Each subsystem independently delegates to Origins or Runic Skills when present and uses the native
    fallback when absent.

## Classes & Unique Starter Equipment

Every class choice receives its own bespoke 16×16 emblem, unique starter weapon, and coordinated 4-piece
armor set (total defense 5–8, toughness 0, enchantability 5, vanilla anvil repair, zero auto-gate lock at
Level 1, and Better Combat data-only weapon attributes):

| Class | Primary / Secondary | Craft | Starter Weapon | Starter Armor Set (Def) |
|---|---|---|---|---|
| Barbarian | Strength / Constitution | Fury | Cleft Hatchet | Red Crag (1/3/2/1 · 7) |
| Fighter | Strength / Endurance | Drill | Line Sword | Watch Line (1/3/2/2 · 8) |
| Monk | Dexterity / Endurance | Breath | Reed Tonfa | Still Water (1/2/2/1 · 6, light) |
| Rogue | Dexterity / Fortune | Edgework | Gutter Dirk | Gloam (1/2/2/1 · 6) |
| Ranger | Dexterity / Wisdom | The Long Watch | Hazel Bow (+16 arrows) | Hedge Watch (1/3/2/1 · 7) |
| Bard | Intelligence / Fortune | Cadence | Tuning Foil | Waysong (1/2/2/1 · 6) |
| Cleric | Wisdom / Magic | Rites | Vesper Mace | Vigil (1/3/2/1 · 7) |
| Druid | Magic / Endurance | The Green Covenant | Bramble Hook | Fen Bark (1/2/2/1 · 6) |
| Sorcerer | Magic / Constitution | Wild Vein | Cinder Rod | Wild Spark (1/2/1/1 · 5) |
| Warlock | Magic / Fortune | The Bargain | Tithe Fang | Dusk Pact (1/2/2/1 · 6) |
| Wizard | Intelligence / Magic | The Study | Margin Staff | Inkward (1/2/1/1 · 5) |
| Artificer | Intelligence / Tinkering | Infusions | Rivet Mallet | Kiln Hand (1/3/2/1 · 7) |
| Paladin | Constitution / Wisdom | The Oath | Vow Brand | Sun Gate (1/3/2/1 · 7) |
| Classless | — | Wayfarer | Mile Club | Wayfarer (1/2/1/1 · 5) |

Lore, full perk/power summaries, and starter loadouts: [`docs/classes.md`](docs/classes.md).

## Documentation

- [Documentation Hub](docs/README.md) · [Getting Started](docs/GETTING_STARTED.md)
- [Playable Classes](docs/CLASSES.md) · [Perks & Powers](docs/PERKS_AND_POWERS.md) · [Starter Kits & Equipment](docs/STARTER_KITS.md)
- [Starter Equipment Architecture](docs/equipment.md) · [Migration & Recovery Guide](docs/starter-migration.md) · [Release Verification](docs/release-verification.md)
- [Commands](docs/COMMANDS.md) · [Configuration](docs/CONFIGURATION.md) · [Compatibility](docs/COMPATIBILITY.md) · [Pack Authors](docs/PACK_AUTHORS.md) · [FAQ](docs/FAQ.md)

## Requirements & Optional Integrations

- **Required**: Minecraft `1.20.1`, Forge `47.4.23+`, Java `17`.
- **Optional Core Hosts**: Origins Forge `1.10+`, Runic Skills `2.4.2+` (verified on `2.4.2` and `2.4.9`), Runic Races.
- **Optional Content & RPG Mods**: Runecraft Core `0.3.0+`, Origins GUI+, Better Combat (data-only),
  Treasure Bags + Silent Lib, Iron's Spells 'n Spellbooks `3.16.3+`, Ars Nouveau, Genshin Instruments
  (`5.0` and `5.2+`), Immersive Melodies, Effective Instruments, Epic Knights + Addon + Japanese Armory
  (legacy opt-in & optional shields).

## Changing Class & Starter Grant Policy

- Craft a **Class Orb** to switch classes. Swaps remove old free levels, cap raises, Perks, Powers, and
  attribute modifiers cleanly while preserving purchased levels (subject to normal caps) and live cooldown
  debts.
- **One starter entitlement per UUID per save**: essential 5-piece starter gear is delivered directly via
  `StarterGrantService` backed by the overworld `runicclasses_grants` journal; supplies and optional pack
  extras arrive via `runicclasses:bags/<class>`. Switching classes, dying, relogging, or resetting never
  grants a second starter kit.

## Commands

- **Player (level 0)**: `/runicclasses info`, `/runicclasses select` (unchosen native mode),
  `/runicclasses progress`, `/runicclasses equipment preview <class>`, `/runicclasses equipment claim`.
- **Operator (level 2)**: `info <player>`, `choose [player]`, `set <player> <class>`, `reset <player>`,
  `bag give <player> [class] [force]`, `validate`, `diagnostics`, `equipment explain <class> <player>`,
  `equipment validate`, `equipment verify [player]`.
- **Senior Operator (level 3)**: `equipment convert <player> <class>` (one-time legacy unopened bag
  conversion), `equipment recover <player> <sequence> <token> <slots> <reason>` (requires
  `starterEquipment.policy=ADMIN_RECOVERY`).

## Building & Testing

[Inspect the visual comparisons, equipped armor and regeneration steps](docs/release-verification.md#6-visual-asset-verification).

```bash
python3 tools/generate_classes.py --check
python3 tools/generate_icons.py --check
python3 tools/generate_starter_assets.py --check
python3 tools/validate_starters.py --strict
./gradlew clean test build
./gradlew runGameTestServer -PwithOrigins=false -PwithSkills=false -PequipmentProfile=none
./gradlew runGameTestServer -PequipmentProfile=full
```
