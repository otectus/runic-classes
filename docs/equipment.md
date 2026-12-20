# Starter equipment

> For a player-oriented overview of starter kits and gear synergies, see [Starter Kits & Equipment](STARTER_KITS.md).
> For existing-world migration, grant journal recovery, and legacy bag conversion, see [Starter Migration & Recovery Guide](starter-migration.md).
> For inline JSON schemas and datapack examples, see [Pack Authors](PACK_AUTHORS.md).

In `0.2.0`, every playable class and Classless owns its own **unique native early-game weapon and
coordinated four-piece wearable armor set** (70 registered items + 14 bespoke class emblems), with zero
required dependency on Epic Knights. Optional mods (Epic Knights, Addon, Japanese Armory, Iron's Spells,
Ars Nouveau, Immersive Melodies, Genshin Instruments, Effective Instruments, Treasure Bags) integrate
cleanly when installed. The per-class stats and loadouts are generated into
[`classes.md`](classes.md#starter-equipment) from `tools/starter_catalog.py` and `tools/equipment_catalog.py`.

## One Equipment Route (`StarterPolicy` & `StarterGrantService`)

Starter delivery is split cleanly into two server-authoritative tracks backed by the overworld
`runicclasses_grants` journal:

1. **Essential starter gear (direct delivery only)**:
   - Each class's weapon + four armor pieces (plus 16 ordinary arrows for Ranger) are delivered directly by
     `StarterGrantService` on first eligible confirmation — never via opening a bag.
   - `StarterPolicy` normalizes raw datapack `starter_loadouts/<class>.json` snapshots in `NATIVE` mode so
     pack overrides (such as Runecraft Core's Druid/Artificer flint tool overlays) keep their custom tools
     and optional focuses while still delivering and previewing the unique native 5-piece outfits.
   - Setting `starterEquipment.deliveryMode = LEGACY` explicitly opts into the preserved schema-1 Epic
     Knights armory candidates (`LegacyStarterCatalog`), still delivered directly.
2. **Supplies & optional extras (`runicclasses:bags/<class>` + `runicclasses:class_equipment`)**:
   - The gift loot table `runicclasses:bags/<class>` carries survival supplies and one fixed
     `runicclasses:class_equipment` pool.
   - `ClassEquipmentLootEntry` now emits **only eligible optional extras** (gathering tools, spell focuses,
     potions, musical instruments, and optional verified legacy shields when `includeLegacyShield = true`)
     and **never emits** any of the core 5 pieces or Ranger arrows.
   - `SupplyPlan` structurally validates the winning loot table before issuing a Treasure Bag or loose roll,
     rejecting tables with duplicate `class_equipment` entries or direct native starter-gear injection.

## Delivery, Overflow & Level-1 Eligibility

- **Auto-equip**: When `starterEquipment.autoEquipEmpty = true`, armor equips into empty legal armor slots
  and the weapon goes into an empty hotbar slot without changing hotbar selection. Occupied/cursed slots
  and offhand/Curios are never overwritten.
- **Overflow**: `SAFE_DROP` verifies a safe loaded floor (away from fire, lava, void, portals, and solid
  obstruction) and spawns owner-targeted drops with normal finite lifespan; unsafe floors or `HOLD` retain
  the remainder in `ClassState.remaining` for `/runicclasses equipment claim`.
- **Zero-lock at Level 1**: All 70 native gear IDs are listed literally in
  `data/runicskills/tags/items/auto_gate/excluded.json`. `/runicclasses equipment verify [player]` audits
  all 70 items + arrows against genuine Level-1 Runic Skills gates and scans resolved recipes for zero
  crafting/smelting/salvage loopholes.
- **Better Combat**: All 14 starter weapons ship data-only `data/runicclasses/weapon_attributes/<weapon>.json`
  files inheriting curated Better Combat parents without referencing any Better Combat Java class.

### Bard performances

The Bard receives one portable instrument. With Immersive Melodies installed, try a lute. With
Genshin Instruments, the next choice is a Windsong Lyre. The final choice is a vanilla goat horn
with the Ponder call. Runic Skills checks the actual stack in candidate order (`USE` action); under
Runic Skills 2.4.2's defaults these wooden instruments are ungated for a fresh Bard.

Genuine server-validated performances on any supported instrument (Genshin Instruments 5.0 or 5.2+,
Immersive Melodies 0.8.5, or a vanilla Goat Horn) drive three Bard abilities through a shared
30-tick performance window:

- **Battle Hymn** stays active on the Bard and nearby allies while performing, just as it does in combat.
- **Crescendo** advances on sustained performance beats (at most once per 20 ticks, so chords and rapid
  note spam count as one beat per second) and shares the 10-count party heal with ally hits.
- **Opening Verse** triggers when beginning a performance after 10 seconds out of combat, sharing its
  internal cooldown with the combat hit opener.

Server-side validation prevents spoofing and broken-item abuse:

- **Vanilla Goat Horn**: only a genuine use start (`LivingEntityUseItemEvent.Start`) counts; holding a
  horn never does.
- **Genshin Instruments**: only `NoteSoundPlayedEvent` and `HeldNoteSoundPlayedEvent` (`ATTACK` phase)
  from a server-verified `InstrumentOpenProvider` (5.0) or `InstrumentEntityData` (5.2+) open session whose held item or nearby block entity matches
  the note metadata and passes Runic Skills `USE` eligibility count.
- **Immersive Melodies**: sheet playback requires a held instrument with active playback (`playing=true`,
  `start_time <= now`) and at least one enabled track; free-play notes are observed server-side via the
  optional `NoteBroadcastRequest` mixin while holding an eligible instrument and passing valid MIDI bounds.
- **Effective Instruments 1.6.0**: when installed, broken instruments (`EIDurability == 0`) are blocked
  across Genshin, IM sheet playback, and IM free-play; IM free-play notes also consume durability and
  activate Effective Instruments' mobile aura state alongside sheet playback, while Genshin notes keep
  Effective Instruments' own single-charge durability path.

### Starting spells

The Wizard’s first choice is Iron’s copper spellbook with level-one Magic Missile. A Wizard starts
with both Magic and Intelligence and qualifies for the copper book under the default locks. An Ars
Nouveau novice book with **Arcane Excavation** (Projectile + Break) is the fallback.

Four other classes prefer an Ars Nouveau novice book with a spell in its first slot. When the book is unavailable, each can receive a single level-one Iron’s scroll.

| Class | Ars spell | First use | Iron’s scroll fallback |
|---|---|---|---|
| Cleric | Guiding Light · Projectile + Light | Light the path for the party | Heal |
| Druid | Bountiful Touch · Touch + Harvest | Harvest ripe crops | Root |
| Sorcerer | Arcane Bolt · Projectile + Harm | Attack from range | Firebolt |
| Warlock | Patron’s Grasp · Projectile + Snare | Hold an enemy in place | Shadow Slash |

The loadout describes an Ars preset using `ars_spell` (a name and ordered glyph recipe), or an Iron’s
preset using `irons_spells` (spell IDs and levels). The resolver constructs the item before checking
the opener’s eligibility. If no focus is available, the rest of the kit still rolls.

### Under default Runic Skills locks

Runic Skills gates equipment, and a fresh class member has its two class Aptitudes at 8 and the rest at
1. Runic Skills 2.4.1+ gates Epic Knights-family wood, stone and cloth gear like its vanilla equivalent
(wood and cloth are free, plank-repaired shields and the longbow are wood). To ensure classes start with
stone-tier weapons instead of falling back to wood, Runic Classes ships
`data/runicclasses/runicskills/gates/starter_stone_weapons.json` allowing the six starter stone weapons
(`stone_lochaberaxe`, `stone_shortsword`, `stone_stylet`, `stone_heavymace`, `stone_guisarme`,
`stone_heavywarhammer`) for all actions while keeping the wood variant as fallback if an operator overrides
locks in config. Other candidates remain gated for a fresh character, so the chains fall back:

- the six starter stone weapons (`stone_lochaberaxe`, `stone_shortsword`, `stone_stylet`,
  `stone_heavymace`, `stone_guisarme`, `stone_heavywarhammer`) are ungated via
  `starter_stone_weapons.json`, so all twelve Epic Knights weapon classes start with stone (Monk still
  uses Japanese Armory's `wood_tonfa`, as no stone tonfa exists);
- the kunai (Strength 8, Dexterity 6) and the kama (Strength 4) are reached only with those levels, so a
  fresh Rogue gets the stone stiletto and a fresh Druid the stone guisarme;
- the Addon's chained gambeson needs Endurance 7 (Fighter yes; Cleric and Paladin wear the gambeson), and
  its boots Endurance 16, so field mail boots are the gambeson boots;
- Runic Skills' curated vanilla list gates drinking a potion at Fortune 4, so the Cleric's optional
  healing potion is left out for a fresh Cleric. An optional slot is skipped quietly (no message, no log
  line); `equipment explain` shows why.

The GameTest `theCatalogGatesMatchRunicSkills` checks these numbers against the live game, so a change in
Runic Skills shows up as a failing test rather than a silently different kit.

## Class mechanics and the gear

- **Monk:** `runicclasses:monk_weapons` (the tonfa) counts for the Monk's techniques when it is held with
  an empty off hand and Runic Skills allows attacking with it: Deflect, Flurry, Opening Palm and Quivering
  Strike. Open Hand adds its bare-hand bonus (3) unarmed, or its weapon bonus (`weapon_damage`, 1) with a
  Monk weapon, never both. A sword, katana or shield is never a Monk weapon. Flowing Step and Perfect Form
  keep their armour checks; the kimono and the fallback clothing pass both.
- **Fighter:** `runicclasses:drill_weapons` also lists the Epic Knights short swords, the Addon's arming
  sword and the Japanese katanas (all `required: false`).
- **Artificer:** Spring Trap accepts a digging tool or a hammer in `runicclasses:artificer_tools` (the
  wooden/stone heavy war hammer and the blacksmith hammer), never a sword. The real stone pickaxe stays in the
  kit as the mining tool.
- **Fighter and Paladin:** Epic Knights shields expose Forge's shield-block action and block through the
  ordinary `ShieldBlockEvent`, which every shield effect already listens to; no second shield event is
  added. The GameTests block real hits for Riposte and Bulwark.
- **Ranger:** the longbow fires vanilla arrows owned by the player; Ranger effects see them as before.

## Configuration

`runicclasses-server.toml`, `[starterEquipment]`:

| Setting | Default | Meaning |
|---|---|---|
| `useAddon` | `true` | Allow the authored Epic Knights: Addon candidates; `false` skips them |
| `useJapaneseArmory` | `true` | Allow the authored Japanese Armory candidates; `false` skips them |

Both affect future resolution only. They delete nothing and change no recipes; a tonfa a Monk already
owns keeps working (the Monk integration follows the tag, not the switch).

## Commands

- `/runicclasses equipment preview <class> [player]`: the kit that class would give, judged for the
  player (yourself by default; another player needs permission level 2). A preview: nothing is given, no
  grant is used, no random pool is rolled. Fixed supplies are listed; a table overridden with random pools
  is shown as variable.
- `/runicclasses equipment explain <class> <player>` (level 2): every candidate and why it was taken or
  skipped, the pack each file came from, the loadout and class-data revisions, the switches, the installed
  equipment mods, whether the bag table and Treasure Bags bag type still reach the equipment, and whether
  the kit goes out as a bag or as loose items (and why).
- `/runicclasses equipment validate` (level 2): all fourteen loadouts against the registry, separating
  malformed data, unavailable candidates, optional mods that are simply absent, and bag-route problems.

`/runicclasses validate` and `/runicclasses diagnostics` include the same equipment summary, and the
server log repeats the bag-route and unavailable-item warnings at startup and after `/reload`.

## Data and reloads

`starter_loadouts/<class>.json` (schema version 1) is strict: unknown fields, a repeated slot id, a count
outside 1-256 (or above 1 outside a utility slot), a short id without a namespace, `minecraft:air`, SNBT
longer than 1024 characters or nested deeper than 8, an action a role must check but omits, and a bare-
hands candidate anywhere but last in the Monk's primary are all rejected with the file and field path.

A reload is all or nothing: if any loadout is malformed, the last valid set stays live and every problem
is logged. On a server's first load there is no last set, so the defaults bundled in the Runic Classes jar
are read from the jar itself and used. A missing loadout file is a warning: that class's bag gives no
equipment. Minecraft's own loot-table reload is separate; `equipment validate` reports what Minecraft
actually accepted.

## Pack authors: migrating a class bag override

If a datapack replaces `runicclasses:bags/<class>`, Runic Classes does not add equipment to it behind its
back; the bag gives what the override says, and `equipment validate` warns that it no longer reaches the
equipment. To adopt the new kits:

1. Keep your survival supply pools.
2. Remove your old weapon, armour and tool pools.
3. Add one pool with the `runicclasses:class_equipment` entry for that table's class (above).
4. Or keep the shipped bag table and replace `data/runicclasses/starter_loadouts/<class>.json` instead.
5. Keep each Treasure Bags type's `lootTable` pointing at the class's table.
6. Run `/runicclasses equipment explain <class> <player>` to see which pack won each file.

### Runecraft RPG

The pack generates its KubeJS overrides from `tools/treasurebags/catalog/class_kits.py` in the
instance. Its previous tables omitted the equipment pool for all fourteen classes. The server could
load all fourteen outfits and still hand out the old static weapons. The startup warning named
`KubeJS Resource Pack [data]` as the source of each winning loot table.

Keep the pack generator and its generated tables together when distributing the update. The pack
supplies are 12 oak logs, 16 bread, 8 unlit torches, a firestick, 8 grass bandages, a backpack, an
atlas, a calendar and a warp scroll, plus the class provisions. The equipment pool supplies armor,
arms and class tools. Operators can check the loaded pack with `/runicclasses equipment validate`
and inspect an individual selection with `/runicclasses equipment explain wizard <player>`.

Restart the instance after replacing the mod jar. Unopened bags roll the updated table when opened.
For a player who already opened an old kit, `/runicclasses bag give <player> <class> force` grants
a complete replacement, including the survival supplies.
