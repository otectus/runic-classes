package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.Combat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns a {@link LoadoutDefinition} into stacks for one player with no side effects.
 * Enforces both the slot's declared actions AND {@link GateAction#TAKE} as blocking eligibility checks
 * (CRIT-01, HIGH-02) so a locked item can never silently slip into a starter grant.
 */
public final class LoadoutResolver {

    public static final String NS_ADDON = "magistuarmoryaddon";
    public static final String NS_JAPANESE = "epic_knights__japanese_armory";

    public record Settings(boolean useAddon, boolean useJapaneseArmory) {
        public static Settings fromConfig() {
            return new Settings(RCServerConfig.get(RCServerConfig.USE_ADDON, true),
                    RCServerConfig.get(RCServerConfig.USE_JAPANESE_ARMORY, true));
        }
    }

    private LoadoutResolver() {}

    public static ResolvedLoadout resolve(LoadoutDefinition def, @Nullable ServerPlayer player, Settings settings, int revision) {
        List<ResolvedLoadout.SlotResult> results = new ArrayList<>();
        for (LoadoutDefinition.Slot slot : def.slots()) results.add(resolveSlot(def, null, slot, player, settings));
        for (LoadoutDefinition.Bundle bundle : def.bundles()) {
            List<ResolvedLoadout.SlotResult> inner = new ArrayList<>();
            for (LoadoutDefinition.Slot slot : bundle.slots()) inner.add(resolveSlot(def, bundle.id(), slot, player, settings));
            boolean broken = inner.stream().anyMatch(r -> r.slot().required() && r.status() == ResolvedLoadout.Status.UNRESOLVED);
            for (ResolvedLoadout.SlotResult r : inner) {
                if (broken && r.status() == ResolvedLoadout.Status.SELECTED) {
                    List<ResolvedLoadout.Trace> traces = new ArrayList<>(r.traces());
                    traces.add(new ResolvedLoadout.Trace("bundle " + bundle.id(), false,
                            "suppressed: another required slot of the bundle is unresolved"));
                    results.add(new ResolvedLoadout.SlotResult(r.bundle(), r.slot(), ResolvedLoadout.Status.SUPPRESSED, null, List.copyOf(traces)));
                } else {
                    results.add(r);
                }
            }
        }
        return new ResolvedLoadout(def.classId(), revision, List.copyOf(results));
    }

    private static ResolvedLoadout.SlotResult resolveSlot(LoadoutDefinition def, @Nullable String bundle, LoadoutDefinition.Slot slot,
                                                          @Nullable ServerPlayer player, Settings settings) {
        if (slot.intentionallyEmpty()) {
            return new ResolvedLoadout.SlotResult(bundle, slot, ResolvedLoadout.Status.EMPTY_BY_DESIGN, null, List.of());
        }
        if (player == null) {
            return new ResolvedLoadout.SlotResult(bundle, slot, ResolvedLoadout.Status.NO_PLAYER, null,
                    List.of(new ResolvedLoadout.Trace("-", false, "no player to judge eligibility for")));
        }
        List<ResolvedLoadout.Trace> traces = new ArrayList<>();
        for (LoadoutDefinition.Candidate candidate : slot.candidates()) {
            if (candidate.empty()) {
                traces.add(new ResolvedLoadout.Trace("bare hands", true, "the explicit bare-hands outcome"));
                return new ResolvedLoadout.SlotResult(bundle, slot, ResolvedLoadout.Status.BARE_HANDS, null, List.copyOf(traces));
            }
            Attempt attempt = attempt(def, slot, candidate, player, settings);
            traces.add(new ResolvedLoadout.Trace(candidate.describe(), attempt.stack != null, attempt.reason));
            if (attempt.stack != null) {
                return new ResolvedLoadout.SlotResult(bundle, slot, ResolvedLoadout.Status.SELECTED, attempt.stack, List.copyOf(traces));
            }
        }
        return new ResolvedLoadout.SlotResult(bundle, slot, ResolvedLoadout.Status.UNRESOLVED, null, List.copyOf(traces));
    }

    private record Attempt(@Nullable ItemStack stack, String reason) {
        static Attempt skip(String reason) {
            return new Attempt(null, reason);
        }
    }

    private static Attempt attempt(LoadoutDefinition def, LoadoutDefinition.Slot slot, LoadoutDefinition.Candidate candidate,
                                   ServerPlayer player, Settings settings) {
        ResourceLocation id = candidate.item();
        String ns = id.getNamespace();
        if (NS_ADDON.equals(ns) && !settings.useAddon()) return Attempt.skip("skipped: starterEquipment.useAddon is false");
        if (NS_JAPANESE.equals(ns) && !settings.useJapaneseArmory()) return Attempt.skip("skipped: starterEquipment.useJapaneseArmory is false");
        Attempt registered = registered(id);
        if (registered.stack == null) return registered;
        ItemStack stack = registered.stack;
        Item item = stack.getItem();

        CompoundTag functional = candidate.nbtCopy();
        if (functional != null) stack.getOrCreateTag().merge(functional);
        String magicProblem = StarterMagicItems.initialize(stack, candidate);
        if (magicProblem != null) return Attempt.skip(magicProblem);
        String note = "";
        if (slot.color() != null) {
            if (item instanceof DyeableLeatherItem dyeable) dyeable.setColor(stack, slot.color());
            else note = "; colour kept native (not dyeable)";
        }

        String misfit = fit(def, slot, stack);
        if (misfit != null) return Attempt.skip(misfit);

        // Enforce every declared action PLUS TAKE as blocking eligibility checks (CRIT-01, HIGH-02).
        List<GateAction> requiredActions = new ArrayList<>(slot.actions());
        if (!requiredActions.contains(GateAction.TAKE)) requiredActions.add(GateAction.TAKE);
        List<GateAction> refused = EquipmentEligibility.refused(player, stack, requiredActions);
        if (!refused.isEmpty()) {
            Map<String, Integer> needs = Hosts.equipmentGate().itemRequirements(id);
            return Attempt.skip("locked by equipment gate for " + refused + (needs.isEmpty() ? "" : " (requires " + needs + ")"));
        }
        return new Attempt(stack, "selected" + note);
    }

    static Attempt registered(ResourceLocation id) {
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            String ns = id.getNamespace();
            return Attempt.skip(ModList.get().isLoaded(ns)
                    ? "not registered although " + ns + " is installed (disabled in that mod's config?)"
                    : "not installed (" + ns + ")");
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) return Attempt.skip("registered as air");
        return new Attempt(new ItemStack(item), "registered");
    }

    public static String availability(ResourceLocation id) {
        Attempt a = registered(id);
        return a.stack == null ? a.reason : null;
    }

    @Nullable
    static String fit(LoadoutDefinition def, LoadoutDefinition.Slot slot, ItemStack stack) {
        Item item = stack.getItem();
        switch (slot.role()) {
            case MELEE -> {
                if (item instanceof ArmorItem || item instanceof ShieldItem) return "not a melee weapon";
                if (!(item instanceof SwordItem) && !(item instanceof AxeItem)
                        && !stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE)) {
                    return "no main-hand attack damage: not a melee weapon";
                }
                if (def.hasShieldSlot() && Handedness.twoHandedLevel(item) > 0) {
                    return "two-handed under the installed weapon config, but the kit has a shield";
                }
            }
            case RANGED -> {
                if (!(item instanceof ProjectileWeaponItem)) return "not a projectile weapon";
            }
            case SHIELD -> {
                if (!stack.canPerformAction(ToolActions.SHIELD_BLOCK)) {
                    return item instanceof ShieldItem ? "a shield item without the shield-block action" : "cannot block (no shield-block action)";
                }
            }
            case ARMOR -> {
                if (LivingEntity.getEquipmentSlotForItem(stack) != slot.equipmentSlot()) {
                    return "worn on " + LivingEntity.getEquipmentSlotForItem(stack).getName() + ", not " + slot.equipmentSlot().getName();
                }
                if (def.has(LoadoutDefinition.Constraint.LIGHT_ARMOR) && !Combat.lightPiece(stack)) {
                    return "too heavy for light_armor (iron-or-heavier defence for its slot)";
                }
            }
            case TOOL -> {
                if (!(item instanceof DiggerItem) && !stack.canPerformAction(ToolActions.PICKAXE_DIG)
                        && !stack.canPerformAction(ToolActions.HOE_TILL) && !stack.canPerformAction(ToolActions.SHOVEL_DIG)
                        && !stack.canPerformAction(ToolActions.AXE_DIG)) {
                    return "not a working gathering tool";
                }
            }
            default -> {
            }
        }
        return null;
    }

    public static Set<String> namespaces(LoadoutDefinition def) {
        Set<String> out = new java.util.TreeSet<>();
        for (LoadoutDefinition.Slot slot : def.allSlots()) {
            for (LoadoutDefinition.Candidate c : slot.candidates()) if (c.item() != null) out.add(c.item().getNamespace());
        }
        return out;
    }

    public static ResourceLocation idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
