# Playable Classes

Runic Classes offers **13 playable classes** plus **Classless**. Every class is **purely positive** (zero penalties or stat reductions), carries its own **bespoke class emblem** (`runicclasses:emblem_<class>`), and ships with a **unique starter weapon and coordinated 4-piece armor set** usable at Level 1.

- **With Runic Skills installed:** Two distinct Runic Skills Aptitudes (`Building` stays unassigned) begin at **level `8`**, their individual level caps rise by **`+8`** (`32 -> 40` under defaults), and your global level budget extends by the actual free levels granted (`grantPrimary + grantSecondary`, up to `+14`) while `classFreeLevelsCountAsEarned = false` keeps Power Point and Crown thresholds fair.
- **Standalone Forge (without Runic Skills):** Runic Classes runs a built-in single-track class progression (`/runicclasses progress`) where permanent earned rank starts at `1` and your effective class rank starts at **`8`** and advances to **`36`** (`28` promotion steps costing `2` vanilla XP levels each, with Bard/Wizard discount banking), unlocking the same **6 class-exclusive Perks** and **3 class-exclusive Powers** (`13`/`21`/`29`) without requiring Runic Skills or Origins.
- **6 Class-Exclusive Perks:** Invisible and unusable to non-members. Two start active at **level `8`**, and four unlock at **16 (Primary), 16 (Secondary), 24 (Primary), and 36 (Secondary)**. Under Runic Skills' default cap of `32`, level `36` is reachable only thanks to your class's `+8` cap raise.
- **3 Class-Exclusive Powers:** One **Mark** (`1` PP), one **Seal** (`2` PP), and one **Crown** (`3` PP), governed by the class's **Primary** Aptitude and sharing the class's own Power school (`runicclasses:<class>`).

---

## Quick Class Comparison

![Choose your Class screen showcasing the Monk martial artist kit, wood tonfa, and powers](/screenshots/docs/runic-classes/monk-class-selection.webp "Detailed class breakdown lists starting Aptitude levels, Class Perks, and active Class Powers.")

| Class | Primary (Powers) | Secondary | Craft | Combat & Support Identity | Badge Color |
| :--- | :--- | :--- | :--- | :--- | :---: |
| [Barbarian](#barbarian) | Strength | Constitution | Fury | Low-health melee brawler, sprint knockback, lethal-hit survival | `#A33A2A` |
| [Fighter](#fighter) | Strength | Endurance | Drill | Weapon mastery, shield ripostes, armor toughness, critical bursts | `#8C94A3` |
| [Monk](#monk) | Dexterity | Endurance | Breath | Bare-hand & tonfa combos, light armor mobility, projectile deflect | `#D9822B` |
| [Rogue](#rogue) | Dexterity | Fortune | Edgework | Backstabs, dodge & lucky crits, Looting bonuses, stealth openers | `#4B5263` |
| [Ranger](#ranger) | Dexterity | Wisdom | The Long Watch | Long-range bow damage, Glowing quarry marks, tamed pet buffs | `#4F7A3A` |
| [Bard](#bard) | Intelligence | Fortune | Cadence | Combat & instrument auras, XP/villager discounts, party healing | `#B25FA8` |
| [Cleric](#cleric) | Wisdom | Magic | Rites | Anti-undead strikes, extended buffs, party shields & Beacon heal buff | `#E0C25A` |
| [Druid](#druid) | Magic | Endurance | The Green Covenant | Natural-ground armor/regen, thorns, rain regen, faster crop growth | `#5FA03E` |
| [Sorcerer](#sorcerer) | Magic | Constitution | Wild Vein | Max mana, free-cast procs, magic lifesteal & Arcane Upwelling | `#E36C2A` |
| [Warlock](#warlock) | Magic | Fortune | The Bargain | Blindness immunity, Weakness curses, kill sustain & low-HP burst | `#6B3FA0` |
| [Wizard](#wizard) | Intelligence | Magic | The Study | Enchanting power, spell cost/cooldown cuts, +1/+2 spell-level bursts | `#3E5FBF` |
| [Artificer](#artificer) | Intelligence | Tinkering | Infusions | XP & repair efficiency, crafted durability/Unbreaking, mining speed | `#C8713F` |
| [Paladin](#paladin) | Constitution | Wisdom | The Oath | Party armor aura, shield healing, Laying of Hands, ally death save | `#F0D27A` |
| [Classless](#classless) | — | — | Wayfarer | Open build with no free stats, cap raises, Perks, or Powers | `#BFA46A` |

---

## Changing Class with a Class Orb

Using a **[Class Orb](GETTING_STARTED.md#crafting-the-class-orb)** re-opens **Choose your Class** (`allowRepick = true` by default). The swap is **wholesale and exact**:

1. **Free levels leave (`grantPrimary` / `grantSecondary`):** Under Runic Skills, only the exact free levels that Runic Classes granted you are subtracted (never blindly `-7`), so every level you bought with XP stays—except that any Aptitude sitting above the normal cap (`33..40`) returns to the normal cap (`32`) without an XP refund when its `+8` cap bonus leaves. In standalone Forge mode, your permanent earned rank steps stay intact across swaps (held inactive if you choose Classless).
2. **Class Perks & Powers clean up without erasing cooldown debts:** Your old class's 6 Perks drop to rank `0` (Runic Skills) and disappear from the Skills screen; its Mark, Seal, and Crown are unequipped and their active combat windows are cleared, while **unexpired Power cooldown debts are preserved** across swaps so players cannot bypass cooldowns by changing class.
3. **New class grants apply:** Your new class's two Aptitudes raise to at least `8` (recording the actual grant), its two starting Perks enable, and its 6 Perks / 3 Powers become available.
4. **Starter kits are one-time only:** Re-picking never grants a second starter kit.

> [!NOTE]
> **Cancel behavior by host:**
> - **With Origins installed:** Right-clicking a Class Orb clears your `runicclasses:class` layer and consumes the Orb immediately (outside Creative). Pressing `Escape` leaves your class layer empty—you remain **Classless** until you confirm a class (Origins prompts again on next login).
> - **Standalone Forge (no Origins):** Right-clicking a Class Orb opens the native chooser with a 5-minute confirmation nonce. Pressing `Escape` or **Cancel** is a complete no-op that leaves your current class intact and does **not** consume the Class Orb.

---

## The Thirteen Classes

### Barbarian

*Strength / Constitution — Fury* · Emblem: `runicclasses:emblem_barbarian` · Starter Kit: **Cleft Hatchet** & **Red Crag** set · Color: `#A33A2A`

A frontline brawler built to trade blows and hit harder as health drops. Thrives on aggressive melee fights, sprinting engage hits, and surviving heavy burst damage.

#### Barbarian Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Bloodied Resolve** | Strength | `8` | Starting | While at or below `50%` health, melee hits deal `8%` more damage. |
| **Thick Hide** | Constitution | `8` | Starting | Gain `+2` max health (`1` heart). |
| **Reckless Swing** | Strength | `16` | Unlockable | Sprinting melee hits deal `12%` more damage and knock targets back `50%` further. |
| **Stubborn Renewal** | Constitution | `16` | Unlockable | Dropping below `30%` health grants Regeneration I for `6s`. Cooldown: `60s`. |
| **Unstoppable** | Strength | `24` | Unlockable | Killing a hostile mob grants Speed I and Strength I for `5s`. |
| **Titan's Fury** | Constitution | `36` | Unlockable | Once every `300s`, survive a lethal hit (`EventPriority.HIGH`) at `1` health and gain Strength II for `6s`. Shares a `60s` lockout with other survival Perks. |

#### Barbarian Powers (Governed by Strength)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Fury Rising** | Mark (`1` PP) | `6s` | When a melee hit leaves you at or below `50%` health, your next melee hit within `4s` deals `20%` more damage. |
| **Blood Roar** | Seal (`2` PP) | `15s` | Killing a hostile mob while at or below `50%` health heals you for `10%` of your max health and knocks back enemies within `3` blocks. |
| **Unbroken** | Crown (`3` PP) | `60s` | Surviving a single hit dealing `30%` or more of your max health grants Resistance II and Strength II for `6s`. |

---

### Fighter

*Strength / Endurance — Drill* · Emblem: `runicclasses:emblem_fighter` · Starter Kit: **Line Sword** & **Watch Line** set · Color: `#8C94A3`

A disciplined melee fighter specializing in weapons, shields, and heavy armor. Excels at steady damage, timed counterattacks, and holding the front line.

#### Fighter Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Weapon Drill** | Strength | `8` | Starting | Melee hits with swords, axes, spears, and `#runicclasses:drill_weapons` (including `line_sword`, `vow_brand`, and `cleft_hatchet`) deal `6%` more damage. |
| **Quartermaster** | Endurance | `8` | Starting | Armor you wear loses `10%` less durability (via Runic Skills' `WearAvoidance` or standalone `NativeWearMixin`, capped at `90%`). |
| **Riposte** | Strength | `16` | Unlockable | After blocking with a shield, your next melee hit within `3s` deals `25%` more damage. |
| **Battle Rhythm** | Endurance | `16` | Unlockable | Every `3rd` consecutive melee hit on the same target (within `3s`) deals `15%` more damage. |
| **Armor Mastery** | Strength | `24` | Unlockable | While wearing a chestplate, gain `+2` armor toughness. |
| **Champion** | Endurance | `36` | Unlockable | Critical hits deal an extra `25%` of base attack damage. |

#### Fighter Powers (Governed by Strength)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Measured Cut** | Mark (`1` PP) | `8s` | Your first melee hit after `5s` without attacking deals `30%` more damage. |
| **Bulwark Call** | Seal (`2` PP) | `20s` | Blocking an attack with a shield grants Resistance I for `4s` to you and allies within `4` blocks (including allied players, tamed pets, and friendly MCA Reborn villagers). |
| **Last Stand** | Crown (`3` PP) | `120s` | Dropping below `25%` health grants Absorption IV for `10s`, and for `10s` each melee hit heals you for `1` health. |

---

### Monk

*Dexterity / Endurance — Breath* · Emblem: `runicclasses:emblem_monk` · Starter Kit: **Reed Tonfa** & **Still Water** set · Color: `#D9822B`

A fast, lightly armored martial artist who fights bare-handed or with a Monk weapon (`#runicclasses:monk_weapons`, such as `runicclasses:reed_tonfa` or a tonfa) and an **empty off hand**. Trades heavy armor for mobility, rapid strikes, and dodging heavy hits.

#### Monk Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Open Hand** | Dexterity | `8` | Starting | Unarmed melee hits gain `+3` bonus damage. Holding a Monk weapon with an empty off hand gains `+1` bonus damage instead. |
| **Centred Breath** | Endurance | `8` | Starting | Take `30%` less fall damage. |
| **Flowing Step** | Dexterity | `16` | Unlockable | While not wearing an iron or heavier chestplate (defense `< 6`), move `10%` faster. |
| **Deflect** | Endurance | `16` | Unlockable | While unarmed, or holding a Monk weapon with an empty off hand, gain a `20%` chance to deflect incoming projectiles. |
| **Flurry** | Dexterity | `24` | Unlockable | While unarmed, or holding a Monk weapon with an empty off hand, attack `20%` faster. |
| **Stillness** | Endurance | `36` | Unlockable | After standing still for `2s`, heals `1` health every `50` ticks (matching vanilla Regeneration I rate) while stationary without stacking on or stripping external Regeneration effects. |

#### Monk Powers (Governed by Dexterity)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Opening Palm** | Mark (`1` PP) | `6s` | An unarmed or Monk-weapon hit (with an empty off hand) on a target you have not hit in `5s` applies Weakness I for `3s`. |
| **Quivering Strike** | Seal (`2` PP) | `12s` | Every `5th` consecutive unarmed or Monk-weapon hit (with an empty off hand) on the same target (within `5s`) deals bonus damage equal to `10%` of its max health (up to `20`). |
| **Perfect Form** | Crown (`3` PP) | `90s` | While wearing no iron or heavier armor (all pieces lighter than iron for their slot), a hit dealing `40%` or more of your max health is negated and grants Speed II for `4s`. |

---

### Rogue

*Dexterity / Fortune — Edgework* · Emblem: `runicclasses:emblem_rogue` · Starter Kit: **Gutter Dirk** & **Gloam** set · Color: `#4B5263`

An agile skirmisher built around ambushes, flanking, and extra loot. Punishes unaware or full-health targets with burst damage, dodges, and boosted critical strikes.

#### Rogue Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Backstab** | Dexterity | `8` | Starting | Melee hits on a target facing away from you deal `15%` more damage. |
| **Light Fingers** | Fortune | `8` | Starting | Gain `+1` Luck. |
| **Evasive** | Dexterity | `16` | Unlockable | Gain a `10%` chance to dodge incoming melee attacks (excludes magic and explosions). |
| **Treasure Sense** | Fortune | `16` | Unlockable | Gain `+1` Looting on all kills. |
| **Assassinate** | Dexterity | `24` | Unlockable | Melee and projectile hits while sneaking or invisible deal `40%` more damage to targets at full health. |
| **Lucky Strike** | Fortune | `36` | Unlockable | Non-critical melee hits have a `15%` chance to become critical hits (retaining Critical Damage scaling). |

#### Rogue Powers (Governed by Dexterity)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Opening Cut** | Mark (`1` PP) | `8s` | Your first melee or projectile hit on a target at full health applies Glowing and Weakness I for `4s`. |
| **Vanish** | Seal (`2` PP) | `20s` | Killing a hostile mob grants Invisibility and Speed I for `4s`. |
| **Deathmark** | Crown (`3` PP) | `45s` | Landing `4` consecutive hits on the same target within `5s` detonates for bonus magic damage equal to `25%` of the damage dealt in that window (up to `20`). |

---

### Ranger

*Dexterity / Wisdom — The Long Watch* · Emblem: `runicclasses:emblem_ranger` · Starter Kit: **Hazel Bow** (+16 Arrows) & **Hedge Watch** set · Color: `#4F7A3A`

A ranged specialist and wilderness tracker who fights from a distance and buffs tamed pets. Strongest in open sightlines, forest/taiga/jungle biomes, and hunting animals or arthropods.

#### Ranger Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Steady Draw** | Dexterity | `8` | Starting | Projectiles deal `8%` more damage. |
| **Trailwise** | Wisdom | `8` | Starting | Move `10%` faster in forest, taiga, and jungle biomes. |
| **Quarry Brand** | Dexterity | `16` | Unlockable | Projectile hits apply Glowing to targets for `6s`. |
| **Field Dressing** | Wisdom | `16` | Unlockable | Gain `+1` Looting when killing animals and arthropods. |
| **Deadeye** | Dexterity | `24` | Unlockable | Fully drawn arrows (`isCritArrow`) deal `20%` more damage. |
| **Warden of the Wild** | Wisdom | `36` | Unlockable | Your tamed animals deal `20%` more damage, and animals and arthropods deal `20%` less damage to you. |

#### Ranger Powers (Governed by Dexterity)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Second Arrow** | Mark (`1` PP) | `6s` | Projectile hits from `12` or more blocks away trigger a second hit for `50%` of the damage dealt. |
| **Pin** | Seal (`2` PP) | `15s` | Fully drawn arrows root the target with Slowness V for `2s`. |
| **Volley of the Watch** | Crown (`3` PP) | `40s` | Landing `3` projectile hits within `4s` splits your next fired arrow (within `30s`) into `3` arrows (`±10°` horizontal spread). |

---

### Bard

*Intelligence / Fortune — Cadence* · Emblem: `runicclasses:emblem_bard` · Starter Kit: **Tuning Foil** & **Waysong** set · Color: `#B25FA8`

A party support specialist who buffs allies (including friendly **MCA Reborn** villagers), weakens nearby enemies, discounts villager trades, and levels skills more cheaply. Combat and musical instrument performances both drive party auras and healing (see [Bard Performances](PERKS_AND_POWERS.md#bard-instrument-performances)).

#### Bard Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Quick Study** | Intelligence | `8` | Starting | Leveling any Aptitude (or standalone class promotions) costs `5%` less XP. |
| **Silver Tongue** | Fortune | `8` | Starting | Nearby villagers (`AbstractVillager` within `8` blocks — vanilla, MCA Reborn, and other modded villagers, excluding Wandering Traders) offer trades `10%` cheaper on the first cost (minimum `1` when base cost is `2+`). Per-session rollback prevents stacking or overcharging; defers `numismaticoverhaul` coin offers to Runecraft Core when installed. |
| **Battle Hymn** | Intelligence | `16` | Unlockable | While in combat or playing an instrument, you and allies within `8` blocks attack `8%` faster (`runicclasses:battle_hymn`). |
| **Fortune's Chord** | Fortune | `16` | Unlockable | Gain `+1` Luck. |
| **Hexbreaking Hymn** | Intelligence | `24` | Unlockable | Harmful effects applied to you and allies within `8` blocks last `30%` shorter. |
| **Crescendo** | Fortune | `36` | Unlockable | Every `10` hits landed by you or allies within `8` blocks (validated instrument play also counts once per second) heals you and nearby allies for `2` health. |

#### Bard Powers (Governed by Intelligence)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Opening Verse** | Mark (`1` PP) | `12s` | Your first hit or validated instrument performance after `10s` out of combat grants Speed I for `4s` to you and allies within `8` blocks. |
| **Dissonance** | Seal (`2` PP) | `20s` | Hitting a target applies Weakness I and Slowness I for `4s` to enemies within `4` blocks of it. |
| **Anthem** | Crown (`3` PP) | `90s` | When you or an ally within `10` blocks (including friendly MCA Reborn villagers) drops below `30%` health, they gain Absorption II and Regeneration II for `6s`. |

---

### Cleric

*Wisdom / Magic — Rites* · Emblem: `runicclasses:emblem_cleric` · Starter Kit: **Vesper Mace** & **Vigil** set · Color: `#E0C25A`

![Choose your Class screen highlighting the Cleric healing archetype and mace kit](/screenshots/docs/runic-classes/cleric-class-selection.webp "Hybrid caster and support classes bridge martial stats with Iron's Spells and healing skills.")

A durable healer and anti-undead support class. Extends beneficial buffs, amplifies drunk healing potions, protects allies (including friendly **MCA Reborn** villagers) from heavy hits, and turns undead fights in your favor.

#### Cleric Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Blessed Vitality** | Wisdom | `8` | Starting | Beneficial effects on you last `15%` longer. |
| **Consecrated Weapon** | Magic | `8` | Starting | Deal `15%` more damage to undead. |
| **Mending Touch** | Wisdom | `16` | Unlockable | Drinkable Instant Health potions restore `25%` more health. |
| **Turn the Dead** | Magic | `16` | Unlockable | Undead that hit you in melee have a `15%` chance to lose aggro and gain Slowness II for `3s`. |
| **Sanctuary** | Wisdom | `24` | Unlockable | Being healed while below `50%` health grants Resistance I for `3s`. Cooldown: `10s`. |
| **Intercession** | Magic | `36` | Unlockable | Once every `300s`, survive a lethal hit (`EventPriority.HIGH`) with `50%` of your max health. Shares a `60s` lockout with other survival Perks. |

#### Cleric Powers (Governed by Wisdom)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Radiant Burst** | Mark (`1` PP) | `5s` | Killing an undead mob heals you for `2` health and allies within `4` blocks for `1` health. |
| **Ward of Light** | Seal (`2` PP) | `15s` | When you or an ally within `8` blocks (including friendly MCA Reborn villagers) survives a single hit dealing `20%` or more of their max health, they gain Absorption I for `5s`. |
| **Beacon** | Crown (`3` PP) | `60s` | Positively healing another ally (including a friendly MCA Reborn villager) with an Iron's Spells healing spell or a thrown splash/lingering healing potion makes you a beacon (`runicclasses:beacon`) for `8s`: you and allies within `8` blocks deal `15%` more damage and gain Regeneration I (without downgrading stronger Regeneration). |

---

### Druid

*Magic / Endurance — The Green Covenant* · Emblem: `runicclasses:emblem_druid` · Starter Kit: **Bramble Hook** & **Fen Bark** set · Color: `#5FA03E`

A terrain-focused caster and survivalist who draws defense, healing, and crowd control from natural ground (`#runicclasses:natural_ground`), water, and plant foods (`#runicclasses:herb_foods`). Also accelerates nearby crop growth (`#runicclasses:grove_crops`).

#### Druid Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Bark Skin** | Magic | `8` | Starting | While standing on natural ground (grass, dirt, leaves, logs, or planks), gain `+1` armor. |
| **Herb Craft** | Endurance | `8` | Starting | Crops, berries, and fruit (`#runicclasses:herb_foods`) restore `1` extra hunger. |
| **Thorns** | Magic | `16` | Unlockable | Melee attackers have a `15%` chance to take `2` thorns damage. |
| **Rooted** | Endurance | `16` | Unlockable | While standing still (`4s` settle) on natural ground, regenerate `1` health every `4s`. |
| **Rain Blessed** | Magic | `24` | Unlockable | Gain Regeneration I while in rain or water (without downgrading stronger Regeneration). |
| **Lord of the Grove** | Endurance | `36` | Unlockable | Every `10s`, crops (`#runicclasses:grove_crops`) within `4` blocks receive an extra growth tick (chunk-safe budgeted scan). |

#### Druid Powers (Governed by Magic)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Vine Lash** | Mark (`1` PP) | `8s` | Hitting a target while standing on natural ground applies Slowness II for `3s`. |
| **Thorned Mantle** | Seal (`2` PP) | `15s` | Surviving a single hit dealing `15%` or more of your max health deals `4` thorns damage and applies Poison I for `3s` to enemies within `3` blocks. |
| **Heart of the Grove** | Crown (`3` PP) | `90s` | Dropping below `30%` health grants Regeneration III for `5s` and roots enemies within `5` blocks with Slowness V for `2s`. |

---

### Sorcerer

*Magic / Constitution — Wild Vein* · Emblem: `runicclasses:emblem_sorcerer` · Starter Kit: **Cinder Rod** & **Wild Spark** set · Color: `#E36C2A`

A high-impact offensive caster with extra health, magic resistance, and mana efficiency. Scales with **Iron's Spells 'n Spellbooks**, with automatic thrown-potion and magic-damage fallbacks if no spell mod is installed.

#### Sorcerer Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Innate Reserves** | Magic | `8` | Starting | Gain `+10%` max mana (`irons_spellbooks:max_mana`). Without a mana system, beneficial effects on you last `10%` longer instead. |
| **Hardy Vessel** | Constitution | `8` | Starting | Gain `+2` max health (`1` heart). |
| **Surge** | Magic | `16` | Unlockable | Spells have a `10%` chance to cost no mana. Without spells, genuinely paid thrown potions have a `10%` chance to be refunded (as thrown, before Volatile Blood amplification). |
| **Arcane Skin** | Constitution | `16` | Unlockable | Gain `10%` Magic Resist (via Runic Skills' attribute or native magic-damage reduction). |
| **Volatile Blood** | Magic | `24` | Unlockable | When a hit leaves you at or below `50%` health, your next spell (within `60s`) is cast `1` level higher. Without spells, your next thrown potion is `1` level stronger. |
| **Overflow** | Constitution | `36` | Unlockable | Magic damage you deal heals you for `5%` of the damage dealt. |

#### Sorcerer Powers (Governed by Magic)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Sparkvein** | Mark (`1` PP) | `6s` | Magic damage against a target at full health is increased by `15%`. |
| **Cascade** | Seal (`2` PP) | `15s` | Killing with magic restores `20%` of your max mana. Without a mana system, grants Haste II for `4s` instead. |
| **Arcane Upwelling** | Crown (`3` PP) | `30s` | Every `6th` spell cast triggers a random effect: `6` magic lightning damage to your aimed/nearest target, `+4` health to you, or a knockback blast to enemies within `4` blocks. Without spells, every `6th` magic hit triggers this instead. |

---

### Warlock

*Magic / Fortune — The Bargain* · Emblem: `runicclasses:emblem_warlock` · Starter Kit: **Tithe Fang** & **Dusk Pact** set · Color: `#6B3FA0`

A debuff-focused fighter and caster who drains sustain from kills and weakened foes. Excels in sustained skirmishes with Weakness curses, blindness immunity, and low-health damage spikes.

#### Warlock Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Dark Bargain** | Magic | `8` | Starting | Each non-player kill restores `1` hunger. |
| **Night Sight** | Fortune | `8` | Starting | Immune to Blindness and Darkness. |
| **Hex** | Magic | `16` | Unlockable | Your first hit on a target applies Weakness I for `4s`. Can reapply to the same target after `8s`. |
| **Soul Tithe** | Fortune | `16` | Unlockable | Kills have a `15%` chance to drop an extra XP orb worth `3` XP. |
| **Lingering Curse** | Magic | `24` | Unlockable | Harmful effects you inflict last `30%` longer. |
| **Desperate Terms** | Fortune | `36` | Unlockable | While below `30%` health, deal `25%` more damage. |

#### Warlock Powers (Governed by Magic)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Soul Leech** | Mark (`1` PP) | `3s` | Hitting a target affected by Weakness heals you for `1` health. |
| **Patron's Shadow** | Seal (`2` PP) | `20s` | Killing a hostile mob applies Blindness and Slowness I for `3s` to enemies within `5` blocks of the slain mob. |
| **The Debt Comes Due** | Crown (`3` PP) | `120s` | Dropping below `20%` health deals `6` magic damage to enemies within `8` blocks and heals you for `3` health per enemy hit (capped at `9` health per cast if `progression.survivalBalanceProfile = true`). |

---

### Wizard

*Intelligence / Magic — The Study* · Emblem: `runicclasses:emblem_wizard` · Starter Kit: **Margin Staff** & **Inkward** set · Color: `#3E5FBF`

A methodical spellcaster and enchanter focused on spell efficiency, cooldown reduction, and faster Intelligence and Magic leveling. Includes vanilla enchanting and magic-damage fallbacks without a spell mod.

#### Wizard Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Scholar's Eye** | Intelligence | `8` | Starting | Gain `+1` Enchanting Power (via Runic Skills' attribute, or `+1` effective enchanting-table power in standalone Forge via `NativeEnchantingMixin`). |
| **Arcane Focus** | Magic | `8` | Starting | Spell cooldowns are `5%` shorter (`irons_spellbooks:cooldown_reduction`). Without spells, gain `+5%` XP Bonus instead. |
| **Spell Economy** | Intelligence | `16` | Unlockable | Spells cost `10%` less mana. Without spells, genuinely paid survival enchanting at an Enchanting Table refunds `1` XP level (`PaidEnchantMixin`). |
| **Counter-Ward** | Magic | `16` | Unlockable | Gain `15%` Magic Resist (via Runic Skills' attribute or native magic-damage reduction). |
| **Prodigy** | Intelligence | `24` | Unlockable | Leveling Intelligence and Magic (or standalone Wizard promotions) costs `10%` less XP. |
| **Archmage** | Magic | `36` | Unlockable | Every spell you cast is `1` level higher. Without spells, deal `20%` more magic damage instead. |

#### Wizard Powers (Governed by Intelligence)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Studied Strike** | Mark (`1` PP) | `4s` | Magic damage against mob types you have killed before is increased by `15%` (remembers up to `64` entity types across deaths and relogs). |
| **Recitation** | Seal (`2` PP) | `20s` | Killing with a spell refunds `50%` of that spell's cooldown. Without spells, a magic kill grants Haste II for `5s` instead. |
| **Grand Working** | Crown (`3` PP) | `60s` | Casting `5` spells within `15s` makes your next spell (within `30s`) `2` levels higher and free. Without spells, `5` magic hits within `15s` double (`+100%`) the damage of your next magic hit. |

---

### Artificer

*Intelligence / Tinkering — Infusions* · Emblem: `runicclasses:emblem_artificer` · Starter Kit: **Rivet Mallet** & **Kiln Hand** set · Color: `#C8713F`

A gear-focused crafter and utility fighter who improves tool durability, repairs, mining speed, and XP gain. Uses digging tools and hammers (`#runicclasses:artificer_tools`) effectively in combat and keeps equipment running in the field.

#### Artificer Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Field Notes** | Intelligence | `8` | Starting | Gain `5%` more XP. |
| **Tinker's Eye** | Tinkering | `8` | Starting | Gain `+10` Repair Efficiency with Runic Skills (or `-10%` anvil break chance in standalone Forge). |
| **Infusion: Steady Hands** | Intelligence | `16` | Unlockable | Gain `+10` Crafting Luck with Runic Skills (or `10%` wear avoidance on non-starter digging and Artificer tools in standalone Forge). |
| **Infusion: Keen Edge** | Tinkering | `16` | Unlockable | Non-armor, non-starter damageable tools and weapons you craft gain `5%` more max durability (via Runic Skills' bonus durability stamp or standalone wear-avoidance tag). |
| **Infusion: Overclock** | Intelligence | `24` | Unlockable | Mine `10%` faster (`BreakSpeed`). |
| **Master Infuser** | Tinkering | `36` | Unlockable | Non-armor, non-starter damageable tools and weapons you craft (without existing Unbreaking) have a `10%` chance to gain Unbreaking I. |

#### Artificer Powers (Governed by Intelligence)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Spring Trap** | Mark (`1` PP) | `6s` | Melee hits with a pickaxe, axe, shovel, hoe (`DiggerItem`), or `#runicclasses:artificer_tools` hammer (including `rivet_mallet`) deal `20%` more damage. |
| **Field Repair** | Seal (`2` PP) | `60s` | When the item in your main hand drops to `10%` durability or lower, repairs `15%` of its max durability. |
| **Arc Capacitor** | Crown (`3` PP) | `20s` | Every `8th` hit you land arcs `5` magic damage to up to `3` nearest enemies within `5` blocks. |

---

### Paladin

*Constitution / Wisdom — The Oath* · Emblem: `runicclasses:emblem_paladin` · Starter Kit: **Vow Brand** & **Sun Gate** set · Color: `#F0D27A`

A heavy frontline defender who protects allies (including friendly **MCA Reborn** villagers for auras and healing) with armor auras, shield sustain, and direct healing. Punishes undead, illagers, and enemies that harm teammates.

#### Paladin Perks

| Perk | Gate | Level | Status | Effect (Defaults) |
| :--- | :--- | :---: | :---: | :--- |
| **Devout Bulwark** | Constitution | `8` | Starting | Gain `+1` armor. |
| **Laying of Hands** | Wisdom | `8` | Starting | **Sneak + Right-click** an injured ally (allied player, tamed pet, or friendly MCA Reborn villager) with an empty main hand to heal them for `4` health. Cooldown: `60s`. |
| **Valiant Presence** | Constitution | `16` | Unlockable | You and allies within `6` blocks gain `+1` armor (`runicclasses:valiant_presence`). |
| **Smite** | Wisdom | `16` | Unlockable | Melee hits on undead and illagers deal `20%` more damage. |
| **Bulwark** | Constitution | `24` | Unlockable | Blocking with a shield heals you for `1` health. Cooldown: `3s`. |
| **Oathkeeper** | Wisdom | `36` | Unlockable | Once every `300s`, an **allied player** within `8` blocks who would die survives (`EventPriority.HIGH`) with `20%` health instead. Shares a `60s` lockout with other survival Perks on that ally. |

#### Paladin Powers (Governed by Constitution)

| Power | Tier | Cooldown | Effect (Defaults) |
| :--- | :--- | :---: | :--- |
| **Righteous Blow** | Mark (`1` PP) | `8s` | Your first hit on an enemy that wounded you, an allied player, or an allied tamed pet in the last `5s` deals `25%` more damage. |
| **Aegis** | Seal (`2` PP) | `20s` | Blocking `3` attacks with a shield within `5s` grants Resistance I for `4s` to you and allies within `6` blocks. |
| **Avatar of the Oath** | Crown (`3` PP) | `120s` | Dropping below `25%` health grants Absorption III for `8s`, and for `8s` each hit heals the nearest ally within `8` blocks (or you if none are in range) for `2` health. |

---

### Classless

*Wayfarer — Your own road* · Emblem: `runicclasses:emblem_classless` · Starter Kit: **Mile Club** & **Wayfarer** set · Color: `#BFA46A`

Start without a class. You receive **no Aptitude grants, cap bonuses, class Perks, or class Powers**, keeping all 10 Runic Skills Aptitudes at their baseline `1` and cap `32` (and holding any standalone native rank inactive while Classless).

- If `starterBag.classlessGetsUniversalBag` is `true` (default), picking Classless first awards Classless's unique **Mile Club + Wayfarer** gear directly plus **Wayfarer's Knapsack** (`runicclasses:bags/classless`) and consumes your one-time kit grant.
- If `starterBag.classlessGetsUniversalBag` is `false`, Classless grants no kit and preserves your one-time kit until you later pick one of the 13 classes with a **Class Orb**.
