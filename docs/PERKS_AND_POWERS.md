# Perks, Powers & Class Mechanics

Runic Classes plugs directly into **Runic Skills'** registries, skill caps, progression formulas, and event loops when Runic Skills is installed—and automatically runs its built-in **standalone Forge progression** (`NativeProgressionHost`, effective rank `8..36` via `/runicclasses progress`) when Runic Skills is absent. This guide covers how class Perks, Powers, combat rules, `AllyPolicy` (including MCA Reborn villagers), auras, item tags, and Bard performances work in gameplay.

---

## Class Perks & the Level 36 Capstone

When Runic Skills is installed, all **78 class Perks** register into Runic Skills' `runicskills:perks` registry under unique `cls_<class>_<slug>` IDs and follow every standard Runic Skills rule. In standalone Forge mode, the same 78 Perks run natively via `NativeProgressionHost`.

### Fixed 6-Perk Ladder

Every class follows the same progression structure across its Primary and Secondary Aptitudes (or effective class rank in standalone mode):

| Slot | Gate Aptitude (Runic Skills) | Default Level / Rank | Auto-Enabled? |
| :--- | :--- | :---: | :---: |
| **Perk 1** | Primary | `8` | Yes (at class confirm) |
| **Perk 2** | Secondary | `8` | Yes (at class confirm) |
| **Perk 3** | Primary | `16` | Toggle in Skills / Progress screen |
| **Perk 4** | Secondary | `16` | Toggle in Skills / Progress screen |
| **Perk 5** | Primary | `24` | Toggle in Skills / Progress screen |
| **Perk 6** | Secondary | `36` | Toggle in Skills / Progress screen (Capstone) |

- **Why Level 36 Matters (Runic Skills):** Under Runic Skills' default cap of `32`, only members of a class can reach `36` in their two class Aptitudes thanks to the **`+8` cap raise** (`32 -> 40`).
- **Exclusivity:** `ContentGateHooks.perkAvailable` hides and disables all non-member class Perks immediately on both server and client.
- **Perk Budget Rules (Runic Skills):** Starting Perks are **not exempt** if a server enforces `maxActivePerks` or `perksPerGlobalLevel`. If enabling a starting Perk would exceed your cap, it is tracked in `pendingStartingPerks` and retried when a slot opens without overriding manual player toggles.
- **Respecting Player Toggles & `/respec`:** Starting Perks turn on automatically when you first take the class—and again if you run Runic Skills' `/respec` (`RespecEvent`)—but if you manually turn a starting Perk off, Runic Classes leaves your toggle alone.

### Standalone Forge Progression (`NativeProgressionHost`)

When Runic Skills is absent:
- Permanent earned rank starts at `1` (`earnedSteps = 0..28`). For any playable class, effective rank is **`8 + earnedSteps`** (`8..36`); while Classless, progress is preserved but inactive.
- Each promotion in `/runicclasses progress` costs **`2` vanilla XP levels** (`BASE_PROMOTION_HUNDREDTHS = 200`). Bard's **Quick Study** (`5%`) and Wizard's **Prodigy** (`10%`) accumulate hundredths-of-a-level discount credit; once `100` hundredths accumulate, the next promotion costs `1` level instead of `2`.
- Unlocked Perks are active by default and can be toggled on/off per Perk in `/runicclasses progress`.
- Native gameplay hooks handle non-Runic-Skills equivalents automatically:
  - `NativeWearMixin`: Fighter's **Quartermaster** (`10%` armor wear avoidance), Artificer's **Keen Edge** (`runicclasses.bonusDurability` tag), and Artificer's **Steady Hands** (`10%` wear avoidance on non-starter digging/Artificer tools), capped at `90%`.
  - `NativeEnchantingMixin`: Wizard's **Scholar's Eye** (`+1` effective enchanting-table power).
  - `NativeEffectHooks`: Artificer's **Field Notes** (`+5%` XP), Wizard's **Arcane Focus** vanilla fallback (`+5%` XP), and Artificer's **Tinker's Eye** (`-10%` anvil break chance).
  - `KitDispatcher.onHurt`: Sorcerer's **Arcane Skin** (`10%`) and Wizard's **Counter-Ward** (`15%`) magic damage reduction.

---

## Class Powers & Prerequisites

Each class adds **3 exclusive Powers** (one Mark, one Seal, one Crown) under its own school (`runicclasses:<class>`):

![Cleric class panel showing Wisdom/Magic unlock thresholds and unlockable Perk tiers](/screenshots/docs/runic-classes/cleric-stoneborn-powers-panel.webp "Scrollable Class summary details every Perk tier (`Lv 8`, `Lv 16`, `Lv 36`) and Crown requirement.")

### With Runic Skills Installed

Class Powers compete for your normal **5 Mark / 3 Seal / 1 Crown** slots and **14 Power Point** budget with no exemptions:

| Tier | PP Cost | Governing Skill Req (Default Cap `32`) | Additional Runic Skills Requirements |
| :--- | :---: | :--- | :--- |
| **Mark** | `1` PP | **40%** of base cap (`Lvl 13`) on Primary Aptitude | None |
| **Seal** | `2` PP | **65%** of base cap (`Lvl 21`) on Primary Aptitude | **Intelligence `>= 30%`** (`Lvl 10`) + **same-class Mark equipped** |
| **Crown** | `3` PP | **90%** of base cap (`Lvl 29`) on Primary Aptitude | **Total earned skill `>= 70%`** (`180` at `256`) + **same-class Seal equipped** |

- **Earned Global Levels:** With `classFreeLevelsCountAsEarned = false` (default), free starting levels from your class do **not** artificially accelerate your Power Point budget or Crown `180`-level gate.

### Standalone Forge (Without Runic Skills)

| Tier | Required Effective Rank | Prerequisite |
| :--- | :---: | :--- |
| **Mark** | `13` | None |
| **Seal** | `21` | Same-class **Mark** equipped |
| **Crown** | `29` | Same-class **Mark** and **Seal** equipped |

Unequipping your Mark automatically unequips your Seal and Crown (and unequipping your Seal unequips your Crown), closing active consumable power windows while keeping live cooldown debts intact.

### Persisted Cooldowns, Memory & Class Swaps

- **Persisted Cooldowns & Memory:** Power internal cooldowns (ICDs) save through Runic Skills' `PowerCooldownDebt` and `ClassState.cooldownUntil` across relogs, deaths, and class swaps. Wizard's **Studied Strike** remembers up to **`64`** killed entity types (`ClassState.studiedTypes`, oldest evicted first) across deaths and relogs.
- **Swapping Classes:** Leaving a class automatically unequips its Mark, Seal, and Crown and clears active combat windows while **preserving unexpired Power cooldown debts** so swapping classes cannot reset cooldowns.

---

## Combat Math, Allies, & Lethal-Hit Lockout

### Outgoing & Incoming Damage Stacking

- **Outgoing Bonuses (`Hit`):** Percentage bonuses from your class Perks and Powers sum additively with each other and with Runic Skills' own outgoing percentages against the **unscaled** pre-multiplier hit: `flat + (unscaled + flat) * percent`. Bonuses never compound multiplicatively out of control.
- **Incoming Reductions (`Hit`):** Incoming reductions (e.g., Ranger's *Warden of the Wild*, native Magic Resist) sum together and cap at **`90%`** reduction (`amount * (1 - min(0.9, reduction))`).
- **Final-Damage Negation Ordering:** `KitDispatcher.onDamage` evaluates negation hooks (such as Monk's *Perfect Form*) **first**; if final damage is reduced to `0`, aggressor tracking, threshold triggers, and on-hit healing bail immediately.
- **Secondary Procs (`Combat.secondaryHurt`):** Direct bonus damage effects—Rogue's *Deathmark*, Ranger's *Second Arrow*, Druid's *Thorns* / *Thorned Mantle*, Sorcerer's *Arcane Upwelling* lightning, Warlock's *The Debt Comes Due*, and Artificer's *Arc Capacitor*—dispatch through a scoped secondary-damage guard (`DamageContext.Origin.OTHER_RUNIC_SECONDARY` under Runic Skills, or thread-local recursion guard when standalone) and restore `invulnerableTime` if hurt is refused/canceled.

### Co-op-Safe Ally & Enemy Rules (`AllyPolicy`)

Class area buffs, heals, and attacks follow strict server-authoritative targeting (`AllyPolicy` / `Combat.isEnemy`):

- **Allies (`AllyPolicy.isAlly`):**
  1. **Self.**
  2. **Tamed animals** (`TamableAnimal`) owned by you or by an allied player.
  3. **Allied players:** Another living, non-spectator player who shares a non-null vanilla scoreboard team with you (`member.getTeam() != null && member.isAlliedTo(other)`), OR—when **both** players are unteamed—explicit mutual party consent (`AllyPolicy.addPartyConsent` / registered external party provider). Conflicting or one-sided scoreboard teams always override party consent, untagged strangers never qualify without consent, and PvP flags are never treated as faction consent.
  4. **Friendly MCA Reborn villagers (`mca`, added in `0.2.1`):** Living, non-hostile `VillagerEntityMCA` who are your (or an allied player's) **spouse / engaged / promised partner**, **immediate or blood family** in `FamilyTree`, **actively following** (`PLAYER_FOLLOWING`) or **job/chore-assigned** (`getJobAssigner`), **friendly village guards, archers, or hired mercenaries** in good standing (non-negative home-village reputation), or **befriended villagers** (`hearts >= heartsToBeConsideredAsFriend`, default `40`, with non-negative village reputation).
     - **Strict MCA exclusions:** `isHostile()`, `mca:outlaw`, villagers targeting you or an allied player, guard enemies (`GuardEnemiesSensor.isGuardEnemy`), villagers with negative hearts, deceased `FamilyTreeNode` entries, and `ZombieVillagerEntityMCA` never qualify as allies.
     - **Abilities supporting MCA villager allies:** Fighter *Bulwark Call*, Bard *Battle Hymn*, *Hexbreaking Hymn*, *Crescendo*, *Opening Verse*, and *Anthem*, Cleric *Radiant Burst*, *Ward of Light*, and *Beacon*, and Paladin *Laying of Hands*, *Valiant Presence*, *Aegis*, and *Avatar of the Oath*. *(Paladin's **Oathkeeper** death rescue stays scoped to allied players only; Paladin's **Righteous Blow** aggressor tracking records mobs that wounded players or tamed pets.)*
- **Enemies (`Combat.isEnemy`):** Living hostile mobs (`Enemy`), plus any mob currently targeting you or an ally (including an allied MCA villager). Passive mobs, armor stands, allies, and non-hostile players are never hit by class AoE damage or debuffs.

### Shared 60-Second Lethal-Hit Lockout & High-Priority Death Rescue

Three class Perks prevent lethal damage:
- **Barbarian — Titan's Fury (`Lv 36`)**: Survive at `1` health + Strength II for `6s` (`300s` perk cooldown).
- **Cleric — Intercession (`Lv 36`)**: Survive with `50%` max health (`300s` perk cooldown).
- **Paladin — Oathkeeper (`Lv 36`)**: Saves an **allied player** within `8` blocks at `20%` health (`300s` perk cooldown on the Paladin).

Key invariants:
- **`EventPriority.HIGH` (`0.2.1`):** `KitDispatcher.onDeath` runs at `EventPriority.HIGH` so class death-rescue abilities cancel lethal damage **before** `NORMAL`/`LOWEST` death observers (such as gravestone, corpse, or death-penalty listeners) execute.
- **Shared `60s` (`1200`-tick) Lockout:** All three participate in the shared `runicskills.survive_lethal` lockout (coordinated with Runic Skills when installed, or enforced via `ClassState.cooldownUntil` when standalone). Whichever survival rescue saves a player locks **all** lethal-survival Perks on that player for 60 seconds.
- **Unsurvivable Damage:** None of them bypass void or `/kill` damage (`BYPASSES_INVULNERABILITY`).

---

## Custom Class Auras (Mob Effects)

Runic Classes registers three beneficial status effects (`RCEffects`) used by party support abilities:

| Effect ID | Name | Source | Duration & Mechanics |
| :--- | :--- | :--- | :--- |
| `runicclasses:battle_hymn` | **Battle Hymn** | Bard (`Battle Hymn`, `Lv 16`) | `+8%` Attack Speed (`MULTIPLY_TOTAL`) to Bard and allies within `8` blocks while in combat or performing |
| `runicclasses:valiant_presence` | **Valiant Presence** | Paladin (`Valiant Presence`, `Lv 16`) | `+1` Armor (`ADDITION`) to Paladin and allies within `6` blocks |
| `runicclasses:beacon` | **Beacon** | Cleric (`Beacon`, Crown) | `+15%` outgoing damage to Cleric and allies within `8` blocks for `8s` (applied alongside Regeneration I) |

---

## Tag-Driven & Armor-Restricted Mechanics

| Class | Mechanic | Rule & Tag |
| :--- | :--- | :--- |
| **Monk** | **Monk Weapons** | `#runicclasses:monk_weapons` (includes `runicclasses:reed_tonfa` and optional `epic_knights__japanese_armory:wood_tonfa`) works for **Deflect**, **Flurry**, **Opening Palm**, and **Quivering Strike** when held with an **empty off hand** and permitted (`ATTACK`). **Open Hand** adds `+3` unarmed or `+1` with a Monk weapon—never both. Swords, katanas, and shields never qualify. |
| **Monk** | **Light Armor** | **Flowing Step** checks chest defense `< 6` (lighter than iron). **Perfect Form** checks all 4 armor slots (`head < 2`, `feet < 2`, `legs < 5`, `chest < 6`). |
| **Fighter** | **Weapon Drill** | Accepts `#minecraft:swords`, `#minecraft:axes`, `#forge:tools/spears`, `#spartanweaponry:spears`, and `#runicclasses:drill_weapons` (including `runicclasses:line_sword`, `runicclasses:vow_brand`, `runicclasses:cleft_hatchet`, plus optional Epic Knights short swords, steel arming sword, and katanas). |
| **Artificer** | **Spring Trap & Crafting** | **Spring Trap** accepts any `DiggerItem` (pickaxe, axe, shovel, hoe) or `#runicclasses:artificer_tools` (`runicclasses:rivet_mallet` plus optional `wood_heavywarhammer`, `stone_heavywarhammer`, `blacksmith_hammer`), never swords. **Keen Edge** and **Master Infuser** apply to non-armor, non-starter (`!#runicclasses:starter_gear`) damageable crafted gear. |
| **Druid** | **Nature & Crops** | **Bark Skin**, **Rooted**, and **Vine Lash** check `#runicclasses:natural_ground` (`#minecraft:dirt`, `#minecraft:leaves`, `#minecraft:logs`, `#minecraft:planks`). **Herb Craft** checks `#runicclasses:herb_foods`. **Lord of the Grove** ticks `#runicclasses:grove_crops` via a chunk-safe scan budgeted at `<= 81` block checks per tick. |

---

## Bard Instrument Performances & Villager Trading

### Bard Instrument Performances

When a **Bard** plays a supported musical instrument, server-verified performances drive three abilities through a shared **30-tick (`1.5s`) active performance window**:

1. **Battle Hymn (`Lv 16`):** Keeps the attack-speed aura refreshed on you and nearby allies while playing, without needing to swing a weapon.
2. **Crescendo (`Lv 36`):** Counts validated performance beats toward the `10`-hit party heal—throttled to **at most 1 beat every `20` ticks (`1/second`)** so chords or rapid notes cannot rush the heal.
3. **Opening Verse (Mark):** Starting a performance after **`10s` (`200` ticks)** out of combat grants Speed I (`4s`) to you and allies within `8` blocks, sharing its internal cooldown with the combat hit opener.

### Server Validation by Instrument Mod

| Mod / Item | What Counts | Anti-Spoof & Eligibility Checks |
| :--- | :--- | :--- |
| **Vanilla Goat Horn** | Starting to blow a `minecraft:goat_horn` (`LivingEntityUseItemEvent.Start`) | Merely holding a horn never counts; requires `USE` eligibility |
| **Genshin Instruments (`5.0` and `5.2+`)** | `NoteSoundPlayedEvent` & `HeldNoteSoundPlayedEvent` (`ATTACK` phase only), via `Genshin50ForgeBridge` (`5.0` Forge `EventBus`) or `Genshin52ArchitecturyBridge` (`5.2+` Architectury `Event` callbacks) | Requires active server session (`InstrumentOpenProvider` on `5.0`, `InstrumentEntityData` on `5.2+`), matching held item or placed instrument block within `8` blocks, and `USE` eligibility |
| **Immersive Melodies (`0.8.5+`)** | Active **sheet playback** (checked every `10` ticks) or **free-play** (`NoteBroadcastRequest` via optional mixin) | Sheet playback requires `playing=true`, `start_time <= now`, and non-empty `enabled_tracks`; free-play validates held `InstrumentItem`, MIDI tone `0..127`, velocity `1..127`, and `USE` eligibility |
| **Effective Instruments (`1.6.0+`)** | Enhances Genshin & Immersive Melodies | Blocks **broken instruments** (`EIDurability == 0`) across all paths; charges durability and triggers EI mobile auras on IM free-play & sheet play without double-charging Genshin notes |

### Bard `Silver Tongue` Trade Discount Hardening (`0.2.1`)

- Applies when a Bard opens a `MerchantMenu` with any `AbstractVillager` within `8` blocks whose `tradingPlayer` is the Bard, **excluding `WanderingTrader`**—covering vanilla villagers, **MCA Reborn** villagers, and other modded villagers.
- `TradeDiscountTracker` tracks every applied `specialPriceDiff` delta per player/container and rolls it back cleanly on `PlayerContainerEvent.Close`, logout, and server stop, preventing duplicate opens or non-resetting villagers from double-stacking discounts while never overcharging subsequent customers after vanilla `resetSpecialPrices()`.
- When **Runecraft Core (`runecraftcore`)** is loaded, `Silver Tongue` skips `numismaticoverhaul` coin offers so coin haggling defers to Runecraft Core's `VillagerCoinHagglerMixin`. Without Runecraft Core, coin offers receive the normal discount.

---

## Caster Spell Branches & Vanilla Fallbacks

Every ability for **Sorcerer**, **Wizard**, **Cleric**, **Druid**, and **Warlock** works whether or not **Iron's Spells 'n Spellbooks** is installed:

| Class | Ability | With Iron's Spells Installed | Vanilla Fallback (No Iron's Spells) |
| :--- | :--- | :--- | :--- |
| **Sorcerer** | **Innate Reserves** (`Lv 8`) | `+10%` Max Mana (`irons_spellbooks:max_mana`) | Beneficial status effects last `+10%` longer |
| **Sorcerer** | **Surge** (`Lv 16`) | `10%` chance for cast spells to cost `0` mana | `10%` chance for genuinely paid thrown potions (`UseReceipt`) to be refunded (as thrown, before Volatile Blood) |
| **Sorcerer** | **Volatile Blood** (`Lv 24`) | Hit `<= 50%` HP empowers next spell within `60s` (`+1` level) | Hit `<= 50%` HP amplifies next thrown potion within `60s` (`+1` effect amplifier, written cleanly once) |
| **Sorcerer** | **Cascade** (`Seal`) | Magic kills restore `20%` of Max Mana | Magic kills grant Haste II for `4s` |
| **Sorcerer** | **Arcane Upwelling** (`Crown`) | Triggers every `6th` spell cast | Triggers every `6th` magic damage hit |
| **Wizard** | **Arcane Focus** (`Lv 8`) | `+5%` Cooldown Reduction (`irons_spellbooks:cooldown_reduction`) | `+5%` XP Bonus (`runicskills:xp_bonus` or native XP pickup hook) |
| **Wizard** | **Spell Economy** (`Lv 16`) | Spells cost `10%` less mana | Genuinely paid survival enchanting at an Enchanting Table (`PaidEnchantMixin`) refunds `1` level |
| **Wizard** | **Archmage** (`Lv 36`) | All cast spells gain `+1` spell level | Magic damage hits deal `+20%` damage |
| **Wizard** | **Recitation** (`Seal`) | Spell kills refund `50%` of that spell's cooldown | Magic kills grant Haste II for `5s` |
| **Wizard** | **Grand Working** (`Crown`) | `5` spell casts in `15s` make next spell (`30s`) `+2` levels and free | `5` magic hits in `15s` double (`+100%`) the damage of your next magic hit |
| **Cleric** | **Beacon** (`Crown`) | Triggered by Iron's `SpellHealEvent` on another ally or verified splash healing potion | Triggered by a thrown splash/lingering healing potion positively healing another ally (`UseReceipt`) |
