package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.service.ClassHelper;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-side wiring. Never links Runic Skills or Origins directly: the Skills-screen badge is
 * installed reflectively only when Runic Skills is loaded.
 */
public final class RCClient {

    private static int ticks;

    private RCClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RCClient::onClientSetup);
        modBus.addListener(RCClient::onReloadListeners);

        MinecraftForge.EVENT_BUS.addListener(RCClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(RCClient::onLoggingOut);
        if (Hosts.skillsLoaded()) {
            try {
                Class.forName("com.otectus.runicclasses.client.SkillsScreenClassBadge")
                        .getMethod("register")
                        .invoke(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            }
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(StarterItemProperties::register);
    }

    private static void onReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ClassIconCache.onResourceReload());
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientPackets.flushPending();
        if (++ticks % 100 == 0) Hosts.progression().refreshPowerGatesIfChanged();
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClassDataManager.clearClient();
        ClientPackets.forgetAll();
        ClassHelper.clearClient();
    }
}
