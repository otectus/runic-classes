# Changelog

## [0.1.1] - 2026-11-27 - Epic Knights starter equipment; starter kits that arrive

- **Starter equipment from the Epic Knights family** ([`docs/equipment.md`](docs/equipment.md)): Epic Knights
  10.15 is required, Epic Knights: Addon 2.6 and Japanese Armory 1.6.2 are optional extensions used
  automatically. Each bag keeps its supplies and gains one `runicclasses:class_equipment` entry that
  resolves `starter_loadouts/<class>.json` (clothing in the class colour, a weapon or longbow with arrows,
  shields for Fighter and Paladin, a real hoe, pickaxe, horn and healing potion) through ordered
  fallbacks, the player's Runic Skills eligibility and the `starterEquipment.useAddon` /
  `useJapaneseArmory` switches. Both routes reach it; the direct route now passes the player's luck,
  like Treasure Bags.
- The Monk's techniques accept `runicclasses:monk_weapons` (the tonfa) with an empty off hand; Open Hand
  gains `weapon_damage` (1) for that branch. Spring Trap accepts `runicclasses:artificer_tools` hammers;
  `drill_weapons` lists the Epic Knights blades.
- `/runicclasses equipment preview | explain | validate`; `validate` and `diagnostics` report equipment.
- Requires Runic Skills 2.4.1, which gates Epic Knights-family wood, stone and cloth gear like its vanilla
  equivalent.
- **Dying no longer resets the class record.** On respawn, after a death or the End's exit, the record was
  lost: every death gave another starter kit, re-enabled any starting Perk the player had switched off,
  and forgot the Class Orb cooldown and the Wizard's studied creatures. The class's free levels were then
  recorded as zero, so they stayed after the class was left, no longer extended the global level budget,
  and counted as earned levels. Records already altered this way are not repaired.
- **A starter kit is recorded as given only when it was handed over**: one usable Treasure Bags bag, or
  the class loot table's own items. Before, a missing, rejected or empty bag table, or a bag that could
  not be opened, used up the one-time grant with nothing usable given. Now the kit stays owed for the
  class the player first qualified with, even if they change class meanwhile. The player and the log
  are told once (the log names the recovery command), and the kit is tried again after the next
  `/reload` or at the player's next login, so broken data costs one attempt rather than one every
  check. `/runicclasses bag give` follows the same rule.
- **With Treasure Bags, a bag is handed out only if it works**: its type is loaded and opens the class's
  own loot table. Otherwise the kit arrives as that table's items, and the log says why (the type
  missing, unreadable or in a group listed in Treasure Bags' `disabledGroups`, a type that opens another
  table, or the bag item missing).
- **New players get their class kit on servers that keep Treasure Bags' default `starting_inventory`.**
  Silent Lib records its own spawn bag during a new player's first login, before a class exists, and
  0.1.0 took that record for a player from before Runic Classes, so no new player got a class kit there.
  The record is now read at the first login, before Silent Lib's own handler runs. Saves from 0.1.0 keep
  their records; `/runicclasses bag give <player> <class> force` gives a wrongly marked player their kit.
- **A full inventory loses nothing.** A kit tops up matching stacks first; what does not fit is dropped at
  the player's feet for that player alone, and no longer despawns after five minutes. Nothing is put into
  a dead player's inventory: an owed kit arrives at the respawn.
- Waiting as Classless with `classlessGetsUniversalBag = false` no longer re-sends the player's Runic
  Skills and class state every half second.
- `/runicclasses bag give <player>` without a class gives the kit the player is owed (else the chosen
  class's), says whether it gave a bag or items and why not a bag, and refuses a dead player; with
  `force` it says the kit was extra and leaves the one-time record as it is. `info` shows an owed kit and
  its last problem, `diagnostics` counts kits given, failed attempts and players still owed one, and
  `equipment explain` says whether the kit goes out as a bag.
- Surge (Sorcerer, without Iron's Spells) refunds a potion as it was thrown. It returned the copy Volatile
  Blood had just made one level stronger, so a potion could be raised a level at a time without limit.
- A projectile that rejoins the world as its chunk loads no longer counts as fired: it spent an armed
  Volley of the Watch, and could set off Volatile Blood and Surge again.
- Tooltips match the effects: Champion adds a share of the attack's normal damage, Lord of the Grove gives
  crops an extra growth tick, and Turn the Dead reacts to melee hits.
- Class state schema 2 adds `pendingBagClass`, `legacyAudited` and `legacyRecipient`; 0.1.0 saves load
  unchanged.
- Development: the GameTests (62) compare every class's delivered kit, item by item and count by count,
  through whichever route the server uses, and cover both Classless settings, the operator path, full
  inventories, death, relog, two players, 0.1.0 saves and a datapack broken and fixed by `/reload`. New
  setups `-PtreasureBagsDisabledGroups=runicclasses`, `-PironsSpells=true` and `-PrunicRaces=true`; each
  run starts from a fresh world.

## [0.1.0] - 2026-10-02 - First release

- The `runicclasses:class` Origins layer (order 20, after Runic Races' heritage and race layers): thirteen
  classes and Classless, each origin showing its kit summary.
- Runic Skills integration through its 2.4.0 hooks: class stats start at 8 with caps raised by 8, free
  levels extend the global budget and are not counted as earned, 78 class Perks and 39 class Powers
  visible and usable by members only, the `class` level-up cause, and respec restores the class grants.
- Wholesale re-pick with the Class Orb; operator commands under `/runicclasses`.
- One-time starter bag at the first class confirmation (Classless uses up the grant); players who already
  received Treasure Bags' universal spawn bag are recognised and get none.
- Iron's Spells branches for the caster classes, with vanilla fallbacks for every one.
- Class data validated fail-closed at reload; generator and icon tools in `tools/`.
