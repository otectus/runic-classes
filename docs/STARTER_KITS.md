# Starter Kits & Epic Knights Equipment

When you confirm your first eligible class, Runic Classes awards a **one-time starter kit** consisting of survival supplies, class provisions, dyed **Epic Knights** clothing and weapons, and optional spellbooks or musical instruments.

---

## How Starter Kits Are Delivered

### One-Time Grant & Classless Behavior

- **First eligible confirmation:** Your kit arrives at the next 10-tick check (`~0.5s`) after confirming a class.
- **Classless setting (`starterBag.classlessGetsUniversalBag`):**
  - `true` *(default)*: Confirming **Classless** first grants the **Wayfarer's Knapsack** (`runicclasses:bags/classless`) and consumes your one-time grant—switching to a named class later with a Class Orb will **not** grant a second kit.
  - `false`: Confirming **Classless** gives nothing and keeps your grant pending until you later choose one of the 13 classes.
- **Never repeated:** Re-picking with a Class Orb, dying, changing dimensions, or running `/respec` never grants another starter kit.

### Treasure Bags vs Direct Inventory Delivery

- **With Treasure Bags installed:** If `runicclasses:<class>_kit` is loaded and opens `runicclasses:bags/<class>`, you receive **one color-coded Treasure Bag** (`Common` rarity). Right-click the bag to roll its items.
- **Without Treasure Bags (or if class bags are disabled):** The exact same loot table rolls directly into your main inventory, topping up matching stacks first.
- **Full-inventory & death protection:** Anything that does not fit in your inventory drops at your feet—locked to your UUID so only you can pick it up, with **no pickup delay** and **unlimited lifetime** (it will never despawn). Kits are never dropped into a dead player's inventory; if owed at death, delivery waits until you respawn.
- **Broken datapack safeguard:** If a custom bag table fails to roll, the kit stays owed under your original class (`pendingBagClass`) and retries automatically on `/reload` or next login.

### Existing Worlds & Legacy Players

If **Treasure Bags** + **Silent Lib** gave a player Treasure Bags' default universal spawn bag (`treasurebags:starting_inventory`) *before* Runic Classes ever saw them (`PlayerPersisted.silentlib.SpawnItemsGiven`), Runic Classes marks them as **`legacy`** and gives no second starter bag.

Runic Classes reads Silent Lib's flag at `PlayerLoggedInEvent` (`HIGHEST` priority) **before** Silent Lib's own login handler runs—so brand-new players on servers that keep Treasure Bags' default spawn bag can still receive their class kit after confirming a class. Modpacks that want *only* Runic Classes' starter bags should override `treasurebags:starting_inventory` with an empty loot table (see [Pack Authors](PACK_AUTHORS.md#disabling-treasure-bags-default-spawn-bag)).

---

## Common Supplies & Equipment Resolution

Every default class bag starts with the same **common supplies**:
- `minecraft:oak_log` x12
- `minecraft:bread` x16
- `minecraft:torch` x8
- `minecraft:string` x4

On top of those supplies (and each class's unique supplies), the `runicclasses:class_equipment` loot entry resolves `data/runicclasses/starter_loadouts/<class>.json` at the exact moment the bag is rolled or opened:

1. **Extension switches:** Skips `magistuarmoryaddon` candidates if `useAddon = false`, or `epic_knights__japanese_armory` candidates if `useJapaneseArmory = false`.
2. **Registry check:** Skips items from uninstalled mods (or items disabled in Epic Knights' config).
3. **Structural fit:** Verifies armor slots, shield-block capability, projectile weapons, digging tools, Monk `light_armor` (`defense < iron` per slot), and rejects two-handed weapons if the kit includes a shield.
4. **Runic Skills eligibility:** Checks `SkillCapability#canUseItemSilent` for every required action (`ATTACK`, `USE`, `EQUIP`, `MINE`). Nothing is exempted and no extra levels are granted.
5. **Dye & NBT:** Dyeable Epic Knights clothing receives the class hex color; non-dyeable items (like the kimono or straw hat) keep native colors. Nothing is enchanted or buffed—these are clean starter items.

> [!NOTE]
> Ranger's **Longbow** and **16 Arrows** form a single atomic `ranged` bundle: if either cannot be resolved, neither is granted.

---

## Why Fresh Characters Get Specific Fallbacks

Under **Runic Skills 2.4.2+** gear locks, a fresh character starts at level **`8`** in their two class Aptitudes and **`1`** in everything else:

- **Starter stone weapons:** Runic Classes ships `data/runicclasses/runicskills/gates/starter_stone_weapons.json` allowing the six starter stone weapons (`stone_lochaberaxe`, `stone_shortsword`, `stone_stylet`, `stone_heavymace`, `stone_guisarme`, `stone_heavywarhammer`) for fresh characters, so all 12 Epic Knights weapon classes start with stone while keeping wood as fallback if an operator overrides locks via config. **Monk** still starts with Japanese Armory's `wood_tonfa` (no stone tonfa exists), and **Ranger** starts with the untiered `longbow`.
- **Japanese Armory Kunai** requires **Strength `8` + Dexterity `6`**, and **Iron Kama** requires **Strength `4`**—so fresh Rogues start with a **Stone Stiletto** and fresh Druids start with a **Stone Guisarme**, unlocking Kunai/Kama as upgrades later.
- **Chained Gambeson** (Addon) requires **Endurance `7`**, and **Chained Gambeson Boots** require **Endurance `16` + Constitution `11`**—so a fresh **Fighter** (Endurance `8`) wears the Chained Gambeson chestplate with Gambeson Boots, while **Cleric** and **Paladin** (Endurance `1`) fall back to standard Gambeson Chestplates and Boots.
- **Healing Potion (Cleric):** Drinking a vanilla potion requires **Fortune `4`**, so Cleric's optional potion slot is quietly skipped for a fresh Cleric (Endurance/Wisdom/Magic start, Fortune `1`).

---

## Class Kits at a Glance

> For the full slot-by-slot candidate fallback chains (`A -> B -> C`), see the generated [Class & Kit Data Reference](classes.md#starter-equipment).

| Class | Supplies | Outfit (Dyed Color) | Fresh Weapon / Tool (Full Stack) | Optional Focus / Instrument |
| :--- | :--- | :--- | :--- | :--- |
| **Barbarian** | `cooked_beef` x6 | Pantyhose, Gambeson Boots (bare head/chest, `#6B4935`) | `magistuarmory:stone_lochaberaxe` | — |
| **Fighter** | `cooked_beef` x6 | Coif, Chained Gambeson, Pantyhose, Gambeson Boots (`#596775`) | `magistuarmory:stone_shortsword` + `wood_heatershield` | — |
| **Monk** | `cooked_chicken` x8 | Straw Hat, Kimono set (`#B97732` where dyeable; light armor) | `epic_knights__japanese_armory:wood_tonfa` (or bare hands) | — |
| **Rogue** | `string` x8 | Coif, Tunic, Pantyhose, Tunic Boots (`#34343E`) | `magistuarmory:stone_stylet` (upgrades to Kunai at Str 8 / Dex 6) | — |
| **Ranger** | — | Straw Hat, Tunic, Pantyhose, Tunic Boots (`#405C36`) | `magistuarmory:longbow` + `16` Arrows | — |
| **Bard** | `cookie` x8 | Fancy Hat, Purple Puff-and-Slash set (`#E6D7BA`) | `magistuarmory:stone_shortsword` | `lute` -> `windsong_lyre` -> Ponder `goat_horn` |
| **Cleric** | `candle` x2 | Coif, Gambeson Chestplate, Pantyhose, Gambeson Boots (`#DDD3AD`) | `magistuarmory:stone_heavymace` | Ars **Guiding Light** -> Iron's `heal` scroll *(optional healing potion)* |
| **Druid** | `wheat_seeds` x8, `bone_meal` x4 | Straw Hat, Tunic, Pantyhose, Tunic Boots (`#657A42`) | `magistuarmory:stone_guisarme` + `stone_hoe` | Ars **Bountiful Touch** -> Iron's `root` scroll |
| **Sorcerer** | `redstone` x8, `glass_bottle` x4 | Coif, Tunic, Pantyhose, Tunic Boots (`#983E38`) | `magistuarmory:stone_stylet` | Ars **Arcane Bolt** -> Iron's `firebolt` scroll |
| **Warlock** | `bone` x8, `black_candle` x2 | Coif, Tunic, Pantyhose, Tunic Boots (`#443153`) | `magistuarmory:stone_stylet` | Ars **Patron's Grasp** -> Iron's `shadow_slash` scroll |
| **Wizard** | `book` x3, `lapis_lazuli` x8 | Coif, Tunic, Pantyhose, Tunic Boots (`#354C82`) | `magistuarmory:stone_stylet` | Iron's **Copper Spell Book** (`magic_missile` Lv1) -> Ars **Arcane Excavation** |
| **Artificer** | `copper_ingot` x4, `redstone` x8 | Coif, Gambeson Chestplate, Pantyhose, Gambeson Boots (`#8D5C3A`) | `magistuarmory:stone_heavywarhammer` + `stone_pickaxe` | — |
| **Paladin** | `candle` x2 | Coif, Gambeson Chestplate, Pantyhose, Gambeson Boots (`#CDBB83`) | `magistuarmory:stone_heavywarhammer` + `wood_kiteshield` | — |
| **Classless** | — | Tunic, Pantyhose, Tunic Boots (bare head, `#A28B65`) | `magistuarmory:stone_shortsword` | — |

### Starting Spell Focus Presets

Five caster classes receive an optional `spell_focus` initialized natively via **Ars Nouveau** or **Iron's Spells 'n Spellbooks** (`USE` + `EQUIP` checked by Runic Skills; skipped quietly if neither magic mod is installed):

| Class | 1st Choice | 2nd Choice (Fallback) |
| :--- | :--- | :--- |
| **Wizard** | Iron's `copper_spell_book` — **Magic Missile** (Lv 1) | Ars `novice_spell_book` — **Arcane Excavation** (`glyph_projectile` + `glyph_break`) |
| **Cleric** | Ars `novice_spell_book` — **Guiding Light** (`glyph_projectile` + `glyph_light`) | Iron's `scroll` — **Heal** (Lv 1) |
| **Druid** | Ars `novice_spell_book` — **Bountiful Touch** (`glyph_touch` + `glyph_harvest`) | Iron's `scroll` — **Root** (Lv 1) |
| **Sorcerer** | Ars `novice_spell_book` — **Arcane Bolt** (`glyph_projectile` + `glyph_harm`) | Iron's `scroll` — **Firebolt** (Lv 1) |
| **Warlock** | Ars `novice_spell_book` — **Patron's Grasp** (`glyph_projectile` + `glyph_snare`) | Iron's `scroll` — **Shadow Slash** (Lv 1) |

*(Note: Under Runic Skills `2.4.2`, a fresh Wizard starts at Magic `8` and Intelligence `8`, meeting the Copper Spell Book's `Magic 8 / Intelligence 5` gate; Iron's Scrolls require `Magic 6`, which fresh Clerics, Druids, Sorcerers, and Warlocks also satisfy at Magic `8`.)*
