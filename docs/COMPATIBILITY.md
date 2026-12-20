# Compatibility & Mod Integrations

Runic Classes targets **Minecraft 1.20.1 (Forge)** (`mod_id: runicclasses`). All optional mod integrations are isolated behind mod-loaded guards so the mod starts and plays cleanly even when optional companions are absent.

---

## Dependency Matrix

| Mod / Library | Mod ID | Version Range / Tested Baseline | Side | Status | Notes |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **Minecraft** | `minecraft` | `1.20.1` (`[1.20.1,1.21)`) | Both | **Required** | — |
| **Minecraft Forge** | `forge` | `47.4.23` (`[47,)`) | Both | **Required** | Java `17` |
| **Runic Skills** | `runicskills` | `2.4.2+` (`2.4.2` & `2.4.9` tested) | Both | Optional | When present, owns Aptitude floors/caps, Perks, Powers, and equipment gates; standalone native progression runs when absent |
| **Origins (Forge)** | `origins` | `1.10+` (`1.10.0.9-all` tested) | Both | Optional | When present, owns the `runicclasses:class` selection layer; native Forge chooser runs when absent |
| **Epic Knights: Armor and Weapons** | `magistuarmory` | `10.15+` when installed | Both | Optional | Optional legacy armory opt-in (`deliveryMode=LEGACY`) and optional Fighter/Paladin shields (`includeLegacyShield`) |
| **Better Combat** | `bettercombat` | Any (`1.8.6` tested) | Both | Optional | Data-only `weapon_attributes/*.json` for all 14 starter weapons; zero Java class dependency |
| **Runecraft Core** | `runecraftcore` | `0.3.0+` | Both | Optional | All 6+1 binary/reflective callers preserved; `StarterPolicy` normalizes pack overlays cleanly |
| **Runic Races** | `runic_races` | Any (`[0,)`) | Both | Optional | Loads before Class layer (`AFTER` ordering); Heritage & Race layers run first |
| **Epic Knights: Addon** | `magistuarmoryaddon` | `2.6+` when installed | Both | Optional | Preferred outfit candidates (`useAddon = true`); Forge rejects versions below `2.6` if installed |
| **Epic Knights: Japanese Armory** | `epic_knights__japanese_armory` | `1.6.2+` when installed | Both | Optional | Preferred Monk tonfa/kimono, Rogue kunai, and Druid kama (`useJapaneseArmory = true`); rejects `< 1.6.2` if installed |
| **Treasure Bags** (+ **Silent Lib**) | `treasurebags` | Any (`1.9.0` + `silent-lib 8.0.0` tested) | Both | Optional | Wraps starter kits in `treasurebags:treasure_bag` items; direct item grant fallback when absent |
| **Iron's Spells 'n Spellbooks** | `irons_spellbooks` | `3.16.3+` when installed | Both | Optional | Activates full spellcasting Perks/Powers and starter spellbooks/scrolls |
| **Ars Nouveau** | `ars_nouveau` | `4.12.7` tested | Both | Optional | Supplies pre-configured Novice Spell Books for starter caster kits |
| **Genshin Instruments** | `genshinstrument` | `5.0` and `5.2+` tested | Both | Optional | Supplies Bard's Windsong Lyre fallback and played-note Bard performance triggers (`Forge EventBus` on `5.0`, Architectury `Event` callbacks + `InstrumentEntityData` on `5.2+`) |
| **Immersive Melodies** | `immersive_melodies` | `0.8.5` tested | Both | Optional | Supplies Bard's Lute and sheet/free-play Bard performance triggers |
| **Effective Instruments** | `effectiveinstruments` | `1.6.0` tested | Both | Optional | Broken-instrument gating, durability consumption, and mobile aura sync for Bard performances |

---

## Client & Server Sync Behavior

- **Network channel:** `runicclasses:main`, protocol version `"2"`. Both client and server must install the mod (`side="BOTH"` in `mods.toml`).
- **Server-authoritative sync (strict byte/count/rate bounds):**
  - `S2CClassDefinitionsSync` (packet 1): Syncs the server's validated `data/runicclasses/classes/*.json` snapshot, session ID, and revision (<= 256 files, <= 64 KiB/entry, <= 512 KiB total).
  - `S2CClassStateSync` (packet 0): Syncs the player's bounded presentation `ClassState` (<= 32 KiB) with session ID, revision, and selection epoch.
  - `S2CNativeView` (packet 2) & `C2SClassAction` (packet 3, <= 256 bytes, rate-limited 4/s): Drive standalone Forge native class selection and progression with server-issued nonces.
  - `S2CLoadoutPreview` (packet 4): NBT-free bounded starter preview projection (<= 14 classes × 12 slots).
  - `runicclasses-server.toml`: Automatically synced by Forge to connecting clients so `SkillCapHooks` and `RunicSkillsScreen` evaluate matching cap and budget rules on both sides.

---

## Sister-Mod Integrations

### Runic Skills (`runicskills 2.4.2+`)

Runic Classes installs into Runic Skills' addon hooks during mod construction on both sides (`RunicSkillsHooksInstaller`), **chaining** cleanly to any prior handlers installed by other addons:

- **`SkillCapHooks.skillCapBonus`**: Adds `appliedCapBonus` (`+8`) to the player's applied Primary and Secondary Aptitudes.
- **`SkillCapHooks.globalCapBonus` & `earnedLevelAdjust`**: Extends the global budget by granted free levels when `classFreeLevelsExtendGlobalCap` is `true`, and excludes them from earned-level scaling when `classFreeLevelsCountAsEarned` is `false`.
- **`ContentGateHooks.perkAvailable` & `powerAvailable`**: Restricts visibility, toggling, equipping, and proc execution of all `cls_*` Perks and Powers to active members of that class.
- **`ProgressionHooks.levelUpDiscount`**: Applies Bard's **Quick Study** (`5%` global XP discount) and Wizard's **Prodigy** (`10%` Intelligence/Magic XP discount).
- **`RespecEvent`**: Re-applies class starting Aptitudes (`8`) and starting Perks immediately after `/respec`.
- **`WearAvoidance`**: Contributes Fighter's **Quartermaster** (`10%` armor wear reduction) under Runic Skills' shared `90%` clamp.
- **`ProgressionService.Cause.CLASS`**: Initial class grants bypass the global level budget like `COMMAND` and fire `SkillLevelUpEvent` (visible in KubeJS as `event.cause === "class"`).
- **Apothic Attributes Crit Delegation:** Rogue's **Lucky Strike** checks `HandlerCommonConfig.apothicDelegateCritDamage` when **Apothic Attributes** is loaded so forced critical hits don't double-apply crit damage.

### Runic Races & Origins (`runic_races` + `origins`)

- **Layer Order:** `runic_races:family` (`0`) -> `runic_races:race` (`10`) -> `runicclasses:class` (`20`). Origins opens each unchosen layer sequentially on first join.
- **Divided Re-Pick Orbs:** Runic Races' **Heritage Orb** (`runic_races:heritage_orb`) clears only `family` and `race`, leaving your class intact. Runic Classes' **Class Orb** (`runicclasses:class_orb`) clears only `runicclasses:class`, leaving heritage and race intact. Origins' **Orb of Origin** (`origins:orb_of_origin`) remains an operator tool that resets all layers; `ClassReconciler` automatically undoes class grants if cleared that way.
- **Modpack Selection Bridges:** Any custom script (e.g., KubeJS startup screens canceling another screen until character creation completes) should check `IOriginContainer#hasAllOrigins()` or `ClassIds.CLASS_LAYER` (`runicclasses:class`) alongside Runic Races' layers so UI prompts don't cut off Class selection.

### Epic Knights Family (`magistuarmory`, `magistuarmoryaddon`, `epic_knights__japanese_armory`)

- **No hard class coupling:** Runic Classes references Epic Knights items purely by registry ID and item tags. Two-handed weapon checks (`Handedness`) reflectively query `MedievalWeaponItem.type.getTwoHanded()`, safely treating unrecognized weapons as one-handed (`0`) if an upstream build changes signatures.
- **Config safety:** If an Epic Knights item is disabled in Epic Knights' own config or skipped by `useAddon` / `useJapaneseArmory`, `LoadoutResolver` falls back down the candidate chain automatically.

### Treasure Bags & Silent Lib (`treasurebags` + `silentlib`)

- **Login Audit Timing:** `ClassLifecycleHandler.onLoginAudit` runs at `EventPriority.HIGHEST` ahead of Silent Lib's `InitialSpawnItems` (`NORMAL`) to capture whether `PlayerPersisted.silentlib.SpawnItemsGiven` (`treasurebags.starting_inventory`) already existed before Runic Classes saw the player.
- **Disabled Groups & Bag Verification:** `TreasureBagsBridge` verifies via `BagTypeManager.getValue` and `IBagType.getLootTable` that `runicclasses:<class>_kit` is loaded (not listed in `treasurebags-common.toml` `disabledGroups`) and points to `runicclasses:bags/<class>` before awarding a bag item. Otherwise it cleanly delivers the loot table's items directly.

### Magic Mods (`irons_spellbooks` & `ars_nouveau`)

- **Iron's Spells (`3.16.3+`):** Listens to `SpellOnCastEvent`, `ModifySpellLevelEvent`, `SpellHealEvent`, and `SpellDamageSource`, plus mana restoration (`addManaFraction`), spell cooldown refunds (`refundCooldown`), and native `SpellBook`/`IScroll` preset serialization.
- **Ars Nouveau:** Uses `GlyphRegistry`, `ISpellCasterProvider`, and `Spell` APIs to serialize Novice Spell Books with named 2-glyph starter spells at resolution time and verifies readback before granting.

### Bard Instrument Mods (`genshinstrument`, `immersive_melodies`, `effectiveinstruments`)

- **Mixin Compatibility:** `runicclasses.instruments.mixins.json` defines `ImmersiveMelodiesNoteBroadcastMixin` (`@Pseudo`, `required: false`, `defaultRequire: 0`) targeting `immersive_melodies.network.c2s.NoteBroadcastRequest#handle(Player)` with `remap = false`. If Immersive Melodies is not installed, Mixin skips it cleanly without crashing.
- **Server Authority:** All three instrument bridges run server-side only and check Runic Skills `USE` eligibility (`EquipmentEligibility.allows`) plus Effective Instruments durability (`InstrumentDurability.isBroken`) before awarding Bard performance state.

### Villager Mods (MCA / Custom Traders)

- Bard's **Silver Tongue** explicitly checks `menu instanceof MerchantMenu` and `v.getType() == EntityType.VILLAGER`, intentionally leaving Wandering Traders and custom-entity villagers (such as MCA Reborn villagers) untouched.
