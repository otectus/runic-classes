# Starter equipment

> For a player-oriented overview of starter kits and gear synergies, see [Starter Kits & Equipment](STARTER_KITS.md).
> For existing-world migration, grant journal recovery, and legacy bag conversion, see [Starter Migration & Recovery Guide](starter-migration.md).
> For inline JSON schemas and datapack examples, see [Pack Authors](PACK_AUTHORS.md).

Since `0.2.0` (with all 236 textures and 28 worn armor layers redesigned in `0.2.1` while keeping all item IDs and material names unchanged), every playable class and Classless owns its own **unique native early-game weapon and coordinated four-piece wearable armor set** (`70` registered items + `14` bespoke class emblems), with zero required dependency on Epic Knights. Optional mods (Epic Knights, Addon, Japanese Armory, Iron's Spells, Ars Nouveau, Immersive Melodies, Genshin Instruments, Effective Instruments, Treasure Bags, Better Combat) integrate cleanly when installed. The per-class stats and loadouts are documented in [`classes.md`](classes.md#starter-equipment).

## One Equipment Route (`StarterPolicy` & `StarterGrantService`)

Starter delivery is split cleanly into two server-authoritative tracks backed by the overworld `runicclasses_grants` journal:

1. **Essential starter gear (direct delivery only)**:
   - Each class's weapon + four armor pieces (plus `16` ordinary arrows for Ranger) are delivered directly by `StarterGrantService` on first eligible confirmation — never via opening a bag.
   - `StarterPolicy` normalizes raw datapack `starter_loadouts/<class>.json` snapshots in `NATIVE` mode so pack overrides (such as Runecraft Core's Druid/Artificer flint tool overlays) keep their custom tools and optional focuses while still delivering and previewing the unique native 5-piece outfits.
   - Setting `starterEquipment.deliveryMode = LEGACY` explicitly opts into the preserved schema-1 Epic Knights armory candidates (`LegacyStarterCatalog`), still delivered directly.
2. **Supplies & optional extras (`runicclasses:bags/<class>` + `runicclasses:class_equipment`)**:
   - The gift loot table `runicclasses:bags/<class>` carries survival supplies and one fixed `runicclasses:class_equipment` pool.
   - `ClassEquipmentLootEntry` emits **only eligible optional extras** (gathering tools, spell focuses, potions, musical instruments, and optional verified legacy shields when `includeLegacyShield = true`) and **never emits** any of the core 5 pieces or Ranger arrows.
   - `SupplyPlan` structurally validates the winning loot table before issuing a Treasure Bag or loose roll, rejecting tables with duplicate `class_equipment` entries or direct `minecraft:item` injection of native starter gear or emblems.

## Delivery, Overflow & Level-1 Eligibility

- **Auto-equip**: When `starterEquipment.autoEquipEmpty = true`, armor equips into empty legal armor slots and the primary weapon goes into the first empty hotbar slot (`0..8`) without changing hotbar selection. Occupied/cursed slots and offhand/Curios are never overwritten.
- **Overflow (`starterEquipment.overflow`)**:
  - `SAFE_DROP` (default) verifies a safe loaded floor (above void; free of fire, soul fire, lava, campfires, magma blocks, cactus, portals, sweet berry bushes, wither roses, and solid obstructions) and spawns owner-targeted drops with zero pickup delay and standard finite lifespan (**`6000` ticks / 5 minutes**, never unlimited).
  - Unsafe floors, cancelled drops, or `HOLD` retain the remainder in `ClassState.remaining` (`PARTIAL`) for `/runicclasses equipment claim` (and automatic retry on next login/reconciliation when space opens).
- **Zero-lock at Level 1 (`NATIVE` mode)**: All `70` native gear IDs are listed literally in `data/runicskills/tags/items/auto_gate/excluded.json`. `/runicclasses equipment verify [player]` audits all `70` items + `minecraft:arrow` against genuine Level-1 Runic Skills gates and scans every resolved recipe in `RecipeManager` for zero crafting/smelting/salvage loopholes.
- **Better Combat**: All `14` starter weapons ship data-only `data/runicclasses/weapon_attributes/<weapon>.json` files inheriting curated Better Combat parents without referencing any Better Combat Java class.

### Bard performances

The Bard receives one portable instrument via the optional `instrument` slot. With Immersive Melodies installed, it prefers `immersive_melodies:lute`. With Genshin Instruments, the next choice is `genshinstrument:windsong_lyre`. The final fallback is a vanilla `minecraft:goat_horn` with the Ponder call. Runic Skills checks the actual stack in candidate order (`USE` action); under Runic Skills `2.4.2+` defaults these wooden instruments are ungated for a fresh Bard.

Genuine server-validated performances on any supported instrument (Genshin Instruments `5.0` or `5.2+`, Immersive Melodies `0.8.5+`, or a vanilla Goat Horn) drive three Bard abilities through a shared 30-tick performance window:

- **Battle Hymn** stays active on the Bard and nearby allies while performing, just as it does in combat.
- **Crescendo** advances on sustained performance beats (at most once per `20` ticks, so chords and rapid note spam count as one beat per second) and shares the `10`-count party heal with ally hits.
- **Opening Verse** triggers when beginning a performance after `10` seconds out of combat, sharing its internal cooldown with the combat hit opener.

Server-side validation prevents spoofing and broken-item abuse:

- **Vanilla Goat Horn**: only a genuine use start (`LivingEntityUseItemEvent.Start`) counts; holding a horn never does.
- **Genshin Instruments**: only `NoteSoundPlayedEvent` and `HeldNoteSoundPlayedEvent` (`ATTACK` phase) from a server-verified `InstrumentOpenProvider` (`5.0`) or `InstrumentEntityData` (`5.2+`) open session whose held item or nearby block entity (within `8` blocks) matches the note metadata and passes `USE` eligibility count.
- **Immersive Melodies**: sheet playback requires a held instrument with active playback (`playing=true`, `start_time <= now`) and at least one enabled track; free-play notes are observed server-side via the optional `NoteBroadcastRequest` mixin while holding an eligible instrument and passing valid MIDI bounds (`0..127` tone, `1..127` velocity).
- **Effective Instruments `1.6.0+`**: when installed, broken instruments (`EIDurability == 0`) are blocked across Genshin, IM sheet playback, and IM free-play; IM free-play notes also consume durability and activate Effective Instruments' mobile aura state alongside sheet playback, while Genshin notes keep Effective Instruments' own single-charge durability path.

### Starting spells

The Wizard's first choice is Iron's copper spellbook with level-one Magic Missile. A Wizard starts with both Magic and Intelligence at `8` (under Runic Skills) and qualifies for the copper book under the default locks. An Ars Nouveau novice book with **Arcane Excavation** (Projectile + Break) is the fallback.

Four other classes prefer an Ars Nouveau novice book with a spell in its first slot. When the book is unavailable, each can receive a single level-one Iron's scroll:

| Class | Ars spell | First use | Iron's scroll fallback |
| :--- | :--- | :--- | :--- |
| Cleric | Guiding Light · Projectile + Light | Light the path for the party | Heal |
| Druid | Bountiful Touch · Touch + Harvest | Harvest ripe crops | Root |
| Sorcerer | Arcane Bolt · Projectile + Harm | Attack from range | Firebolt |
| Warlock | Patron's Grasp · Projectile + Snare | Hold an enemy in place | Shadow Slash |

The loadout describes an Ars preset using `ars_spell` (a name and ordered glyph recipe), or an Iron's preset using `irons_spells` (spell IDs and levels). The resolver constructs the item before checking the opener's eligibility. If no focus is available, the rest of the kit still rolls.

### Under default Runic Skills locks (`NATIVE` vs `LEGACY`)

- **Default `NATIVE` mode (`deliveryMode = NATIVE`):** All `70` native Runic Classes starter weapons and armor pieces are excluded in `data/runicskills/tags/items/auto_gate/excluded.json` and pass Level-1 checks for every class. Optional extras still evaluate Runic Skills' `canUseItemSilent` per slot action — for example, Runic Skills' curated vanilla list gates drinking a potion at Fortune `4`, so Cleric's optional healing potion is quietly skipped for a fresh Cleric (visible in `equipment explain`).
- **Opt-in `LEGACY` mode (`deliveryMode = LEGACY` with Epic Knights installed):** Runic Skills `2.4.1+` gates Epic Knights-family wood, stone, and cloth gear like its vanilla equivalent (wood and cloth are free; plank-repaired shields and the longbow count as wood). Runic Classes also ships `data/runicclasses/runicskills/gates/starter_stone_weapons.json` (requiring `magistuarmory`) allowing the six legacy starter stone weapons (`stone_lochaberaxe`, `stone_shortsword`, `stone_stylet`, `stone_heavymace`, `stone_guisarme`, `stone_heavywarhammer`) for all actions while keeping wood fallbacks if overridden in config. Other legacy candidates fall back cleanly at fresh levels (e.g., kunai needs Strength `8` / Dexterity `6`; kama needs Strength `4`; Addon chained gambeson needs Endurance `7` and its boots need Endurance `16`).

## Class mechanics and the gear

- **Monk:** `#runicclasses:monk_weapons` (`runicclasses:reed_tonfa` and optional `epic_knights__japanese_armory:wood_tonfa`) counts for Monk techniques when held with an empty off hand and permitted (`ATTACK`): Deflect, Flurry, Opening Palm, and Quivering Strike. Open Hand adds `+3` bare-handed or `+1` (`weapon_damage`) with a Monk weapon, never both. A sword, katana, or shield is never a Monk weapon. Still Water armor (`1/2/2/1`) and legacy Monk cloth both satisfy Flowing Step and Perfect Form light-armor checks.
- **Fighter:** `#runicclasses:drill_weapons` includes `runicclasses:line_sword`, `runicclasses:vow_brand`, `runicclasses:cleft_hatchet`, `#minecraft:swords`, `#minecraft:axes`, spear tags, and optional Epic Knights short swords, Addon arming sword, and Japanese katanas.
- **Artificer:** Spring Trap accepts any `DiggerItem` or `#runicclasses:artificer_tools` (`runicclasses:rivet_mallet` plus optional `wood_heavywarhammer`, `stone_heavywarhammer`, `blacksmith_hammer`), never swords. `#runicclasses:starter_gear` is excluded from Keen Edge, Master Infuser, and standalone Steady Hands bonuses.
- **Fighter and Paladin:** Optional shields (`starterEquipment.includeLegacyShield = true`) use standard Forge `ShieldBlockEvent` blocking for Riposte, Bulwark, Bulwark Call, and Aegis.
- **Ranger:** `runicclasses:hazel_bow` fires standard player-owned arrows with `0.80x` base arrow damage scaling (`StarterBowItem#customArrow`), preserving critical-arrow state for Deadeye, Pin, Second Arrow, and Volley of the Watch.

## Configuration

`runicclasses-server.toml`, `[starterEquipment]`:

| Setting | Valid Values | Default | Meaning |
| :--- | :--- | :---: | :--- |
| `enabled` | `true` / `false` | `true` | Master switch for direct delivery of essential starter weapons and 4-piece armor sets |
| `autoEquipEmpty` | `true` / `false` | `true` | Auto-equip empty legal armor slots and place primary weapon in first empty hotbar slot |
| `overflow` | `SAFE_DROP` / `HOLD` | `SAFE_DROP` | `SAFE_DROP` (safe loaded floor, owner-targeted, 5-min lifespan; unsafe falls back to `HOLD`) or `HOLD` (mailbox for `equipment claim`) |
| `policy` | `ONCE` / `ADMIN_RECOVERY` | `ONCE` | `ONCE` (one grant per UUID) or `ADMIN_RECOVERY` (enables one audited level-3 operator reissue) |
| `deliveryMode` | `NATIVE` / `LEGACY` | `NATIVE` | `NATIVE` (unique 70-item starter sets) or `LEGACY` (explicit opt-in to legacy Epic Knights candidates delivered directly) |
| `includeLegacyShield` | `true` / `false` | `false` | Optional verified legacy wooden shield for Fighter and Paladin via the extras route |
| `useAddon` | `true` / `false` | `true` | Allow legacy/optional `magistuarmoryaddon` candidates |
| `useJapaneseArmory` | `true` / `false` | `true` | Allow legacy/optional `epic_knights__japanese_armory` candidates |

Changes to `useAddon` / `useJapaneseArmory` affect future resolution only; an existing Monk weapon keeps working via `#runicclasses:monk_weapons`.

## Commands

- `/runicclasses equipment preview <class> [player]` (`0` self / `2` target): dry-run preview of resolved starter gear and fixed supplies without granting or consuming anything.
- `/runicclasses equipment claim` (`0` self): withdraws pending essential starter gear held in `ClassState.remaining` into freed inventory/armor slots.
- `/runicclasses equipment explain <class> <player>` (`2`): full candidate trace, pack sources, loadout/class revisions, active switches, installed mod versions, bag-route status, and whether supplies deliver as a bag or loose items.
- `/runicclasses equipment validate` (`2`): audits all 14 loadouts against the registry, separating malformed schemas, unavailable items for loaded mods, absent optional mods, and bag-route problems.
- `/runicclasses equipment verify [player]` (`2`): audits all 70 native starter items + arrows at Level 1 against equipment gates and scans resolved recipes for zero crafting/smelting/salvage loopholes.
- `/runicclasses equipment convert <player> <class>` (`3`): explicit one-time conversion of one unopened legacy kit bag into direct native starter gear (no second provisions payout).
- `/runicclasses equipment recover <player> <sequence> <token> <slots> <reason>` (`3`): audited single-use slot reissue under `starterEquipment.policy = ADMIN_RECOVERY`.

`/runicclasses validate` and `/runicclasses diagnostics` include the same equipment summary, and the server log repeats bag-route and unavailable-item warnings at startup and after `/reload`.

## Data and reloads

`starter_loadouts/<class>.json` (schema version `1`) is strict: unknown fields, a repeated slot id, a count outside `1..256` (or above `1` outside a `utility` slot), a short id without a namespace, `minecraft:air`, SNBT longer than `1024` characters or nested deeper than `8`, an action a role must check but omits, and a bare-hands candidate anywhere but last in Monk's primary are all rejected with the file and field path.

A reload is all or nothing: if any loadout is malformed, the last valid set stays live and every problem is logged. On a server's first load there is no last set, so the defaults bundled in the Runic Classes jar are read from the jar itself and used. A missing loadout file is a warning: that class's bag gives no equipment. Minecraft's own loot-table reload is separate; `equipment validate` reports what Minecraft actually accepted.

## Pack authors: migrating a class bag override

If a datapack replaces `runicclasses:bags/<class>`, Runic Classes does not silently mutate it; `SupplyPlan` structurally validates the winning table before issuing supplies and **rejects** tables containing duplicate `runicclasses:class_equipment` entries or direct `minecraft:item` injection of native starter gear or emblems. To integrate cleanly:

1. Keep your survival supply pools.
2. Remove static weapon, armor, and essential-gear pools (essential gear delivers directly via `StarterGrantService`).
3. Include one pool with the `runicclasses:class_equipment` entry for that table's class so eligible optional extras (tools, spell focuses, instruments, potions, optional shields) resolve from `starter_loadouts/<class>.json`.
4. Keep each Treasure Bags type's `lootTable` pointing at the class's table.
5. Run `/runicclasses equipment validate`, `/runicclasses equipment verify`, and `/runicclasses equipment explain <class> <player>` to verify winning packs and routes.

### Runecraft RPG

Runecraft RPG generates its KubeJS bag overrides alongside `runicclasses:class_equipment` and overlays Druid/Artificer flint tools in `starter_loadouts/`. `StarterPolicy` automatically preserves those pack-authored flint tools while delivering Runic Classes' unique native 5-piece outfits directly. Restart the instance or `/reload` after updating datapacks, and verify with `/runicclasses equipment validate` and `/runicclasses equipment verify`.
