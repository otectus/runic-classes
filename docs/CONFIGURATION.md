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

Controls how **Classless** interacts with the one-time starter kit grant.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `classlessGetsUniversalBag` | `boolean` (`true` / `false`) | `true` | `true`: First confirming **Classless** awards `runicclasses:bags/classless` (**Wayfarer's Knapsack**) and consumes the one-time grant so switching to a class later awards no second kit.<br>`false`: Confirming **Classless** awards no starter kit and keeps the one-time grant pending until the player selects one of the 13 classes. |

### `[starterEquipment]`

Controls whether default starter loadouts include candidates from optional Epic Knights extensions. Both settings affect **future** kit resolutions and unopened Treasure Bags only—owned items, crafting recipes, and the extension mods themselves are untouched.

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `useAddon` | `boolean` (`true` / `false`) | `true` | Allows starter loadouts to select `magistuarmoryaddon` candidates (straw hats, fancy hats, tunics, chained gambeson, puff-and-slash). `false` skips directly to the next candidate. |
| `useJapaneseArmory` | `boolean` (`true` / `false`) | `true` | Allows starter loadouts to select `epic_knights__japanese_armory` candidates (tonfa, kimono, kunai, kama). `false` skips them; a Monk who already owns a tonfa keeps full Monk synergy via `#runicclasses:monk_weapons`. |

### `[progression]`

Controls how Runic Classes interacts with Runic Skills' global level cap and earned-level budgets (`SkillCapHooks`).

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `classFreeLevelsExtendGlobalCap` | `boolean` (`true` / `false`) | `true` | `true`: Adds the player's actual granted free levels (`grantPrimary + grantSecondary`, up to `14` under defaults) to their global skill level budget so a class member keeps the same number of purchasable levels as a Classless player.<br>`false`: Leaves the global budget unchanged (free starting levels consume part of the global cap). |
| `classFreeLevelsCountAsEarned` | `boolean` (`true` / `false`) | `false` | `false`: Subtracts granted free class levels from Runic Skills' `earnedLevelAdjust` hook so starting at level `8` does **not** accelerate Power Point budgets or `perksPerGlobalLevel` caps.<br>`true`: Counts free starting class levels toward earned global levels. |

---

## Common Config (`runicclasses-common.toml`)

| Key | Type & Range | Default | Effect |
| :--- | :--- | :---: | :--- |
| `debugLogging` | `boolean` (`true` / `false`) | `false` | When `true`, logs every class grant, class removal (`undo`), and legacy starter-bag skip at `INFO` level instead of `DEBUG`. |
