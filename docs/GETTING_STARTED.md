# Getting Started with Runic Classes

**Runic Classes** (`runicclasses`, version `0.2.1`) adds **13 playable RPG classes** plus **Classless** to **Minecraft 1.20.1 (Forge)**. It runs **standalone on native Forge 1.20.1** (with a built-in class chooser, single-track XP progression screen, bespoke class emblems, and unique starter weapons and armor sets) and seamlessly upgrades to the Origins `runicclasses:class` layer (`order 20`) and **Runic Skills** Aptitudes, Perks, and Powers whenever those mods are installed.

Every class is **purely positive**—no class imposes drawbacks:
- **With Runic Skills installed:** Your class's **two Aptitudes start at level `8`** instead of `1`, **both level caps rise by `+8`** (`32 -> 40` under defaults), your **global skill level budget extends by the free levels granted** (up to `+14`), and you gain **6 exclusive class Perks** plus **3 exclusive class Powers** (Mark, Seal, Crown).
- **Standalone (without Runic Skills):** Runic Classes runs its own single-track class progression (`/runicclasses progress`) where permanent earned rank starts at `1` and your effective class rank starts at **`8`** and advances up to **`36`** (`28` promotion steps costing `2` vanilla XP levels each, reduced by Bard/Wizard discount perks), unlocking all 6 Perks (`8`/`8`/`16`/`16`/`24`/`36`) and all 3 Powers in sequence (`13`/`21`/`29`).
- **Unique Starter Equipment:** Your **first confirmed choice** delivers a **one-time starter entitlement** consisting of your class's **unique starter weapon + coordinated 4-piece armor set** (`70` custom items total, Level-1 usable with zero stat locks), plus optional supplies, spellbooks, or instruments.

---

## Requirements & Supported Platforms

| Platform / Target | Mod Version | Minecraft | Forge Version | Java |
| :--- | :--- | :--- | :--- | :--- |
| **Minecraft 1.20.1 Forge** | `0.2.1` | `1.20.1` | `47.0.0+` (built on `47.4.23`) | Java 17 |

*(Both client and server must install matching versions of Runic Classes; network channel `runicclasses:main`, protocol `"2"`.)*

### Optional Integrations (Zero Hard Mod Dependencies)

| Mod | Side | Status | Role |
| :--- | :---: | :---: | :--- |
| **Runic Skills** (`runicskills` `2.4.2+`) | Both | Optional | Replaces native single-track progression with Runic Skills' 10 Aptitudes, cap/budget hooks, Perk & Power registries, and item eligibility checks |
| **Origins (Forge)** (`origins` `1.10+`) | Both | Optional | Replaces the native Forge class chooser with the `runicclasses:class` selection layer (order `20`) and Origins UI |
| **Origins GUI+** (`originsguiplus`) | Client | Optional | Renders Runic Classes' bespoke `runicclasses:emblem_<class>` icons cleanly in enhanced Origins screens |
| **MCA Reborn** (`mca`) | Both | Optional | Recognizes friendly, non-hostile MCA villagers (spouses, family, followers, assigned workers, allied guards/mercenaries, and friends) as allies for class buffs, heals, and protective reactions, and enables Bard's *Silver Tongue* trade discounts |
| **Runecraft Core** (`runecraftcore` `0.1.11+`) | Both | Optional | Preserves all Runecraft Core reflection/pack contracts, keeps flint tools via `StarterPolicy`, and defers `numismaticoverhaul` coin offers from Bard's *Silver Tongue* to Runecraft Core's coin haggler |
| **Better Combat** (`bettercombat`) | Both | Optional | Applies bespoke weapon swing presets (`data/runicclasses/weapon_attributes/*.json`) to all 14 starter weapons |
| **Epic Knights: Armor and Weapons** (`magistuarmory` `10.15+`) | Both | Optional | Supplies legacy starter candidates when `starterEquipment.deliveryMode = LEGACY` and optional Fighter/Paladin shields when `starterEquipment.includeLegacyShield = true` |
| **Runic Races** (`runic_races`) | Both | Optional | Adds heritage (order `0`) and race (order `10`) layers before Class (`20`), plus the Heritage Orb |
| **Treasure Bags** (`treasurebags` + **Silent Lib**) | Both | Optional | Wraps **supplies and extras** into class-colored Treasure Bags while your core 5-piece starter gear is still delivered directly |
| **Iron's Spells 'n Spellbooks** (`irons_spellbooks` `3.16.3+`) | Both | Optional | Activates full spellcasting branches for caster Perks/Powers and Wizard's Copper Spellbook / starter scrolls |
| **Ars Nouveau** (`ars_nouveau`) | Both | Optional | Supplies pre-inscribed Novice Spell Books for Cleric, Druid, Sorcerer, Warlock, and fallback Wizard |
| **Immersive Melodies** (`immersive_melodies` `0.8.5+`) | Both | Optional | Supplies the Bard's preferred starting Lute (`immersive_melodies:lute`) and sheet/free-play performance tracking |
| **Genshin Instruments** (`genshinstrument` `5.0` and `5.2+`) | Both | Optional | Supplies the Bard's fallback Windsong Lyre (`genshinstrument:windsong_lyre`) and played-note tracking (`5.0` Forge events and `5.2+` Architectury callbacks) |
| **Effective Instruments** (`effectiveinstruments` `1.6.0+`) | Both | Optional | Applies broken-instrument gating, durability wear, and mobile auras to Bard instrument performances |

> [!NOTE]
> Every caster Perk and Power includes a vanilla fallback (buff durations, verified paid potion refunds/amplification, paid enchanting XP refunds, or magic-damage scaling), and Bards fall back to a vanilla **Goat Horn** (`Ponder`). You never lose a playable class when optional mods are omitted.

---

## Controls, Interface & the Class Orb

Runic Classes registers **no custom keybinds of its own**. When **Origins** and **Runic Skills** are installed, it uses their screens (`O` and `Y`). In **standalone Forge** mode, Runic Classes opens its built-in class chooser on first eligible login and provides `/runicclasses select`, `/runicclasses progress`, and the **Class Orb**:

| Feature / Control | How to Use | Notes |
| :--- | :--- | :--- |
| **View / Choose Class** | Origins *View Origin* key (`O`); in standalone Forge, opens automatically on first login or via `/runicclasses select` while unchosen (operators may use `/runicclasses choose [player]`) | Displays bespoke class emblems, stats, Perks, Powers, and starter equipment previews |
| **Skills / Native Progress Screen** | Runic Skills *Open Skills* key (`Y`); in standalone Forge, run `/runicclasses progress` | Shows your bespoke **Class Badge** (Runic Skills), Aptitude/class ranks, Perk toggles, and Power slots |
| **Powers Screen** | Click **Runic Powers** in Skills (`Y`, Runic Skills `2.4.7+`), press *Open Powers Panel*, or use `/runicclasses progress` in standalone Forge | Equip your class Mark, Seal, and Crown |
| **Class Orb** (`runicclasses:class_orb`) | **Right-click** while holding the orb | In Origins mode, clears your class layer and re-opens selection (consumed on use in Survival). In standalone Forge, opens the chooser and consumes the orb only when you confirm (canceling is a no-op). Kept in Creative. |
| **Paladin: Laying of Hands** | **Sneak + Right-click** an injured ally with an empty main hand | Heals the targeted ally (allied player, tamed pet, or friendly MCA Reborn villager) for `4` health (`60s` cooldown) |
| **Claim Held Starter Gear** | `/runicclasses equipment claim` | Claims any starter items held in escrow when your inventory was full under `starterEquipment.overflow = HOLD` (or when `SAFE_DROP` refused a hazardous floor) |

### Crafting the Class Orb

Found in the **Tools & Utilities** Creative tab (`runicclasses:class_orb`, stack size `1`, Rare rarity — the only Runic Classes item added to Creative tabs). Craft it at a Crafting Table (`data/runicclasses/recipes/class_orb.json`):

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
   With **Origins** installed (plus **Runic Races**), Origins chains Heritage (`0`) -> Race (`10`) -> **Choose your Class (`20`)**. In **standalone Forge**, Runic Classes opens its built-in class selection screen automatically (reopenable via `/runicclasses select` if you press Cancel before choosing). Pick any of the **13 classes** or **Classless**.

2. **Collect your one-time starter equipment & supplies.**
   Once confirmed (immediately in standalone mode or within `10` ticks on the server reconciliation pass in Origins mode), your **5-piece unique starter gear** (weapon + 4-piece outfit, plus 16 ordinary arrows for Ranger) is delivered directly into empty armor/hotbar slots—never locked behind a bag or Level-1 stat gate. Common supplies and optional extras (spellbooks, instruments, optional shields, pack provisions) arrive alongside them (wrapped in a colored **Treasure Bag** when Treasure Bags is installed and active). If your inventory is full, leftover stacks either drop safely at your feet (`SAFE_DROP`, owner-locked with Minecraft's standard 5-minute / `6000`-tick finite lifespan, falling back to `HOLD` on hazardous floors) or enter pending escrow (`HOLD`, recoverable anytime via `/runicclasses equipment claim`).

3. **Equip your kit immediately at Level 1.**
   Every Runic Classes starter weapon and armor piece is registered in `data/runicskills/tags/items/auto_gate/excluded.json` and guaranteed usable at Level 1. Hold **`Shift`** over upgraded gear you find later to see which Aptitude levels it requires under Runic Skills.

4. **Inspect your starting grants and Perks.**
   - **With Runic Skills (`Y`):** Check your top-left **Class Badge** and open either of your two class Aptitudes—they are already at **level `8`** with a raised cap (`40` by default). Your first **two class Perks** (the level `8` slots) are automatically toggled on unless your server limits active perks (`maxActivePerks`).
   - **Standalone Forge (`/runicclasses progress`):** Your effective class rank starts at **`8`** (`8..36`) with both starting Perks active. Click **Promote** (`2` vanilla XP levels per step) to advance toward `13`, `16`, `21`, `24`, `29`, and `36`.

5. **Level your class with vanilla XP.**
   - **With Runic Skills:** Push your primary Aptitude from `8` toward `13`, `16`, `24`, and up to `40`, and your secondary Aptitude toward `16` and the **`36` capstone Perk** (unreachable without your class's `+8` cap raise).
   - **Standalone Forge:** Promote up to `28` steps to reach effective rank `36` and unlock all 6 Perks and all 3 Powers.

6. **Unlock and equip your class Mark (`Lvl 13+`).**
   - **With Runic Skills:** Open **Runic Powers** via the **Runic Powers** button in the Skills screen (`Y`, Runic Skills `2.4.7+`) or bind **Open Powers Panel** in Controls. Once your primary Aptitude reaches **level `13`** (`40%` of default cap `32`), equip your class **Mark** (`1` Power Point). Later, unlock your class **Seal** (`Lvl 21` + Intelligence `10`, requires your Mark equipped) and **Crown** (`Lvl 29` + `180` earned global levels, requires your Seal equipped).
   - **Standalone Forge:** Open `/runicclasses progress` to equip your **Mark** at rank `13`, **Seal** at rank `21` (with Mark equipped), and **Crown** at rank `29` (with Mark and Seal equipped).

---

## Next Steps

- [Playable Classes](CLASSES.md) — Detailed guide to all 13 classes, Classless, Aptitudes, Perks, Powers, and Class Orb swaps.
- [Perks, Powers & Mechanics](PERKS_AND_POWERS.md) — Perk ladder rules, Power prerequisites, combat math, MCA Reborn allies, HIGH-priority lethal-save lockouts, and Bard instrument performances.
- [Starter Kits & Equipment](STARTER_KITS.md) — Direct essential delivery, Treasure Bags vs loose supplies, unique starter sets, starting spells, and gear synergies.
- [FAQ & Troubleshooting](FAQ.md) — Quick answers for missing starter kits, overflow claims, standalone Forge mode, Class Orb level clamps, and bug reports.
