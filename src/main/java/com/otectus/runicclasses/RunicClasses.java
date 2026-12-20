package com.otectus.runicclasses;

import com.mojang.logging.LogUtils;
import com.otectus.runicclasses.command.RCCommands;
import com.otectus.runicclasses.config.RCCommonConfig;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.StarterMagicItems;
import com.otectus.runicclasses.event.ClassLifecycleHandler;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.integration.instruments.InstrumentIntegration;
import com.otectus.runicclasses.integration.irons.IronsSpellsBridge;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.kit.Kits;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.registry.RCEffects;
import com.otectus.runicclasses.registry.RCItems;
import com.otectus.runicclasses.registry.RCLootEntries;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Runic Classes: standalone Forge 1.20.1 RPG class system with optional Origins and Runic Skills hosts.
 */
@Mod(ClassIds.MOD_ID)
public final class RunicClasses {

    public static final String MOD_ID = ClassIds.MOD_ID;
    public static final Logger LOGGER = LogUtils.getLogger();

    public RunicClasses() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, RCServerConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RCCommonConfig.SPEC);

        // Select optional host adapters BEFORE registering mod-bus entries.
        Hosts.init();

        RCItems.register(modBus);
        RCEffects.register(modBus);
        RCLootEntries.register(modBus);
        Hosts.progression().registerModBus(modBus);
        modBus.addListener(RCCapabilities::register);
        modBus.addListener(this::commonSetup);

        IEventBus forge = MinecraftForge.EVENT_BUS;
        Hosts.progression().registerCommon(forge);
        Kits.registerAll();

        forge.addGenericListener(Entity.class, RCCapabilities::attach);
        forge.register(ClassLifecycleHandler.class);
        forge.register(KitDispatcher.class);
        forge.addListener(RCCommands::register);
        IronsSpellsBridge.init();
        InstrumentIntegration.init();
        StarterMagicItems.init();

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.otectus.runicclasses.client.RCClient.init(modBus));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            RCNetwork.register();
            Kits.commonSetup();
            Hosts.progression().onCommonSetup();
        });
    }
}
