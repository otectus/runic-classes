package com.otectus.runicclasses.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutResolver;
import com.otectus.runicclasses.equipment.LoadoutValidator;
import com.otectus.runicclasses.equipment.ResolvedLoadout;
import com.otectus.runicclasses.integration.treasurebags.TreasureBagsBridge;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.registry.RCPerks;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.RepickService;
import com.otectus.runicclasses.service.StarterBagService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.capabilities.IOriginContainer;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.common.OriginsCommon;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /runicclasses}: {@code info} for anyone about themselves; everything that changes state, or
 * looks at someone else, is permission level 2. The Class Orb is the player path for re-picking;
 * {@code choose} forces the same flow without an item, for testing and support.
 */
public final class RCCommands {

    private static final SuggestionProvider<CommandSourceStack> CLASSES = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        for (ClassDefinition def : ClassDataManager.server().byId().values()) ids.add(def.path());
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private RCCommands() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal(ClassIds.MOD_ID)
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                                .executes(ctx -> info(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("choose").requires(s -> s.hasPermission(2))
                        .executes(ctx -> choose(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> choose(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("class", StringArgumentType.word()).suggests(CLASSES)
                                        .executes(ctx -> set(ctx, EntityArgument.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "class"))))))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> reset(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("bag").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("give")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> bag(ctx, EntityArgument.getPlayer(ctx, "player"), null, false))
                                        .then(Commands.argument("class", StringArgumentType.word()).suggests(CLASSES)
                                                .executes(ctx -> bag(ctx, EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "class"), false))
                                                .then(Commands.literal("force")
                                                        .executes(ctx -> bag(ctx, EntityArgument.getPlayer(ctx, "player"),
                                                                StringArgumentType.getString(ctx, "class"), true)))))))
                .then(Commands.literal("equipment")
                        .then(Commands.literal("preview")
                                .then(Commands.argument("class", StringArgumentType.word()).suggests(CLASSES)
                                        .executes(ctx -> preview(ctx, StringArgumentType.getString(ctx, "class"),
                                                ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> preview(ctx, StringArgumentType.getString(ctx, "class"),
                                                        EntityArgument.getPlayer(ctx, "player"))))))
                        .then(Commands.literal("explain").requires(s -> s.hasPermission(2))
                                .then(Commands.argument("class", StringArgumentType.word()).suggests(CLASSES)
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> explain(ctx, StringArgumentType.getString(ctx, "class"),
                                                        EntityArgument.getPlayer(ctx, "player"))))))
                        .then(Commands.literal("validate").requires(s -> s.hasPermission(2)).executes(RCCommands::equipmentValidate)))
                .then(Commands.literal("validate").requires(s -> s.hasPermission(2)).executes(RCCommands::validate))
                .then(Commands.literal("diagnostics").requires(s -> s.hasPermission(2)).executes(RCCommands::diagnostics)));
    }

    private static int info(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.no_origins"));
            return 0;
        }
        ClassHelper.Selection selection = ClassHelper.selection(player);
        CommandSourceStack source = ctx.getSource();
        Component name = player.getDisplayName();
        source.sendSuccess(() -> Component.translatable("commands.runicclasses.info.header", name,
                Component.literal(selection.kind().name().toLowerCase(java.util.Locale.ROOT))), false);
        source.sendSuccess(() -> Component.translatable("commands.runicclasses.info.selected",
                String.valueOf(selection.origin())), false);
        if (state.hasAppliedClass()) {
            source.sendSuccess(() -> Component.translatable("commands.runicclasses.info.applied", state.appliedClass,
                    state.appliedPrimary, "+" + state.grantPrimary, state.appliedSecondary, "+" + state.grantSecondary,
                    state.appliedCapBonus), false);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.runicclasses.info.none"), false);
        }
        Component bag;
        if (state.starterBagGranted) {
            bag = Component.translatable("commands.runicclasses.info.bag.granted", state.starterBagClass);
        } else if (!state.pendingBagClass.isEmpty()) {
            String problem = StarterBagService.lastProblem(player.getUUID());
            bag = Component.translatable("commands.runicclasses.info.bag.owed", state.pendingBagClass,
                    problem == null ? Component.translatable("commands.runicclasses.info.bag.untried") : problem);
        } else {
            bag = Component.translatable("commands.runicclasses.info.bag.pending");
        }
        source.sendSuccess(() -> Component.translatable("commands.runicclasses.info.bag", bag,
                state.firstClass.isEmpty() ? "-" : state.firstClass), false);
        return 1;
    }

    private static int choose(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        RepickService.Result result = RepickService.repick(player, false);
        if (!result.ok()) {
            ctx.getSource().sendFailure(result.refusal());
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.choose.success", player.getDisplayName()), true);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> ctx, ServerPlayer player, String classPath) {
        ResourceLocation id = classPath.contains(":") ? ResourceLocation.tryParse(classPath) : ClassIds.id(classPath);
        ClassDefinition def = id == null ? null : ClassDataManager.server().byId(id);
        OriginLayer layer = OriginsAPI.getLayersRegistry().get(ClassIds.CLASS_LAYER.location());
        if (def == null || layer == null || !layer.contains(def.origin())) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.set.unknown", classPath));
            return 0;
        }
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.no_origins"));
            return 0;
        }
        boolean hadAll = container.hadAllOrigins();
        container.setOrigin(ClassIds.CLASS_LAYER, ClassIds.originKey(def.origin()));
        container.onChosen(ClassIds.originKey(def.origin()), hadAll);
        OriginsCommon.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), container.getSynchronizationPacket());
        container.synchronize();
        ClassReconciler.reconcile(player);
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.set.success",
                player.getDisplayName(), def.id().toString()), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        if (!RepickService.clear(player, true)) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.no_origins"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.reset.success", player.getDisplayName()), true);
        return 1;
    }

    private static int bag(CommandContext<CommandSourceStack> ctx, ServerPlayer player, String classPath, boolean force)
            throws CommandSyntaxException {
        ClassState state = RCCapabilities.get(player);
        if (state == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.no_origins"));
            return 0;
        }
        ClassDefinition def;
        if (classPath == null && !state.pendingBagClass.isEmpty()) {
            // The kit the player is owed: the class they first qualified with.
            ResourceLocation owed = ResourceLocation.tryParse(state.pendingBagClass);
            def = owed == null ? null : ClassDataManager.server().byId(owed);
            if (def == null) {
                ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.set.unknown", state.pendingBagClass));
                return 0;
            }
        } else if (classPath == null) {
            def = ClassHelper.selection(player).definition();
            if (def == null) {
                ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.bag.no_class", player.getDisplayName()));
                return 0;
            }
        } else {
            ResourceLocation id = classPath.contains(":") ? ResourceLocation.tryParse(classPath) : ClassIds.id(classPath);
            def = id == null ? null : ClassDataManager.server().byId(id);
            if (def == null) {
                ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.set.unknown", classPath));
                return 0;
            }
        }
        if (state.starterBagGranted && !force) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.bag.already", player.getDisplayName()));
            return 0;
        }
        if (!player.isAlive()) {
            // A dead player's inventory is not carried over to the respawned player.
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.bag.dead", player.getDisplayName()));
            return 0;
        }
        StarterBagService.Delivery delivery = StarterBagService.deliver(player, def);
        if (!delivery.delivered()) {
            ctx.getSource().sendFailure(Component.translatable("commands.runicclasses.bag.nothing", def.id().toString(), delivery.problem()));
            return 0;
        }
        // force hands out another kit; the record of the first grant (or of a legacy bag) stays as it is.
        boolean extra = state.starterBagGranted;
        if (!extra) {
            StarterBagService.record(state, def);
            StarterBagService.forget(player.getUUID());
            RCNetwork.syncState(player);
        }
        ClassDefinition finalDef = def;
        String route = delivery.route() == StarterBagService.Route.BAG ? "commands.runicclasses.bag.route.bag" : "commands.runicclasses.bag.route.items";
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.bag.success",
                player.getDisplayName(), finalDef.id().toString(), Component.translatable(route, delivery.items())), true);
        if (delivery.problem() != null) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.bag.not_a_bag", delivery.problem())
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        if (extra) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.bag.extra", state.starterBagClass), false);
        }
        return 1;
    }

    private static int validate(CommandContext<CommandSourceStack> ctx) {
        var snapshot = ClassDataManager.server();
        List<ClassDefinitionValidator.Problem> problems = new ArrayList<>(ClassDataManager.lastProblems());
        problems.addAll(ClassDefinitionValidator.validateOrigins(snapshot.byId()));
        LoadoutValidator.Report equipment = LoadoutValidator.validate(ctx.getSource().getServer());
        for (String line : equipment.malformed()) problems.add(new ClassDefinitionValidator.Problem(
                line.startsWith("ERROR") ? ClassDefinitionValidator.Severity.ERROR : ClassDefinitionValidator.Severity.WARNING, "equipment: " + line));
        for (String line : equipment.unavailable()) problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING, "equipment: " + line));
        for (String line : equipment.route()) problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING, "equipment: " + line));
        if (problems.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.validate.ok", snapshot.byId().size()), false);
            return 1;
        }
        for (ClassDefinitionValidator.Problem problem : problems) {
            ChatFormatting colour = problem.severity() == ClassDefinitionValidator.Severity.ERROR ? ChatFormatting.RED : ChatFormatting.YELLOW;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.validate.problem", problem.toString())
                    .withStyle(colour), false);
        }
        return problems.size();
    }

    private static int diagnostics(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.diagnostics",
                ClassDataManager.server().byId().size(), RCPerks.all().size(), RCPowers.all().size(),
                KitDispatcher.onlineMemberCount(), ClassHelper.memoCount() + CombatMemory.size()), false);
        LoadoutValidator.Report report = LoadoutValidator.validate(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.diagnostics.equipment",
                report.loadouts(), report.revision(), report.malformed().stream().filter(l -> l.startsWith("ERROR")).count(),
                report.unavailable().size(), report.route().size()), false);
        long owed = ctx.getSource().getServer().getPlayerList().getPlayers().stream()
                .map(RCCapabilities::get).filter(s -> s != null && !s.starterBagGranted && !s.pendingBagClass.isEmpty()).count();
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.runicclasses.diagnostics.kits",
                StarterBagService.delivered(), StarterBagService.failedAttempts(), owed), false);
        return 1;
    }

    // ------------------------------------------------------------------------------------ equipment

    private static ResourceLocation classId(String classPath) {
        return classPath.contains(":") ? ResourceLocation.tryParse(classPath) : ClassIds.id(classPath);
    }

    /**
     * A preview: resolves the named kit for a player without giving anything, using any grant or
     * rolling any random pool. Anyone may preview for themselves; another player needs level 2.
     */
    private static int preview(CommandContext<CommandSourceStack> ctx, String classPath, ServerPlayer player) {
        CommandSourceStack source = ctx.getSource();
        if (source.getEntity() != player && !source.hasPermission(2)) {
            source.sendFailure(Component.translatable("commands.runicclasses.equipment.preview.denied"));
            return 0;
        }
        ResourceLocation id = classId(classPath);
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        LoadoutDefinition def = id == null ? null : snapshot.get(id);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.runicclasses.equipment.unknown", classPath));
            return 0;
        }
        ResolvedLoadout resolved = LoadoutResolver.resolve(def, player, LoadoutResolver.Settings.fromConfig(), snapshot.revision());
        source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.header",
                Component.translatable("origin." + id.getNamespace() + "." + id.getPath() + ".name"), player.getDisplayName()), false);
        for (ResolvedLoadout.SlotResult slot : resolved.slots()) {
            switch (slot.status()) {
                case SELECTED -> source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.item",
                        slot.displayStack().getHoverName(), slot.slot().count()), false);
                case BARE_HANDS -> source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.bare",
                        slot.label()), false);
                case UNRESOLVED, SUPPRESSED -> source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.missing",
                        slot.label(), Component.translatable("message.runicclasses.equipment.role." + slot.slot().role().key()))
                        .withStyle(ChatFormatting.YELLOW), false);
                default -> { }
            }
        }
        ClassDefinition classDef = ClassDataManager.server().byId(id);
        if (classDef != null && classDef.starterBag() != null) {
            LoadoutValidator.RouteInfo route = LoadoutValidator.route(source.getServer(), classDef);
            String table = classDef.starterBag().lootTable().toString();
            List<String> fixed = new ArrayList<>();
            boolean variable = route.table() == null || !fixedSupplies(route.table(), fixed);
            if (variable) {
                source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.variable", table, route.tableSource()), false);
            } else {
                source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.preview.supplies", table, String.join(", ", fixed)), false);
            }
        }
        return 1;
    }

    /** Lists a table's fixed supplies (one item, one roll, constant count); false when any pool is random. */
    private static boolean fixedSupplies(com.google.gson.JsonObject table, List<String> out) {
        if (!table.has("pools") || !table.get("pools").isJsonArray()) return false;
        for (var poolElement : table.getAsJsonArray("pools")) {
            if (!poolElement.isJsonObject()) return false;
            var pool = poolElement.getAsJsonObject();
            var entries = pool.has("entries") ? pool.getAsJsonArray("entries") : null;
            if (entries == null || entries.size() != 1 || !entries.get(0).isJsonObject()) return false;
            var entry = entries.get(0).getAsJsonObject();
            String type = entry.has("type") ? entry.get("type").getAsString() : "";
            if ("runicclasses:class_equipment".equals(type)) continue;
            if (!"minecraft:item".equals(type) || pool.has("conditions") || entry.has("conditions")) return false;
            if (!pool.has("rolls") || !pool.get("rolls").isJsonPrimitive() || pool.get("rolls").getAsDouble() != 1.0) return false;
            if (pool.has("bonus_rolls") && (!pool.get("bonus_rolls").isJsonPrimitive() || pool.get("bonus_rolls").getAsDouble() != 0.0)) return false;
            int count = 1;
            if (entry.has("functions")) {
                for (var f : entry.getAsJsonArray("functions")) {
                    var fn = f.getAsJsonObject();
                    if (!"minecraft:set_count".equals(fn.get("function").getAsString()) || !fn.get("count").isJsonPrimitive()) return false;
                    count = fn.get("count").getAsInt();
                }
            }
            ResourceLocation item = ResourceLocation.tryParse(entry.get("name").getAsString());
            String name = item != null && net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(item)
                    ? net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(item).getDescription().getString() : String.valueOf(item);
            out.add(name + " x" + count);
        }
        return true;
    }

    /** Operators: every candidate, why it was taken or skipped, and where the data came from. */
    private static int explain(CommandContext<CommandSourceStack> ctx, String classPath, ServerPlayer player) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = classId(classPath);
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        LoadoutDefinition def = id == null ? null : snapshot.get(id);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.runicclasses.equipment.unknown", classPath));
            return 0;
        }
        LoadoutResolver.Settings settings = LoadoutResolver.Settings.fromConfig();
        ResolvedLoadout resolved = LoadoutResolver.resolve(def, player, settings, snapshot.revision());
        List<String> lines = new ArrayList<>();
        lines.add("Kit " + id + " for " + player.getGameProfile().getName() + ": loadout revision " + snapshot.revision()
                + " from " + snapshot.sources().getOrDefault(id, "?") + ", class data revision " + ClassDataManager.server().revision()
                + ", useAddon=" + settings.useAddon() + ", useJapaneseArmory=" + settings.useJapaneseArmory());
        lines.add("Installed: " + installed("magistuarmory") + ", " + installed("magistuarmoryaddon") + ", "
                + installed("epic_knights__japanese_armory") + ", " + installed("irons_spellbooks") + ", "
                + installed("ars_nouveau") + ", " + installed("treasurebags"));
        if ("bard".equals(id.getPath())) {
            lines.add("Instrument mods: " + installed("genshinstrument") + ", " + installed("immersive_melodies")
                    + ", " + installed("effectiveinstruments"));
        }
        ClassDefinition classDef = ClassDataManager.server().byId(id);
        if (classDef != null && classDef.starterBag() != null) {
            LoadoutValidator.RouteInfo route = LoadoutValidator.route(source.getServer(), classDef);
            lines.add("Bag table " + classDef.starterBag().lootTable() + " from " + route.tableSource() + ": accepted=" + route.accepted()
                    + ", reaches class_equipment=" + route.reachesEquipment() + "; bag type " + classDef.starterBag().bagType()
                    + " from " + route.bagTypeSource() + " opens " + route.bagTypeTable());
            if (classDef.starterBag().bagType() != null && TreasureBagsBridge.isLoaded()) {
                TreasureBagsBridge.BagCheck bag = TreasureBagsBridge.usableBag(classDef.starterBag().bagType(), classDef.starterBag().lootTable());
                lines.add(bag.usable() ? "Delivered as a Treasure Bags bag" : "Delivered as loose items, not a bag: " + bag.reason());
            } else {
                lines.add("Delivered as loose items (" + (classDef.starterBag().bagType() == null ? "no bag type" : "Treasure Bags is not installed") + ")");
            }
        }
        for (ResolvedLoadout.SlotResult slot : resolved.slots()) {
            lines.add(slot.label() + " [" + slot.slot().role().key() + (slot.slot().required() ? ", required" : ", optional")
                    + ", checks " + slot.slot().actions() + "]: " + slot.status());
            for (ResolvedLoadout.Trace trace : slot.traces()) {
                lines.add("  " + (trace.accepted() ? "+ " : "- ") + trace.candidate() + ": " + trace.reason());
            }
        }
        for (String line : lines) source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.explain.line", line), false);
        return resolved.unresolvedRequired().isEmpty() ? 1 : 0;
    }

    private static String installed(String modId) {
        return net.minecraftforge.fml.ModList.get().getModContainerById(modId)
                .map(c -> modId + " " + c.getModInfo().getVersion()).orElse(modId + " absent");
    }

    private static int equipmentValidate(CommandContext<CommandSourceStack> ctx) {
        LoadoutValidator.Report report = LoadoutValidator.validate(ctx.getSource().getServer());
        CommandSourceStack source = ctx.getSource();
        if (report.clean()) {
            source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.validate.ok", report.loadouts()), false);
        }
        for (String line : report.malformed()) source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.validate.line",
                "malformed: " + line).withStyle(line.startsWith("ERROR") ? ChatFormatting.RED : ChatFormatting.YELLOW), false);
        for (String line : report.unavailable()) source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.validate.line",
                "unavailable: " + line).withStyle(ChatFormatting.YELLOW), false);
        for (String line : report.route()) source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.validate.line",
                "bag route: " + line).withStyle(ChatFormatting.YELLOW), false);
        if (!report.absent().isEmpty()) source.sendSuccess(() -> Component.translatable("commands.runicclasses.equipment.validate.line",
                report.absent().size() + " candidate(s) belong to optional mods that are not installed (normal)."), false);
        return report.clean() ? 1 : 0;
    }
}
