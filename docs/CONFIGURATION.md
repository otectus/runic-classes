# Configuration

Runic Classes uses **two** Forge TOML config files—a server-authoritative `SERVER` file for gameplay behavior switches, and a small `COMMON` file for logging verbosity. It has **no client config file**.

---

## Config Files & Reload Behavior

| Config File | Type | Location | Synced to Clients? | Reload Timing |
| :--- | :--- | :--- | :---: | :--- |
| `runicclasses-server.toml` | `ModConfig.Type.SERVER` | `<world>/serverconfig/runicclasses-server.toml` | **Yes** (Forge syncs `SERVER` configs on join and reload) | Live via Forge config file watcher (or world restart) |
| `runicclasses-common.toml` | `ModConfig.Type.COMMON` | `config/runicclasses-common.toml` | No (each side reads its own logging setting) | Live via Forge config file watcher (or restart) |

> [!TIP]
> **Pack defaults (`defaultconfigs/`):** Because `runicclasses-server.toml` lives inside each save's `serverconfig/` folder, modpack authors should place a pre-configured copy at **`defaultconfigs/runicclasses-server.toml`** in the pack directory so every newly created world inherits those server defaults automatically.

> [!NOTE]
> **Where balance numbers live:** The TOML config holds behavior switches only. Per-class starting levels, cap bonuses, Perk unlock levels, and Perk magnitudes live in datapack files (`data/runicclasses/classes/<class>.json`), and Class Power unlock levels, internal cooldowns, and magnitudes use Runic Skills' Power overrides (`data/runicclasses/powers/<power>.json`). See [Pack Authors](PACK_AUTHORS.md).

---

## Server Config (`runicclasses-server.toml`)

### `[repick]`

Controls player-driven class changes using the **Class Orb** (`runicclasses:class_orb`). Operators can always force a re-pick with `/runicclasses choose`.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `allowRepick` | `boolean` (`true` / `false`) | `true` | Enables or disables right-clicking a **Class Orb** to re-open the class screen. When `false`, displays *"Changing class is disabled on this server."* |
| `repickCooldownTicks` | `int` (`0` – `12096000`) | `0` | Game ticks a player must wait between Class Orb uses (`0` = no wait; `12096000` = 7 real-world days at 20 TPS). Refusals report remaining time rounded up to whole seconds. |

### `[starterBag]`

Controls starter provisions/supplies and how **Classless** interacts with the one-time starter grant.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `enabled` | `boolean` (`true` / `false`) | `true` | Master switch for starter supplies and optional extras (food, tools, spell focus, instruments). Essential starter gear is controlled separately by `starterEquipment.enabled`. |
| `classlessGetsUniversalBag` | `boolean` (`true` / `false`) | `true` | `true`: First confirming **Classless** grants the Wayfarer kit and consumes the one-time grant so switching to a class later awards no second kit.<br>`false`: Confirming **Classless** grants nothing and preserves the one-time grant for the player's first playable class. |

### `[starterEquipment]`

Controls direct delivery of essential starter weapons and armor sets, overflow policy, operator recovery, and optional legacy candidates.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `enabled` | `boolean` (`true` / `false`) | `true` | Master switch for direct delivery of each class's unique starter weapon and 4-piece armor set. Setting `false` skips new essentials for newly confirmed players while preserving pending receipts. |
| `autoEquipEmpty` | `boolean` (`true` / `false`) | `true` | `true`: auto-equip starter armor into empty legal armor slots and place the weapon in an empty hotbar slot without switching selection. `false`: insert into main inventory first. |
| `overflow` | `SAFE_DROP` / `HOLD` | `SAFE_DROP` | `SAFE_DROP`: drop overflow on a verified safe loaded floor (owner-targeted, finite lifespan; falls back to `HOLD` on hazards). `HOLD`: store overflow in pending mailbox for `/runicclasses equipment claim`. |
| `policy` | `ONCE` / `ADMIN_RECOVERY` | `ONCE` | `ONCE`: one starter entitlement per player UUID per save. `ADMIN_RECOVERY`: also allows one audited level-3 operator slot recovery per UUID. |
| `deliveryMode` | `NATIVE` / `LEGACY` | `NATIVE` | `NATIVE`: deliver Runic Classes' unique 5-piece starter sets directly. `LEGACY`: explicit operator opt-in for schema-1 Epic Knights candidates delivered directly. |
| `includeLegacyShield` | `boolean` (`true` / `false`) | `false` | Optional: permit one verified legacy shield for Fighter/Paladin via the extras route when installed and weapon handedness allows. |
| `useAddon` | `boolean` (`true` / `false`) | `true` | Allows legacy/optional starter loadouts to select `magistuarmoryaddon` candidates. |
| `useJapaneseArmory` | `boolean` (`true` / `false`) | `true` | Allows legacy/optional starter loadouts to select `epic_knights__japanese_armory` candidates. |

### `[progression]`

Controls how Runic Classes interacts with Runic Skills' global level cap, earned-level budgets (`SkillCapHooks`), and optional survival tuning.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `classFreeLevelsExtendGlobalCap` | `boolean` (`true` / `false`) | `true` | `true`: Adds the player's actual granted free levels (`grantPrimary + grantSecondary`, up to `14` under defaults) to their global skill level budget.<br>`false`: Leaves the global budget unchanged. |
| `classFreeLevelsCountAsEarned` | `boolean` (`true` / `false`) | `false` | `false`: Subtracts granted free class levels from Runic Skills' `earnedLevelAdjust` hook so starting at level `8` does **not** accelerate Power Point budgets or `perksPerGlobalLevel` caps.<br>`true`: Counts free starting class levels toward earned global levels. |
| `survivalBalanceProfile` | `boolean` (`true` / `false`) | `false` | Optional experimental survival tuning (off by default): caps Warlock Crown healing at 9 HP per cast. |

---

## Common Config (`runicclasses-common.toml`)

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `debugLogging` | `boolean` (`true` / `false`) | `false` | When `true`, logs every class grant, class removal (`undo`), and legacy starter-bag skip at `INFO` level instead of `DEBUG`. |
