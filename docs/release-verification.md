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
| `python3 tools/check_pack_contracts.py --instance .../stage/instance --archive .../Runecraft-0.1.0-Beta-4.zip --jar build/libs/runicclasses-0.2.0.jar` | **PASS** (`27` Runecraft Core binary JVM descriptors + `runecraftcore-0.1.11.jar` `14` bag overrides & `2` loadout overrides + FTB Quests chapter files verified) |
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
| **Full Runecraft RPG Beta-5 Serverpack** | `47.4.29` | `370` (including `runecraftcore-0.1.11.jar`, `runicskills-2.4.9.jar`, `runic_races-1.7.5.jar`, `runic_gods-0.3.3.jar`, `bettercombat-1.9.0`, `Apotheosis-7.4.8`, `legendarysurvivaloverhaul-2.4.7`, `immersive-*`, `mca-*`, `ftb-*`, `corpse-1.0.23`) | `166.25s` (`Done 111.795s`) | `0` | `Hosts: selection=origins, progression=runicskills, gate=runicskills, irons=active, durations=ok`; `[MCA: Quests] Bound Runic Classes reflection bridge`; `Genshin Instruments 5.2+ Architectury hook active`; `Better Combat WeaponRegistry encoded cleanly`; `14 class definitions loaded; no problems found`; `14 starter loadouts checked; no problems found`; `All 70 starter items passed Level 1 gate checks and recipe/salvage checks`; `0` RunicClasses/RunecraftCore errors |

---

## 6. Visual Asset Verification

The mod ships 208 native 16×16 sprites and 28 vanilla 64×32 armor layers. The 16×16 sprites include the three mob effects. Minecraft draws those sprites into its standard effect slots. The class screens still use `GuiGraphics.renderItem(ItemStack, int, int)`. The item IDs, model parents and armor material names are unchanged.

### Armor review

- The [armor comparison](art/armor_revision.png) pairs the worktree immediately before the tailoring pass with the revised sets. Each row shows front, back and both profiles, then the four inventory sprites enlarged and at 16×16.
- The [in-world lineup](art/armor_world.png) shows all 14 sets in daylight. The camera faced a row of equipped client-side players 11 blocks ahead. The temporary Forge check selected the standard and slim player renderers in turn. The two strips are labeled crops at the original screen resolution.
- The [turnaround](art/armor_angles.png) shows eight horizontal views plus views of the crowns and soles. The [walking cycle](art/armor_stride.png) samples ten poses. Both sheets use Forge's inventory entity renderer with registered armor equipped on player entities. The probe advanced `WalkAnimationState.update(float, float)` between samples. These are posed renders. The probe is absent from the mod JAR.

### Collection review

- Compare the former artwork with [Barbarian through Cleric](art/06_before_after_classes_1.png) and [Druid through Classless, bow states, orb and effects](art/06_before_after_classes_2.png).
- Inspect the [equipped views and both UV layers](art/07_before_after_equipped.png) and the [native-size sheet on dark and light backgrounds](art/08_native_readability.png).
- The [Forge render capture](art/forge.png) shows all sets on baked player geometry, with the inventory sprites, ability textures, effect atlas sprites and three baked bow overrides. The client ran with Origins and Runic Skills enabled and the equipment profile set to `none`.
- The [equipped player capture](art/equipped.png) uses the inventory entity renderer in a fresh Forge world with the same resource packs enabled. The [Cleft Hatchet comparison](art/hatchet.png) shows the blade facing the same direction as the iron axe in both hands. A temporary client check equipped the registered items on player entities. It also queried `ItemRenderer.getModel(ItemStack, Level, LivingEntity, int)` with a simulated bow use duration. The idle sprite appeared before use, then `runicclasses:item/hazel_bow_pulling_0` at ticks 0 and 12, `_1` at 13 and 17, and `_2` at 18, 20 and 22.

### Runecraft texture priority

The local `Runecraft_Textures.zip` also supplies `assets/runicclasses/textures/item/class_orb.png` and all three icons under `assets/runicclasses/textures/mob_effect/`. To keep the mod artwork when using that pack, run `python3 tools/generate_icons.py --runecraft-overlay`. Place `build/RunicClasses-Runecraft-icons.zip` above Runecraft Textures in the enabled resource packs. The overlay contains only those four PNGs and pack metadata. It is unnecessary when no pack replaces these paths. A Forge client run with Excalibur and Runecraft Textures enabled confirmed that all four resource lookups resolved to the overlay.

### Regeneration

Use Python 3.10 or later with Pillow. All drawing data lives in this checkout. The Excalibur and Runecraft Textures packs served as visual references. Neither pack is required for generation.

```bash
python3 tools/generate_icons.py
python3 tools/generate_starter_assets.py --review
python3 tools/generate_icons.py --check
python3 tools/generate_starter_assets.py --check
python3 tools/validate_starters.py --strict
```

`tools/art_skills.py` keys the 78 perks and 39 powers by class and ability. Each entry retains the symbol declared in `tools/generate_classes.py`. That catalog also selects the secondary colors and badge. Mark, Seal and Crown carry one, two and three lower-edge marks.

Edit the sprite rows in `tools/art_emblems.py`, `tools/art_weapons.py` and `tools/art_armor_icons.py`. In `tools/pixel_art.py`, each character paints one pixel, whitespace separates rows, dots allow edge ink and a dash protects a clear opening. A leading equals sign in an armor sprite mirrors the half-pattern.

Each `Outfit` in `tools/art_tailoring.py` specifies the worn panels. Head rows contain right, front, back and an optional left face. Coat rows start with front, right and back. Include a fourth field for an asymmetric left side. Limb rows run from outer to front to inner to rear. Vanilla mirrors the complete limb on the opposite side. Draw pockets in the outer field, keep the inside of a knee clear and carry shoulder straps over the two middle rows of the yoke. The top of the boot is determined by the height of the boot panel.

`tools/art_armor_layers.py` checks the dimensions of each face and maps those panels to the two vanilla layers. For example, the Ranger uses `runicclasses:textures/models/armor/hedge_watch_layer_1.png` for helmet, chest and boots and `runicclasses:textures/models/armor/hedge_watch_layer_2.png` for waist and leggings. The matching inventory sprites use the same material keys in `tools/art_armor_icons.py`. The strict validator checks rendered pixels, eye openings on both head cubes, opaque shoulders and soles, and coverage across both layers below the neckline and around all four leg faces.

The review command produces ten sheets under `build/art_review/`. The four comparison and readability files numbered 06–08 use `tools/art_review.py`. The comparison defaults to Git commit `1cd93e9`. Use `--before-ref REV` to compare with a different local revision containing the same paths. The six equipment sheets use the following names.

- `build/art_review/01_emblems_contact_sheet.png` — All 14 emblems (native `16×16` + enlarged nearest-neighbor on dark & light backgrounds)
- `build/art_review/02_weapons_and_bow_states.png` — All 14 weapons + `hazel_bow_pulling_{0,1,2}` diagonal vanilla bow draw progression
- `build/art_review/03_full_equipment_collections.png` — All 14 complete class kits (emblem + weapon + 4 armor inventory sprites)
- `build/art_review/04_worn_armor_uv_sheets.png` — All 28 `64×32` vanilla humanoid UV sheets (`layer_1` & `layer_2`)
- `build/art_review/05_humanoid_armor_previews_part1.png` — UV-mapped front/side/rear humanoid previews (classes 1–7)
- `build/art_review/05_humanoid_armor_previews_part2.png` — UV-mapped front/side/rear humanoid previews (classes 8–14)

---

## 7. Unexecuted Graphical / Live Client Checks

The following interactive scenarios remain outside the automated visual checks.

1. Interactive integrated single-player client launch across GUI scales `1`, `2`, `3`, `4`, and `Auto` (verifying Origins GUI+, native chooser, native progress screen, and Runic Skills badge rendering in live OpenGL).
2. Live first-person and third-person in-game swing/draw visual inspection of all 14 starter weapons and `hazel_bow` pull animation under Better Combat and active shaders.
3. First-person local-player views, armor stands, custom player skins, shader packs and third-party armor animation mods.
4. Multi-client real TCP multiplayer session testing (concurrent reconnect/dimension-travel sync and visual party aura synchronization between two real game clients; server-side multiplayer packet/authority/capability/party logic was verified in GameTests).
