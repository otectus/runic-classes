# FAQ & Troubleshooting

## Starter Kits & Treasure Bags

### Why didn't I get a starter kit when I picked my class?
There are four common causes—run **`/runicclasses info`** (or have an operator check `/runicclasses info <player>`) to see which applies:
1. **You picked Classless first while `classlessGetsUniversalBag = true`:** Confirming Classless granted **Classless's unique Wayfarer gear** (`runicclasses:mile_club` + `runicclasses:wayfarer_*` set) and **Wayfarer's Knapsack** (`runicclasses:bags/classless`), consuming your one-time kit grant.
2. **You picked Classless while `classlessGetsUniversalBag = false`:** Classless intentionally grants nothing and holds your one-time grant until you use a Class Orb to choose one of the 13 classes.
3. **You played on the world before `0.2.0` (`LEGACY`):** Existing spent saves from `0.1.x` migrate cleanly with `gearStatus = LEGACY` and `suppliesStatus = LEGACY` so they never get double-granted. An operator can inspect or explicitly convert/re-issue gear with `/runicclasses equipment convert <player> <class>` or `/runicclasses bag give <player> <class> force` (see [Starter Migration](starter-migration.md)).
4. **Full inventory under `HOLD`, death mid-selection, or broken datapack tables:** If `starterEquipment.overflowPolicy = HOLD`, run **`/runicclasses equipment claim`** to withdraw held items. If you died mid-selection, delivery resumes on respawn. If a datapack override broke a loot table, supplies stay `PENDING` until an operator fixes it and runs `/reload` (while your core 5-piece gear still delivers).

### Why did I receive loose starter gear alongside (or instead of) a Treasure Bag?
In `0.2.0`, Runic Classes separates **essential starter gear** (your class's unique weapon + 4 armor pieces, plus Ranger arrows) from **supplies and extras**:
- Your **core 5-piece gear** is always delivered directly into your inventory/armor slots so it is usable immediately—even if Treasure Bags is absent or overridden by a modpack.
- **Supplies and extras** (provisions, optional shields, spellbooks, instruments, and pack bag overrides) wrap into a `treasurebags:treasure_bag` when Treasure Bags is installed, `runicclasses:<class>_kit` is loaded (not disabled by `disabledGroups`), and its `lootTable` still resolves cleanly. Run **`/runicclasses equipment explain <class> <player>`** or **`/runicclasses equipment verify`** for the full breakdown.

### My inventory was full when my kit arrived—did I lose items?
No. Overflow handling is governed by `starterEquipment.overflowPolicy` in `runicclasses-server.toml`:
- **`SAFE_DROP` (default):** Overflow items drop at your feet with zero pickup delay, owner-locked to your UUID, with a configurable finite lifespan (`overflowDropLifespanTicks = 12000` / 10 minutes) instead of eternal entity leakage. If an external mod cancels the item spawn, Runic Classes automatically captures the item into escrow so you can claim it with **`/runicclasses equipment claim`**.
- **`HOLD`:** Overflow items stay safely in your player capability escrow until you make room and run **`/runicclasses equipment claim`**.

### Why was my starter weapon or armor usable at Level 1, while upgraded weapons later show locks?
All **70 unique Runic Classes starter items** are listed explicitly in `data/runicskills/tags/items/auto_gate/excluded.json` and audited at Level 1 via **`/runicclasses equipment verify`**, so every class can equip and fight with its starter gear immediately. Optional higher-tier extras (like **Cleric's Healing Potion** at Fortune `4`, or **Spellbooks & Scrolls** when Iron's Spells or Ars Nouveau are installed) still respect Runic Skills' `canUseItemSilent` gates and optional mod presence. Run `/runicclasses equipment preview <class>` or `/runicclasses equipment explain <class> <player>` for a slot-by-slot breakdown.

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
