# Getting Started with Runic Classes

**Runic Classes** (`runicclasses`, version `0.1.5`) adds a character class selection layer (`runicclasses:class`, Origins layer order `20`) to the Runic mod suite on **Minecraft 1.20.1 (Forge)**. After selecting a heritage and race (if **Runic Races** is installed), you pick one of **13 playable classes** or stay **Classless**.

Every class is **purely positive**—no class imposes drawbacks—and wires directly into **Runic Skills**:
- Your class's **two Aptitudes start at level `8`** instead of `1`, and **both of their level caps rise by `+8`** (`32 -> 40` under default Runic Skills settings).
- Your **global skill level budget extends by the free levels granted** (by default, up to `+14`), so a class shapes *where* you specialize rather than taking away purchasable levels.
- **Six exclusive class Perks** unlock under those two Aptitudes (two active from level `8`, four earnable at `16`, `16`, `24`, and `36`).
- **Three exclusive class Powers** (one Mark, one Seal, and one Crown) join your Powers screen.
- Your **first confirmed class** grants a **one-time starter kit** of dyed Epic Knights gear, supplies, and optional spellbooks or instruments.

---

## Requirements & Supported Platforms

| Platform / Target | Mod Version | Minecraft | Forge Version | Java |
| :--- | :--- | :--- | :--- | :--- |
| **Minecraft 1.20.1 Forge** | `0.1.5` | `1.20.1` | `47.0.0+` (built on `47.4.23`) | Java 17 |

### Mandatory & Optional Dependencies

| Mod | Side | Status | Role |
| :--- | :--- | :--- | :--- |
| **Runic Skills** (`runicskills` `2.4.2+`) | Both | **Mandatory** | Provides the 10 Aptitudes, cap/budget hooks, Perk & Power registries, and item eligibility checks |
| **Origins (Forge)** (`origins` `1.10+`) | Both | **Mandatory** | Provides the `runicclasses:class` selection layer (order `20`) and class selection GUI |
| **Epic Knights: Armor and Weapons** (`magistuarmory` `10.15+`) | Both | **Mandatory** | Supplies starter weapons, shields, and dyeable outfits (requires **Architectury API** `9.2.14+` and **Cloth Config** `11.1.136+`) |
| **Runic Races** (`runic_races`) | Both | Optional | Adds heritage (order `0`) and race (order `10`) layers before Class (`20`), plus the Heritage Orb |
| **Epic Knights: Addon** (`magistuarmoryaddon` `2.6+`) | Both | Optional | Preferred outfit pieces (straw hats, fancy hats, tunics, chained gambeson, puff-and-slash) when present |
| **Epic Knights: Japanese Armory** (`epic_knights__japanese_armory` `1.6.2+`) | Both | Optional | Preferred Monk tonfa & kimono, Rogue kunai, and Druid kama when present |
| **Treasure Bags** (`treasurebags` + **Silent Lib**) | Both | Optional | Wraps starter kits into class-colored Treasure Bags instead of delivering loose items |
| **Iron's Spells 'n Spellbooks** (`irons_spellbooks` `3.16.3+`) | Both | Optional | Activates full spellcasting branches for caster Perks/Powers and Wizard's Copper Spellbook / starter scrolls |
| **Ars Nouveau** (`ars_nouveau`) | Both | Optional | Supplies pre-inscribed Novice Spell Books for Cleric, Druid, Sorcerer, Warlock, and fallback Wizard |
| **Immersive Melodies** (`immersive_melodies` `0.8.5+`) | Both | Optional | Supplies the Bard's preferred starting Lute (`immersive_melodies:lute`) and sheet/free-play performance tracking |
| **Genshin Instruments** (`genshinstrument` `5.0` and `5.2+`) | Both | Optional | Supplies the Bard's fallback Windsong Lyre (`genshinstrument:windsong_lyre`) and played-note tracking (`5.0` Forge events and `5.2+` Architectury callbacks) |
| **Effective Instruments** (`effectiveinstruments` `1.6.0+`) | Both | Optional | Applies broken-instrument gating, durability wear, and mobile auras to Bard instrument performances |

> [!NOTE]
> Every caster Perk and Power includes a vanilla fallback (buff durations, potion refunds/amplification, enchanting XP refunds, or magic-damage scaling), and Bards fall back to a vanilla **Goat Horn** (`Ponder`). You never lose a playable class when optional mods are omitted.

---

## Controls, Interface & the Class Orb

Runic Classes adds **no custom keybinds** of its own; it uses Origins' and Runic Skills' screens alongside one item and one sneak-interaction:

| Feature / Control | How to Use | Notes |
| :--- | :--- | :--- |
| **View Class Screen** | Press Origins' *View Origin* key (default `O`) | Cycles through your active Origins layers to review your class overview |
| **Skills Screen & Class Badge** | Press Runic Skills' *Open Skills* key (default `Y`) | Displays a top-left **Class Badge** showing your class icon, class name in class color, and Class Orb hint |
| **Powers Screen** | Click the **Runic Powers** button in the Skills screen (`Y`, Runic Skills `2.4.7+`) or press *Open Powers Panel* (`key.runicskills.open_powers`, unbound by default) | Opens Runic Powers (from `2.4.7+`, use the texture-backed top-right button in Skills or bind the key in **Options -> Controls -> Key Binds**) to equip your class Mark, Seal, and Crown |
| **Class Orb** (`runicclasses:class_orb`) | **Right-click** while holding the orb | Clears your class layer and re-opens **Choose your Class** (consumed in Survival; kept in Creative) |
| **Paladin: Laying of Hands** | **Sneak + Right-click** an injured ally with an empty main hand | Heals the targeted ally for `4` health (`60s` cooldown) once Paladin is active |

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

1. **Choose your Heritage, Race, and Class on first join.**
   When you enter a new world, Origins chains your pending layers in order: Heritage (`0`) -> Race (`10`) -> **Choose your Class (`20`)**. Pick any of the **13 classes** to specialize immediately, or choose **Classless** to start with no grants and keep your options open.

2. **Collect your one-time starter kit.**
   Half a second (`10` ticks) after confirming your first eligible class, your starter kit arrives. If **Treasure Bags** is installed and enabled for `runicclasses`, right-click your colored **Kit Bag** to open it; otherwise, the common supplies, class provisions, dyed Epic Knights outfit, weapon, and optional magic focus or instrument go straight into your inventory. If your inventory is full, leftover items drop at your feet locked to you with no despawn timer.

3. **Equip your kit and verify what you can wield.**
   Your kit automatically picks the highest-priority item in each slot that your starting Aptitudes allow under Runic Skills' locks. Hold **`Shift`** over upgraded items you find later (like an Iron Kunai or Chained Gambeson Boots) to see which Aptitude levels they require.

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
