# Getting Started with Runic Classes

**Runic Classes** (`runicclasses`, version `0.2.0`) adds **13 playable RPG classes** plus **Classless** to **Minecraft 1.20.1 (Forge)**. It runs **standalone on native Forge 1.20.1** (with a built-in class chooser, single-track XP progression screen, bespoke class emblems, and unique starter weapons and armor sets) and seamlessly upgrades to the Origins `runicclasses:class` layer (`order 20`) and **Runic Skills** Aptitudes, Perks, and Powers whenever those mods are installed.

Every class is **purely positive**—no class imposes drawbacks:
- **With Runic Skills installed:** Your class's **two Aptitudes start at level `8`** instead of `1`, **both level caps rise by `+8`** (`32 -> 40` under defaults), your **global skill level budget extends by the free levels granted** (up to `+14`), and you gain **6 exclusive class Perks** plus **3 exclusive class Powers** (Mark, Seal, Crown).
- **Standalone (without Runic Skills):** Runic Classes runs its own single-track class level (`1..40`) fueled by vanilla XP (`Y` by default, or `/runicclasses progress`), unlocking all 6 Perks and all 3 Powers at the same progression thresholds.
- **Unique Starter Equipment:** Your **first confirmed choice** delivers a **one-time starter entitlement** consisting of your class's **unique starter weapon + coordinated 4-piece armor set** (`70` custom items total, Level-1 usable with zero stat locks), plus optional supplies, spellbooks, or instruments.

---

## Requirements & Supported Platforms

| Platform / Target | Mod Version | Minecraft | Forge Version | Java |
| :--- | :--- | :--- | :--- | :--- |
| **Minecraft 1.20.1 Forge** | `0.2.0` | `1.20.1` | `47.0.0+` (built on `47.4.23`) | Java 17 |

### Optional Integrations (Zero Hard Mod Dependencies)

| Mod | Side | Status | Role |
| :--- | :--- | :--- | :--- |
| **Runic Skills** (`runicskills` `2.4.2+`) | Both | Optional | Replaces native single-track progression with Runic Skills' 10 Aptitudes, cap/budget hooks, Perk & Power registries, and item eligibility checks |
| **Origins (Forge)** (`origins` `1.10+`) | Both | Optional | Replaces the native Forge class chooser with the `runicclasses:class` selection layer (order `20`) and Origins UI |
| **Origins GUI+** (`originsguiplus`) | Client | Optional | Renders Runic Classes' bespoke `runicclasses:emblem_<class>` icons cleanly in enhanced Origins screens |
| **Better Combat** (`bettercombat`) | Both | Optional | Applies bespoke weapon swing presets (`data/runicclasses/weapon_attributes/*.json`) to all 14 starter weapons |
| **Epic Knights: Armor and Weapons** (`magistuarmory` `10.15+`) | Both | Optional | Adds extra Epic Knights candidates and legacy compatibility when `starterEquipment.policy = LEGACY_EPICKNIGHTS` or `PACK_OVERRIDE` |
| **Runic Races** (`runic_races`) | Both | Optional | Adds heritage (order `0`) and race (order `10`) layers before Class (`20`), plus the Heritage Orb |
| **Treasure Bags** (`treasurebags` + **Silent Lib**) | Both | Optional | Wraps **supplies and extras** into class-colored Treasure Bags while your core 5-piece starter gear is still delivered directly |
| **Iron's Spells 'n Spellbooks** (`irons_spellbooks` `3.16.3+`) | Both | Optional | Activates full spellcasting branches for caster Perks/Powers and Wizard's Copper Spellbook / starter scrolls |
| **Ars Nouveau** (`ars_nouveau`) | Both | Optional | Supplies pre-inscribed Novice Spell Books for Cleric, Druid, Sorcerer, Warlock, and fallback Wizard |
| **Immersive Melodies** (`immersive_melodies` `0.8.5+`) | Both | Optional | Supplies the Bard's preferred starting Lute (`immersive_melodies:lute`) and sheet/free-play performance tracking |
| **Genshin Instruments** (`genshinstrument` `5.0` and `5.2+`) | Both | Optional | Supplies the Bard's fallback Windsong Lyre (`genshinstrument:windsong_lyre`) and played-note tracking (`5.0` Forge events and `5.2+` Architectury callbacks) |
| **Effective Instruments** (`effectiveinstruments` `1.6.0+`) | Both | Optional | Applies broken-instrument gating, durability wear, and mobile auras to Bard instrument performances |

> [!NOTE]
> Every caster Perk and Power includes a vanilla fallback (buff durations, exact potion refunds/amplification, paid enchanting XP refunds, or magic-damage scaling), and Bards fall back to a vanilla **Goat Horn** (`Ponder`). You never lose a playable class when optional mods are omitted.

---

## Controls, Interface & the Class Orb

When **Origins** and **Runic Skills** are installed, Runic Classes uses their screens (`O` and `Y`). In **standalone Forge** mode, Runic Classes opens its own class chooser on first join and provides `/runicclasses choose` / `/runicclasses progress` alongside the Class Orb:

| Feature / Control | How to Use | Notes |
| :--- | :--- | :--- |
| **View / Choose Class** | Origins *View Origin* key (`O`), or standalone `/runicclasses choose` (first join opens automatically) | Displays bespoke class emblems, stats, Perks, Powers, and starter equipment previews |
| **Skills / Native Progress Screen** | Runic Skills *Open Skills* key (`Y`), or standalone native class progress screen (`/runicclasses progress`) | Shows your bespoke **Class Badge**, Aptitude/class levels, Perk toggles, and Power slots |
| **Powers Screen** | Click **Runic Powers** in Skills (`Y`, Runic Skills `2.4.7+`), press *Open Powers Panel*, or use the standalone Native Progress screen | Equip your class Mark, Seal, and Crown |
| **Class Orb** (`runicclasses:class_orb`) | **Right-click** while holding the orb | Clears your class and re-opens class selection (consumed in Survival; kept in Creative) |
| **Paladin: Laying of Hands** | **Sneak + Right-click** an injured ally with an empty main hand | Heals the targeted ally for `4` health (`60s` cooldown) once Paladin is active |
| **Claim Held Starter Gear** | `/runicclasses equipment claim` | Claims any starter items held in escrow when your inventory was full under `overflowPolicy = HOLD` |

### Crafting the Class Orb

Found in the **Tools & Utilities** Creative tab (`runicclasses:class_orb`, stack size `1`, Rare rarity). Craft it at a Crafting Table (`data/runicclasses/recipes/class_orb.json`):

```text
[ Amethyst Shard ] [ Lapis Lazuli  ] [ Amethyst Shard ]
[ Lapis Lazuli   ] [ Book          ] [ Lapis Lazuli   ]
[ Amethyst Shard ] [ Ender Pearl   ] [ Amethyst Shard ]
```

Using a **Class Orb** swaps **only your class**—your heritage and race (Runic Races' `Heritage Orb`) are never touched. See [Playable Classes](CLASSES.md#changing-class-with-a-class-orb) for what happens to your levels, Perks, and Powers during a swap.

---

## Your First 10 Minutes

![Choose your Class selection screen showing the Barbarian class preview, Aptitudes, and Starter Kit](/screenshots/docs/runic-classes/barbarian-class-selection.webp "Browse all 13 combat and utility classes with full 3D previews and Aptitude cap bonuses.")

1. **Choose your Class on first join.**
   With **Origins** installed (plus **Runic Races**), Origins chains Heritage (`0`) -> Race (`10`) -> **Choose your Class (`20`)**. In **standalone Forge**, Runic Classes opens its built-in class selection screen directly. Pick any of the **13 classes** or **Classless**.

2. **Collect your one-time starter equipment & supplies.**
   Half a second (`10` ticks) after confirming your first eligible choice, your **5-piece unique starter gear** (weapon + 4-piece outfit, plus 16 arrows for Ranger) is delivered directly into your inventory—never locked behind a bag or Level-1 stat gate. Common supplies and optional extras (spellbooks, instruments, shields, pack provisions) arrive alongside them (wrapped in a colored **Treasure Bag** when Treasure Bags is installed and active). If your inventory is full, leftover stacks either drop safely at your feet (`SAFE_DROP`, owner-locked with a 10-minute lifespan) or enter escrow (`HOLD`, recoverable anytime via `/runicclasses equipment claim`).

3. **Equip your kit immediately at Level 1.**
   Every Runic Classes starter weapon and armor piece is registered in `data/runicskills/tags/items/auto_gate/excluded.json` and guaranteed usable at Level 1. Hold **`Shift`** over upgraded gear you find later to see which Aptitude levels it requires under Runic Skills.

4. **Open the Skills screen (`Y`) and inspect your starting grants.**
   Check your top-left **Class Badge** and open either of your two class Aptitudes—they are already at **level `8`** with a raised cap (`40` by default). Your first **two class Perks** (the level `8` slots) are automatically toggled on unless your server limits active perks (`maxActivePerks`).

5. **Level your class Aptitudes with vanilla XP.**
   Spend vanilla XP to push your primary Aptitude from `8` toward `13`, `16`, `24`, and up to `40`, and your secondary Aptitude toward `16` and the **`36` capstone Perk** (unreachable without your class's `+8` cap raise).

6. **Unlock and equip your class Mark (`Lvl 13+`).**
   Open **Runic Powers** via the texture-backed **Runic Powers** button in the Skills screen (`Y`, Runic Skills `2.4.7+`) or bind **Open Powers Panel** in Controls. Once your primary Aptitude reaches **level `13`** (`40%` of default cap `32`), equip your class **Mark** (`1` Power Point). Later, unlock your class **Seal** (`Lvl 21` + Intelligence `10`, requires your Mark equipped) and **Crown** (`Lvl 29` + `180` earned global levels, requires your Seal equipped).

---

## Next Steps

- [Playable Classes](CLASSES.md) — Detailed guide to all 13 classes, Classless, Aptitudes, Perks, Powers, and Class Orb swaps.
- [Perks, Powers & Mechanics](PERKS_AND_POWERS.md) — Perk ladder rules, Power prerequisites, combat math, lethal-save lockouts, and Bard instrument performances.
- [Starter Kits & Equipment](STARTER_KITS.md) — Treasure Bags vs direct delivery, Epic Knights loadouts, starting spells, and gear synergies.
- [FAQ & Troubleshooting](FAQ.md) — Quick answers for missing starter bags, locked gear, level clamping on class swap, and bug reports.
