# Starter Kits & Unique Equipment

When you confirm your first eligible class (or **Classless** when enabled), Runic Classes awards a
**one-time starter entitlement** split cleanly into two independent parts:

1. **Essential Starter Equipment (direct delivery)**: each class's unique early-game weapon and
   coordinated four-piece wearable armor set (plus `16` ordinary arrows for Ranger).
2. **Survival Supplies & Optional Extras (bag / table route)**: core survival supplies (`oak_log x12`,
   `bread x16`, `torch x8`, `string x4`), class provisions, pack tools (such as Runecraft Core's flint
   pickaxe/hoe), optional spell focuses, optional shields, and Bard instruments.

---

## How Starter Equipment Is Delivered

- **Direct auto-equip**: When `starterEquipment.autoEquipEmpty = true` (default), starter armor equips
  into empty legal armor slots (leaving occupied or cursed slots untouched), and your primary weapon goes
  into the first empty hotbar slot (`0..8`) without switching your selected slot.
- **Overflow protection (`starterEquipment.overflow`: `SAFE_DROP` vs `HOLD`)**:
  - `SAFE_DROP` (default): drops overflow on a verified safe loaded floor (above void; free of lava, fire,
    soul fire, campfires, magma blocks, cactus, portals, sweet berry bushes, wither roses, and solid
    obstructions), locked to your UUID with zero pickup delay and Minecraft's standard finite lifespan
    (**`6000` ticks / 5 minutes**). Unsafe floors or cancelled item spawns automatically fall back to `HOLD`.
  - `HOLD`: keeps overflow in your server-backed pending mailbox (`ClassState.remaining`) until you make room
    and run `/runicclasses equipment claim` (also auto-retried on next login/reconciliation when space opens).
- **Anti-duplication journal**: Every grant is checkpointed in the overworld `runicclasses_grants` ledger
  before physical insertion. Re-picking with a Class Orb, dying, changing dimensions, resetting, or reloading
  never grants a second starter kit.
- **Level-1 usability & economy**: All `70` starter items are explicitly listed in
  `data/runicskills/tags/items/auto_gate/excluded.json` so they remain usable at genuine Level 1 without
  weakening global Runic Skills gates. Starter gear has enchantability `5`, toughness `0`, knockback
  resistance `0`, vanilla anvil repair with common materials, zero Creative-tab entries, and zero
  crafting/smelting/salvage routes (audited by `/runicclasses equipment verify`).
- **Redesigned in `0.2.1`**: All `14` emblems, `14` starter weapons (+ `3` Hazel Bow pull states), `56`
  armor inventory sprites, and `28` worn `64×32` humanoid armor layers were redrawn in `0.2.1` while keeping
  every item ID and armor material name unchanged.

---

## Unique Starter Equipment by Class

| Class | Weapon (Dmg / Spd / Uses / Repair) | Armor Set (H/C/L/B Def · Total · Repair) | Optional Extras & Supplies |
| :--- | :--- | :--- | :--- |
| **Barbarian** | Cleft Hatchet (`5.0 / 1.20 / 86 / cobblestone`) | Red Crag (`1/3/2/1 · 7 · leather`) | `cooked_beef x6` |
| **Fighter** | Line Sword (`4.5 / 1.50 / 96 / cobblestone`) | Watch Line (`1/3/2/2 · 8 · leather`) | `cooked_beef x6`, optional legacy shield (`includeLegacyShield`) |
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
| **Paladin** | Vow Brand (`4.5 / 1.35 / 92 / cobblestone`) | Sun Gate (`1/3/2/1 · 7 · leather`) | `candle x2`, optional legacy shield (`includeLegacyShield`) |
| **Classless** | Mile Club (`4.0 / 1.30 / 64 / stick`) | Wayfarer (`1/2/1/1 · 5 · string`) | Core supplies (when `classlessGetsUniversalBag=true`) |

---

## Optional Spell Focuses, Instruments & Legacy Mode

- **Caster Starting Spells (via extras route):**
  - **Wizard** prefers an Iron's Spells **Copper Spell Book** with level-1 *Magic Missile* and falls back to an Ars Nouveau **Novice Spell Book** inscribed with *Arcane Excavation* (`Projectile + Break`).
  - **Cleric**, **Druid**, **Sorcerer**, and **Warlock** prefer an Ars Nouveau **Novice Spell Book** (*Guiding Light*, *Bountiful Touch*, *Arcane Bolt*, *Patron's Grasp*) and fall back to a level-1 Iron's Spells **Scroll** (*Heal*, *Root*, *Firebolt*, *Shadow Slash*).
- **Bard Instrument Fallback Chain:** `immersive_melodies:lute` -> `genshinstrument:windsong_lyre` -> Ponder `minecraft:goat_horn`.
- **Legacy Epic Knights Opt-In:** Servers preferring the pre-`0.2.0` Epic Knights starter candidates may set `starterEquipment.deliveryMode = LEGACY` in `runicclasses-server.toml` (essentials still deliver directly rather than through bags). Setting `starterEquipment.includeLegacyShield = true` allows Fighter and Paladin to also receive a verified legacy wooden shield via the extras route when Epic Knights is installed.

See [`docs/equipment.md`](equipment.md) for the full technical specification and [`docs/starter-migration.md`](starter-migration.md) for upgrading existing `0.1.x` saves, converting unopened legacy bags, and operator recovery rules.
