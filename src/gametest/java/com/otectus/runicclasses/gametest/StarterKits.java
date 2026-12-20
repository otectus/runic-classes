package com.otectus.runicclasses.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.integration.treasurebags.TreasureBagsBridge;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutResolver;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * What a starter kit should be, and what a player actually holds: the generated manifests
 * ({@code expected_manifests.json}) give, per installed extension set, the equipment a fresh member
 * receives; the common supplies and the class supplies come with it. The route (one Treasure Bags bag,
 * or loose items) is read from the live server, so the same assertions hold with Treasure Bags absent,
 * installed, or installed with the class bag types unavailable.
 */
final class StarterKits {

    static final ResourceLocation TREASURE_BAG = new ResourceLocation("treasurebags", "treasure_bag");
    private static JsonObject expected;

    private StarterKits() {}

    static JsonObject expectedFile() {
        if (expected != null) return expected;
        Path path = ModList.get().getModFileById(ClassIds.MOD_ID).getFile().findResource("runicclasses_gametest", "expected_manifests.json");
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            expected = JsonParser.parseReader(reader).getAsJsonObject();
            return expected;
        } catch (Exception e) {
            throw new GameTestAssertException("cannot read the generated expected manifests: " + e);
        }
    }

    /** The equipment extension set in this runtime, as the generator names it. */
    static String profile() {
        if (!ModList.get().isLoaded("magistuarmory")) return "none";
        boolean addon = ModList.get().isLoaded("magistuarmoryaddon");
        boolean japanese = ModList.get().isLoaded("epic_knights__japanese_armory");
        return addon && japanese ? "full" : addon ? "addon" : japanese ? "japanese" : "base";
    }

    static String magicProfile() {
        boolean irons = ModList.get().isLoaded("irons_spellbooks");
        boolean ars = ModList.get().isLoaded("ars_nouveau");
        return irons && ars ? "irons_ars" : irons ? "irons" : ars ? "ars" : "none";
    }

    static String instrumentProfile() {
        boolean genshin = ModList.get().isLoaded("genshinstrument");
        boolean immersive = ModList.get().isLoaded("immersive_melodies");
        return genshin && immersive ? "genshin_immersive" : genshin ? "genshin" : immersive ? "immersive" : "none";
    }

    /** The thirteen classes and Classless. */
    static List<String> classIds() {
        return new ArrayList<>(expectedFile().getAsJsonObject("manifests").getAsJsonObject(profile()).keySet());
    }

    static ClassDefinition def(String cid) {
        ClassDefinition def = ClassDataManager.server().byId(ClassIds.id(cid));
        if (def == null) throw new GameTestAssertException("no class definition for " + cid);
        return def;
    }

    static boolean treasureBags() {
        return ModList.get().isLoaded("treasurebags");
    }

    /** Whether this server hands the class's kit out as a Treasure Bags bag (else as loose items). */
    static boolean bagRoute(String cid) {
        ClassDefinition.StarterBag bag = def(cid).starterBag();
        return treasureBags() && bag != null && bag.bagType() != null
                && TreasureBagsBridge.usableBag(bag.bagType(), bag.lootTable()).usable();
    }

    /** The class's equipment for a fresh member: item id to count. */
    static Map<String, Integer> gear(String cid) {
        Map<String, Integer> out = new TreeMap<>();
        JsonArray rows = expectedFile().getAsJsonObject("manifests").getAsJsonObject(profile()).getAsJsonArray(cid);
        JsonArray focuses = expectedFile().getAsJsonObject("focus_manifests").getAsJsonObject(magicProfile()).getAsJsonArray(cid);
        JsonArray instruments = expectedFile().getAsJsonObject("instrument_manifests")
                .getAsJsonObject(instrumentProfile()).getAsJsonArray(cid);
        for (JsonElement e : rows) {
            JsonObject row = e.getAsJsonObject();
            if ("selected".equals(row.get("outcome").getAsString())) out.merge(row.get("item").getAsString(), row.get("count").getAsInt(), Integer::sum);
        }
        for (JsonElement e : focuses) {
            JsonObject row = e.getAsJsonObject();
            if ("selected".equals(row.get("outcome").getAsString())) out.merge(row.get("item").getAsString(), row.get("count").getAsInt(), Integer::sum);
        }
        for (JsonElement e : instruments) {
            JsonObject row = e.getAsJsonObject();
            if ("selected".equals(row.get("outcome").getAsString())) out.merge(row.get("item").getAsString(), row.get("count").getAsInt(), Integer::sum);
        }
        return out;
    }

    /** The common supplies every bag carries plus the class supplies. */
    static Map<String, Integer> supplies(String cid) {
        Map<String, Integer> out = new TreeMap<>();
        for (JsonElement e : expectedFile().getAsJsonArray("core")) out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
        for (JsonElement e : expectedFile().getAsJsonObject("supplies").getAsJsonArray(cid)) {
            out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
        }
        return out;
    }

    /** The whole kit: equipment and supplies (the catalog keeps the two disjoint). */
    static Map<String, Integer> kit(String cid) {
        Map<String, Integer> out = new TreeMap<>(supplies(cid));
        gear(cid).forEach((item, n) -> out.merge(item, n, Integer::sum));
        return out;
    }

    /**
     * Compares a delivered kit with the expected one item by item and count by count, naming each
     * difference as equipment or supply, and the items that tell this class's kit from every other.
     */
    static void compare(String cid, Map<String, Integer> actual, List<String> failures) {
        Map<String, Integer> wanted = kit(cid);
        if (actual.equals(wanted)) return;
        Map<String, Integer> gear = gear(cid);
        List<String> diffs = new ArrayList<>();
        Set<String> ids = new LinkedHashSet<>(wanted.keySet());
        ids.addAll(actual.keySet());
        for (String id : ids) {
            int want = wanted.getOrDefault(id, 0);
            int got = actual.getOrDefault(id, 0);
            if (want == got) continue;
            String kind = gear.containsKey(id) ? "equipment" : want > 0 ? "supply" : "unexpected";
            diffs.add(id + " (" + kind + ") " + got + " instead of " + want);
        }
        failures.add(cid + " [" + profile() + ", " + (bagRoute(cid) ? "bag" : "items") + "]: " + String.join("; ", diffs)
                + "; distinguishing items " + distinguishing(cid));
    }

    /** Command/bag-only delivery: supplies + eligible optional extras (never core essentials, §4). */
    static void compareSuppliesAndExtrasForPlayer(String cid, ServerPlayer player, Map<String, Integer> actual, List<String> failures) {
        Map<String, Integer> wanted = new TreeMap<>(supplies(cid));
        var normalized = LoadoutManager.snapshot().get(ClassIds.id(cid));
        if (normalized != null) {
            var extras = com.otectus.runicclasses.equipment.StarterPolicy.extrasOnly(normalized);
            LoadoutResolver.resolve(extras, player, LoadoutResolver.Settings.fromConfig(), LoadoutManager.snapshot().revision())
                    .stacks().forEach(stack -> wanted.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum));
        }
        if (!actual.equals(wanted)) failures.add(cid + " [supplies+extras for " + player.getGameProfile().getName() + "]: got " + actual + ", expected " + wanted);
    }

    /** Command/transfer grants resolve against the opener, who need not have the bag's class Aptitudes. */
    static void compareForPlayer(String cid, ServerPlayer player, Map<String, Integer> actual, List<String> failures) {
        compareSuppliesAndExtrasForPlayer(cid, player, actual, failures);
    }

    /** Items in this class's kit that no other class's kit has. */
    static Set<String> distinguishing(String cid) {
        Set<String> own = new LinkedHashSet<>(kit(cid).keySet());
        for (String other : classIds()) if (!other.equals(cid)) own.removeAll(kit(other).keySet());
        return own;
    }

    // ------------------------------------------------------------------------------ inventories

    static List<ItemStack> everything(ServerPlayer player) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : player.getInventory().items) if (!s.isEmpty()) out.add(s);
        for (ItemStack s : player.getInventory().armor) if (!s.isEmpty()) out.add(s);
        for (ItemStack s : player.getInventory().offhand) if (!s.isEmpty()) out.add(s);
        return out;
    }

    static Map<String, Integer> counts(Collection<ItemStack> stacks) {
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack s : stacks) if (!s.isEmpty()) out.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        return out;
    }

    static Map<String, Integer> held(ServerPlayer player) {
        return counts(everything(player));
    }

    /** {@code a - b}, keeping only what grew. */
    static Map<String, Integer> gained(Map<String, Integer> after, Map<String, Integer> before) {
        Map<String, Integer> out = new TreeMap<>();
        after.forEach((id, n) -> {
            int d = n - before.getOrDefault(id, 0);
            if (d != 0) out.put(id, d);
        });
        before.forEach((id, n) -> {
            if (!after.containsKey(id)) out.put(id, -n);
        });
        return out;
    }

    static Map<String, Integer> plus(Map<String, Integer> a, Map<String, Integer> b) {
        Map<String, Integer> out = new TreeMap<>(a);
        b.forEach((id, n) -> out.merge(id, n, Integer::sum));
        out.values().removeIf(n -> n == 0);
        return out;
    }

    /** The Treasure Bags bag type of a stack, or empty. */
    static String bagType(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("silentlib.LootContainer");
        return tag == null ? "" : tag.getString("BagType");
    }

    static boolean isBag(ItemStack stack) {
        return !stack.isEmpty() && TREASURE_BAG.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** Runic Classes bags in the main inventory. */
    static int classBags(ServerPlayer player) {
        int n = 0;
        for (ItemStack s : player.getInventory().items) if (isBag(s) && bagType(s).startsWith(ClassIds.MOD_ID + ":")) n += s.getCount();
        return n;
    }

    /** Opens every Runic Classes bag in the main inventory the way a player does (use in the main hand). */
    static int openClassBags(ServerPlayer player) {
        int opened = 0;
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!isBag(stack) || !bagType(stack).startsWith(ClassIds.MOD_ID + ":")) continue;
            player.getInventory().items.set(i, ItemStack.EMPTY);
            opened += open(player, stack);
        }
        return opened;
    }

    /** Opens one bag stack from the main hand; the hand's previous item is put back afterwards. */
    static int open(ServerPlayer player, ItemStack bag) {
        ItemStack previous = player.getMainHandItem().copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, bag);
        int opened = 0;
        while (isBag(player.getMainHandItem())) {
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            if (++opened > 8) throw new GameTestAssertException("a bag did not open: " + bagType(bag));
        }
        if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, previous);
        else if (!previous.isEmpty()) player.getInventory().add(previous);
        return opened;
    }

    /**
     * Overflow dropped near the player for them: Runic Classes' (only this player may pick it up:
     * {@code Owner}) and Treasure Bags' when an opened bag does not fit (attributed with
     * {@code Thrower}, which anyone may pick up; that is Treasure Bags' own behaviour).
     */
    static List<ItemEntity> ownedDrops(GameTestHelper helper, ServerPlayer player) {
        List<ItemEntity> out = new ArrayList<>();
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8))) {
            CompoundTag tag = e.saveWithoutId(new CompoundTag());
            boolean owner = tag.hasUUID("Owner") && tag.getUUID("Owner").equals(player.getUUID());
            boolean thrower = tag.hasUUID("Thrower") && tag.getUUID("Thrower").equals(player.getUUID());
            if (owner || thrower) out.add(e);
        }
        return out;
    }

    /** Whether a dropped item is owner-targeted to {@code player} with default finite lifespan (§4 Overflow). */
    static boolean keptFor(ItemEntity drop, ServerPlayer player) {
        CompoundTag tag = drop.saveWithoutId(new CompoundTag());
        return tag.hasUUID("Owner") && tag.getUUID("Owner").equals(player.getUUID()) && tag.getShort("Age") != -32768;
    }

    static Map<String, Integer> dropped(List<ItemEntity> drops) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemEntity e : drops) stacks.add(e.getItem());
        return counts(stacks);
    }

    // --------------------------------------------------------------------------------- commands

    /** What one command printed and returned. */
    record Ran(int result, List<Component> output) {

        Set<String> keys() {
            Set<String> out = new LinkedHashSet<>();
            for (Component c : output) out.addAll(TestPlayers.keys(c));
            return out;
        }

        @Override
        public String toString() {
            List<String> lines = new ArrayList<>();
            for (Component c : output) lines.add(c.getString());
            return "result " + result + ": " + lines;
        }
    }

    /** Runs {@code command} as an operator (level 4) through the server's real dispatcher. */
    static Ran run(MinecraftServer server, String command) {
        List<Component> output = new ArrayList<>();
        CommandSource sink = new CommandSource() {
            @Override
            public void sendSystemMessage(Component component) {
                output.add(component);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        CommandSourceStack source = new CommandSourceStack(sink, Vec3.ZERO, Vec2.ZERO, server.overworld(), 4,
                "runicclasses-gametest", Component.literal("runicclasses-gametest"), server, null);
        int result = server.getCommands().performPrefixedCommand(source, command);
        return new Ran(result, output);
    }
}
