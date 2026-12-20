# Commands

Runic Classes registers all commands under the single root literal **`/runicclasses`** (`ClassIds.MOD_ID`). Player self-inspection (`info` and self `equipment preview`) works at permission level `0`; all administrative, state-changing, validation, and other-player inspection commands require **operator permission level `2`**.

---

## Command Summary

| Command | Permission | Purpose |
| :--- | :---: | :--- |
| `/runicclasses info [player]` | `0` self / `2` target | Shows selected origin/class, applied grants, cap bonus, first class, and starter grant journal status |
| `/runicclasses select` | `0` self | Opens the native Forge class chooser for unchosen players when Origins is absent |
| `/runicclasses progress` | `0` self | Opens the native class progression screen (or prints live Runic Skills gate summary) |
| `/runicclasses choose [player]` | `2` | Clears a player's class layer and opens **Choose your Class** without a Class Orb |
| `/runicclasses set <player> <class>` | `2` | Directly assigns `<class>` (or `classless`) and reconciles grants immediately |
| `/runicclasses reset <player>` | `2` | Clears `<player>`'s class layer, removes applied grants, and prompts the class screen |
| `/runicclasses bag give <player> [class] [force]` | `2` | Grants an owed/chosen/named starter **supplies** kit (`force` gives extra supplies only; never grants essentials) |
| `/runicclasses equipment preview <class> [player]` | `0` self / `2` target | Previews resolved starter gear and fixed supplies without granting or consuming anything |
| `/runicclasses equipment claim` | `0` self | Claims any pending essential starter gear held in the player's overflow mailbox |
| `/runicclasses equipment explain <class> <player>` | `2` | Prints detailed pack sources, active switches, mod checks, and candidate skip reasons |
| `/runicclasses equipment validate` | `2` | Validates all 14 starter loadouts, installed items, and bag loot-table routes |
| `/runicclasses equipment verify [player]` | `2` | Audits all 70 native starter items at Level 1 against equipment gates and recipe/salvage economy |
| `/runicclasses equipment convert <player> <class>` | `3` | Explicit one-time conversion of one unopened legacy kit bag into direct native starter gear |
| `/runicclasses equipment recover <player> <seq> <token> <slots> <reason>` | `3` | Audited single-use slot reissue (requires `starterEquipment.policy = ADMIN_RECOVERY`) |
| `/runicclasses validate` | `2` | Validates class definitions, Origins layer entries, loadouts, and bag routes |
| `/runicclasses diagnostics` | `2` | Prints loaded class/Perk/Power counts, active host backends, online members, cache size, and kit statistics |

*(Tab-completion for `<class>` suggests all loaded class paths from `ClassDataManager`, such as `fighter`, `wizard`, or `classless`, and also accepts full `runicclasses:<class>` IDs.)*

---

## Detailed Command Reference

### `/runicclasses info [player]`

- **Permission:** Level `0` when targeting yourself (`/runicclasses info`); Level `2` when passing `<player>`.
- **Output:**
  - Selection kind (`class`, `classless`, `empty`, `unknown`, or `no_container`) and selected Origins ID.
  - Applied class grants (`appliedPrimary +grantPrimary`, `appliedSecondary +grantSecondary`, `caps +appliedCapBonus`), or `Applied class: none`.
  - Starter kit status:
    - `granted (<starterBagClass>)` (for example `runicclasses:fighter` or `legacy`),
    - `owed: the <pendingBagClass> kit (last attempt: <problem>)`, or
    - `not granted yet`, alongside `first class <id>`.

### `/runicclasses choose [player]`

- **Permission:** Level `2`.
- **Arguments:** Optional `<player>` (defaults to the executing player).
- **Behavior:** Runs `RepickService.repick(player, false)`, bypassing `allowRepick`, `repickCooldownTicks`, and the incomplete-layers check. Clears current class grants (`origins:empty`), synchronizes Origins, opens **Choose your Class**, and leaves the player Classless until they confirm.

### `/runicclasses set <player> <class>`

- **Permission:** Level `2`.
- **Arguments:**
  - `<player>`: Online server player.
  - `<class>`: Short path (`barbarian`, `fighter`, ..., `classless`) or full `ResourceLocation` (`runicclasses:fighter`). Must exist in both `ClassDataManager` and the `runicclasses:class` Origins layer.
- **Behavior:** Writes the origin onto `runicclasses:class`, calls `onChosen`, synchronizes Origins, and triggers `ClassReconciler.reconcile(player)` immediately (applying grants, starting Perks, and any eligible first-time starter kit).

### `/runicclasses reset <player>`

- **Permission:** Level `2`.
- **Arguments:** `<player>`.
- **Behavior:** Calls `RepickService.clear(player, true)`, setting `runicclasses:class` to `origins:empty`, opening the class selection prompt, and immediately undoing the player's applied class stats, Perks, and Powers. Keeps `firstClass`, `starterBagGranted`, and `lastRepickGameTime` intact.

### `/runicclasses bag give <player> [class] [force]`

- **Permission:** Level `2`.
- **Arguments:**
  - `<player>`: Target online player (must be alive—refuses dead players because inventory cannot transfer across death).
  - `[class]`: Optional class ID/path. If omitted, uses the player's `pendingBagClass` (if owed), or else their currently selected class.
  - `[force]`: Optional literal `force` (requires `[class]` to be specified).
- **Behavior:**
  - Without `force`: Refuses if `starterBagGranted` is already `true`. Otherwise delivers via `StarterBagService.deliver` (Treasure Bags bag if usable, else loose items), marks `starterBagGranted = true`, clears `pendingBagClass` and cached delivery failures, and syncs state.
  - With `force`: Hands out an extra kit (Treasure Bag or loose items) even if the player already received a kit or was marked `legacy`, **without modifying** `starterBagGranted` or `starterBagClass`.
  - Logs whether the kit was delivered as a Treasure Bag or loose items (and prints any yellow warning explaining why a Treasure Bag wasn't used, such as a disabled group or mismatched loot table).

### `/runicclasses equipment preview <class> [player]`

- **Permission:** Level `0` for yourself (`/runicclasses equipment preview <class>`); Level `2` when specifying another `[player]`.
- **Behavior:** Dry-runs `LoadoutResolver.resolve` for `<class>` against the target player's current Runic Skills levels and server config switches. Lists every resolved item stack and count, `bare hands` outcomes, unresolved slots, and either the fixed supplies from the bag loot table or a notice if a datapack overrides the table with random/variable pools. Grants nothing and uses no one-time kit flag.

### `/runicclasses equipment explain <class> <player>`

- **Permission:** Level `2`.
- **Behavior:** Prints a full diagnostic trace for pack debugging:
  - Loadout revision and winning datapack source for `starter_loadouts/<class>.json`, plus class-data revision.
  - Active `starterEquipment.useAddon` and `starterEquipment.useJapaneseArmory` settings.
  - Installed versions (or `absent`) of `magistuarmory`, `magistuarmoryaddon`, `epic_knights__japanese_armory`, `irons_spellbooks`, `ars_nouveau`, and `treasurebags` (plus `genshinstrument`, `immersive_melodies`, and `effectiveinstruments` when explaining `bard`).
  - Bag loot-table winning pack, Minecraft loot acceptance, `runicclasses:class_equipment` reachability, Treasure Bags type source, and whether delivery uses a bag or loose items (and why).
  - Every slot's role, required flag, checked `LockAction` list, and per-candidate trace (`+` selected / `-` skipped with exact reason, including Runic Skills lock requirements).

### `/runicclasses equipment validate`

- **Permission:** Level `2`.
- **Behavior:** Audits all 14 starter loadouts (`LoadoutValidator.validate`) and reports:
  - `malformed`: Schema/parser errors from the last loadout reload (and whether reload was rejected).
  - `unavailable`: Candidates whose mod *is* loaded on the server, yet the item is unregistered, fails native spell-focus initialization, or fails slot fit checks.
  - `bag route`: Loot tables missing/rejected, missing `runicclasses:class_equipment`, or Treasure Bags types pointing at the wrong table.
  - Count of candidates belonging to absent optional mods (normal).

### `/runicclasses validate`

- **Permission:** Level `2`.
- **Behavior:** Combines `ClassDataManager.lastProblems()`, `ClassDefinitionValidator.validateOrigins(...)` (checking Origins registry and `runicclasses:class` membership), and `LoadoutValidator.validate(...)`. Color-codes `ERROR` lines in red and `WARNING` lines in yellow.

### `/runicclasses diagnostics`

- **Permission:** Level `2`.
- **Behavior:** Outputs three summary lines:
  1. Loaded class definitions, registered Perks (`78`), registered Powers (`39`), online class members, and cached memo + combat-memory entries.
  2. Starter loadouts loaded, current revision, malformed errors, unavailable candidates, and broken bag routes.
  3. Session counters since server startup: starter kits delivered, failed delivery attempts, and online players currently owed a kit.
