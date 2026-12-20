package com.otectus.runicclasses.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutParser;
import com.otectus.runicclasses.equipment.LoadoutResolver;
import com.otectus.runicclasses.equipment.StarterMagicItems;
import com.otectus.runicclasses.equipment.LoadoutValidator;
import com.otectus.runicclasses.equipment.ResolvedLoadout;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;

/**
 * The Epic Knights starter equipment end to end: every class's real first grant against the manifest
 * the generator derived from the catalog for the installed extension set, through whichever bag route
 * is live (Treasure Bags bag opened by the player, or the direct items); the opener's eligibility for
 * a transferred bag; the extension switches; stack independence and side-effect-free resolution;
 * strict parsing; and reload fallback. Overflow and every other delivery rule: StarterBagGameTest.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class StarterEquipmentGameTest {

    private static final String EMPTY = "empty";
    private static final ResourceLocation TREASURE_BAG = new ResourceLocation("treasurebags", "treasure_bag");

    // ------------------------------------------------------------------------------------ helpers

    static JsonObject expectedFile() {
        Path path = ModList.get().getModFileById(ClassIds.MOD_ID).getFile().findResource("runicclasses_gametest", "expected_manifests.json");
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("cannot read the generated expected manifests: " + e);
        }
    }

    static String profile() {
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

    private static List<ItemStack> everything(ServerPlayer player) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : player.getInventory().items) if (!s.isEmpty()) out.add(s);
        for (ItemStack s : player.getInventory().armor) if (!s.isEmpty()) out.add(s);
        for (ItemStack s : player.getInventory().offhand) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private static Map<String, Integer> counts(List<ItemStack> stacks) {
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack s : stacks) out.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        return out;
    }

    /** Opens every Treasure Bags bag in the inventory the way a player does (use in the main hand). */
    private static int openBags(ServerPlayer player) {
        int opened = 0;
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (stack.isEmpty() || !TREASURE_BAG.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) continue;
            player.getInventory().items.set(i, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            while (!player.getMainHandItem().isEmpty() && TREASURE_BAG.equals(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()))) {
                player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
                opened++;
                if (opened > 8) throw new GameTestAssertException("a bag did not open");
            }
        }
        return opened;
    }

    private static Map<String, Integer> expectedCounts(JsonObject file, String cid, String profile) {
        Map<String, Integer> out = new TreeMap<>();
        for (JsonElement e : file.getAsJsonArray("core")) out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
        for (JsonElement e : file.getAsJsonObject("supplies").getAsJsonArray(cid)) {
            out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
        }
        for (JsonElement e : rows(file, cid, profile)) {
            JsonObject row = e.getAsJsonObject();
            if ("selected".equals(row.get("outcome").getAsString())) out.merge(row.get("item").getAsString(), row.get("count").getAsInt(), Integer::sum);
        }
        return out;
    }

    private static JsonArray rows(JsonObject file, String cid, String profile) {
        JsonArray rows = file.getAsJsonObject("manifests").getAsJsonObject(profile).getAsJsonArray(cid).deepCopy();
        for (JsonElement focus : file.getAsJsonObject("focus_manifests").getAsJsonObject(magicProfile()).getAsJsonArray(cid)) rows.add(focus);
        for (JsonElement instrument : file.getAsJsonObject("instrument_manifests")
                .getAsJsonObject(instrumentProfile()).getAsJsonArray(cid)) rows.add(instrument);
        return rows;
    }

    private static ServerPlayer member(GameTestHelper helper, String name, String cid) {
        ServerPlayer player = TestPlayers.connected(helper, name);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        TestPlayers.completeOtherLayers(player);
        TestPlayers.choose(player, cid);
        return player;
    }

    // -------------------------------------------------------------------------------------- tests

    /**
     * All fourteen first grants: exact item ids and counts (supplies included), the dye on every dyeable
     * piece, functional item data, and the one-time flags. With Treasure Bags the grant is a bag that
     * is then opened, so this is the wrapped route; without it, the direct route.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void everyFirstGrantMatchesTheGeneratedManifest(GameTestHelper helper) {
        JsonObject file = expectedFile();
        String profile = profile();
        List<String> failures = new ArrayList<>();
        for (String cid : file.getAsJsonObject("manifests").getAsJsonObject(profile).keySet()) {
            // The route this server uses for the class: a usable Treasure Bags bag, else loose items.
            boolean wrapped = StarterKits.bagRoute(cid);
            ServerPlayer player = member(helper, "kit_" + cid, cid);
            ClassState state = RCCapabilities.get(player);
            if (state == null || !state.starterBagGranted || !("runicclasses:" + cid).equals(state.starterBagClass)) {
                failures.add(cid + ": the first confirmation must record the grant");
                continue;
            }
            int bags = openBags(player);
            if (wrapped && bags != 1) failures.add(cid + ": expected one Treasure Bags bag, opened " + bags);
            if (!wrapped && bags != 0) failures.add(cid + ": no bag item when the bag route is unavailable");
            List<ItemStack> got = everything(player);
            Map<String, Integer> actual = counts(got);
            Map<String, Integer> wanted = expectedCounts(file, cid, profile);
            if (!actual.equals(wanted)) failures.add(cid + " [" + profile + "]: got " + actual + ", expected " + wanted);
            for (JsonElement e : rows(file, cid, profile)) {
                JsonObject row = e.getAsJsonObject();
                if (!"selected".equals(row.get("outcome").getAsString())) continue;
                ItemStack stack = got.stream().filter(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(row.get("item").getAsString()))
                        .findFirst().orElse(ItemStack.EMPTY);
                if (row.has("color") && !row.get("color").isJsonNull() && stack.getItem() instanceof DyeableLeatherItem dyeable) {
                    int color = Integer.parseInt(row.get("color").getAsString().substring(1), 16);
                    if (dyeable.getColor(stack) != color) failures.add(cid + ": " + row.get("item").getAsString() + " is not dyed " + row.get("color").getAsString());
                }
                if (row.has("nbt") && !row.get("nbt").isJsonNull()) {
                    try {
                        CompoundTag wantedTag = TagParser.parseTag(row.get("nbt").getAsString());
                        for (String key : wantedTag.getAllKeys()) {
                            if (stack.getTag() == null || !wantedTag.get(key).equals(stack.getTag().get(key))) {
                                failures.add(cid + ": " + row.get("item").getAsString() + " lacks " + key + "=" + wantedTag.get(key));
                            }
                        }
                    } catch (Exception ex) {
                        failures.add(cid + ": bad expected nbt " + ex);
                    }
                }
                if ((row.has("ars_spell") && !row.get("ars_spell").isJsonNull())
                        || (row.has("irons_spells") && !row.get("irons_spells").isJsonNull())) {
                    LoadoutDefinition.Candidate candidate = LoadoutManager.snapshot().get(ClassIds.id(cid)).allSlots().stream()
                            .filter(slot -> slot.id().equals(row.get("slot").getAsString()))
                            .flatMap(slot -> slot.candidates().stream())
                            .filter(c -> c.item() != null && c.item().toString().equals(row.get("item").getAsString()))
                            .findFirst().orElseThrow();
                    String presetProblem = StarterMagicItems.verify(stack, candidate);
                    if (presetProblem != null) failures.add(cid + ": " + row.get("item").getAsString() + " " + presetProblem);
                }
            }
            // Re-picking never grants again.
            int bread = actual.getOrDefault("minecraft:bread", 0);
            TestPlayers.choose(player, "classless".equals(cid) ? "wizard" : "classless");
            TestPlayers.choose(player, cid);
            if (counts(everything(player)).getOrDefault("minecraft:bread", 0) != bread) failures.add(cid + ": a re-pick granted again");
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /**
     * Each authored Iron's fallback is more than the right item and NBT: a fresh member's real
     * native cast entry point must pass Iron's checks and Runic Skills' SpellPreCastEvent gate.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void everyIronsStarterSpellPassesItsDayOneCastGate(GameTestHelper helper) {
        if (!ModList.get().isLoaded("irons_spellbooks")) {
            helper.succeed();
            return;
        }
        List<String> failures = new ArrayList<>();
        for (String cid : List.of("cleric", "druid", "sorcerer", "warlock", "wizard")) {
            ServerPlayer player = member(helper, "cast_" + cid, cid);
            LoadoutDefinition def = LoadoutManager.snapshot().get(ClassIds.id(cid));
            LoadoutDefinition.Candidate candidate = def.allSlots().stream()
                    .flatMap(slot -> slot.candidates().stream())
                    .filter(c -> !c.ironsSpells().isEmpty())
                    .findFirst().orElse(null);
            if (candidate == null || candidate.item() == null) {
                failures.add(cid + ": no authored Iron's starter preset");
                continue;
            }
            ItemStack focus = new ItemStack(BuiltInRegistries.ITEM.get(candidate.item()));
            String initialization = StarterMagicItems.initialize(focus, candidate);
            if (initialization != null) {
                failures.add(cid + ": " + initialization);
                continue;
            }
            net.minecraft.world.entity.monster.Zombie target = null;
            if ("druid".equals(cid)) {
                // Root's own pre-cast condition requires a living target; face one so this test
                // isolates day-one affordability and Runic Skills' actual SpellPreCastEvent gate.
                target = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(1, 2, 4));
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            }
            try {
                String casting = com.otectus.runicclasses.gametest.integration.irons.IronsDayOneCast.verify(player, focus);
                if (casting != null) failures.add(cid + ": " + casting);
            } finally {
                if (target != null) target.discard();
            }
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** The resolver itself agrees with the manifest for a fresh member, and the monk's armour passes its own checks. */
    @GameTest(template = EMPTY)
    public static void theResolverMatchesTheManifestAndKeepsTheMonkLight(GameTestHelper helper) {
        JsonObject file = expectedFile();
        String profile = profile();
        ServerPlayer monk = member(helper, "kit_monk_light", "monk");
        LoadoutDefinition def = LoadoutManager.snapshot().get(ClassIds.id("monk"));
        expect(def != null, "the monk loadout is loaded");
        ResolvedLoadout resolved = LoadoutResolver.resolve(def, monk, LoadoutResolver.Settings.fromConfig(), 0);
        for (JsonElement e : rows(file, "monk", profile)) {
            JsonObject row = e.getAsJsonObject();
            ResolvedLoadout.SlotResult slot = resolved.slots().stream().filter(s -> s.slot().id().equals(row.get("slot").getAsString())).findFirst().orElseThrow();
            String outcome = row.get("outcome").getAsString();
            switch (outcome) {
                case "selected" -> expect(slot.status() == ResolvedLoadout.Status.SELECTED
                        && LoadoutResolver.idOf(slot.displayStack()).toString().equals(row.get("item").getAsString()),
                        "monk " + slot.label() + ": expected " + row.get("item") + ", got " + slot.status() + " " + slot.traces());
                case "bare_hands" -> expect(slot.status() == ResolvedLoadout.Status.BARE_HANDS, "monk primary should be bare hands: " + slot.traces());
                default -> { }
            }
        }
        // Wear everything the kit gave: Flowing Step's and Perfect Form's checks must both hold.
        monk.getInventory().clearContent();
        for (ItemStack stack : resolved.stacks()) {
            var slot = net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(stack);
            if (slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR) monk.setItemSlot(slot, stack);
        }
        expect(com.otectus.runicclasses.kit.Combat.lightChest(monk), "the monk outfit keeps lightChest");
        expect(com.otectus.runicclasses.kit.Combat.noHeavyArmor(monk), "the monk outfit keeps noHeavyArmor");
        helper.succeed();
    }

    /** A Fighter bag opened by a Wizard is still the Fighter kit, judged by the Wizard's own skills. */
    @GameTest(template = EMPTY)
    public static void aTransferredBagKeepsItsClassAndUsesTheOpenersSkills(GameTestHelper helper) {
        ServerPlayer wizard = member(helper, "kit_transfer", "wizard");
        wizard.getInventory().clearContent();
        ClassDefinition fighter = ClassDataManager.server().byId(ClassIds.id("fighter"));
        LootTable table = helper.getLevel().getServer().getLootData().getLootTable(fighter.starterBag().lootTable());
        List<ItemStack> loot = table.getRandomItems(new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.THIS_ENTITY, wizard)
                .withParameter(LootContextParams.ORIGIN, wizard.position())
                .withLuck(wizard.getLuck()).create(LootContextParamSets.GIFT));
        Map<String, Integer> got = counts(loot);
        expect(got.containsKey("magistuarmory:wood_heatershield"), "the Fighter shield comes with a Fighter bag: " + got);
        expect(got.containsKey("magistuarmory:wood_shortsword") || got.containsKey("magistuarmory:stone_shortsword"),
                "a Fighter primary comes with a Fighter bag: " + got);
        expect(!got.containsKey("magistuarmory:stone_stylet") && !got.containsKey("magistuarmory:wood_stylet"),
                "not the Wizard's own kit: " + got);
        expect(got.getOrDefault("minecraft:cooked_beef", 0) == 6, "the Fighter supplies: " + got);
        helper.succeed();
    }

    /** Without a player the entry emits no equipment and the supplies still roll. */
    @GameTest(template = EMPTY)
    public static void noPlayerMeansNoEquipment(GameTestHelper helper) {
        ClassDefinition fighter = ClassDataManager.server().byId(ClassIds.id("fighter"));
        LootTable table = helper.getLevel().getServer().getLootData().getLootTable(fighter.starterBag().lootTable());
        // A gift context whose this_entity is not a player (a pack rolling the table for a mob, say).
        net.minecraft.world.entity.monster.Zombie zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        List<ItemStack> loot = table.getRandomItems(new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.THIS_ENTITY, zombie)
                .withParameter(LootContextParams.ORIGIN, zombie.position())
                .create(LootContextParamSets.GIFT));
        zombie.discard();
        Map<String, Integer> got = counts(loot);
        expect(got.getOrDefault("minecraft:bread", 0) == 16, "supplies still roll: " + got);
        expect(got.keySet().stream().noneMatch(k -> k.startsWith("magistuarmory")), "no player-dependent equipment: " + got);
        helper.succeed();
    }

    /** The extension switches change only future selection, toward the authored base fallback. */
    @GameTest(template = EMPTY)
    public static void extensionSwitchesFallBackToEpicKnights(GameTestHelper helper) {
        ServerPlayer player = member(helper, "kit_switch", "fighter");
        LoadoutDefinition fighter = LoadoutManager.snapshot().get(ClassIds.id("fighter"));
        LoadoutDefinition monk = LoadoutManager.snapshot().get(ClassIds.id("monk"));
        ResolvedLoadout noAddon = LoadoutResolver.resolve(fighter, player, new LoadoutResolver.Settings(false, true), 0);
        ResolvedLoadout noJapanese = LoadoutResolver.resolve(monk, player, new LoadoutResolver.Settings(true, false), 0);
        expect(noAddon.stacks().stream().noneMatch(s -> LoadoutResolver.idOf(s).getNamespace().equals("magistuarmoryaddon")),
                "useAddon=false selects no Addon item");
        expect(noAddon.stacks().stream().anyMatch(s -> LoadoutResolver.idOf(s).toString().equals("magistuarmory:gambeson_chestplate")),
                "the chest falls back to the gambeson");
        expect(noJapanese.stacks().stream().noneMatch(s -> LoadoutResolver.idOf(s).getNamespace().equals("epic_knights__japanese_armory")),
                "useJapaneseArmory=false selects no Japanese Armory item");
        ResolvedLoadout.SlotResult primary = noJapanese.slots().stream().filter(s -> s.slot().id().equals("primary")).findFirst().orElseThrow();
        expect(primary.status() == ResolvedLoadout.Status.BARE_HANDS, "the Monk primary falls back to bare hands");
        helper.succeed();
    }

    /** Resolution is deterministic, side-effect free and never shares a mutable stack. */
    @GameTest(template = EMPTY)
    public static void resolutionIsPureAndCopiesStacks(GameTestHelper helper) {
        ServerPlayer player = member(helper, "kit_pure", "bard");
        ClassState state = RCCapabilities.get(player);
        boolean granted = state.starterBagGranted;
        Map<String, Integer> before = counts(everything(player));
        LoadoutDefinition bard = LoadoutManager.snapshot().get(ClassIds.id("bard"));
        ResolvedLoadout one = LoadoutResolver.resolve(bard, player, LoadoutResolver.Settings.fromConfig(), 0);
        List<ItemStack> a = one.stacks();
        List<ItemStack> b = one.stacks();
        ResolvedLoadout two = LoadoutResolver.resolve(bard, player, LoadoutResolver.Settings.fromConfig(), 0);
        expect(counts(a).equals(counts(two.stacks())), "two resolutions agree");
        for (int i = 0; i < a.size(); i++) {
            expect(a.get(i) != b.get(i), "each call hands out new stacks");
            if (a.get(i).getTag() != null) {
                a.get(i).getTag().putString("runicclasses_test", "mutated");
                expect(b.get(i).getTag() == null || !b.get(i).getTag().contains("runicclasses_test"), "tags are not shared");
            }
        }
        expect(one.stacks().stream().noneMatch(s -> s.getTag() != null && s.getTag().contains("runicclasses_test")),
                "the prototypes were not mutated");
        expect(counts(everything(player)).equals(before) && state.starterBagGranted == granted, "resolution changed nothing");
        helper.succeed();
    }

    /** Malformed loadouts are rejected with a file and field path. */
    @GameTest(template = EMPTY)
    public static void malformedLoadoutsAreRejectedWithTheirPath(GameTestHelper helper) {
        ResourceLocation fighter = ClassIds.id("fighter");
        String slot = "{\"id\":\"primary\",\"role\":\"melee\",\"count\":1,\"required\":true,\"actions\":[\"ATTACK\"],\"candidates\":[{\"item\":\"magistuarmory:wood_shortsword\"}]}";
        Map<String, String> cases = new TreeMap<>();
        cases.put("{\"schema_version\":2,\"class\":\"runicclasses:fighter\",\"slots\":[]}", "schema_version");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:wizard\",\"slots\":[]}", "does not match");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot + "," + slot + "]}", "slots[1].id");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("magistuarmory:wood_shortsword", "wood_shortsword") + "]}", "candidates[0].item");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("\"count\":1", "\"count\":0") + "]}", "count");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("\"candidates\":[{\"item\":\"magistuarmory:wood_shortsword\"}]", "\"candidates\":[]") + "]}", "candidates");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("{\"item\":\"magistuarmory:wood_shortsword\"}", "{\"item\":\"magistuarmory:wood_shortsword\",\"nbt\":\"{oops\"}") + "]}", "nbt");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("\"role\":\"melee\"", "\"role\":\"armor\",\"equipment_slot\":\"chest\",\"color\":\"#12345\"").replace("ATTACK", "EQUIP") + "]}", "color");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("{\"item\":\"magistuarmory:wood_shortsword\"}", "{\"empty\":true}") + "]}", "Monk");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("magistuarmory:wood_shortsword", "minecraft:air") + "]}", "air");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[],\"bundles\":[{\"id\":\"ranged\",\"slots\":[]}]}", "bundles[0].slots");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + slot.replace("[\"ATTACK\"]", "[\"USE\"]") + "]}", "must check ATTACK");
        String focus = "{\"id\":\"focus\",\"role\":\"spell_focus\",\"count\":1,\"required\":false,\"actions\":[\"USE\",\"EQUIP\"],\"candidates\":[{\"item\":\"minecraft:stick\"}]}";
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + focus + "]}", "needs an Ars or Iron's preset");
        cases.put("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":[" + focus.replace("{\"item\":\"minecraft:stick\"}",
                "{\"item\":\"minecraft:stick\",\"ars_spell\":{\"name\":\"x\",\"recipe\":[\"ars_nouveau:glyph_projectile\",\"ars_nouveau:glyph_harm\"]}}") + "]}", "requires an ars_nouveau item");
        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, String> c : cases.entrySet()) {
            try {
                LoadoutParser.parse(fighter, JsonParser.parseString(c.getKey()));
                failures.add("accepted: " + c.getKey());
            } catch (LoadoutParser.LoadoutException e) {
                if (!e.getMessage().contains(c.getValue()) || !e.getMessage().contains("starter_loadouts/fighter.json")) {
                    failures.add("wrong message for " + c.getValue() + ": " + e.getMessage());
                }
            }
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** An invalid reload leaves the last valid snapshot live; a valid one after it takes effect. */
    @GameTest(template = EMPTY, batch = "loadout_reload")
    public static void anInvalidReloadKeepsTheLastValidSnapshot(GameTestHelper helper) {
        LoadoutManager.Snapshot live = LoadoutManager.snapshot();
        try {
            Map<ResourceLocation, JsonElement> good = new java.util.LinkedHashMap<>();
            for (ResourceLocation id : LoadoutParser.knownClasses()) good.put(id, LoadoutManager.bundledJson(id));
            Map<ResourceLocation, JsonElement> bad = new java.util.LinkedHashMap<>(good);
            bad.put(ClassIds.id("fighter"), JsonParser.parseString("{\"schema_version\":1,\"class\":\"runicclasses:fighter\",\"slots\":\"x\"}"));
            LoadoutManager.Snapshot rejected = LoadoutManager.commit(bad, Map.of(), true);
            expect(rejected.lastReloadRejected() && rejected.revision() == live.revision(), "a bad set keeps the live revision");
            expect(rejected.get(ClassIds.id("fighter")) == live.get(ClassIds.id("fighter")), "the live fighter loadout stays");
            expect(rejected.problems().stream().anyMatch(p -> p.contains("fighter.json") && p.contains("slots")), "the problem names file and field");
            LoadoutManager.Snapshot accepted = LoadoutManager.commit(good, Map.of(), true);
            expect(!accepted.lastReloadRejected() && accepted.revision() == live.revision() + 1, "a valid follow-up commits");
        } finally {
            LoadoutManager.restore(live);
        }
        helper.succeed();
    }

    /**
     * The gates the catalog states for its items (which the generated manifests and docs rely on) are
     * the requirements Runic Skills actually derived on this server, item by installed item.
     */
    @GameTest(template = EMPTY)
    public static void theCatalogGatesMatchRunicSkills(GameTestHelper helper) {
        JsonObject gates = expectedFile().getAsJsonObject("gates");
        List<String> failures = new ArrayList<>();
        for (String id : gates.keySet()) {
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(id))) continue;
            Map<String, Integer> wanted = new TreeMap<>();
            for (var e : gates.getAsJsonObject(id).entrySet()) wanted.put(e.getKey(), e.getValue().getAsInt());
            Map<String, Integer> actual = new TreeMap<>();
            com.otectus.runicskills.integration.lock.LockAudit.requirements(id)
                    .forEach((skill, level) -> actual.put(skill.toLowerCase(java.util.Locale.ROOT), level));
            if (!actual.equals(wanted)) failures.add(id + ": Runic Skills requires " + actual + ", the catalog says " + wanted);
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** The shipped bags all reach their equipment, and the shipped loadouts are clean on this server. */
    @GameTest(template = EMPTY)
    public static void theShippedDataValidates(GameTestHelper helper) {
        LoadoutValidator.Report report = LoadoutValidator.validate(helper.getLevel().getServer());
        expect(report.loadouts() == 14, "fourteen loadouts, got " + report.loadouts());
        expect(report.route().isEmpty(), "every bag reaches its equipment: " + report.route());
        expect(report.unavailable().isEmpty(), "no installed mod is missing a catalog item: " + report.unavailable());
        expect(report.malformed().stream().noneMatch(l -> l.startsWith("ERROR")), "no malformed loadout: " + report.malformed());
        boolean classlessDefault = RCServerConfig.get(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG, true);
        expect(classlessDefault, "the default keeps Classless consuming the grant");
        helper.succeed();
    }
}
