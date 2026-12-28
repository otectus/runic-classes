# FAQ & Troubleshooting

## Starter Kits & Treasure Bags

### Why didn't I get a starter kit when I picked my class?
There are four common causes—run **`/runicclasses info`** (or have an operator check `/runicclasses info <player>`) to see which applies:
1. **You picked Classless first while `classlessGetsUniversalBag = true`:** Confirming Classless granted **Classless's unique Wayfarer gear** (`runicclasses:mile_club` + `runicclasses:wayfarer_*` set) and **Wayfarer's Knapsack** (`runicclasses:bags/classless`), consuming your one-time kit grant.
2. **You picked Classless while `classlessGetsUniversalBag = false`:** Classless intentionally grants nothing and holds your one-time grant until you use a Class Orb to choose one of the 13 classes.
3. **You played on the world before `0.2.0` (`LEGACY`):** Existing spent saves from `0.1.x` migrate cleanly with `gearStatus = LEGACY` and `suppliesStatus = LEGACY` so they never get double-granted. A level-3 operator can convert an unopened legacy bag with `/runicclasses equipment convert <player> <class>`, or a level-2 operator can grant extra supplies with `/runicclasses bag give <player> <class> force` (see [Starter Migration](starter-migration.md)).
4. **Full inventory under `HOLD`, death mid-selection, or broken datapack tables:** If `starterEquipment.overflow = HOLD` (or `SAFE_DROP` rejected an unsafe floor), run **`/runicclasses equipment claim`** to withdraw held items. If you died mid-selection, delivery resumes on respawn. If a datapack override broke a loot table (or violated `SupplyPlan` rules), supplies stay owed until an operator fixes it and runs `/reload` (while your core 5-piece gear still delivers).

### Why did I receive loose starter gear alongside (or instead of) a Treasure Bag?
Since `0.2.0`, Runic Classes separates **essential starter gear** (your class's unique weapon + 4 armor pieces, plus Ranger arrows) from **supplies and extras**:
- Your **core 5-piece gear** is always delivered directly into your armor/hotbar/inventory slots so it is usable immediately—even if Treasure Bags is absent or overridden by a modpack.
- **Supplies and extras** (provisions, optional shields, spellbooks, instruments, and pack bag overrides) wrap into a `treasurebags:treasure_bag` when Treasure Bags is installed, `runicclasses:<class>_kit` is loaded (not disabled by `disabledGroups`), and its `lootTable` passes `SupplyPlan` validation. Run **`/runicclasses equipment explain <class> <player>`** or **`/runicclasses equipment verify`** for the full breakdown.

### My inventory was full when my kit arrived—did I lose items?
No. Overflow handling is governed by `starterEquipment.overflow` in `runicclasses-server.toml`:
- **`SAFE_DROP` (default):** Overflow items drop on a verified safe loaded floor at your feet with zero pickup delay, owner-locked to your UUID, using Minecraft's standard finite lifespan (**`6000` ticks / 5 minutes**) instead of eternal entity leakage. If your floor is hazardous (lava, fire, void, portals, cactus, suffocating blocks, unloaded chunk) or an external mod cancels the item spawn, Runic Classes automatically retains the remainder in escrow (`PARTIAL`) so you can claim it with **`/runicclasses equipment claim`**.
- **`HOLD`:** Overflow items stay safely in your player capability escrow (`ClassState.remaining`) until you make room and run **`/runicclasses equipment claim`** (also auto-retried on login/reconciliation when space opens).

### Why was my starter weapon or armor usable at Level 1, while upgraded weapons later show locks?
All **70 unique Runic Classes starter items** are listed explicitly in `data/runicskills/tags/items/auto_gate/excluded.json` and audited at Level 1 via **`/runicclasses equipment verify`**, so every class can equip and fight with its starter gear immediately. Optional higher-tier extras (like **Cleric's Healing Potion** at Fortune `4`, or **Spellbooks & Scrolls** when Iron's Spells or Ars Nouveau are installed) still respect Runic Skills' `canUseItemSilent` gates and optional mod presence. Run `/runicclasses equipment preview <class>` or `/runicclasses equipment explain <class> <player>` for a slot-by-slot breakdown.

---

## Standalone Forge Mode, Re-Picking & Progression

### How do I open the class chooser or progression screen without Origins or Runic Skills?
Runic Classes registers **no custom keybinds of its own** (`O` belongs to Origins; `Y` belongs to Runic Skills):
- **Choosing your class on bare Forge:** The built-in class chooser opens automatically on your first eligible login. If you press **Cancel** or `Escape` before picking, run **`/runicclasses select`** to reopen it. Once chosen, craft and right-click a **Class Orb** to switch classes (pressing `Escape` on the native chooser never consumes the Orb or clears your current class).
- **Leveling and equipping Perks/Powers on bare Forge:** Run **`/runicclasses progress`** to open the native progression screen. Effective rank runs from `8` to `36` (`2` vanilla XP levels per promotion, reduced by Bard/Wizard discount banking); Perks unlock at `8`/`8`/`16`/`16`/`24`/`36`, and Mark/Seal/Crown unlock in sequence at `13`/`21`/`29`.

### Why did one of my Aptitudes drop from `40` to `32` after using a Class Orb?
Under Runic Skills, a class raises its two Aptitudes' level caps by `+8` (from `32` to `40` under default settings). When you leave a class with a **Class Orb**, its `+8` cap bonus leaves first and any Aptitude above the base `32` cap clamps back down to `32` without an XP refund. All purchased levels at or below `32` stay intact, and any **unexpired Power cooldown debts** are preserved across swaps.

### Why can't I see another class's Perks or Powers?
All `78` class Perks and `39` class Powers are **class-exclusive** (`ContentGateHooks`). Only active members of that class see them in the Skills (`Y`) and Powers screens (or `/runicclasses progress` in standalone mode).

### Why is my Class Seal or Crown still locked when my Primary Aptitude is high enough?
Under **Runic Skills**, Class Powers follow every standard Runic Skills gate with no exemptions:
- **Seal** requires **65%** of base cap on your Primary Aptitude (`21` at `32`), **Intelligence `>= 30%`** (`10`), your **same-class Mark equipped**, and **`2` Power Points**.
- **Crown** requires **90%** of base cap on your Primary Aptitude (`29` at `32`), **`180` earned global levels** (`70%` of `256`), your **same-class Seal equipped**, and **`3` Power Points**.
Note that with default `classFreeLevelsCountAsEarned = false`, your free starting class levels (`+14`) do **not** count toward the `180`-level Crown gate or Power Point budget. *(In standalone Forge without Runic Skills, Seal requires rank `21` + Mark equipped and Crown requires rank `29` + Mark and Seal equipped.)*

### Why did my starting Perks re-enable after `/respec`?
When you run Runic Skills' `/respec`, Runic Classes listens to `RespecEvent` and automatically restores your class's starting level `8` Aptitudes and re-enables your two starting Perks (unless your server's `maxActivePerks` cap is already full).

---

## Allies, MCA Reborn, Bard Instruments & Datapacks

### Which MCA Reborn villagers count as allies, and which abilities affect them?
Added in **`0.2.1`**, Runic Classes recognizes living, non-hostile MCA Reborn villagers (`VillagerEntityMCA`) who are your (or an allied player's) **spouse, engaged/promised partner, immediate/blood family, active follower, job-assigned worker, friendly village guard/archer/hired mercenary in good standing, or befriended villager** (at least MCA's friend hearts threshold, default `40`, with non-negative village reputation). Hostile villagers, `mca:outlaw`, villagers with negative hearts/reputation, deceased family nodes, and `ZombieVillagerEntityMCA` are strictly excluded.
- Eligible MCA allies receive buffs, heals, and ally-damaged reactions from Fighter (*Bulwark Call*), Bard (*Battle Hymn*, *Hexbreaking Hymn*, *Crescendo*, *Opening Verse*, *Anthem*), Cleric (*Radiant Burst*, *Ward of Light*, *Beacon*), and Paladin (*Laying of Hands*, *Valiant Presence*, *Aegis*, *Avatar of the Oath*).
- Paladin's **Oathkeeper** lethal-hit rescue applies to **allied players** only.

### Why didn't Bard's *Silver Tongue* discount a Wandering Trader or Numismatic Overhaul coin offer?
- **Wandering Traders** are intentionally excluded (`!(v instanceof WanderingTrader)`); *Silver Tongue* discounts vanilla villagers, **MCA Reborn** villagers, and other `AbstractVillager` merchants within `8` blocks.
- **Numismatic Overhaul + Runecraft Core:** When **Runecraft Core** (`runecraftcore`) is installed, *Silver Tongue* skips `numismaticoverhaul` coin offers so coin haggling defers cleanly to Runecraft Core's `VillagerCoinHagglerMixin` without double-discounting or conflicting. Without Runecraft Core, coin offers are discounted normally.

### Why don't Bard abilities trigger when I hold an instrument or spam chords?
- **Goat Horns** only count when you actively begin blowing them (`LivingEntityUseItemEvent.Start`).
- **Immersive Melodies** counts active sheet playback (`playing = true`, enabled tracks) or genuine free-play notes while held.
- **Genshin Instruments (`5.0` and `5.2+`)** validates active server sessions (`InstrumentOpenProvider` via `Genshin50ForgeBridge` on `5.0`; `InstrumentEntityData` via `Genshin52ArchitecturyBridge` on `5.2+`), a matching held item or placed instrument within `8` blocks, and `USE` eligibility.
- **Effective Instruments** blocks broken instruments (`EIDurability == 0`) across all paths.
- **Crescendo** is intentionally throttled to **at most 1 beat per second (`20` ticks)** so playing fast chords cannot rush the 10-beat heal.

### I edited a class or starter loadout JSON and nothing changed after `/reload`!
Both `ClassDefinitionLoader` (`data/runicclasses/classes/*.json`) and `LoadoutManager` (`data/runicclasses/starter_loadouts/*.json`) are **fail-closed**: if any file in the reload has a schema or validation error, the entire reload is rejected and the last valid snapshot stays live so players never lose their class grants. Check `latest.log` or run **`/runicclasses validate`** and **`/runicclasses equipment validate`** to see the exact file and field error.

---

## Bug-Report Checklist

When reporting an issue on the [issue tracker](https://github.com/otectus/runic-classes/issues), include:
1. Minecraft, Forge, and **Runic Classes** versions, plus which optional mods are installed (Origins, Runic Skills, Runic Races, MCA Reborn, Runecraft Core, Epic Knights, Treasure Bags, Iron's Spells, Ars Nouveau, or instrument mods).
2. Output of **`/runicclasses info <player>`**, **`/runicclasses diagnostics`**, **`/runicclasses validate`**, **`/runicclasses equipment validate`**, **`/runicclasses equipment verify`**, and (for kit issues) **`/runicclasses equipment explain <class> <player>`**.
3. Relevant excerpts from `logs/latest.log` (turning on `debugLogging = true` in `config/runicclasses-common.toml` if investigating class swaps or starter-grant decisions).
4. Your world's `serverconfig/runicclasses-server.toml` (and whether any datapack or KubeJS script overrides `classes/`, `starter_loadouts/`, or `loot_tables/bags/`).
