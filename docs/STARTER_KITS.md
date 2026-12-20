# Starter Kits & Unique Equipment

When you confirm your first eligible class (or **Classless** when enabled), Runic Classes awards a
**one-time starter entitlement** split cleanly into two independent parts:

1. **Essential Starter Equipment (direct delivery)**: each class's unique early-game weapon and
   coordinated four-piece wearable armor set (plus 16 ordinary arrows for Ranger).
2. **Survival Supplies & Optional Extras (bag / table route)**: core survival supplies (`oak_log x12`,
   `bread x16`, `torch x8`, `string x4`), class provisions, pack tools (such as Runecraft Core's flint
   pickaxe/hoe), optional spell focuses, and Bard instruments.

---

## How Starter Equipment Is Delivered

- **Direct auto-equip**: When `starterEquipment.autoEquipEmpty = true` (default), starter armor equips
  into empty legal armor slots (leaving occupied or cursed slots untouched), and your primary weapon goes
  into the first empty hotbar slot without switching your selected slot.
- **Overflow protection (`SAFE_DROP` vs `HOLD`)**:
  - `SAFE_DROP` (default): drops overflow on a verified safe loaded floor (away from lava, fire, void,
    and portals) locked to your UUID with normal finite lifespan; unsafe floors automatically fall back
    to `HOLD`.
  - `HOLD`: keeps overflow in your server-backed pending mailbox until you make room and run
    `/runicclasses equipment claim`.
- **Anti-duplication journal**: Every grant is recorded in the overworld `runicclasses_grants` ledger.
  Re-picking with a Class Orb, dying, changing dimensions, resetting, or reloading never grants a second
  starter kit.
- **Level-1 usability & economy**: All 70 starter items are explicitly listed in
  `data/runicskills/tags/items/auto_gate/excluded.json` so they remain usable at genuine Level 1 without
  weakening global Runic Skills gates. Starter gear has enchantability `5`, toughness `0`, knockback
  resistance `0`, vanilla anvil repair with common materials, and zero crafting/smelting/salvage routes.

---

## Unique Starter Equipment by Class

| Class | Weapon (Dmg / Spd / Uses / Repair) | Armor Set (H/C/L/B Def · Total · Repair) | Optional Extras & Supplies |
| :--- | :--- | :--- | :--- |
| **Barbarian** | Cleft Hatchet (`5.0 / 1.20 / 86 / cobblestone`) | Red Crag (`1/3/2/1 · 7 · leather`) | `cooked_beef x6` |
| **Fighter** | Line Sword (`4.5 / 1.50 / 96 / cobblestone`) | Watch Line (`1/3/2/2 · 8 · leather`) | `cooked_beef x6`, optional legacy shield |
| **Monk** | Reed Tonfa (`3.0 / 1.65 / 76 / bamboo`) | Still Water (`1/2/2/1 · 6 · string`, light) | `cooked_chicken x8` |
| **Rogue** | Gutter Dirk (`3.5 / 1.85 / 68 / flint`) | Gloam (`1/2/2/1 · 6 · leather`) | `string x8` |
| **Ranger** | Hazel Bow (`0.80x arrow / 90 / string`) + 16 arrows | Hedge Watch (`1/3/2/1 · 7 · leather`) | Core supplies |
| **Bard** | Tuning Foil (`3.5 / 1.65 / 72 / flint`) | Waysong (`1/2/2/1 · 6 · string`) | `cookie x8`, optional `lute` / `windsong_lyre` / `goat_horn` |
| **Cleric** | Vesper Mace (`4.5 / 1.30 / 88 / cobblestone`) | Vigil (`1/3/2/1 · 7 · leather`) | `candle x2`, optional Ars/Iron's focus & potion |
| **Druid** | Bramble Hook (`4.0 / 1.45 / 74 / flint`) | Fen Bark (`1/2/2/1 · 6 · string`) | `wheat_seeds x8`, `bone_meal x4`, hoe, optional focus |
| **Sorcerer** | Cinder Rod (`3.5 / 1.60 / 68 / stick`) | Wild Spark (`1/2/1/1 · 5 · string`) | `redstone x8`, `glass_bottle x4`, optional focus |
| **Warlock** | Tithe Fang (`3.5 / 1.75 / 71 / flint`) | Dusk Pact (`1/2/2/1 · 6 · leather`) | `bone x8`, `black_candle x2`, optional focus |
| **Wizard** | Margin Staff (`4.0 / 1.30 / 70 / stick`) | Inkward (`1/2/1/1 · 5 · string`) | `book x3`, `lapis_lazuli x8`, optional focus |
| **Artificer** | Rivet Mallet (`5.0 / 1.15 / 96 / cobblestone`) | Kiln Hand (`1/3/2/1 · 7 · leather`) | `copper_ingot x4`, `redstone x8`, pickaxe |
| **Paladin** | Vow Brand (`4.5 / 1.35 / 92 / cobblestone`) | Sun Gate (`1/3/2/1 · 7 · leather`) | `candle x2`, optional legacy shield |
| **Classless** | Mile Club (`4.0 / 1.30 / 64 / stick`) | Wayfarer (`1/2/1/1 · 5 · string`) | Core supplies (when `classlessGetsUniversalBag=true`) |

See [`docs/starter-migration.md`](starter-migration.md) for upgrading existing `0.1.x` saves, converting
unopened legacy bags, and operator recovery rules.
