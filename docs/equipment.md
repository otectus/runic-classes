# Starter equipment

Each class and Classless draws its outfit and martial equipment from the
**Epic Knights** family: Epic Knights (required), **Epic Knights: Addon** and **Epic Knights: Japanese
Armory** (both optional, used automatically when installed). Five caster classes also have optional
spellbooks or scrolls. The per-class loadouts, with each fallback
chain and the result for a fresh character, are generated into [`classes.md`](classes.md#starter-equipment)
from `tools/equipment_catalog.py`.

Tested baselines: Epic Knights 10.15, Addon 2.6, Japanese Armory 1.6.2 (CurseForge files 8931670,
7667762, 5294116), with Architectury 9.2.14 and Cloth Config 11.1.136, and Runic Skills 2.4.2.

## How a kit is built

A starter bag is still the gift loot table `runicclasses:bags/<class>`: the common supplies (oak logs x12,
bread x16, torches x8, string x4), the class supplies, and one fixed pool:

```json
{ "name": "class_equipment", "rolls": 1, "bonus_rolls": 0,
  "entries": [ { "type": "runicclasses:class_equipment", "class": "runicclasses:fighter" } ] }
```

That entry resolves `data/runicclasses/starter_loadouts/<class>.json` at the moment the table is rolled:
when the bag is granted directly (no Treasure Bags, or its bag type is missing or disabled), or when a
Treasure Bags bag is opened. Both routes roll the same table, with the player as `this_entity` and the
player's luck, so they give the same equipment for the same class, player and configuration.

- The class is fixed in the entry. A Fighter bag opened by a Wizard is still the Fighter kit, but the
  Wizard's own Runic Skills levels decide which candidates can be used.
- An unopened bag made before an update, a reload or a config change uses the data in force when it is
  opened. Opened bags and items already received never change.
- Equipment is never granted again on re-pick, death, login or reload (see "Delivery and the one-time
  grant" below). `/runicclasses bag give ... force` stays operator-only.
- Rolled without a player (a pack rolling the table for a mob, say), the entry gives no equipment and
  logs once; the supplies still roll.

### Delivery and the one-time grant

The kit is granted on the server at the first confirmed, eligible class: any class, or Classless while
`classlessGetsUniversalBag` is true. With it false, Classless gets nothing and keeps the grant, and the
first named class gets its own kit. The kit arrives at the next ten-tick check after the Origins confirm.
A player who joins and has not chosen yet costs nothing: no attempt, no sync.

- With Treasure Bags installed, the kit is one bag when the class's bag type is loaded and opens the
  class's loot table. Otherwise, and always without Treasure Bags, it is that loot table's own items.
  When Treasure Bags is installed but the bag cannot be used, the log says why: the type is missing,
  unreadable or in a group listed in Treasure Bags' `disabledGroups`, it opens a different table, or the
  bag item is missing. A bag rolls the table when it is opened, so one quiet roll first makes sure it
  opens to something.
- Items go into the main inventory, topping up stacks already there. Whatever does not fit is dropped at
  the player's feet, can be picked up by that player only, and does not despawn. A Treasure Bags bag that
  is opened into a full inventory drops the rest its own way.
- The grant is recorded as given only when the kit or a usable bag was handed over, by the first choice and by
  `/runicclasses bag give` alike. If the loot table is missing, was rejected by Minecraft, rolls nothing
  or fails, nothing is given or recorded. The kit stays owed for the class the player first qualified
  with, even if they change class meanwhile, and the player and the log are told once. It is tried again
  after the next `/reload` or at the player's next login, so broken data costs one roll, one log line
  and one message rather than one every check. `/runicclasses info <player>` shows an owed kit and its
  last problem; `/runicclasses diagnostics` counts the players still owed one.
- Nothing is put into a dead player's inventory: a kit owed at death arrives at the respawn.
- The record (`ClassState`) survives death, the End's return, dimension changes, relogs, restarts,
  re-picks, `/runicclasses reset` and reloads.

### Players from before Runic Classes

Treasure Bags' universal spawn bag is given by Silent Lib at login and recorded in the player's persisted
data (`PlayerPersisted.silentlib.SpawnItemsGiven`, key `treasurebags.starting_inventory`). A player who
already has that record when Runic Classes first sees them gets no class kit, and `info` shows the grant
as `legacy`.

Runic Classes reads the record at a player's first login before Silent Lib's own login handler runs,
because Silent Lib records a new player's bag during that same login, before any class can be chosen. A
new player on a server that keeps Treasure Bags' default `starting_inventory` therefore receives Treasure
Bags' own spawn bag at login and their class kit at the class confirm. A pack that wants only the class
kit empties `treasurebags:starting_inventory`, as Ultima does. Silent Lib 8.0.0 records nothing for a
login table that gives nothing, so an emptied table marks no one as a prior recipient.

Saves written by 0.1.0 (`ClassState` schema 1) carry no such reading. Their records stand unchanged. A
0.1.0 player who has not yet received a kit is judged by the Silent Lib record as it stands at their first
login on 0.1.1 or later; anyone who joined under 0.1.0 had Silent Lib's own first grant before that login,
so this is 0.1.0's rule for them. With Treasure Bags installed, 0.1.0 also recorded as `legacy` every new
player who joined while `starting_inventory` was not emptied. Their saved data cannot tell them apart from
a real earlier recipient, so the record is kept. To give one of them their class kit, run
`/runicclasses bag give <player> <class> force`: `force` hands out an extra kit and leaves the record as
it is.

### Candidate resolution

Each slot lists candidates, preferred first. The first one that passes every check is given:

1. the `starterEquipment` switch for its mod is on;
2. the item is registered (an absent mod, or an item disabled in Epic Knights' or the Addon's own
   config, is skipped; a missing item from an installed mod is reported as a warning);
3. it really fits the slot: the right armour slot, Forge's shield-block action for a shield, a projectile
   weapon for a bow, a working digging tool for a tool, a weapon for a melee slot; a two-handed weapon
   (by the installed Epic Knights weapon config) is refused in a kit that has a shield; the Monk's
   `light_armor` constraint refuses any piece at iron's defence or above for its slot;
4. Runic Skills lets this player perform every action the slot lists (`ATTACK`, `USE`, `EQUIP`,
   `MINE`), through its stack-aware silent check. Nothing is exempted and no levels are granted.

The chosen stack is a fresh, ordinary item: dyeable pieces take the class colour, the Bard's fallback goat horn
carries `instrument: minecraft:ponder_goat_horn`, the Cleric's potion `Potion: minecraft:healing`. No
attribute, durability or enchantment is changed. Pieces that are not dyeable (the kimono, the straw hat)
keep their own textures.

A slot can also be `intentionally_empty` (the Barbarian's bare chest), and the Monk's primary ends in
`{"empty": true}`, bare hands, which is a success. Ranger's longbow and its 16 arrows are one `bundle`:
if either cannot be given, neither is.

When a required role cannot be filled the player is told once a minute ("Your starting outfit is ready,
but this server's settings kept the Ranger's ranged weapon out of it ..."), the rest of the kit is still
given, and the log names the slot and every skip reason.

### Bard performances

The Bard receives one portable instrument. With Immersive Melodies installed, try a lute. With
Genshin Instruments, the next choice is a Windsong Lyre. The final choice is a vanilla goat horn
with the Ponder call. Runic Skills checks the actual stack in candidate order (`USE` action); under
Runic Skills 2.4.2's defaults these wooden instruments are ungated for a fresh Bard.

Genuine server-validated performances on any supported instrument (Genshin Instruments 5.0,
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
  from a server-verified `InstrumentOpenProvider` session whose held item or nearby block entity matches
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
1. Runic Skills 2.4.1 gates Epic Knights-family wood, stone and cloth gear like its vanilla equivalent
(wood and cloth are free, plank-repaired shields and the longbow are wood). Some candidates are still
gated for a fresh character, so the chains fall back:

- stone weapons and the stone stiletto need Strength 4 (the short sword: Strength 2 and Dexterity 2), so
  only the Barbarian starts with a stone weapon; everyone else gets the wooden one;
- the kunai (Strength 8, Dexterity 6) and the kama (Strength 4) are reached only with those levels, so a
  fresh Rogue gets the wooden stiletto and a fresh Druid the wooden guisarme;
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
  wooden heavy war hammer and the blacksmith hammer), never a sword. The real stone pickaxe stays in the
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

## Development profiles

`./gradlew runGameTestServer` runs the full stack. `-PequipmentProfile=base|addon|japanese|full|none`
selects the equipment mods (`none` drops the required Epic Knights to check Forge's dependency error), and
`-PtreasureBags=true` adds Treasure Bags 1.20.1-1.9.0 and Silent Lib 1.20.1-8.0.0 from `Dependencies/`
(gitignored, the jars the Ultima pack ships). With it, `-PtreasureBagsDisabledGroups=runicclasses` puts the
class bag types' group in Treasure Bags' own `disabledGroups`: the mod is installed but no class bag
can be used. `-PironsSpells=true` adds Iron's Spells 3.16.3 and its dependencies,
`-ParsNouveau=true` adds Ars Nouveau 4.12.7, `-PinstrumentMods=genshin,melodies,effective` adds any
subset of Genshin Instruments 5.0, Immersive Melodies 0.8.5 and Effective Instruments 1.6.0, and `-PrunicRaces=true`
adds Runic Races from `libs/` (copy its jar there). The GameTests compare every kit with the manifest
generated for whichever profile is loaded, through whichever route the server uses. Each run starts from a
fresh `run/gametest/world`.
