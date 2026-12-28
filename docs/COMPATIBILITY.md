# Compatibility & Mod Integrations

Runic Classes targets **Minecraft 1.20.1 (Forge)** (`mod_id: runicclasses`, Java `17`). All optional mod integrations are isolated behind mod-loaded guards and neutral adapter boundaries so the mod starts and plays cleanly on bare Forge as well as in full RPG modpacks.

---

## Dependency Matrix

| Mod / Library | Mod ID | Version Range / Tested Baseline | Side | Status | Notes |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **Minecraft** | `minecraft` | `1.20.1` (`[1.20.1,1.21)`) | Both | **Required** | — |
| **Minecraft Forge** | `forge` | `47.0.0+` (`[47,)`, built on `47.4.23`) | Both | **Required** | Java `17` |
| **Runic Skills** | `runicskills` | `2.4.2+` (`2.4.2` & `2.4.9` tested) | Both | Optional | When present, owns Aptitude floors/caps, Perks, Powers, and equipment gates; standalone native progression runs when absent |
| **Origins (Forge)** | `origins` | `1.10+` (`1.10.0.9-all` tested) | Both | Optional | When present, owns the `runicclasses:class` selection layer; native Forge chooser runs when absent |
| **Origins GUI+** | `originsguiplus` | Any | Client | Optional | Enhanced Origins screen rendering for `runicclasses:emblem_<class>` icons |
| **MCA Reborn** | `mca` | Any (`1.20.1` Forge builds) | Both | Optional | Zero-static-linkage reflective bridge across all 4 MCA package roots for friendly villager allies and Bard *Silver Tongue* trade discounts (`0.2.1+`) |
| **Runecraft Core** | `runecraftcore` | `0.1.11+` | Both | Optional | All 6+1 binary/reflective callers preserved; `StarterPolicy` preserves flint tools; Bard *Silver Tongue* defers `numismaticoverhaul` coin offers to Runecraft Core's coin haggler (`0.1.11+`) |
| **Numismatic Overhaul** | `numismaticoverhaul` | Any | Both | Optional | Discounted normally by Bard *Silver Tongue* standalone; deferred to Runecraft Core's `VillagerCoinHagglerMixin` when `runecraftcore` is also installed (`0.1.11+`) |
| **Better Combat** | `bettercombat` | Any (`1.8.6` & `1.9.0` tested) | Both | Optional | Data-only `weapon_attributes/*.json` for all 14 starter weapons; zero Java class dependency |
| **Runic Races** | `runic_races` | Any (`[0,)`) | Both | Optional | Loads before Class layer (`AFTER` ordering); Heritage (`0`) & Race (`10`) layers run before Class (`20`) |
| **Epic Knights: Armor and Weapons** | `magistuarmory` | `10.15+` when installed | Both | Optional | Optional legacy armory opt-in (`deliveryMode = LEGACY`) and optional Fighter/Paladin shields (`includeLegacyShield = true`) |
| **Epic Knights: Addon** | `magistuarmoryaddon` | `2.6+` when installed | Both | Optional | Legacy outfit candidates (`useAddon = true`); Forge rejects versions below `2.6` if installed |
| **Epic Knights: Japanese Armory** | `epic_knights__japanese_armory` | `1.6.2+` when installed | Both | Optional | Legacy Monk tonfa/kimono, Rogue kunai, and Druid kama (`useJapaneseArmory = true`); rejects `< 1.6.2` if installed |
| **Treasure Bags** (+ **Silent Lib**) | `treasurebags` | Any (`1.9.0` + `silent-lib 8.0.0` tested) | Both | Optional | Wraps supplies & extras in `treasurebags:treasure_bag` items; direct item fallback when absent or disabled |
| **Iron's Spells 'n Spellbooks** | `irons_spellbooks` | `3.16.3+` when installed | Both | Optional | Activates full spellcasting Perks/Powers and starter spellbooks/scrolls |
| **Ars Nouveau** | `ars_nouveau` | `4.12.7` tested | Both | Optional | Supplies pre-configured Novice Spell Books for starter caster kits |
| **Genshin Instruments** | `genshinstrument` | `5.0` and `5.2+` tested | Both | Optional | Supplies Bard's Windsong Lyre fallback and played-note Bard performance triggers (`Forge EventBus` on `5.0`, Architectury `Event` callbacks + `InstrumentEntityData` on `5.2+`) |
| **Immersive Melodies** | `immersive_melodies` | `0.8.5` tested | Both | Optional | Supplies Bard's Lute and sheet/free-play Bard performance triggers |
| **Effective Instruments** | `effectiveinstruments` | `1.6.0` tested | Both | Optional | Broken-instrument gating, durability consumption, and mobile aura sync for Bard performances |

---

## Client & Server Sync, Mixins & Host Safety

### Network Protocol (`runicclasses:main`, Protocol `"2"`)

Both client and server must install matching versions of Runic Classes (`side="BOTH"` in `mods.toml`, strict protocol equality `"2"`):

- `S2CClassStateSync` (packet `0`): Syncs the player's bounded presentation `ClassState` (`<= 32 KiB` NBT budget, omitting server-only stack remainders) with session ID, revision, and selection epoch.
- `S2CClassDefinitionsSync` (packet `1`): Syncs the server's validated `data/runicclasses/classes/*.json` snapshot, session ID, and revision (`<= 256` files, `<= 64 KiB`/entry, `<= 512 KiB` total).
- `S2CNativeView` (packet `2`) & `C2SClassAction` (packet `3`, `<= 256` bytes, rate-limited to `4` actions/second per UUID): Drive standalone Forge native class selection (with 5-minute server nonces) and progression.
- `S2CLoadoutPreview` (packet `4`): NBT-free bounded starter preview projection (`<= 14` classes × `<= 12` slots).
- `runicclasses-server.toml`: Automatically synced by Forge to connecting clients so `SkillCapHooks` and client screens evaluate matching config rules.

### Packaged Mixin Configurations

1. **`runicclasses.native.mixins.json`** (`required: true`):
   - `NativeWearMixin` (`ItemStack#hurt`): Applies Fighter's *Quartermaster*, native Artificer *Keen Edge*, and native Artificer *Steady Hands* wear avoidance **only when Runic Skills is absent** (completely dormant when Runic Skills is installed).
   - `NativeEnchantingMixin` (`EnchantmentMenu`): Applies Wizard's *Scholar's Eye* `+1` effective enchanting-table power **only when Runic Skills is absent**.
   - `PaidEnchantMixin` (`EnchantmentMenu#clickMenuButton`): Verifies genuinely paid survival XP level spends for Wizard's *Spell Economy* fallback (never triggers in Creative or on failed clicks).
2. **`runicclasses.instruments.mixins.json`** (`required: false`, `defaultRequire: 0`):
   - `ImmersiveMelodiesNoteBroadcastMixin` (`@Pseudo`, `remap = false`): Observes `immersive_melodies.network.c2s.NoteBroadcastRequest#handle(Player)` for server-side Bard free-play tracking; skipped cleanly when Immersive Melodies is absent.

### Degraded Optional-Host Fail-Closed Safety

`Hosts.init()` distinguishes between an **absent** optional mod and an **installed-but-incompatible** one:
- If `origins` is installed but its adapter fails to link, Runic Classes activates `DegradedOriginsSelectionHost` (pausing selection rather than corrupting Origins data) and logs a diagnostic line in `/runicclasses diagnostics`.
- If `runicskills` is installed but its adapter fails to link, Runic Classes sets `NativeEquipmentGate.FAIL_CLOSED` so gated items are **never** silently unlocked, and surfaces the error in `/runicclasses diagnostics`.

---

## Companion & Third-Party Mod Integrations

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
- **Modpack Selection Bridges:** Any custom script canceling another screen until character creation completes should check `IOriginContainer#hasAllOrigins()` or `ClassIds.CLASS_LAYER` (`runicclasses:class`) alongside Runic Races' layers so UI prompts don't cut off Class selection.

### MCA Reborn & Modded Villagers (`mca`, `numismaticoverhaul`, `runecraftcore`)

- **Zero-Static-Linkage MCA Reborn Ally Bridge (`AllyPolicy`, added in `0.2.1`):**
  - Probes all four MCA Reborn package roots (`forge.net.conczin.mca.`, `forge.net.mca.`, `net.conczin.mca.`, `net.mca.`) reflectively with zero compile-time MCA classes in the JAR.
  - Recognizes living, non-hostile `VillagerEntityMCA` allies: spouses, engaged/promised partners, immediate/blood family in `FamilyTree` (read-only lookup so strangers never spawn family tree entries), villagers actively following (`PLAYER_FOLLOWING`) or chore/job-assigned (`getJobAssigner`), friendly village guards/archers/hired mercenaries in good standing (non-negative home-village reputation), and befriended villagers (`hearts >= heartsToBeConsideredAsFriend`, default `40`, with non-negative village reputation)—including villagers associated with an allied player.
  - Strictly excludes `isHostile()`, `mca:outlaw`, villagers currently targeting the player or an allied player, `GuardEnemiesSensor.isGuardEnemy`, negative hearts, deceased `FamilyTreeNode` entries, and `ZombieVillagerEntityMCA`.
  - Eligible MCA villagers benefit from Fighter *Bulwark Call*, Bard *Battle Hymn*, *Hexbreaking Hymn*, *Crescendo*, *Opening Verse*, and *Anthem*, Cleric *Radiant Burst*, *Ward of Light*, and *Beacon*, and Paladin *Laying of Hands*, *Valiant Presence*, *Aegis*, and *Avatar of the Oath*. *(Paladin's **Oathkeeper** remains scoped to allied players.)*
- **Bard `Silver Tongue` on Modded Villagers & Numismatic Overhaul (`0.2.1`):**
  - Broadened from vanilla `EntityType.VILLAGER` to all `AbstractVillager` merchants within `8` blocks whose `tradingPlayer` matches the Bard, **excluding `WanderingTrader`**—covering vanilla villagers, **MCA Reborn** villagers, and other modded villagers.
  - Uses per-session `TradeDiscountTracker` tied to `PlayerContainerEvent.Close`, player logout, and server stop so duplicate container opens or villagers that omit `resetSpecialPrices()` never double-stack discounts, while vanilla zeroing never overcharges subsequent customers.
  - When **Runecraft Core (`runecraftcore`)** is loaded, `Silver Tongue` skips `numismaticoverhaul` coin offers so coin haggling defers cleanly to Runecraft Core's `VillagerCoinHagglerMixin`. Without Runecraft Core, coin offers receive the normal discount.

### Death-Handling & Gravestone / Corpse Mods (`0.2.1`)

- `KitDispatcher.onDeath` runs at **`EventPriority.HIGH`**, so Barbarian's *Titan's Fury*, Cleric's *Intercession*, and Paladin's *Oathkeeper* cancel lethal damage before `NORMAL`/`LOWEST` death observers (such as gravestone, corpse, or death-penalty mods) run.

### Epic Knights Family (`magistuarmory`, `magistuarmoryaddon`, `epic_knights__japanese_armory`)

- **No hard class coupling:** Runic Classes references Epic Knights items purely by registry ID and item tags. Two-handed weapon checks (`Handedness`) reflectively query `MedievalWeaponItem.type.getTwoHanded()`, safely treating unrecognized weapons as one-handed (`0`) if an upstream build changes signatures.
- **Opt-in legacy kits & shields:** Default `deliveryMode = NATIVE` delivers Runic Classes' own 70 starter items without needing Epic Knights. Set `starterEquipment.deliveryMode = LEGACY` for the preserved schema-1 Epic Knights outfits or `starterEquipment.includeLegacyShield = true` for Fighter/Paladin wooden shields; if an Epic Knights item is disabled in Epic Knights' own config or skipped by `useAddon` / `useJapaneseArmory`, `LoadoutResolver` falls back down the candidate chain automatically.

### Treasure Bags & Silent Lib (`treasurebags` + `silentlib`)

- **Login Audit Timing:** `ClassLifecycleHandler.onLoginAudit` runs at `EventPriority.HIGHEST` ahead of Silent Lib's `InitialSpawnItems` (`NORMAL`) to capture whether `PlayerPersisted.silentlib.SpawnItemsGiven` (`treasurebags.starting_inventory`) already existed before Runic Classes saw the player.
- **Disabled Groups & Bag Verification:** `TreasureBagsBridge` verifies via `BagTypeManager.getValue` and `IBagType.getLootTable` that `runicclasses:<class>_kit` is loaded (not listed in `treasurebags-common.toml` `disabledGroups`) and points to `runicclasses:bags/<class>` before awarding a bag item. Otherwise it cleanly delivers the loot table's items directly.

### Magic Mods (`irons_spellbooks` & `ars_nouveau`)

- **Iron's Spells (`3.16.3+`):** Listens to `SpellOnCastEvent`, `ModifySpellLevelEvent`, `SpellHealEvent`, and `SpellDamageSource`, plus mana restoration (`addManaFraction`), spell cooldown refunds (`refundCooldown`), and native `SpellBook`/`IScroll` preset serialization.
- **Ars Nouveau:** Uses `GlyphRegistry`, `ISpellCasterProvider`, and `Spell` APIs to serialize Novice Spell Books with named 2-glyph starter spells at resolution time and verifies readback before granting.

### Bard Instrument Mods (`genshinstrument`, `immersive_melodies`, `effectiveinstruments`)

- **Server Authority:** All three instrument bridges run server-side only and check `USE` eligibility (`EquipmentEligibility.allows`) plus Effective Instruments durability (`InstrumentDurability.isBroken`) before awarding Bard performance state.
- **Genshin Instruments `5.0` vs `5.2+`:** Automatically detects `NoteSoundPlayedEvent` class vs interface at startup and binds `Genshin50ForgeBridge` (Forge `EventBus`) or `Genshin52ArchitecturyBridge` (Architectury `Event` callbacks + `InstrumentEntityData`) without crashing on either version.
