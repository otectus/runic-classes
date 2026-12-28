# Commands

Runic Classes registers all commands under the single root literal **`/runicclasses`** (`ClassIds.MOD_ID`). Player self-service commands (`info`, `select`, `progress`, self `equipment preview`, `equipment claim`) require permission level `0`; standard administrative, inspection, and validation commands require **operator permission level `2`**; and audited starter-equipment conversion and recovery commands require **senior operator permission level `3`**.

---

## Command Summary

| Command | Permission | Purpose |
| :--- | :---: | :--- |
| `/runicclasses info [player]` | `0` self / `2` target | Shows selected origin/class, applied grants, cap bonus, first class, and starter grant journal status (level `3` also shows `recoveryToken`) |
| `/runicclasses select` | `0` self | Opens the native Forge class chooser for unchosen players when Origins is absent |
| `/runicclasses progress` | `0` self | Opens the native class progression screen (or prints a live Runic Skills gate summary when Runic Skills is installed) |
| `/runicclasses choose [player]` | `2` | Clears/reopens **Choose your Class** without a Class Orb (works in both Origins and standalone Native mode) |
| `/runicclasses set <player> <class>` | `2` | Directly assigns `<class>` (or `classless`) and reconciles grants immediately |
| `/runicclasses reset <player>` | `2` | Clears `<player>`'s class selection, removes applied grants, and prompts the class screen |
| `/runicclasses bag give <player> [class] [force]` | `2` | Grants an owed/chosen/named starter **supplies & extras** kit (`force` gives extra supplies only; never delivers essential 5-piece gear) |
| `/runicclasses equipment preview <class> [player]` | `0` self / `2` target | Previews resolved starter gear and fixed supplies without granting or consuming anything |
| `/runicclasses equipment claim` | `0` self | Claims any pending essential starter gear held in the player's overflow mailbox |
| `/runicclasses equipment explain <class> <player>` | `2` | Prints detailed pack sources, active switches, mod checks, and candidate skip reasons |
| `/runicclasses equipment validate` | `2` | Validates all 14 starter loadouts, installed items, and bag loot-table routes |
| `/runicclasses equipment verify [player]` | `2` | Audits all 70 native starter items + arrows at Level 1 against equipment gates and recipe/salvage economy |
| `/runicclasses equipment convert <player> <class>` | `3` | Explicit one-time conversion of one unopened legacy kit bag into direct native starter gear |
| `/runicclasses equipment recover <player> <sequence> <token> <slots> <reason>` | `3` | Audited single-use slot reissue (requires `starterEquipment.policy = ADMIN_RECOVERY`) |
| `/runicclasses validate` | `2` | Validates class definitions, Origins layer entries (when installed), loadouts, and bag routes |
| `/runicclasses diagnostics` | `2` | Prints loaded class/Perk/Power counts, active host backends and diagnostics, loadout health, and kit session counters |

*(Tab-completion for `<class>` suggests all loaded class paths from `ClassDataManager`, such as `fighter`, `wizard`, or `classless`, and also accepts full `runicclasses:<class>` IDs.)*

---

## Detailed Command Reference

### `/runicclasses info [player]`

- **Permission:** Level `0` when targeting yourself (`/runicclasses info`); Level `2` when passing `<player>`. Level `3` operators also see the player's `recoveryToken=<6-hex>` for audited recovery.
- **Output:**
  - Selection kind (`class`, `classless`, `empty`, `unknown`, or `no_container`) and selected origin/class ID.
  - Applied class grants (`appliedPrimary +grantPrimary`, `appliedSecondary +grantSecondary`, `caps +appliedCapBonus`), or `Applied class: none`.
  - Supplies status (`granted (<starterBagClass>)`, `owed: the <pendingBagClass> kit (last attempt: <problem>)`, or `not granted yet`) alongside `first class <id>`.
  - Starter grant journal line: `Starter grant: gear=<status> (mask=0x<hex>, pending=<count>), supplies=<status>, seq=<sequence>` (plus `, recoveryToken=<6-hex>` at level `3`).

### `/runicclasses select`

- **Permission:** Level `0` (self-only).
- **Behavior:** Opens the standalone Forge `NativeClassScreen` chooser if and only if **Origins is absent** and the player has not yet confirmed a class (`selectedId` is empty). Fails cleanly if Origins owns selection or if the player has already chosen a class (use a **Class Orb** to switch).

### `/runicclasses progress`

- **Permission:** Level `0` (self-only).
- **Behavior:**
  - **Without Runic Skills (standalone Forge):** Sends `S2CNativeView` (`OPEN_PROGRESS`) to open `NativeProgressScreen`, where the player can spend `2` vanilla XP levels per promotion (with Bard/Wizard discount credit), toggle unlocked Perks, and equip/unequip Mark (`13`), Seal (`21`), and Crown (`29`) Powers.
  - **With Runic Skills installed:** Prints a chat summary of the player's primary Aptitude level vs cap, next locked class Perk, and per-Power eligibility/cooldown state (`equipped`, `cooling`, `eligible`, `locked:...`, or `inactive:...`).

### `/runicclasses choose [player]`

- **Permission:** Level `2`.
- **Arguments:** Optional `<player>` (defaults to the executing player).
- **Behavior:** Runs `RepickService.repick(player, false)`, bypassing `allowRepick`, `repickCooldownTicks`, and the incomplete-layers check. In Origins mode, clears the class layer (`origins:empty`), syncs Origins, and opens **Choose your Class**. In standalone Native mode, opens `NativeClassScreen` in `ADMIN_CHOOSE` mode without consuming a Class Orb.

### `/runicclasses set <player> <class>`

- **Permission:** Level `2`.
- **Arguments:**
  - `<player>`: Online server player.
  - `<class>`: Short path (`barbarian`, `fighter`, ..., `classless`) or full `ResourceLocation` (`runicclasses:fighter`). Must exist in `ClassDataManager` (and in the `runicclasses:class` Origins layer when Origins is installed).
- **Behavior:** Assigns the class through the active `SelectionHost` (`OriginsSelectionHost` or `NativeSelectionHost`), triggers `ClassReconciler.reconcile(player)` immediately (applying grants, starting Perks, and any eligible first-time starter kit), and synchronizes state to the client.

### `/runicclasses reset <player>`

- **Permission:** Level `2`.
- **Arguments:** `<player>`.
- **Behavior:** Calls `RepickService.clear(player, true)`, clearing the player's class selection, immediately undoing applied class stats, Perks, and equipped Powers (while preserving live cooldown debts), and prompting the class selection screen. Keeps `firstClass`, `starterBagGranted`, `grantSequence`, and `lastRepickGameTime` intact.

### `/runicclasses bag give <player> [class] [force]`

- **Permission:** Level `2`.
- **Arguments:**
  - `<player>`: Target online player (must be alive—refuses dead players because inventory cannot transfer across death).
  - `[class]`: Optional class ID/path. If omitted, uses the player's `pendingBagClass` (if owed), or else their currently selected class.
  - `[force]`: Optional literal `force` (requires `[class]` to be specified).
- **Behavior:**
  - Delivers the **supplies and optional extras** loot table (`runicclasses:bags/<class>`) via `StarterBagService.deliver` after structural `SupplyPlan.validate` verification—never delivers the core 5-piece essential starter gear (which is owned by `StarterGrantService`, `equipment convert`, and `equipment recover`).
  - Without `force`: Refuses if `starterBagGranted` is already `true`. On delivery, marks `starterBagGranted = true`, clears `pendingBagClass` and cached delivery failures, and syncs state.
  - With `force`: Hands out extra supplies (Treasure Bag if usable, else loose items) even if the player already received a kit or was marked `legacy`, **without modifying** `starterBagGranted` or `starterBagClass`.
  - Reports whether delivery used a Treasure Bag or loose items (printing a yellow warning explaining why a Treasure Bag wasn't used if Treasure Bags is installed).

### `/runicclasses equipment preview <class> [player]`

- **Permission:** Level `0` for yourself (`/runicclasses equipment preview <class>`); Level `2` when specifying another `[player]` (checked at execution time).
- **Behavior:** Dry-runs `LoadoutResolver.resolve` for `<class>` against the target player's current equipment gates and server config switches (`deliveryMode`, `includeLegacyShield`, `useAddon`, `useJapaneseArmory`). Lists every resolved item stack and count, `bare hands` outcomes, unresolved slots, and either the fixed supplies from the bag loot table or a notice if a datapack overrides the table with random/variable pools. Grants nothing and uses no one-time kit flag.

### `/runicclasses equipment claim`

- **Permission:** Level `0` (self-only).
- **Behavior:** Invokes `StarterGrantService.claimPending` for the executing player to withdraw any pending essential starter gear held in `ClassState.remaining` (when `starterEquipment.overflow = HOLD`, or when `SAFE_DROP` fell back to escrow due to a hazardous/unloaded floor or cancelled drop). Inserts into empty armor slots/hotbar/main inventory without dropping items on the floor, updates the overworld `runicclasses_grants` journal, and reports how many items were claimed and how many remain pending.

### `/runicclasses equipment explain <class> <player>`

- **Permission:** Level `2`.
- **Behavior:** Prints a full diagnostic trace for pack debugging:
  - Loadout revision and winning datapack source for `starter_loadouts/<class>.json`, plus class-data revision.
  - Active `starterEquipment.useAddon` and `starterEquipment.useJapaneseArmory` settings.
  - Installed versions (or `absent`) of `magistuarmory`, `magistuarmoryaddon`, `epic_knights__japanese_armory`, `irons_spellbooks`, `ars_nouveau`, and `treasurebags` (plus `genshinstrument`, `immersive_melodies`, and `effectiveinstruments` when explaining `bard`).
  - Bag loot-table winning pack, Minecraft loot acceptance, `runicclasses:class_equipment` reachability, Treasure Bags type source, and whether supplies deliver as a bag or loose items (and why).
  - Every slot's role, required flag, checked `GateAction` list, and per-candidate trace (`+` selected / `-` skipped with exact reason, including Runic Skills lock requirements).

### `/runicclasses equipment validate`

- **Permission:** Level `2`.
- **Behavior:** Audits all 14 starter loadouts (`LoadoutValidator.validate`) and reports:
  - `malformed`: Schema/parser errors from the last loadout reload (and whether reload was rejected).
  - `unavailable`: Candidates whose mod *is* loaded on the server, yet the item is unregistered, fails native spell-focus initialization, or fails slot fit checks.
  - `bag route`: Loot tables missing/rejected, missing `runicclasses:class_equipment`, or Treasure Bags types pointing at the wrong table.
  - Count of candidates belonging to absent optional mods (normal).

### `/runicclasses equipment verify [player]`

- **Permission:** Level `2`.
- **Arguments:** Optional `[player]` (defaults to a synthetic Level-1 baseline audit).
- **Behavior:** Runs `StarterGateAudit.run` across all **70 unique native starter gear items** plus `minecraft:arrow`:
  - Verifies every starter weapon for `TAKE`, `USE`, `ATTACK` and every starter armor piece for `TAKE`, `USE`, `EQUIP` (plus arrows for `TAKE`, `USE`) at Level 1 (and against `[player]` if supplied).
  - Scans every resolved recipe in `RecipeManager` to confirm zero crafting, smelting, blasting, or salvage recipes consume or produce any starter gear item or class emblem.
  - Reports red `GATE:` failures and yellow `ECONOMY:` failures, or a green pass line when clean.

### `/runicclasses equipment convert <player> <class>`

- **Permission:** Level `3`.
- **Arguments:** `<player>` (online player holding a `LEGACY` receipt) and `<class>` (slug or full `runicclasses:<class>` ID).
- **Behavior:** Runs `GrantMigration.convertLegacyBag`—an explicit, **one-time per UUID** conversion of one physical unopened legacy Treasure Bags kit bag (`treasurebags:treasure_bag` of type `runicclasses:<class>_kit`) in the player's main inventory into direct 5-piece native starter equipment (plus Ranger arrows), with **no second provisions payout**. Preflights `EssentialPlan`, checkpoints `runicclasses_grants`, removes the physical bag, and delivers the gear. Refused if the player is not `LEGACY`, already converted, has a mismatched legacy class receipt, or lacks the unopened bag.

### `/runicclasses equipment recover <player> <sequence> <token> <slots> <reason>`

- **Permission:** Level `3`. Requires `starterEquipment.policy = ADMIN_RECOVERY` in `runicclasses-server.toml`.
- **Arguments:**
  - `<player>`: Online living non-spectator player with an existing `runicclasses_grants` journal entry.
  - `<sequence>`: Exact current journal `seq` (compare-and-swap guard, visible via `/runicclasses info <player>`).
  - `<token>`: 6-hex confirmation token shown to level `3` operators in `/runicclasses info <player>`.
  - `<slots>`: Comma-separated subset of `weapon`, `head`, `chest`, `legs`, `feet`, `ammo` (aliases `primary`, `helmet`, `chestplate`, `leggings`, `boots`, `ammunition` also accepted).
  - `<reason>`: Free-text audit reason logged at `WARN` level and recorded in `runicclasses_grants`.
- **Behavior:** Permits **at most one audited slot reissue per player UUID** after the original grant, locked to the player's original `frozenClass`, never granting supplies.

### `/runicclasses validate`

- **Permission:** Level `2`.
- **Behavior:** Combines `ClassDataManager.lastProblems()`, `ClassDefinitionValidator.validateOrigins(...)` (checking Origins registry and `runicclasses:class` membership when Origins is installed), and `LoadoutValidator.validate(...)`. Color-codes `ERROR` lines in red and `WARNING` lines in yellow.

### `/runicclasses diagnostics`

- **Permission:** Level `2`.
- **Behavior:** Outputs four summary lines (plus any yellow host-degradation warnings):
  1. Loaded class definitions, registered Perks (`78`), registered Powers (`39`), online class members, and cached memo + combat-memory entries.
  2. Active host backends: `Hosts: selection=<origins|native|origins(degraded)>, progression=<runicskills|native|runicskills(degraded)>, gate=<runicskills|native|DEGRADED(fail-closed)>, irons=<status>, durations=<status>` (followed by any `Host diagnostic:` lines if an installed host failed to link).
  3. Starter loadouts loaded, current revision, malformed errors, unavailable candidates, and broken bag routes.
  4. Session counters since server startup: starter kits delivered, failed delivery attempts, and online players currently owed a kit.
