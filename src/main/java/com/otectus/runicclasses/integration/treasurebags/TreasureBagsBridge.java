package com.otectus.runicclasses.integration.treasurebags;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

/**
 * Builds a Treasure Bags bag of a given type without compiling against the mod.
 *
 * <p>The stack is exactly what Treasure Bags' {@code set_bag_type} loot function produces:
 * {@code treasurebags:treasure_bag} carrying {@code silentlib.LootContainer.BagType = <id>} (verified
 * against {@code TreasureBagItem.setBagType} in treasure-bags 1.20.1-1.9.0). A bag is only handed out
 * when it is usable: the bag type is loaded ({@code BagTypeManager.getValue}, reflectively; a type
 * whose group is in Treasure Bags' {@code disabledGroups} is never loaded), and it opens the loot table
 * the class definition names. A bag opens its <em>type's</em> table, whatever the stack says, so a type
 * pointing elsewhere would hand out a different kit than the direct route. Anything else (the mod
 * absent, the type missing or disabled, its table different, the bag item missing, the lookup broken)
 * is reported as a reason and the caller gives the loot table's items directly instead.
 */
public final class TreasureBagsBridge {

    private static final String MOD_ID = "treasurebags";
    private static final ResourceLocation BAG_ITEM = new ResourceLocation(MOD_ID, "treasure_bag");
    private static Method getValue;
    private static Method getLootTable;
    private static boolean lookupFailed;

    private TreasureBagsBridge() {}

    /**
     * @param stack  the bag to hand out, or {@code null} when no usable bag exists
     * @param reason why there is no usable bag (for the log and the operator), or {@code null}
     */
    public record BagCheck(@Nullable ItemStack stack, @Nullable String reason) {

        public boolean usable() {
            return stack != null && !stack.isEmpty();
        }
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** A usable bag of {@code bagType} that opens {@code expectedTable}, or the reason there is none. */
    public static BagCheck usableBag(ResourceLocation bagType, ResourceLocation expectedTable) {
        if (!isLoaded()) return new BagCheck(null, "Treasure Bags is not installed");
        Item item = ForgeRegistries.ITEMS.getValue(BAG_ITEM);
        if (item == null || item == net.minecraft.world.item.Items.AIR) return new BagCheck(null, "the item " + BAG_ITEM + " is not registered");
        Object type = lookup(bagType);
        if (lookupFailed) return new BagCheck(null, "Treasure Bags' bag type lookup is unavailable");
        if (type == null) {
            return new BagCheck(null, "bag type " + bagType + " is not loaded (missing, unreadable, or its group is disabled in treasurebags-common.toml)");
        }
        ResourceLocation opens = tableOf(type);
        if (lookupFailed) return new BagCheck(null, "Treasure Bags' bag type lookup is unavailable");
        if (opens == null || !opens.equals(expectedTable)) {
            return new BagCheck(null, "bag type " + bagType + " opens " + opens + ", not the class table " + expectedTable);
        }
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTagElement("silentlib.LootContainer").putString("BagType", bagType.toString());
        return new BagCheck(stack, null);
    }

    /** The bag type's own loot table, or {@code null} when the type is not loaded. */
    @Nullable
    public static ResourceLocation tableOfType(ResourceLocation bagType) {
        if (!isLoaded()) return null;
        Object type = lookup(bagType);
        return type == null ? null : tableOf(type);
    }

    @Nullable
    private static Object lookup(ResourceLocation bagType) {
        if (lookupFailed) return null;
        try {
            if (getValue == null) {
                Class<?> manager = Class.forName("net.silentchaos512.treasurebags.lib.BagTypeManager");
                getValue = manager.getMethod("getValue", ResourceLocation.class);
            }
            return getValue.invoke(null, bagType);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            fail(e);
            return null;
        }
    }

    @Nullable
    private static ResourceLocation tableOf(Object type) {
        try {
            if (getLootTable == null) {
                getLootTable = Class.forName("net.silentchaos512.treasurebags.lib.IBagType").getMethod("getLootTable");
            }
            return getLootTable.invoke(type) instanceof ResourceLocation table ? table : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            fail(e);
            return null;
        }
    }

    private static void fail(Throwable e) {
        lookupFailed = true;
        RunicClasses.LOGGER.warn("Treasure Bags' bag type lookup is unavailable ({}); starter kits are given as items.", e.toString());
    }
}
