# Changelog

## [0.2.1] - 2026-12-23 - MCA Reborn Allies, Bard Trade Hardening, Death-Rescue Priority & Full Art Pass

- **MCA Reborn ally integration (`AllyPolicy`, `KitDispatcher`)**:
  - Added a zero-static-linkage reflective bridge probing all four MCA package roots so living, non-hostile MCA villagers (`VillagerEntityMCA`) who are the player's (or an allied player's) spouse, engaged/promised partner, immediate/blood family in `FamilyTree`, actively following or job-assigned, friendly village guards/archers/hired mercenaries in good standing, or befriended villagers qualify as allies for class buffs, heals, and ally-damaged reactions (Fighter Bulwark Call, Bard auras/Anthem/Crescendo/Opening Verse, Cleric Radiant Burst/Beacon/Ward of Light, Paladin Laying of Hands/Valiant Presence/Aegis/Avatar of the Oath; Paladin Oathkeeper remains scoped to allied players).
  - Strictly excluded hostile outlaws (`isHostile()` and `mca:outlaw`), villagers with negative hearts/reputation, deceased family tree nodes, and `ZombieVillagerEntityMCA` from ever qualifying as allies.
- **Bard `Silver Tongue` modded villagers, Numismatic deferral & discount rollback (`BardPerks`, `KitDispatcher`, `ClassModule`, `ClassLifecycleHandler`)**:
  - Broadened `Silver Tongue` from vanilla `EntityType.VILLAGER` to all `AbstractVillager` merchants except `WanderingTrader`, enabling Bard trade discounts with MCA Reborn and other modded villagers.
  - Added per-session `TradeDiscountTracker` tied to `PlayerContainerEvent.Close`, player logout, and server stop so duplicate container opens or merchants that omit `resetSpecialPrices()` never double-stack discounts, while vanilla `resetSpecialPrices()` zeroing never overcharges subsequent customers.
  - When **Runecraft Core** (`runecraftcore`) is loaded, `Silver Tongue` skips `numismaticoverhaul` coin offers so coin haggling defers to Runecraft Core's `VillagerCoinHagglerMixin` (standalone Runic Classes continues discounting them normally).
- **Class death-rescue priority (`KitDispatcher`)**:
  - Raised `KitDispatcher.onDeath` to `EventPriority.HIGH` so class death-rescue abilities cancel lethal damage before `NORMAL`/`LOWEST` death observers run.
- **Full pixel-art & worn armor tailoring pass (236 textures)**:
  - Redrew all 208 native `16×16` sprites (14 class emblems, 14 starter weapons and 3 Hazel Bow pull states, 56 starter armor icons, Class Orb, 78 perk icons, 39 power icons, and 3 mob effect icons) and tailored all 28 `64×32` worn humanoid armor layers across all 14 starter sets while keeping item IDs, model paths, and armor material names unchanged (including aligning the Cleft Hatchet blade orientation with vanilla axes).

## [0.2.0] - 2026-12-20 - Standalone Forge, Unique Starter Equipment, Bespoke Emblems & Hardened Lifecycle

- **Standalone Forge & Optional Host Isolation (CRIT-03)**:
  - Made `origins`, `runicskills`, and `magistuarmory` optional in `META-INF/mods.toml` and quarantined all Origins and Runic Skills types behind neutral `host/*` interfaces (`Hosts`, `SelectionHost`, `ProgressionHost`, `EquipmentGate`, `CombatHost`).
  - Added standalone Forge native class selection (`NativeSelectionHost`, `NativeClassScreen`, `/runicclasses select`) with server-issued nonces, and single-track native class progression (`NativeProgressionHost`, `NativeProgressScreen`, `/runicclasses progress`, effective ranks 8–36, XP promotion discounts, Mark/Seal/Crown ladder at 13/21/29, local wear-avoidance & enchanting mixins).
  - Preserved all 6+1 Runecraft Core binary/reflective integration contracts (`ClassIds.CLASS_LAYER`, `LoadoutManager.snapshot()`, `LoadoutParser`, `EquipmentEligibility.refused`, `ClassHelper.appliedClass`, `ClassState.starterBagGranted`).
- **14 Bespoke Class Emblems & 70 Unique Starter Items (115 PNGs, 87 Models, 14 Better Combat JSONs)**:
  - Registered 14 inert bespoke class emblems (`runicclasses:emblem_<class>`) with original 16×16 pixel silhouettes and Lutum-compatible palettes wired into Origins, class definitions, native UI, and the Runic Skills class badge.
  - Registered 14 unique starter weapons (`StarterMeleeItem`, `StarterBowItem` with `0.80x` arrow damage scaling and 3 draw states) and 56 unique starter armor pieces across 14 custom `StarterArmorMaterial` sets (`64×32` layer 1 & layer 2 worn humanoid textures), plus 14 data-only Better Combat `weapon_attributes/*.json` files and full `runicskills:auto_gate/excluded` coverage for all 70 literal gear IDs.
- **Server-Authoritative Grant Lifecycle, Migration & Anti-Duplication (CRIT-01/02, HIGH-01/02)**:
  - Separated direct essential 5-piece delivery (`StarterGrantService`, `EssentialPlan`, `DeliverySink`) from supplies/optional extras (`SupplyPlan`, `ClassEquipmentLootEntry` extras-only filter) with overworld `SavedData` `runicclasses_grants` checkpoints, `SAFE_DROP` (safe loaded floor, finite lifespan) vs `HOLD` + `/runicclasses equipment claim`, and `StarterPolicy` normalization over pack overlays (preserving Runecraft Core's flint tools).
  - Added Schema 3 `ClassState` migration (v1/v2 spent -> `LEGACY`, v2 pending -> `owedClass`, unknown future schema -> `REVIEW`), level-3 `/runicclasses equipment convert` (one-time unopened legacy bag conversion), level-3 `/runicclasses equipment recover` (`ADMIN_RECOVERY` CAS), and `/runicclasses equipment verify` (Level-1 gate & recipe/salvage audit).
- **Transitions, Combat, Refunds & Hardened Protocol 2 Networking (HIGH-03..08, MED-01..07)**:
  - Unified class transitions (`ClassTransition`), preserved live power cooldown debts across swaps, guarded deferred work by player UUID, dimension, and `selectionEpoch`, and enforced scoped secondary-damage recursion guards.
  - Added `AllyPolicy` (party/team consent for Paladin Righteous Blow, Laying of Hands, Oathkeeper, Bard auras, Cleric Beacon/Ward of Light) and `UseReceipt` (verified paid potion throws for Sorcerer Surge, `PaidEnchantMixin` for Wizard Spell Economy fallback, verified healing splash attribution for Cleric Beacon).
  - Upgraded network protocol to `2` with strict packet byte/count/namespace/rate bounds, `S2CNativeView`, `C2SClassAction`, and NBT-free `S2CLoadoutPreview`.
  - Rewrote all 13 class bios, Classless, 78 perk descriptions, and 39 power descriptions for mechanical accuracy and plain formatting.

## [0.1.5] - 2026-12-13 - Stone starter weapons, Genshin Instruments 5.2+ compatibility, and documentation

- **Stone-tier starter weapons & Runic Skills gate rules**:
  - Shipped generated Runic Skills datapack gate rules (`data/runicclasses/runicskills/gates/starter_stone_weapons.json`, requiring `magistuarmory`) allowing the six Epic Knights starter stone weapons (`magistuarmory:stone_lochaberaxe`, `stone_shortsword`, `stone_stylet`, `stone_heavymace`, `stone_guisarme`, `stone_heavywarhammer`) for all actions so fresh characters can equip and wield them like vanilla stone weapons while keeping server/pack config overrides possible.
  - Updated starter loadouts for **Bard**, **Druid**, **Sorcerer**, **Wizard**, **Artificer**, and **Classless** to prefer their stone-tier Epic Knights weapon ahead of the wood fallback, joining **Barbarian**, **Fighter**, **Rogue**, **Cleric**, **Warlock**, and **Paladin** so all twelve Epic Knights weapon classes start with stone weapons instead of falling back to wood (Monk keeps Japanese Armory's `wood_tonfa`; Ranger keeps the `longbow`).
  - Added `magistuarmory:stone_heavywarhammer` to `runicclasses:artificer_tools` so the Artificer's stone starter hammer triggers **Spring Trap**.
- **Genshin Instruments `5.2+` support (`GenshinInstrumentBridge`, `Genshin52ArchitecturyBridge`, `Genshin50ForgeBridge`)**: Quarantined Genshin Instruments 5.0's Forge `EventBus` listeners (`@SubscribeEvent` on `NoteSoundPlayedEvent` / `HeldNoteSoundPlayedEvent` + `InstrumentOpenProvider`) away from mod construction and added runtime API detection with a reflective Architectury callback (`dev.architectury.event.Event`) + `InstrumentEntityData` adapter for Genshin Instruments `5.2+`. Prevents dedicated-server and client mod-loading `IllegalArgumentException` crashes against `genshinstrument 5.2+` while preserving full `5.0` Forge event compatibility.
- **Documentation**: Added the player, server-owner, and pack-author documentation suite under `docs/` (`README.md`, `GETTING_STARTED.md`, `CLASSES.md`, `PERKS_AND_POWERS.md`, `STARTER_KITS.md`, `COMMANDS.md`, `CONFIGURATION.md`, `COMPATIBILITY.md`, `PACK_AUTHORS.md`, `FAQ.md`, and `manifest.json`), linked it from `README.md`, updated `docs/equipment.md` and `docs/classes.md` for stone starter weapons and Genshin Instruments `5.2+`, and removed the superseded `docs/plan.md`.
- **Tests & generator**: Updated `tools/equipment_catalog.py` and `tools/generate_classes.py` to generate `starter_stone_weapons.json` and refreshed manifests, updated `EquipmentCombatGameTest` and `StarterEquipmentGameTest` for stone starter weapons, and added `GenshinInstrumentBridgeTest` unit tests for API-mode classification and Architectury proxy registration/phase filtering.

## [0.1.4] - 2026-12-04 - Rewritten class, perk, and power descriptions

- **Class selection screen**: Replaced poetic class lore and generic "Class Perks" / "Class Powers" boilerplate with plain-English class overviews and concrete **Aptitudes & Starter Kit**, **Class Perks**, and **Class Powers** summaries for all thirteen classes and Classless.
- **Perk and Power tooltips**: Audited all 78 Perks and 39 Powers against their Java handlers for consistent phrasing, standardized `Cooldown: Ns.` formatting, and clarified real behavior (including Monk's `Open Hand` bonus damage and empty off-hand requirements, Fighter's 3s `Battle Rhythm` window, Rogue's `Assassinate` melee/projectile scope, Bard's 1/s `Crescendo` performance beat counter, Sorcerer's 60s `Volatile Blood` window and `Arcane Upwelling` numbers, Warlock's `Patron's Shadow` origin, Artificer's non-armor scope on `Master Infuser`, and Paladin's allied-player scope on `Oathkeeper`).
- **UI & grammar fixes**: Eliminated `"a Artificer"` phrasing in the Artificer display panel and class-applied chat message (`Class set to %s.`), and tightened the Class Orb tooltip.
- **Documentation**: Regenerated `docs/classes.md` and `assets/runicclasses/lang/en_us.json` via `tools/generate_classes.py`.

## [0.1.3] - 2026-11-29 - Bard instrument integrations

- **Bard performances across instrument mods** ([`docs/equipment.md#bard-performances`](docs/equipment.md#bard-performances)): Genuine server-observed instrument playback now drives the Bard's performance abilities alongside combat:
  - **Battle Hymn** stays active while performing on a valid instrument (refreshed by a 30-tick performance window).
  - **Crescendo** advances on sustained performance beats (throttled to at most one beat every 20 ticks so chords and packet spam cannot rush the party heal).
  - **Opening Verse** can open a fight when starting a performance after the 10-second combat lull, sharing its cooldown with the hit opener.
- **Genshin Instruments 5.0**: Observes server-side `NoteSoundPlayedEvent` and `HeldNoteSoundPlayedEvent` (`ATTACK` phase only), verifying `InstrumentOpenProvider` and the held item or placed instrument block entity (within 8 blocks) against the player's `USE` eligibility.
- **Immersive Melodies 0.8.5**: Supports both sheet playback (held instrument with active playback and non-empty `enabled_tracks`, ticked on the 10-tick cadence) and server-observed free-play (`NoteBroadcastRequest` observed by optional `runicclasses.instruments.mixins.json`, rejecting invalid tone/velocity or unheld instruments).
- **Effective Instruments 1.6.0**: Enforces broken-instrument gating across Genshin, Immersive Melodies sheet playback, and Immersive Melodies free-play; routes IM free-play notes through EI's note service for durability wear without double-charging Genshin notes; and activates EI's mobile aura state during valid IM sheet or free-play performances.
- **Vanilla Goat Horn**: Genuine use start (`LivingEntityUseItemEvent.Start` on `InstrumentItem`) drives the same Bard performance state; merely holding an instrument does not.
- **Bard starter instrument chain & diagnostics**: `starter_loadouts/bard.json` prefers `immersive_melodies:lute`, falls back to `genshinstrument:windsong_lyre`, and ends with a Ponder `minecraft:goat_horn`. `/runicclasses equipment explain bard` reports the loaded instrument mods.
- **Bard tooltips**: Updated Battle Hymn, Crescendo, and Opening Verse descriptions to reflect instrument performance triggers.
- **Runic Skills compatibility**: Runic Skills 2.4.2 already leaves `immersive_melodies` and `genshinstrument` instruments ungated for `USE` under default configuration while respecting explicit pack locks, so no Runic Skills 2.4.3 update is required.

## [0.1.2] - 2026-11-29 - Class starter kits

- Five caster kits gain starting spells. With Ars Nouveau, Clerics can light a path, Druids can harvest crops, Sorcerers can fire Arcane Bolt and Warlocks can snare a target. Wizards prefer an Iron’s copper spellbook with level-one Magic Missile and can fall back to an Ars novice book with Projectile + Break. If Ars is absent, the other four caster kits can supply a level-one Iron’s scroll for healing, control or damage.
- Runecraft RPG’s KubeJS bag generator now keeps the pack’s survival supplies and invokes the matching class equipment entry once in each of its fourteen tables. Previously its higher-priority tables supplied static weapons and skipped the entire outfit. Distribute the regenerated pack overrides alongside the mod update.
- Runic Classes now requires Runic Skills 2.4.2, the correctly packaged release of the equipment-lock implementation used by these kits.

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
