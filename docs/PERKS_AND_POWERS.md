# Perks, Powers & Class Mechanics

Runic Classes plugs directly into **Runic Skills'** registries, skill caps, progression formulas, and event loops when Runic Skills is installed—and automatically falls back to its built-in **native Forge single-track progression** (`1..40`, unlocked with vanilla XP via `/runicclasses progress`) when Runic Skills is absent. This guide covers how class Perks, Powers, combat rules, auras, item tags, and Bard performances work in gameplay.

---

## Class Perks & the Level 36 Capstone

All **78 class Perks** are registered into Runic Skills' `runicskills:perks` registry under unique `cls_<class>_<slug>` IDs and follow every standard Runic Skills rule:

### Fixed 6-Perk Ladder

Every class follows the same progression structure across its Primary and Secondary Aptitudes:

| Slot | Gate Aptitude | Default Level | Auto-Enabled? |
| :--- | :--- | :---: | :---: |
| **Perk 1** | Primary | `8` | Yes (at class confirm) |
| **Perk 2** | Secondary | `8` | Yes (at class confirm) |
| **Perk 3** | Primary | `16` | Toggle in Skills screen |
| **Perk 4** | Secondary | `16` | Toggle in Skills screen |
| **Perk 5** | Primary | `24` | Toggle in Skills screen |
| **Perk 6** | Secondary | `36` | Toggle in Skills screen (Capstone) |

- **Why Level 36 Matters:** Under Runic Skills' default cap of `32`, only members of a class can reach `36` in their two class Aptitudes thanks to the **`+8` cap raise** (`32 -> 40`).
- **Exclusivity:** `ContentGateHooks.perkAvailable` hides and disables all non-member class Perks immediately on both server and client.
- **Perk Budget Rules:** Starting Perks are **not exempt** if a server enforces `maxActivePerks` or `perksPerGlobalLevel`. If enabling a starting Perk would exceed your cap, it stays off until you free a slot.
- **Respecting Player Toggles & `/respec`:** Starting Perks turn on automatically when you first take the class—and again if you run Runic Skills' `/respec` (`RespecEvent`)—but if you manually turn a starting Perk off, Runic Classes leaves your toggle alone.

---

## Class Powers & Prerequisites

Each class adds **3 exclusive Powers** (one Mark, one Seal, one Crown) under its own school (`runicclasses:<class>`), competing for your normal **5 Mark / 3 Seal / 1 Crown** slots and **14 Power Point** budget:

![Cleric class panel showing Wisdom/Magic unlock thresholds and unlockable Perk tiers](/screenshots/docs/runic-classes/cleric-stoneborn-powers-panel.webp "Scrollable Class summary details every Perk tier (`Lv 8`, `Lv 16`, `Lv 36`) and Crown requirement.")

| Tier | PP Cost | Governing Skill Req (Default Cap `32`) | Additional Runic Skills Requirements |
| :--- | :---: | :--- | :--- |
| **Mark** | `1` PP | **40%** of base cap (`Lvl 13`) on Primary Aptitude | None |
| **Seal** | `2` PP | **65%** of base cap (`Lvl 21`) on Primary Aptitude | **Intelligence `>= 30%`** (`Lvl 10`) + **same-class Mark equipped** |
| **Crown** | `3` PP | **90%** of base cap (`Lvl 29`) on Primary Aptitude | **Total earned skill `>= 70%`** (`180` at `256`) + **same-class Seal equipped** |

- **No Exemptions:** Because Runic Classes sets `schoolId = runicclasses:<class>`, your class Seal requires your class Mark equipped, and your class Crown requires your class Seal equipped (when Runic Skills' `powerRequirePrerequisiteChain` is `true`).
- **Earned Global Levels:** With `classFreeLevelsCountAsEarned = false` (default), free starting levels from your class do **not** artificially accelerate your Power Point budget or Crown `180`-level gate.
- **Persisted Cooldowns & Memory:** Power internal cooldowns (ICDs) save through Runic Skills' `PowerCooldownDebt` across relogs and deaths. Wizard's **Studied Strike** remembers up to **`64`** killed entity types (`ClassState.studiedTypes`, oldest evicted first) across deaths and relogs.
- **Swapping Classes:** Leaving a class automatically unequips its Mark, Seal, and Crown and clears their active cooldowns and combat windows.

---

## Combat Math, Allies, & Lethal-Hit Lockout

### Outgoing & Incoming Damage Stacking

- **Outgoing Bonuses (`Hit`):** Percentage bonuses from your class Perks and Powers sum additively with each other and with Runic Skills' own outgoing percentages against the **unscaled** pre-multiplier hit: `flat + (unscaled + flat) * percent`. Bonuses never compound multiplicatively out of control.
- **Incoming Reductions (`Hit`):** Incoming reductions (e.g., Ranger's *Warden of the Wild*) sum together and cap at **`90%`** reduction (`amount * (1 - min(0.9, reduction))`).
- **Secondary Procs (`Combat.secondaryHurt`):** Direct bonus damage effects—Rogue's *Deathmark*, Ranger's *Second Arrow*, Druid's *Thorns* / *Thorned Mantle*, Sorcerer's *Arcane Upwelling* lightning, Warlock's *The Debt Comes Due*, and Artificer's *Arc Capacitor*—dispatch through Runic Skills' `DamageContext.Origin.OTHER_RUNIC_SECONDARY`, preventing infinite proc loops.

### Co-op-Safe Ally & Enemy Rules (`AllyPolicy`)

Class area buffs, heals, and attacks follow strict server-side targeting (`AllyPolicy` / `Combat.isEnemy`):
- **Allies (`AllyPolicy`):** Configurable via `combat.allyPolicy` (`TEAM_ONLY`, `TEAM_OR_PARTY` [default], `ALL_PLAYERS`). Under `TEAM_OR_PARTY`, allies include you, scoreboard teammates, same-party players (FTB Teams / allied teams), and your own tamed animals (`TamableAnimal`)—never unrelated strangers when teams/parties are active.
- **Enemies:** Living hostile mobs (`Enemy`), plus any mob currently targeting you or an ally. Passive mobs, armor stands, and non-hostile players are never hit by class AoE damage or debuffs.

### Shared 60-Second Lethal-Hit Lockout

Three class Perks prevent lethal damage:
- **Barbarian — Titan's Fury (`Lv 36`)**: Survive at `1` health + Strength II for `6s` (`300s` perk cooldown).
- **Cleric — Intercession (`Lv 36`)**: Survive with `50%` max health (`300s` perk cooldown).
- **Paladin — Oathkeeper (`Lv 36`)**: Saves an **allied player** within `8` blocks at `20%` health (`300s` perk cooldown on the Paladin).

All three participate in Runic Skills' shared **`runicskills.survive_lethal`** lockout (**`60s` / `1200` ticks**). Whichever survival rescue saves a player (from Runic Skills or Runic Classes) locks **all** lethal-survival Perks on that player for 60 seconds. None of them bypass void or `/kill` damage (`BYPASSES_INVULNERABILITY`).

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
| **Monk** | **Monk Weapons** | `#runicclasses:monk_weapons` (includes `runicclasses:reed_tonfa` and optional `epic_knights__japanese_armory:wood_tonfa`) works for **Deflect**, **Flurry**, **Opening Palm**, and **Quivering Strike** when held with an **empty off hand** and permitted by Runic Skills (`ATTACK`). **Open Hand** adds `+3` unarmed or `+1` with a Monk weapon—never both. Swords, katanas, and shields never qualify. |
| **Monk** | **Light Armor** | **Flowing Step** checks chest defense `< 6` (lighter than iron). **Perfect Form** checks all 4 armor slots (`head < 2`, `feet < 2`, `legs < 5`, `chest < 6`). |
| **Fighter** | **Weapon Drill** | Accepts `#minecraft:swords`, `#minecraft:axes`, `#forge:tools/spears`, `#spartanweaponry:spears`, and `#runicclasses:drill_weapons` (including `runicclasses:line_sword` plus optional Epic Knights short swords, steel arming swords, and katanas). |
| **Artificer** | **Spring Trap & Crafting** | **Spring Trap** accepts any `DiggerItem` (pickaxe, axe, shovel, hoe) or `#runicclasses:artificer_tools` (`runicclasses:rivet_mallet` plus optional `wood_heavywarhammer`, `stone_heavywarhammer`, `blacksmith_hammer`), never swords. **Keen Edge** and **Master Infuser** apply to non-armor damageable crafted gear (via Runic Skills' `ItemBonusTags.BONUS_DURABILITY` when installed, or native bonus durability tags when standalone). |
| **Druid** | **Nature & Crops** | **Bark Skin**, **Rooted**, and **Vine Lash** check `#runicclasses:natural_ground` (`#minecraft:dirt`, `#minecraft:leaves`, `#minecraft:logs`, `#minecraft:planks`). **Herb Craft** checks `#runicclasses:herb_foods`. **Lord of the Grove** ticks `#runicclasses:grove_crops`. |

---

## Bard Instrument Performances

When a **Bard** plays a supported musical instrument, server-verified performances drive three abilities through a shared **30-tick (`1.5s`) active performance window**:

1. **Battle Hymn (`Lv 16`):** Keeps the attack-speed aura refreshed on you and nearby allies while playing, without needing to swing a weapon.
2. **Crescendo (`Lv 36`):** Counts validated performance beats toward the `10`-hit party heal—throttled to **at most 1 beat every `20` ticks (`1/second`)** so chords or rapid notes cannot rush the heal.
3. **Opening Verse (Mark):** Starting a performance after **`10s` (`200` ticks)** out of combat grants Speed I (`4s`) to you and allies within `8` blocks, sharing its internal cooldown with the combat hit opener.

### Server Validation by Instrument Mod

| Mod / Item | What Counts | Anti-Spoof & Eligibility Checks |
| :--- | :--- | :--- |
| **Vanilla Goat Horn** | Starting to blow a `minecraft:goat_horn` (`LivingEntityUseItemEvent.Start`) | Merely holding a horn never counts; requires Runic Skills `USE` eligibility |
| **Genshin Instruments (`5.0` and `5.2+`)** | `NoteSoundPlayedEvent` & `HeldNoteSoundPlayedEvent` (`ATTACK` phase only), via `Genshin50ForgeBridge` (`5.0` Forge `EventBus`) or `Genshin52ArchitecturyBridge` (`5.2+` Architectury `Event` callbacks) | Requires active server session (`InstrumentOpenProvider` on `5.0`, `InstrumentEntityData` on `5.2+`), matching held item or placed instrument block within `8` blocks, and Runic Skills `USE` eligibility |
| **Immersive Melodies (`0.8.5+`)** | Active **sheet playback** (checked every `10` ticks) or **free-play** (`NoteBroadcastRequest` via optional mixin) | Sheet playback requires `playing=true`, `start_time <= now`, and non-empty `enabled_tracks`; free-play validates held `InstrumentItem`, MIDI tone `0..127`, velocity `1..127`, and `USE` eligibility |
| **Effective Instruments (`1.6.0+`)** | Enhances Genshin & Immersive Melodies | Blocks **broken instruments** (`EIDurability == 0`) across all paths; charges durability and triggers EI mobile auras on IM free-play & sheet play without double-charging Genshin notes |

---

## Caster Spell Branches & Vanilla Fallbacks

Every ability for **Sorcerer**, **Wizard**, **Cleric**, **Druid**, and **Warlock** works whether or not **Iron's Spells 'n Spellbooks** is installed:

| Class | Ability | With Iron's Spells Installed | Vanilla Fallback (No Iron's Spells) |
| :--- | :--- | :--- | :--- |
| **Sorcerer** | **Innate Reserves** (`Lv 8`) | `+10%` Max Mana (`irons_spellbooks:max_mana`) | Beneficial status effects last `+10%` longer |
| **Sorcerer** | **Surge** (`Lv 16`) | `10%` chance for cast spells to cost `0` mana | `10%` chance for thrown potions to be refunded (as thrown, before Volatile Blood) |
| **Sorcerer** | **Volatile Blood** (`Lv 24`) | Hit `<= 50%` HP empowers next spell within `60s` (`+1` level) | Hit `<= 50%` HP amplifies next thrown potion within `60s` (`+1` effect amplifier) |
| **Sorcerer** | **Cascade** (`Seal`) | Magic kills restore `20%` of Max Mana | Magic kills grant Haste II for `4s` |
| **Sorcerer** | **Arcane Upwelling** (`Crown`) | Triggers every `6th` spell cast | Triggers every `6th` magic damage hit |
| **Wizard** | **Arcane Focus** (`Lv 8`) | `+5%` Cooldown Reduction (`irons_spellbooks:cooldown_reduction`) | `+5%` XP Bonus (`runicskills:xp_bonus`) |
| **Wizard** | **Spell Economy** (`Lv 16`) | Spells cost `10%` less mana | Enchanting at an Enchanting Table refunds `1` level |
| **Wizard** | **Archmage** (`Lv 36`) | All cast spells gain `+1` spell level | Magic damage hits deal `+20%` damage |
| **Wizard** | **Recitation** (`Seal`) | Spell kills refund `50%` of that spell's cooldown | Magic kills grant Haste II for `5s` |
| **Wizard** | **Grand Working** (`Crown`) | `5` spell casts in `15s` make next spell (`30s`) `+2` levels and free | `5` magic hits in `15s` double (`+100%`) the damage of your next magic hit |
| **Cleric** | **Beacon** (`Crown`) | Triggered by Iron's `SpellHealEvent` on an ally or thrown healing potion | Triggered by thrown splash or lingering healing potion hitting near an ally |
