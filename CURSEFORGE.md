# Runic Classes

**Choose what you *do*.** Runic Classes adds thirteen distinct RPG classes (plus **Classless**) to
Minecraft `1.20.1` Forge — complete with **14 bespoke class emblems**, **70 unique hand-crafted starter
weapons and armor pieces**, **78 class Perks**, **39 class Powers**, and **236 redesigned pixel-art sprites
and worn armor layers**.

Works both **standalone on bare Forge** (with its own native class chooser and class progression screen)
and **seamlessly integrated with Origins Forge, Runic Skills, Runic Races, MCA Reborn, and Runecraft RPG**.

## What a class gives you

- **Unique Starter Equipment**: Every class choice begins with its own early-game weapon and coordinated
  4-piece wearable armor set (`5–8` total defense, balanced for early crafting progression, Better Combat
  ready, and usable immediately at Level 1).
- **Six Class Perks**: Two active from the start (`Lv 8`) and four unlocking as you advance (`16`, `16`,
  `24`, `36`).
- **Three Class Powers**: A signature Mark, Seal, and Crown that define your combat identity.
- **Standalone or Suite Progression**:
  - With **Runic Skills + Origins**: integrates into the Origins class layer (order `20`), boosts your
    class's two Aptitudes to level `8` (`+8` caps), and joins the Runic Skills Perks & Powers screens.
  - On **Bare Forge**: provides a native class selector (`/runicclasses select`) and single-track class
    progression (`/runicclasses progress`, effective rank `8–36`, Mark/Seal/Crown at `13`/`21`/`29`).
- **MCA Reborn & Modded Villager Support (`0.2.1`)**:
  - Friendly, non-hostile MCA Reborn villagers (spouses, partners, family, followers, assigned workers,
    allied guards/archers/hired mercenaries, and friends — including those tied to allied players) benefit
    from class buffs, heals, and protective reactions while hostile outlaws, negative-reputation villagers,
    and zombie villagers are strictly excluded.
  - Bard's **Silver Tongue** discounts vanilla, MCA Reborn, and other modded villagers (excluding Wandering
    Traders) with per-session rollback protection and automatic Numismatic Overhaul coin deferral when
    Runecraft Core is installed.
  - Class death-rescue abilities (*Titan's Fury*, *Intercession*, *Oathkeeper*) run at `EventPriority.HIGH`
    so lethal damage cancels before downstream death observers trigger.

## All 14 Choices & Starter Sets

| Class | Craft | Starter Weapon | Starter Armor Set (Defense) |
|---|---|---|---|
| **Barbarian** | Fury | Cleft Hatchet | Red Crag Browband, Hidecoat, Kilt, Treads (7) |
| **Fighter** | Drill | Line Sword | Watch Line Sallet, Jack, Chausses, Sabatons (8) |
| **Monk** | Breath | Reed Tonfa | Still Water Wrap, Mantle, Sashes, Slippers (6, light) |
| **Rogue** | Edgework | Gutter Dirk | Gloam Cowl, Doublet, Breeches, Footpads (6) |
| **Ranger** | The Long Watch | Hazel Bow (+16 arrows) | Hedge Watch Hood, Jerkin, Legguards, Gaiters (7) |
| **Bard** | Cadence | Tuning Foil | Waysong Cap, Coat, Hose, Shoes (6) |
| **Cleric** | Rites | Vesper Mace | Vigil Coif, Surcoat, Skirts, Sandals (7) |
| **Druid** | The Green Covenant | Bramble Hook | Fen Bark Wreath, Smock, Legwraps, Moccasins (6) |
| **Sorcerer** | Wild Vein | Cinder Rod | Wild Spark Diadem, Vest, Trousers, Anklets (5) |
| **Warlock** | The Bargain | Tithe Fang | Dusk Pact Veil, Hauberk, Bindings, Stalkers (6) |
| **Wizard** | The Study | Margin Staff | Inkward Bonnet, Robe, Braies, Buskins (5) |
| **Artificer** | Infusions | Rivet Mallet | Kiln Hand Goggles, Apron, Overalls, Clogs (7) |
| **Paladin** | The Oath | Vow Brand | Sun Gate Helm, Tabard, Cuisses, Greaves (7) |
| **Classless** | Wayfarer | Mile Club | Wayfarer Hat, Coat, Leggings, Boots (5) |

## One-Time Starter Delivery & Changing Class

- Essential starter gear is delivered directly into empty armor/hotbar slots with server-side journal
  protection against lost items or duplication (`SAFE_DROP` on a verified safe floor with normal 5-minute
  lifespan, or `HOLD` + `/runicclasses equipment claim`).
- Craft a **Class Orb** to switch classes at any time. Old class modifiers, Perks, and equipped Powers clean
  up wholesale while preserving earned progress and live cooldown debts; starter kits are never granted twice.

## Requirements & Optional Integrations

- **Required**: Minecraft `1.20.1` · Forge `47.0.0+` (built on `47.4.23`) · Java `17` (both client and server)
- **Optional**: Origins (Forge) `1.10+` · Runic Skills `2.4.2+` · Runic Races · MCA Reborn · Runecraft Core
  (incl. Numismatic Overhaul coin deferral) · Origins GUI+ · Better Combat · Treasure Bags · Iron's Spells 'n
  Spellbooks `3.16.3+` · Ars Nouveau · Genshin Instruments (`5.0` & `5.2+`) · Immersive Melodies `0.8.5+` ·
  Effective Instruments `1.6.0+` · Epic Knights `10.15+` (legacy opt-in & optional shields)
