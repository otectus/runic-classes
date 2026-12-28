# Starter Equipment Migration, Grant Lifecycle & Rollback Guide

This guide covers Runic Classes `0.2.x` (`0.2.0` / `0.2.1`, `ClassState` Schema 3), its server-authoritative
starter grant journal (`runicclasses_grants`), existing-world migration from `0.1.x`, legacy unopened bag
conversion, operator recovery, and safe rollback procedures.

> [!NOTE]
> Upgrading from **`0.2.0` to `0.2.1`** is a drop-in update with zero schema, item ID, or armor material changes.

---

## 1. What Changed in `0.2.x`

1. **Standalone Forge support**: `origins`, `runicskills`, and `magistuarmory` are optional dependencies.
   - When Origins and Runic Skills are installed (the Runecraft RPG suite), they remain authoritative for
     selection, Aptitude floors/caps, Perks, Powers, and equipment gating.
   - On bare Forge, Runic Classes activates its native class chooser (`/runicclasses select` / Class Orb)
     and single-track class progression (`/runicclasses progress`, starting effective rank 8, max rank 36).
2. **Unique starter equipment**: All 13 playable classes plus Classless receive their own unique early-game
   weapon and coordinated four-piece armor set (70 items + 14 bespoke class emblems).
3. **One equipment route**:
   - **Essential starter gear** (weapon + 4 armor pieces + Ranger's 16 ordinary arrows) is delivered
     **directly** by `StarterGrantService` into empty legal armor slots, an empty hotbar slot (without
     changing selection), main inventory, or overflow (`SAFE_DROP` / `HOLD`).
   - **Supplies and optional extras** (food, logs, torches, Runecraft Core flint tools, optional spell
     focuses, instruments, potions, optional legacy shield) continue through `runicclasses:bags/<class>`
     (sealed Treasure Bags bag when usable, or loose items). `runicclasses:class_equipment` now emits
     only eligible optional extras and never duplicates the core 5 pieces or Ranger arrows.
4. **Overworld Grant Journal (`runicclasses_grants`)**:
   - Server-only `SavedData` recording per-UUID sequence, grant ID, frozen class, gear/supplies status,
     delivered bitmask, per-slot intent/receipt, and recovery/conversion flags.
   - Flushed before irreversible cross-save delivery so unclean crashes settle proven items via the
     `runicclasses:grant` stack tag and quarantine ambiguous intents as `REVIEW` instead of duplicating.

---

## 2. Existing-World Migration (`0.1.x` -> `0.2.x`)

Upgrading an existing `0.1.0`–`0.1.5` world requires **no manual migration steps**:

| Pre-upgrade player state | Schema 3 migration result |
|---|---|
| `starterBagGranted = true` (Schema 1 or 2) | `gearStatus = LEGACY`, `suppliesStatus = LEGACY`. No automatic gear backfill and no second provisions payout. Existing gear, spells, studied types, and earned levels remain intact. |
| Positive audited Silent Lib spawn-bag flag | `gearStatus = LEGACY`, `suppliesStatus = LEGACY`, `starterBagClass = "legacy"`. |
| Unpaid Schema 2 `pendingBagClass` | Mapped to `owedClass` for that same original choice. Delivered once on next readiness/login. |
| Explicit Classless with `classlessGetsUniversalBag = false` | Preserves the player's one-time entitlement for their first real class later. |
| Unknown future schema (`dataVersion > 3`) | Quarantined (`gearStatus = REVIEW`, `suppliesStatus = REVIEW`). Automatic mutation is paused. |

---

## 3. Converting an Unopened Legacy Kit Bag (Operator-Only)

If a player upgraded while still holding an **unopened** pre-`0.2.0` Treasure Bags kit bag
(`treasurebags:treasure_bag` of type `runicclasses:<class>_kit`):

- Because `runicclasses:class_equipment` no longer emits the core 5 essentials through bags, opening an
  old bag grants its supplies and optional extras only.
- A **level-3 operator** may run one audited conversion per player UUID:
  ```text
  /runicclasses equipment convert <player> <class>
  ```
- Requirements enforced server-side:
  1. The player holds a `LEGACY` receipt matching `<class>` (or `"legacy"`) and has not previously converted.
  2. Exactly one physical unopened `runicclasses:<class>_kit` bag is present in the player's inventory.
  3. The essential plan passes all eligibility checks before the bag is removed under a journal checkpoint.
  4. The physical bag is surrendered (removed) and the direct 5-piece native gear is delivered once (no
     second provisions payout).

If the bag was already opened, lost, traded, or belongs to a different class, conversion is refused.

---

## 4. Overflow Claim & Audited Recovery

- **Player overflow claim** (permission level 0, self-only):
  ```text
  /runicclasses equipment claim
  ```
  Delivers any pieces retained in the player's pending mailbox (when `starterEquipment.overflow = HOLD`
  or when `SAFE_DROP` rejected an unsafe floor such as lava/void) into newly freed inventory/armor slots.
- **Audited operator recovery** (permission level 3, requires `starterEquipment.policy = ADMIN_RECOVERY`):
  1. Run `/runicclasses info <player>` as a level-3 operator to inspect the player's current `seq` and
     6-hex `recoveryToken`.
  2. Run:
     ```text
     /runicclasses equipment recover <player> <sequence> <token> <slots> <reason>
     ```
     where `<slots>` is a comma-separated subset of `weapon,head,chest,legs,feet,ammo`.
  3. Permitted **at most once per player UUID** after the first grant, bound to the player's original
     frozen class, never grants supplies, and logs a warning audit line on the server.

---

## 5. Server Configuration Reference (`runicclasses-server.toml`)

| Key | Default | Effect |
|---|---|---|
| `starterEquipment.enabled` | `true` | Master switch for direct essential weapon + 4-piece armor grants. |
| `starterEquipment.autoEquipEmpty` | `true` | Auto-equip empty legal armor slots and place weapon in an empty hotbar slot. |
| `starterEquipment.overflow` | `SAFE_DROP` | `SAFE_DROP` (safe loaded floor, owner-targeted, standard 5-minute / `6000`-tick finite lifespan; unsafe falls back to `HOLD`) or `HOLD` (pending claim mailbox). |
| `starterEquipment.policy` | `ONCE` | `ONCE` or `ADMIN_RECOVERY` (enables single audited level-3 slot recovery). |
| `starterEquipment.deliveryMode` | `NATIVE` | `NATIVE` (unique 5-piece sets) or `LEGACY` (explicit opt-in to Epic Knights candidates delivered directly). |
| `starterEquipment.includeLegacyShield` | `false` | Optional verified legacy shield for Fighter/Paladin via extras route when installed. |
| `starterBag.enabled` | `true` | Master switch for supplies/provisions and optional extras. |
| `starterBag.classlessGetsUniversalBag` | `true` | Whether Classless consumes the one-time Wayfarer grant. |

---

## 6. Backup & Rollback Warning

`0.2.x` registers 84 additional items beyond `class_orb` (14 emblems + 70 starter gear items = 85 total
registered items) and persists `runicclasses_grants` in the overworld `data/` directory alongside Schema 3
capability tags.

- **Always back up** `world/` (including `playerdata/` and `data/runicclasses_grants.dat`),
  `serverconfig/runicclasses-server.toml`, and your `mods/` folder as a single unit before upgrading.
- **Do not down-migrate in place** by merely replacing the JAR with `0.1.5` on a live `0.2.x` save:
  removing registered item IDs will strip starter weapons/armor from player inventories and containers,
  and `0.1.5` does not understand Schema 3 or `runicclasses_grants`. Restore the full backup unit if a
  downgrade is ever required.
