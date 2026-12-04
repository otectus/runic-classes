# Runic Classes

**Choose what you *do*.** Runic Classes adds a class to every character: after heritage and race
(from **Runic Races**), you pick one of **thirteen
classes**, or stay **Classless**. A class is wired straight into
**Runic Skills**: it shapes where you specialise,
gives you abilities nobody else can take, and sends you out the door dressed and armed for the part.

## What a class gives you

- **A head start.** Your class's two Aptitudes begin at level 8, and both of their caps rise by 8.
- **Six class Perks** under those Aptitudes in the Skills screen. Two are active from the start; the other
  four unlock at levels 16, 16, 24 and 36. Only members of the class can see or take them.
- **A Runic Mark, Seal and Crown** of your class's own school in the Powers screen, under every normal
  Runic Skills gate, slot and Power Point rule.
- **A starter kit** of class clothing, arms and tools from the Epic Knights family, plus survival supplies.

Classes are purely positive: no class carries a drawback. The free starting levels extend your level
budget by the same amount, so a class decides *where* you grow, not *how far*.

## The thirteen classes

| Class | Aptitudes | Craft | Starting kit |
|---|---|---|---|
| **Barbarian** | Strength, Constitution | Fury | Lochaber axe; bare-chested in hose and gambeson boots |
| **Fighter** | Strength, Endurance | Drill | Short sword and heater shield; field mail |
| **Monk** | Dexterity, Endurance | Breath | Tonfa (or bare hands); straw hat and kimono |
| **Rogue** | Dexterity, Fortune | Edgework | Kunai or stiletto; charcoal travelling clothes |
| **Ranger** | Dexterity, Wisdom | The Long Watch | Longbow and 16 arrows; green travelling clothes |
| **Bard** | Intelligence, Fortune | Cadence | Short sword, fancy hat and purple puff-and-slash. A lute, Windsong Lyre or goat horn for performances |
| **Cleric** | Wisdom, Magic | Rites | Heavy mace, ivory armor and candles. Guiding Light illuminates a distant spot |
| **Druid** | Magic, Endurance | The Green Covenant | Kama or guisarme, moss-green clothes and farming tools. Bountiful Touch harvests ripe crops |
| **Sorcerer** | Magic, Constitution | Wild Vein | Stiletto, deep-red travelling clothes and Arcane Bolt for a ranged attack |
| **Warlock** | Magic, Fortune | The Bargain | Stiletto, dark-violet clothes and black candles. Patron’s Grasp snares a target |
| **Wizard** | Intelligence, Magic | The Study | Indigo travelling clothes, stiletto, books and lapis. A copper spellbook opens with Magic Missile |
| **Artificer** | Intelligence, Tinkering | Infusions | Heavy war hammer; copper-dyed gambeson; a pickaxe, copper and redstone |
| **Paladin** | Constitution, Wisdom | The Oath | Heavy war hammer and kite shield; pale-gold field mail |
| **Classless** | — | your own road | Short sword and a plain tunic, and no class grants |

The first-listed Aptitude governs the class Powers. The spellbook entries assume the relevant magic mods are installed and your character meets the item requirements. The Wizard can also receive an Ars Nouveau novice book with Arcane Excavation.

## Dressed for the part

Every kit is real equipment from **Epic Knights**, with **Epic Knights: Addon** and **Japanese Armory**
pieces used automatically when those mods are installed: the Monk's tonfa and kimono, the Bard's
puff-and-slash, field mail, tunics and hats. Each class's clothing is dyed in its colour wherever the piece
is dyeable.

Each piece is the first of its listed options that your character can actually use when you receive the
kit (or open its bag).
Runic Skills' item requirements stay in charge, so a brand-new Rogue starts with a stiletto rather than a
kunai they could not yet wield. Nothing is enchanted, buffed or made unbreakable. These are the ordinary
items, at starter strength.

The gear works with the class:

- **Monk** techniques (Flurry, Deflect, Opening Palm, Quivering Strike) work bare-handed *or* with the tonfa
  and an empty off hand. Open Hand adds +3 to a bare fist, or +1 to the tonfa.
- **Fighter** Weapon Drill covers the Epic Knights blades, and **Fighter** and **Paladin** shield effects
  trigger on a real block with their Epic Knights shields.
- The **Artificer**'s Spring Trap works with their war hammer as well as real tools.
- The **Ranger**'s longbow fires ordinary arrows that every Ranger effect recognises.
- The **Bard**'s Battle Hymn, Crescendo, and Opening Verse respond to real performances on **Immersive Melodies** instruments (both sheet melodies and free-play), **Genshin Instruments**, or a vanilla Goat Horn, honoring **Effective Instruments** auras and broken-instrument wear.

The kit is a **one-time grant** at your first class choice. With **Treasure Bags** installed it arrives as a
class bag you open yourself; without it, or if the server has switched the class bags off, straight into
your inventory. If your inventory is full when it arrives, the rest waits at your feet, for you alone, and
does not despawn. If a server's kit data is broken, your kit waits until the server fixes it instead of
being lost.

## Changing class

Craft a **Class Orb** to choose again. The swap is wholesale: the old class's free levels, cap raises, Perks
and Powers leave and the new class's arrive. Levels you bought yourself stay, except that a level above the
normal cap returns to it. The starter kit is never given twice.

## For server owners and pack makers

- **Datapack-driven.** Every class number lives in `data/runicclasses/classes/`. Every kit is
  `data/runicclasses/starter_loadouts/` inside an ordinary loot table you can override. Broken edits are
  rejected at reload and the last good data stays live.
- **Config:** re-picking on or off and its cooldown, whether Classless uses up the starter kit, how class
  levels count against the global budget, and switches to skip Addon or Japanese Armory pieces.
- **Commands:** any player can run `/runicclasses info` and `/runicclasses equipment preview <class>`
  (their kit, shown without giving it). Operators also get `equipment explain` (why each item was or
  wasn't chosen) and `equipment validate`, plus `set`, `reset`, `choose`, `validate`, `diagnostics` and
  `bag give` (a kit a player is still owed, or an extra one with `force`).
- **Iron's Spells** gives the caster classes spell-flavoured branches; every one has a vanilla fallback.

---

**Requires:** Minecraft 1.20.1 · Forge · **Runic Skills 2.4.2+** · **Origins (Forge) 1.10+** ·
**Epic Knights 10.15+** (with Architectury and Cloth Config).
**Optional:** Runic Races · Epic Knights: Addon 2.6+ · Epic Knights: Japanese Armory 1.6.2+ · Treasure Bags ·
Iron's Spells 'n Spellbooks 3.16.3+ · Ars Nouveau · Genshin Instruments · Immersive Melodies · Effective Instruments.
