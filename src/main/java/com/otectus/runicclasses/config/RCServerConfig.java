package com.otectus.runicclasses.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code runicclasses-server.toml}. Forge syncs a SERVER config to every connecting client.
 * Preserves existing public config fields ({@link #USE_ADDON}, {@link #USE_JAPANESE_ARMORY}, etc.)
 * for compatibility with Runecraft Core and existing worlds, while adding the §4 starter lifecycle
 * controls.
 */
public final class RCServerConfig {

    public enum OverflowMode { SAFE_DROP, HOLD }
    public enum GrantPolicy { ONCE, ADMIN_RECOVERY }
    public enum DeliveryMode { NATIVE, LEGACY }

    public static final ForgeConfigSpec SPEC;

    // Repick
    public static final ForgeConfigSpec.BooleanValue ALLOW_REPICK;
    public static final ForgeConfigSpec.IntValue REPICK_COOLDOWN_TICKS;

    // Starter bag / provisions
    public static final ForgeConfigSpec.BooleanValue STARTER_BAG_ENABLED;
    public static final ForgeConfigSpec.BooleanValue CLASSLESS_GETS_UNIVERSAL_BAG;

    // Starter equipment
    public static final ForgeConfigSpec.BooleanValue STARTER_EQUIPMENT_ENABLED;
    public static final ForgeConfigSpec.BooleanValue AUTO_EQUIP_EMPTY;
    public static final ForgeConfigSpec.EnumValue<OverflowMode> OVERFLOW_MODE;
    public static final ForgeConfigSpec.EnumValue<GrantPolicy> GRANT_POLICY;
    public static final ForgeConfigSpec.EnumValue<DeliveryMode> DELIVERY_MODE;
    public static final ForgeConfigSpec.BooleanValue INCLUDE_LEGACY_SHIELD;
    public static final ForgeConfigSpec.BooleanValue USE_ADDON;
    public static final ForgeConfigSpec.BooleanValue USE_JAPANESE_ARMORY;

    // Progression
    public static final ForgeConfigSpec.BooleanValue CLASS_FREE_LEVELS_EXTEND_GLOBAL_CAP;
    public static final ForgeConfigSpec.BooleanValue CLASS_FREE_LEVELS_COUNT_AS_EARNED;

    // Optional experimental survival tuning (disabled by default per spec §5 Optional Stretch)
    public static final ForgeConfigSpec.BooleanValue SURVIVAL_BALANCE_PROFILE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("repick");
        ALLOW_REPICK = b.comment("Whether a Class Orb may re-open the class screen. Operators can always use /runicclasses choose.")
                .define("allowRepick", true);
        REPICK_COOLDOWN_TICKS = b.comment("Game ticks a player must wait between two Class Orb uses. 0 = no wait.")
                .defineInRange("repickCooldownTicks", 0, 0, 20 * 60 * 60 * 24 * 7);
        b.pop();

        b.push("starterBag");
        STARTER_BAG_ENABLED = b.comment(
                        "Master switch for starter supplies and optional extras (food, tools, spell focus, instruments).",
                        "Essential starter equipment is controlled separately by starterEquipment.enabled.")
                .define("enabled", true);
        CLASSLESS_GETS_UNIVERSAL_BAG = b.comment(
                        "true: a first confirmation of Classless grants the Wayfarer starter kit and uses the one-time grant.",
                        "false: Classless grants nothing and preserves the one-time grant for the player's first real class.")
                .define("classlessGetsUniversalBag", true);
        b.pop();

        b.push("starterEquipment");
        STARTER_EQUIPMENT_ENABLED = b.comment(
                        "Whether eligible players receive their class's unique starter weapon and four-piece armor set directly.",
                        "Setting false skips new essentials permanently for newly confirmed players; pending receipts remain valid.")
                .define("enabled", true);
        AUTO_EQUIP_EMPTY = b.comment(
                        "true: auto-equip starter armor into empty legal armor slots and place the weapon in an empty hotbar slot.",
                        "false: insert all essential pieces into main inventory first.")
                .define("autoEquipEmpty", true);
        OVERFLOW_MODE = b.comment(
                        "SAFE_DROP: drop overflow items at the player's feet on a safe floor (owner-targeted, normal lifetime).",
                        "HOLD: retain overflow in pending storage until the player runs /runicclasses equipment claim.")
                .defineEnum("overflow", OverflowMode.SAFE_DROP);
        GRANT_POLICY = b.comment(
                        "ONCE: one starter equipment entitlement per player UUID per save.",
                        "ADMIN_RECOVERY: also permits one audited level-3 operator recovery reissue per UUID for explicitly lost slots.")
                .defineEnum("policy", GrantPolicy.ONCE);
        DELIVERY_MODE = b.comment(
                        "NATIVE: deliver Runic Classes' unique five-piece starter weapon and armor sets directly.",
                        "LEGACY: explicit operator opt-in to resolve legacy Epic Knights candidates directly instead.")
                .defineEnum("deliveryMode", DeliveryMode.NATIVE);
        INCLUDE_LEGACY_SHIELD = b.comment(
                        "Optional: allow Fighter and Paladin to also receive a verified legacy shield via the extras route if installed.")
                .define("includeLegacyShield", false);
        USE_ADDON = b.comment(
                        "Whether legacy/optional starter loadouts may pick Epic Knights: Addon candidates (magistuarmoryaddon).")
                .define("useAddon", true);
        USE_JAPANESE_ARMORY = b.comment(
                        "Whether legacy/optional starter loadouts may pick Japanese Armory candidates (epic_knights__japanese_armory).")
                .define("useJapaneseArmory", true);
        b.pop();

        b.push("progression");
        CLASS_FREE_LEVELS_EXTEND_GLOBAL_CAP = b.comment(
                        "Whether the free starting levels a class grants raise the player's global level budget by the same amount.")
                .define("classFreeLevelsExtendGlobalCap", true);
        CLASS_FREE_LEVELS_COUNT_AS_EARNED = b.comment(
                        "Whether those free levels count as earned for the optional perk budget and for Power Points.")
                .define("classFreeLevelsCountAsEarned", false);
        SURVIVAL_BALANCE_PROFILE = b.comment(
                        "Optional survival-profile tuning (default false): caps Warlock Crown healing at 9 HP per cast.")
                .define("survivalBalanceProfile", false);
        b.pop();

        SPEC = b.build();
    }

    private static final Map<ForgeConfigSpec.ConfigValue<?>, Object> TEST_OVERRIDES = new ConcurrentHashMap<>();

    private RCServerConfig() {}

    public static boolean get(ForgeConfigSpec.BooleanValue value, boolean fallback) {
        if (!TEST_OVERRIDES.isEmpty() && TEST_OVERRIDES.get(value) instanceof Boolean forced) return forced;
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    public static int get(ForgeConfigSpec.IntValue value, int fallback) {
        if (!TEST_OVERRIDES.isEmpty() && TEST_OVERRIDES.get(value) instanceof Integer forced) return forced;
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    @SuppressWarnings("unchecked")
    public static <E extends Enum<E>> E get(ForgeConfigSpec.EnumValue<E> value, E fallback) {
        if (!TEST_OVERRIDES.isEmpty() && TEST_OVERRIDES.get(value) != null) return (E) TEST_OVERRIDES.get(value);
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    public static <T> void overrideForTest(ForgeConfigSpec.ConfigValue<T> value, T forced) {
        TEST_OVERRIDES.put(value, forced);
    }

    public static void clearOverride(ForgeConfigSpec.ConfigValue<?> value) {
        TEST_OVERRIDES.remove(value);
    }

    public static void clearAllOverrides() {
        TEST_OVERRIDES.clear();
    }
}
