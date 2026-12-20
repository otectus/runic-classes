# Runic Classes `0.2.0` — Release Verification Record

Verified on **2026-12-20** against Minecraft `1.20.1` / Forge `47.4.23` (build & GameTest baseline) and Forge `47.4.29` (full 370-mod Runecraft RPG Beta-5 dedicated serverpack).

---

## 1. Final Artifact

| Field | Value |
| :--- | :--- |
| **JAR Path** | `build/libs/runicclasses-0.2.0.jar` |
| **SHA-256** | `2cadb851319ad0eba0b1ad0dc8983beaafb31da9283df42ff8bca836b71720e8` |
| **Total JAR Entries** | `783` |
| **New PNG Textures Packaged** | `115` (`14` emblems + `14` starter weapons + `3` bow draw states + `56` armor inventory sprites + `28` worn armor layer sheets) |
| **Preserved Legacy Textures** | `121` (`1` `class_orb.png` + `78` `perk/*.png` + `39` `power/*.png` + `3` `mob_effect/*.png`) |
| **Item Models Packaged** | `88` (`class_orb.json` + `87` new item models) |
| **Better Combat Definitions** | `14` (`data/runicclasses/weapon_attributes/*.json`) |
| **Runic Skills Auto-Gate Exclusions** | `70` literal item IDs in `data/runicskills/tags/items/auto_gate/excluded.json` |
| **Mixin Configs & Refmap** | `runicclasses.native.mixins.json`, `runicclasses.instruments.mixins.json`, `runicclasses.refmap.json` |
| **Optional Dependencies in `mods.toml`** | `origins`, `runicskills`, `magistuarmory` all verified `mandatory=false` |
| **Test / Review Leaks in JAR** | `0` (zero `gametest`, `*Test.class`, or `art_review` entries) |

---

## 2. Static, Generator, and Contract Validators

| Check Command | Result |
| :--- | :--- |
| `gradlew-quiet.sh ... clean test build` | **PASS** (`18s`, 9 JUnit suites / 24 tests) |
| `python3 tools/generate_classes.py --check` | **PASS** (`0 problem(s) across 145 generated files`) |
| `python3 tools/generate_icons.py --check` | **PASS** (`0 stale icon(s)`) |
| `python3 tools/generate_starter_assets.py --check` | **PASS** (`0 problem(s) across 115 PNGs and 87 models`) |
| `python3 tools/validate_starters.py --strict` | **PASS** (`14 classes, 14 emblems, 70 gear items, 115 PNGs, 87 models, 14 BC files, 234 JSONs checked`) |
| `python3 tools/check_pack_contracts.py --instance .../stage/instance --archive .../Runecraft-0.1.0-Beta-4.zip --jar build/libs/runicclasses-0.2.0.jar` | **PASS** (`27` Runecraft Core binary JVM descriptors + `runecraftcore-0.3.0.jar` `14` bag overrides & `2` loadout overrides + FTB Quests chapter files verified) |
| `python3 .mcmod-tools/check_mod.py .` | **PASS** (`0 errors, 0 warnings`; 87 info notes from data-driven `StarterCatalog.ALL` registration loop) |

---

## 3. Unit Tests (JUnit 5 — 9 Suites, 24 Tests)

Executed via `./gradlew clean test build`:

- `ClassBudgetTest` — PASS
- `ClassDataParityTest` — PASS
- `ClassTextContractTest` — PASS
- `GenshinInstrumentBridgeTest` — PASS
- `GrantJournalTest` — PASS
- `HostBoundaryTest` — PASS (bytecode scan confirms zero `origins`/`apoli`/`calio`/`runicskills` class leaks outside host adapters)
- `PacketBoundsTest` — PASS
- `StarterManifestTest` — PASS
- `TooltipParityTest` — PASS

---

## 4. Forge GameTest Matrix (11 Profiles Executed — All Passed)

| Profile | Flags | Result | Tests Passed | Duration |
| :--- | :--- | :---: | :---: | :---: |
| Bare Forge | `-PwithOrigins=false -PwithSkills=false -PequipmentProfile=none` | **PASS** | `9 / 9` | `52s` |
| Origins-only | `-PwithOrigins=true -PwithSkills=false -PequipmentProfile=none` | **PASS** | `9 / 9` | `43s` |
| Skills-only | `-PwithOrigins=false -PwithSkills=true -PequipmentProfile=none` | **PASS** | `9 / 9` | `38s` |
| Suite (`none` equip) | `-PwithOrigins=true -PwithSkills=true -PequipmentProfile=none` | **PASS** | `83 / 83` | `61s` |
| Suite (`full` equip) | `-PwithOrigins=true -PwithSkills=true -PequipmentProfile=full` | **PASS** | `83 / 83` | `61s` |
| Treasure Bags ON | `-PequipmentProfile=full -PtreasureBags=true` | **PASS** | `83 / 83` | `59s` |
| Treasure Bags Disabled | `-PequipmentProfile=full -PtreasureBags=true -PtreasureBagsDisabledGroups=runicclasses` | **PASS** | `83 / 83` | `66s` |
| Iron's Spells | `-PequipmentProfile=full -PironsSpells=true` | **PASS** | `83 / 83` | `66s` |
| Ars Nouveau | `-PequipmentProfile=full -ParsNouveau=true` | **PASS** | `83 / 83` | `62s` |
| Bard Instruments | `-PequipmentProfile=full -PinstrumentMods=genshin,melodies,effective` | **PASS** | `83 / 83` | `79s` |
| Full Runic Suite `2.4.9` | `-Prunicskills_version=2.4.9 -PrunicRaces=true -PtreasureBags=true -PironsSpells=true -ParsNouveau=true -PinstrumentMods=genshin,melodies,effective` | **PASS** | `83 / 83` | `81s` |

---

## 5. Dedicated Server Runtime Smoke Tests (Reobfuscated `runicclasses-0.2.0.jar`)

Executed in disposable `/tmp/rc-runtime-test/` directories (removed after log verification; zero live worlds or modpack directories modified):

| Scenario | Forge | Mods Loaded | Boot Time | Exit Code | Key Verified Outputs |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Bare Forge Standalone** | `47.4.23` | `1` (`runicclasses-0.2.0.jar`) | `13.72s` (`Done 2.063s`) | `0` | Native selection & progression active; `14` loadouts valid; `All 70 starter items passed Level 1 gate checks and recipe/salvage checks`; `0` RunicClasses errors |
| **Runic Suite + TB** | `47.4.23` | `7` (`Origins`, `Caelus`, `RunicSkills 2.4.9`, `RunicRaces 1.7.5`, `TreasureBags`, `SilentLib`, `RunicClasses 0.2.0`) | `29.02s` (`Done 16.023s`) | `0` | Origins & Runic Skills hosts active; `14` class defs & `14` loadouts loaded; `All 70 starter items passed Level 1 gate checks and recipe/salvage checks`; `0` errors |
| **Full Runecraft RPG Beta-5 Serverpack** | `47.4.29` | `370` (including `runecraftcore-0.3.0.jar`, `runicskills-2.4.9.jar`, `runic_races-1.7.5.jar`, `runic_gods-0.3.3.jar`, `bettercombat-1.9.0`, `Apotheosis-7.4.8`, `legendarysurvivaloverhaul-2.4.7`, `immersive-*`, `mca-*`, `ftb-*`, `corpse-1.0.23`) | `166.25s` (`Done 111.795s`) | `0` | `Hosts: selection=origins, progression=runicskills, gate=runicskills, irons=active, durations=ok`; `[MCA: Quests] Bound Runic Classes reflection bridge`; `Genshin Instruments 5.2+ Architectury hook active`; `Better Combat WeaponRegistry encoded cleanly`; `14 class definitions loaded; no problems found`; `14 starter loadouts checked; no problems found`; `All 70 starter items passed Level 1 gate checks and recipe/salvage checks`; `0` RunicClasses/RunecraftCore errors |

---

## 6. Visual Asset Verification

All `115` bespoke PNG textures and `87` item models were generated deterministically via `tools/generate_starter_assets.py` and visually inspected across **two full art-direction review passes** using the 6 labeled review sheets under `build/art_review/` (excluded from the production JAR):

- `build/art_review/01_emblems_contact_sheet.png` — All 14 emblems (native `16×16` + enlarged nearest-neighbor on dark & light backgrounds)
- `build/art_review/02_weapons_and_bow_states.png` — All 14 weapons + `hazel_bow_pulling_{0,1,2}` diagonal vanilla bow draw progression
- `build/art_review/03_full_equipment_collections.png` — All 14 complete class kits (emblem + weapon + 4 armor inventory sprites)
- `build/art_review/04_worn_armor_uv_sheets.png` — All 28 `64×32` vanilla humanoid UV sheets (`layer_1` & `layer_2`)
- `build/art_review/05_humanoid_armor_previews_part1.png` — UV-mapped front/side/rear humanoid previews (classes 1–7)
- `build/art_review/05_humanoid_armor_previews_part2.png` — UV-mapped front/side/rear humanoid previews (classes 8–14)

---

## 7. Unexecuted Graphical / Live Client Checks

Because this environment is headless (no X11/Wayland GPU display or live human multiplayer clients), the following visual/interactive client scenarios were **not** executed in a rendered OpenGL Minecraft client and remain recommended for human QA sign-off before public distribution:

1. Interactive integrated single-player client launch across GUI scales `1`, `2`, `3`, `4`, and `Auto` (verifying Origins GUI+, native chooser, native progress screen, and Runic Skills badge rendering in live OpenGL).
2. Live first-person and third-person in-game swing/draw visual inspection of all 14 starter weapons and `hazel_bow` pull animation under Better Combat and active shaders.
3. Live 3D in-game worn armor inspection on Steve/Alex slim-arm player models in first/third person and on armor stands (offline UV-mapped humanoid front/side/rear renders were inspected and passed).
4. Multi-client real TCP multiplayer session testing (concurrent reconnect/dimension-travel sync and visual party aura synchronization between two real game clients; server-side multiplayer packet/authority/capability/party logic was verified in GameTests).
