package com.otectus.runicclasses.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.event.ClassLifecycleHandler;
import com.otectus.runicclasses.service.ClassReconciler;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.capabilities.IOriginContainer;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.common.network.C2SChooseOrigin;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Test players with a live in-memory connection (the Runic Skills harness's approach): packets the
 * mod and Origins send are written to an {@link EmbeddedChannel} instead of a socket, so a test can
 * count what was actually sent.
 *
 * <p>Three kinds: {@link #connected} (a deterministic name, never in the player list, for the older
 * tests), {@link #fresh} (a random UUID no earlier run has seen) and {@link #online} (a real login
 * through {@code PlayerList.placeNewPlayer}: every login listener runs, Silent Lib's included, and
 * {@link #logOut} saves the player into the world's {@code playerdata} like a real disconnect).
 * Neither kind is ticked by a connection, so {@link #periodicPass} stands in for the ten-tick check.
 */
final class TestPlayers {

    private static final Map<UUID, EmbeddedChannel> CHANNELS = new ConcurrentHashMap<>();

    private TestPlayers() {}

    static ServerPlayer connected(GameTestHelper helper, String name) {
        return connected(helper, new GameProfile(UUID.nameUUIDFromBytes(("runicclasses-gametest:" + name).getBytes()), name));
    }

    /** A player no earlier test or run has seen, never in the player list. */
    static ServerPlayer fresh(GameTestHelper helper, String name) {
        ServerPlayer player = connected(helper, new GameProfile(UUID.randomUUID(), name));
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        return player;
    }

    static ServerPlayer connected(GameTestHelper helper, GameProfile profile) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        CHANNELS.put(profile.getId(), new EmbeddedChannel(connection));
        new ServerGamePacketListenerImpl(level.getServer(), connection, player);
        return player;
    }

    /** A real login of a profile no earlier run has seen. */
    static ServerPlayer online(GameTestHelper helper, String name) {
        return online(helper, new GameProfile(UUID.randomUUID(), name), null);
    }

    /**
     * A real login: in the player list and the level, every {@code PlayerLoggedInEvent} listener run.
     * {@code beforeLogin} edits the entity first (what an earlier session would have saved).
     */
    static ServerPlayer online(GameTestHelper helper, GameProfile profile, @Nullable Consumer<ServerPlayer> beforeLogin) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile);
        if (beforeLogin != null) beforeLogin.accept(player);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        CHANNELS.put(profile.getId(), new EmbeddedChannel(connection));
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    /** Disconnects an {@link #online} player: the logout listeners run and the player is saved. */
    static void logOut(@Nullable ServerPlayer player) {
        if (player == null) return;
        var server = player.getServer();
        if (server != null && server.getPlayerList().getPlayer(player.getUUID()) == player) server.getPlayerList().remove(player);
        CHANNELS.remove(player.getUUID());
    }

    static IOriginContainer container(ServerPlayer player) {
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) throw new GameTestAssertException("player has no Origins container");
        return container;
    }

    /** Origins' own human: no powers, so it cannot change health or damage under a test. */
    private static final ResourceLocation NEUTRAL = new ResourceLocation("origins", "human");

    /**
     * Chooses an origin on every active layer except the class layer, as a finished heritage/race flow
     * would. Deterministic: the power-free human where a layer offers it, else the lowest id — the
     * layer's origin set has no order, and a random origin changed max health between runs.
     */
    static void completeOtherLayers(ServerPlayer player) {
        IOriginContainer container = container(player);
        for (Holder.Reference<OriginLayer> layer : OriginsAPI.getActiveLayers()) {
            if (layer.key().equals(ClassIds.CLASS_LAYER) || container.hasOrigin(layer)) continue;
            ResourceKey<Origin> pick = null;
            for (Holder<Origin> origin : layer.value().origins(player)) {
                if (origin.unwrapKey().isEmpty() || !origin.value().isChoosable()) continue;
                ResourceKey<Origin> key = origin.unwrapKey().get();
                if (key.location().equals(NEUTRAL)) {
                    pick = key;
                    break;
                }
                if (pick == null || key.location().toString().compareTo(pick.location().toString()) < 0) pick = key;
            }
            if (pick != null) container.setOrigin(layer.key(), pick);
        }
    }

    /** Puts the player in {@code classPath} ({@code classless} included) and reconciles. */
    static void choose(ServerPlayer player, String classPath) {
        IOriginContainer container = container(player);
        ResourceKey<Origin> key = com.otectus.runicclasses.integration.origins.OriginsKeyFactory.originKey(
                new ResourceLocation(ClassIds.MOD_ID, classPath));
        container.setOrigin(ClassIds.CLASS_LAYER, key);
        ClassReconciler.reconcile(player);
    }

    static void clearClass(ServerPlayer player) {
        container(player).setOrigin(ClassIds.CLASS_LAYER, ClassIds.EMPTY_ORIGIN);
        ClassReconciler.reconcile(player);
    }

    /**
     * The confirm a player makes on the Origins class screen: Origins' own server handler for its
     * {@code C2SChooseOrigin} packet, with this player as the sender. It validates the layer and the
     * origin, sets it, re-checks auto-choosing layers, fires {@code onChosen} and synchronises. Nothing
     * of Runic Classes runs here: the grant comes from the next {@link #periodicPass}.
     */
    static void chooseViaOrigins(ServerPlayer player, String classPath) {
        new C2SChooseOrigin(ClassIds.CLASS_LAYER.location(), ClassIds.id(classPath)).handle(() -> context(player));
        if (!ClassIds.id(classPath).equals(container(player).getOrigin(ClassIds.CLASS_LAYER).location())) {
            throw new GameTestAssertException("Origins refused " + classPath + " for " + player.getGameProfile().getName());
        }
    }

    private static NetworkEvent.Context context(ServerPlayer player) {
        try {
            Constructor<NetworkEvent.Context> constructor =
                    NetworkEvent.Context.class.getDeclaredConstructor(Connection.class, NetworkDirection.class, int.class);
            constructor.setAccessible(true);
            return constructor.newInstance(player.connection.connection, NetworkDirection.PLAY_TO_SERVER, 0);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("cannot build a network context: " + e);
        }
    }

    /** One run of Runic Classes' periodic check (every ten ticks on a real server), for this player now. */
    static void periodicPass(ServerPlayer player) {
        player.tickCount = player.tickCount - Math.floorMod(player.tickCount, 10) + 5;
        ClassLifecycleHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    // ------------------------------------------------------------------------------- packets sent

    static EmbeddedChannel channel(ServerPlayer player) {
        EmbeddedChannel channel = CHANNELS.get(player.getUUID());
        if (channel == null) throw new GameTestAssertException("no recorded channel for " + player.getGameProfile().getName());
        return channel;
    }

    /** Packets written to the player so far. */
    static int sent(ServerPlayer player) {
        return channel(player).outboundMessages().size();
    }

    /** Every system chat message sent to the player so far, oldest first. */
    static List<Component> chat(ServerPlayer player) {
        List<Component> out = new ArrayList<>();
        for (Object message : channel(player).outboundMessages()) {
            if (message instanceof ClientboundSystemChatPacket packet && !packet.overlay()) out.add(packet.content());
        }
        return out;
    }

    /** How many chat messages sent to the player carry {@code key}. */
    static long chatWith(ServerPlayer player, String key) {
        return chat(player).stream().filter(c -> keys(c).contains(key)).count();
    }

    /** Every translation key in a component, its arguments and siblings included. */
    static Set<String> keys(Component component) {
        Set<String> out = new LinkedHashSet<>();
        collect(component, out);
        return out;
    }

    private static void collect(Component component, Set<String> out) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            out.add(translatable.getKey());
            for (Object arg : translatable.getArgs()) if (arg instanceof Component c) collect(c, out);
        }
        for (Component sibling : component.getSiblings()) collect(sibling, out);
    }
}
