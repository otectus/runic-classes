package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Caches resolved emblem ItemStacks and badge presentation by definition revision, state revision,
 * active language code, and resource reload generation (LOW-01, LOW-03). Zero per-frame allocations.
 */
public final class ClassIconCache {

    public record BadgePresentation(ItemStack icon, Component name, int color, Tooltip tooltip) {}

    private static volatile int reloadGeneration = 0;
    private static int cachedDefRev = -1;
    private static int cachedStateRev = -1;
    private static String cachedLang = "";
    private static int cachedReloadGen = -1;
    private static String cachedKey = "";
    private static BadgePresentation cachedBadge;
    private static final Map<ResourceLocation, ItemStack> ICON_STACKS = new HashMap<>();

    private ClassIconCache() {}

    public static void onResourceReload() {
        reloadGeneration++;
        clear();
    }

    public static void clear() {
        cachedBadge = null;
        cachedKey = "";
        cachedDefRev = -1;
        cachedStateRev = -1;
        cachedReloadGen = -1;
        ICON_STACKS.clear();
    }

    public static ItemStack iconFor(@Nullable ClassDefinition def) {
        ResourceLocation itemId = def == null ? null : def.iconItem();
        if (itemId == null) {
            itemId = def != null ? ClassIds.id("emblem_" + def.path()) : ClassIds.id("emblem_classless");
        }
        return ICON_STACKS.computeIfAbsent(itemId, ClassIconCache::resolveStack);
    }

    public static ItemStack iconForId(@Nullable ResourceLocation itemId) {
        ResourceLocation key = itemId == null ? ClassIds.id("emblem_classless") : itemId;
        return ICON_STACKS.computeIfAbsent(key, ClassIconCache::resolveStack);
    }

    private static ItemStack resolveStack(ResourceLocation itemId) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) {
            Item fallback = ForgeRegistries.ITEMS.getValue(ClassIds.id("emblem_classless"));
            return new ItemStack(fallback != null && fallback != Items.AIR ? fallback : Items.COMPASS);
        }
        return new ItemStack(item);
    }

    /** Returns cached badge presentation distinguishing applied class, confirmed Classless, pending, and unknown. */
    public static BadgePresentation badgeForLocalPlayer() {
        Minecraft mc = Minecraft.getInstance();
        String lang = mc.getLanguageManager() == null ? "en_us" : mc.getLanguageManager().getSelected();
        int defRev = ClassDataManager.client().revision();
        ClassState state = RCCapabilities.get(mc.player);
        int stateRev = state == null ? -1 : state.stateRevision;
        ClassHelper.Selection sel = mc.player == null
                ? new ClassHelper.Selection(ClassHelper.Kind.EMPTY, null, null)
                : ClassHelper.selection(mc.player);
        String key = sel.kind().name() + ":" + (state == null ? "" : state.appliedClass) + ":" + sel.origin();

        if (cachedBadge != null
                && cachedDefRev == defRev
                && cachedStateRev == stateRev
                && cachedReloadGen == reloadGeneration
                && cachedLang.equals(lang)
                && cachedKey.equals(key)) {
            return cachedBadge;
        }

        BadgePresentation built = buildBadge(state, sel);
        cachedDefRev = defRev;
        cachedStateRev = stateRev;
        cachedReloadGen = reloadGeneration;
        cachedLang = lang;
        cachedKey = key;
        cachedBadge = built;
        return built;
    }

    private static BadgePresentation buildBadge(@Nullable ClassState state, ClassHelper.Selection sel) {
        if (state != null && state.hasAppliedClass()) {
            ClassDefinition def = ClassDataManager.client().byId(ResourceLocation.tryParse(state.appliedClass));
            if (def != null) {
                Component name = Component.translatable("origin." + ClassIds.MOD_ID + "." + def.path() + ".name");
                Tooltip tip = Tooltip.create(Component.translatable("screen.runicclasses.badge.class", name)
                        .append("\n").append(Component.translatable("screen.runicclasses.badge.hint").withStyle(ChatFormatting.GRAY)));
                return new BadgePresentation(iconFor(def), name, def.color(), tip);
            }
        }
        if (sel.kind() == ClassHelper.Kind.CLASSLESS) {
            ClassDefinition def = ClassDataManager.client().byId(ClassIds.CLASSLESS);
            Component name = Component.translatable("screen.runicclasses.badge.classless");
            Tooltip tip = Tooltip.create(Component.translatable("screen.runicclasses.badge.class", name)
                    .append("\n").append(Component.translatable("screen.runicclasses.badge.hint").withStyle(ChatFormatting.GRAY)));
            return new BadgePresentation(iconFor(def), name, def == null ? 0xBFA46A : def.color(), tip);
        }
        if (sel.kind() == ClassHelper.Kind.UNKNOWN) {
            Component name = Component.translatable("screen.runicclasses.badge.unknown");
            Tooltip tip = Tooltip.create(Component.translatable("screen.runicclasses.badge.unknown_hint",
                    String.valueOf(sel.origin())).withStyle(ChatFormatting.YELLOW));
            return new BadgePresentation(new ItemStack(Items.BARRIER), name, 0xE6A23C, tip);
        }
        // Pending / unchosen class layer.
        Component name = Component.translatable("screen.runicclasses.badge.pending");
        Tooltip tip = Tooltip.create(Component.translatable("screen.runicclasses.badge.pending_hint")
                .withStyle(ChatFormatting.GRAY));
        return new BadgePresentation(iconForId(ClassIds.id("emblem_classless")), name, 0xB8AC94, tip);
    }
}
