package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.host.EquipmentGate;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterSpec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Automated Level-1 gate & upgrade-economy audit for all 70 unique starter weapons/armor + arrows (§4).
 *
 * <p>Checks:
 * <ol>
 *   <li>Every starter weapon against TAKE, USE, ATTACK at Level 1 (and optionally against a target player).</li>
 *   <li>Every starter armor piece against TAKE, USE, EQUIP at Level 1 (and optionally against a target player).</li>
 *   <li>Ordinary {@code minecraft:arrow} against TAKE, USE.</li>
 *   <li>Every resolved recipe in {@link net.minecraft.world.item.crafting.RecipeManager} to ensure no
 *       crafting, smelting, blasting, or salvage recipe accepts or outputs any starter item or emblem.</li>
 * </ol>
 */
public final class StarterGateAudit {

    private static final List<GateAction> WEAPON_ACTIONS = List.of(GateAction.TAKE, GateAction.USE, GateAction.ATTACK);
    private static final List<GateAction> ARMOR_ACTIONS = List.of(GateAction.TAKE, GateAction.USE, GateAction.EQUIP);
    private static final List<GateAction> ARROW_ACTIONS = List.of(GateAction.TAKE, GateAction.USE);

    public record Row(
            String classSlug,
            ResourceLocation itemId,
            GateAction action,
            boolean levelOneAllowed,
            boolean playerAllowed,
            String source,
            String requirements
    ) {
        public boolean ok() {
            return levelOneAllowed && playerAllowed;
        }
    }

    public record Report(int itemsChecked, List<Row> rows, List<String> gateFailures, List<String> economyFailures) {
        public boolean clean() {
            return gateFailures.isEmpty() && economyFailures.isEmpty();
        }
    }

    private StarterGateAudit() {}

    public static Report run(MinecraftServer server, @Nullable ServerPlayer player) {
        ServerLevel level = player != null ? player.serverLevel() : server.overworld();
        EquipmentGate gate = Hosts.equipmentGate();
        List<Row> rows = new ArrayList<>();
        List<String> gateFailures = new ArrayList<>();
        int itemsChecked = 0;

        for (StarterSpec spec : StarterCatalog.ALL) {
            itemsChecked += auditItem(level, player, gate, spec.slug(), spec.weaponId(), WEAPON_ACTIONS, rows, gateFailures);
            for (ResourceLocation aid : spec.armorIds()) {
                itemsChecked += auditItem(level, player, gate, spec.slug(), aid, ARMOR_ACTIONS, rows, gateFailures);
            }
        }
        auditItem(level, player, gate, "ranger", new ResourceLocation("minecraft", "arrow"), ARROW_ACTIONS, rows, gateFailures);

        List<String> economyFailures = scanRecipes(server);
        return new Report(itemsChecked, List.copyOf(rows), List.copyOf(gateFailures), List.copyOf(economyFailures));
    }

    private static int auditItem(
            ServerLevel level,
            @Nullable ServerPlayer player,
            EquipmentGate gate,
            String slug,
            ResourceLocation itemId,
            List<GateAction> actions,
            List<Row> rows,
            List<String> failures
    ) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) {
            failures.add(slug + " " + itemId + ": item is NOT registered");
            return 0;
        }
        ItemStack stack = new ItemStack(item);
        for (GateAction action : actions) {
            EquipmentGate.Verdict l1 = gate.inspectAtLevelOne(level, stack, action);
            EquipmentGate.Verdict pVerdict = player == null ? l1 : gate.inspect(player, stack, action);
            String reqs = !l1.requirements().isEmpty() ? l1.requirements().toString() : pVerdict.requirements().toString();
            String source = !l1.allowed() ? l1.source() : pVerdict.source();
            Row row = new Row(slug, itemId, action, l1.allowed(), pVerdict.allowed(), source, reqs);
            rows.add(row);
            if (!row.ok()) {
                failures.add(slug + " " + itemId + " [" + action + "] DENIED (L1=" + l1.allowed()
                        + ", player=" + pVerdict.allowed() + ", source=" + source
                        + (reqs.isEmpty() || "{}".equals(reqs) ? "" : ", reqs=" + reqs) + ")");
            }
        }
        return 1;
    }

    /** Verifies no resolved recipe consumes or produces any starter gear item or class emblem. */
    public static List<String> scanRecipes(MinecraftServer server) {
        List<String> problems = new ArrayList<>();
        List<ItemStack> starterStacks = new ArrayList<>();
        for (ResourceLocation id : StarterCatalog.ALL_GEAR_IDS) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && item != Items.AIR) starterStacks.add(new ItemStack(item));
        }
        for (ResourceLocation id : StarterCatalog.ALL_EMBLEM_IDS) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && item != Items.AIR) starterStacks.add(new ItemStack(item));
        }

        for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
            // Check output
            ItemStack result = recipe.getResultItem(server.registryAccess());
            if (!result.isEmpty()) {
                ResourceLocation outId = BuiltInRegistries.ITEM.getKey(result.getItem());
                if (StarterCatalog.isStarterGear(outId) || StarterCatalog.isEmblem(outId)) {
                    problems.add("recipe " + recipe.getId() + " produces starter/emblem item " + outId);
                }
            }
            // Check ingredients (skip special/repair recipes with empty ingredients)
            for (Ingredient ing : recipe.getIngredients()) {
                if (ing.isEmpty()) continue;
                for (ItemStack starter : starterStacks) {
                    if (ing.test(starter)) {
                        ResourceLocation inId = BuiltInRegistries.ITEM.getKey(starter.getItem());
                        problems.add("recipe " + recipe.getId() + " (" + recipe.getType() + ") accepts starter item " + inId);
                        break;
                    }
                }
            }
        }
        return problems;
    }
}
