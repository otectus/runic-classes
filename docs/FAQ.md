# FAQ & Troubleshooting

## Starter Kits & Treasure Bags

### Why didn't I get a starter kit when I picked my class?
There are four common causes—run **`/runicclasses info`** (or have an operator check `/runicclasses info <player>`) to see which applies:
1. **You picked Classless first while `classlessGetsUniversalBag = true`:** Confirming Classless granted **Wayfarer's Knapsack** (`runicclasses:bags/classless`) and used up your one-time kit grant.
2. **You picked Classless while `classlessGetsUniversalBag = false`:** Classless intentionally grants nothing and holds your one-time grant until you use a Class Orb to choose one of the 13 classes.
3. **You played on the world before Runic Classes (`legacy`):** If Silent Lib had already given you Treasure Bags' default `starting_inventory` bag before Runic Classes was added, `info` displays `granted (legacy)`. An operator can issue your class kit with `/runicclasses bag give <player> <class> force`.
4. **Broken kit data or you died mid-selection:** Kits wait until you respawn if dead, or stay owed under `pendingBagClass` until an operator fixes broken datapack loot tables and runs `/reload` (or runs `/runicclasses bag give <player>`).

### Why did I get loose items instead of a Treasure Bag?
Runic Classes wraps kits into a `treasurebags:treasure_bag` **only** when Treasure Bags is installed, `runicclasses:<class>_kit` is loaded (not disabled by `disabledGroups` in `treasurebags-common.toml`), and its `lootTable` still points to `runicclasses:bags/<class>`. Otherwise it automatically falls back to delivering the exact same items directly into your inventory. Run **`/runicclasses equipment explain <class> <player>`** to see the exact reason.

### My inventory was full when my kit arrived—did I lose items?
No. Any stacks that don't fit into your main inventory drop at your feet with **zero pickup delay**, **owner-locked** to your UUID so nobody else can pick them up, and **no despawn timer** (`setUnlimitedLifetime`).

### Why was my Rogue missing a Kunai, my Cleric missing a Healing Potion, or my caster missing a spellbook?
Runic Classes enforces **Runic Skills' item locks** (`canUseItemSilent`) on every candidate in your starter loadout:
- **Rogue's Kunai** requires **Strength `8` + Dexterity `6`**, so a fresh Rogue falls back to a **Stone Stiletto**.
- **Cleric's Healing Potion** requires **Fortune `4`**, so an optional potion is quietly skipped at Fortune `1`.
- **Chained Gambeson Boots** require **Endurance `16` + Constitution `11`**, so fresh fighters/clerics/paladins receive standard **Gambeson Boots**.
- **Spellbooks & Scrolls** are optional slots requiring **Iron's Spells** and/or **Ars Nouveau** to be installed (if neither mod is present, the slot is skipped cleanly).
Run `/runicclasses equipment preview <class>` or ask an operator to run `/runicclasses equipment explain <class> <player>` for a slot-by-slot breakdown.

---

## Classes, Re-Picking & Progression

### Why did one of my Aptitudes drop from `40` to `32` after using a Class Orb?
A class raises its two Aptitudes' level caps by `+8` (from `32` to `40` under default Runic Skills settings). When you leave a class with a **Class Orb**, its `+8` cap bonus leaves first and any Aptitude above the base `32` cap clamps back down to `32` without an XP refund. All purchased levels at or below `32` stay intact.

### Why can't I see another class's Perks or Powers?
All `78` class Perks and `39` class Powers are **class-exclusive** (`ContentGateHooks`). Only active members of that class see them in the Skills (`Y`) and Powers screens.

### Why is my Class Seal or Crown still locked when my Primary Aptitude is high enough?
Class Powers follow every standard **Runic Skills** gate with no exemptions:
- **Seal** requires **65%** of base cap on your Primary Aptitude (`21` at `32`), **Intelligence `>= 30%`** (`10`), your **same-class Mark equipped**, and **`2` Power Points**.
- **Crown** requires **90%** of base cap on your Primary Aptitude (`29` at `32`), **`180` earned global levels** (`70%` of `256`), your **same-class Seal equipped**, and **`3` Power Points**.
Note that with default `classFreeLevelsCountAsEarned = false`, your free starting class levels (`+14`) do **not** count toward the `180`-level Crown gate or Power Point budget.

### Why did my starting Perks re-enable after `/respec`?
When you run Runic Skills' `/respec`, Runic Classes listens to `RespecEvent` and automatically restores your class's starting level `8` Aptitudes and re-enables your two starting Perks (unless your server's `maxActivePerks` cap is already full).

---

## Combat, Bard Instruments & Datapacks

### Why don't Bard abilities trigger when I hold an instrument or spam chords?
- **Goat Horns** only count when you actively begin blowing them (`LivingEntityUseItemEvent.Start`).
- **Immersive Melodies** counts active sheet playback (`playing = true`, enabled tracks) or genuine free-play notes while held.
- **Genshin Instruments (`5.0` and `5.2+`)** validates active server sessions (`InstrumentOpenProvider` via `Genshin50ForgeBridge` on `5.0`; `InstrumentEntityData` via `Genshin52ArchitecturyBridge` on `5.2+`), a matching held item or placed instrument within `8` blocks, and Runic Skills `USE` eligibility.
- **Effective Instruments** blocks broken instruments (`EIDurability == 0`) across all paths.
- **Crescendo** is intentionally throttled to **at most 1 beat per second (`20` ticks)** so playing fast chords cannot rush the 10-beat heal.

### I edited a class or starter loadout JSON and nothing changed after `/reload`!
Both `ClassDefinitionLoader` (`data/runicclasses/classes/*.json`) and `LoadoutManager` (`data/runicclasses/starter_loadouts/*.json`) are **fail-closed**: if any file in the reload has a schema or validation error, the entire reload is rejected and the last valid snapshot stays live so players never lose their class grants. Check `latest.log` or run **`/runicclasses validate`** and **`/runicclasses equipment validate`** to see the exact file and field error.

---

## Bug-Report Checklist

When reporting an issue on the [issue tracker](https://github.com/otectus/runic-classes/issues), include:
1. Minecraft, Forge, **Runic Classes**, **Runic Skills**, **Origins**, and **Epic Knights** versions (plus optional mods like Treasure Bags, Iron's Spells, Ars Nouveau, or instrument mods).
2. Output of **`/runicclasses info <player>`**, **`/runicclasses validate`**, **`/runicclasses equipment validate`**, and (for kit issues) **`/runicclasses equipment explain <class> <player>`**.
3. Relevant excerpts from `logs/latest.log` (turning on `debugLogging = true` in `config/runicclasses-common.toml` if investigating class swaps or starter-bag decisions).
4. Your world's `serverconfig/runicclasses-server.toml` (and whether any datapack or KubeJS script overrides `classes/`, `starter_loadouts/`, or `loot_tables/bags/`).
