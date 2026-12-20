package com.otectus.runicclasses.host;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Central optional-host selector. Instantiates Origins and Runic Skills adapters reflectively ONLY when
 * those mods are loaded via {@link ModList}; never names any Origins or Runic Skills type directly.
 *
 * <p>Distinguishes absent from installed-but-incompatible: if an optional host is present but its
 * adapter fails to link, the failure is logged once, recorded in {@link #diagnostics()}, and any
 * Runic Skills equipment gate fails closed rather than unlocking gated items.
 */
public final class Hosts {

    public static final String MOD_ORIGINS = "origins";
    public static final String MOD_RUNIC_SKILLS = "runicskills";

    private static volatile boolean initialized;
    private static volatile SelectionHost selection;
    private static volatile ProgressionHost progression;
    private static volatile EquipmentGate equipmentGate = NativeEquipmentGate.ALLOW_ALL;
    private static volatile CombatHost combat;
    private static volatile boolean originsInstalled;
    private static volatile boolean skillsInstalled;
    private static final List<String> DIAGNOSTICS = Collections.synchronizedList(new ArrayList<>());

    private Hosts() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        ModList mods = ModList.get();
        originsInstalled = mods != null && mods.isLoaded(MOD_ORIGINS);
        skillsInstalled = mods != null && mods.isLoaded(MOD_RUNIC_SKILLS);

        if (originsInstalled) {
            try {
                selection = (SelectionHost) Class.forName("com.otectus.runicclasses.integration.origins.OriginsSelectionHost")
                        .getDeclaredConstructor().newInstance();
                RunicClasses.LOGGER.info("Origins detected: class selection uses the runicclasses:class Origins layer.");
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                selection = new DegradedOriginsSelectionHost(e.toString());
                String msg = "Origins is installed but its adapter failed to load (" + e + "); class selection is paused until repaired.";
                DIAGNOSTICS.add(msg);
                RunicClasses.LOGGER.error(msg, e);
            }
        } else {
            selection = new NativeSelectionHost();
            RunicClasses.LOGGER.info("Origins absent: Runic Classes is using native Forge class selection.");
        }

        if (skillsInstalled) {
            try {
                progression = (ProgressionHost) Class.forName("com.otectus.runicclasses.integration.runicskills.SkillsProgressionHost")
                        .getDeclaredConstructor().newInstance();
                equipmentGate = (EquipmentGate) Class.forName("com.otectus.runicclasses.integration.runicskills.SkillsEquipmentGate")
                        .getDeclaredConstructor().newInstance();
                combat = (CombatHost) Class.forName("com.otectus.runicclasses.integration.runicskills.SkillsCombatHost")
                        .getDeclaredConstructor().newInstance();
                RunicClasses.LOGGER.info("Runic Skills detected: class Perks, Powers, Aptitude grants and equipment gates delegate to Runic Skills.");
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                progression = new NativeProgressionHost(false);
                equipmentGate = NativeEquipmentGate.FAIL_CLOSED;
                combat = new NativeCombatHost();
                String msg = "Runic Skills is installed but its adapter failed to load (" + e + "); equipment gates fail closed until repaired.";
                DIAGNOSTICS.add(msg);
                RunicClasses.LOGGER.error(msg, e);
            }
        } else {
            progression = new NativeProgressionHost(true);
            equipmentGate = NativeEquipmentGate.ALLOW_ALL;
            combat = new NativeCombatHost();
            RunicClasses.LOGGER.info("Runic Skills absent: Runic Classes is using native Forge progression.");
        }
    }

    public static SelectionHost selection() {
        if (!initialized) init();
        return selection;
    }

    public static ProgressionHost progression() {
        if (!initialized) init();
        return progression;
    }

    public static EquipmentGate equipmentGate() {
        if (!initialized) init();
        return equipmentGate;
    }

    public static CombatHost combat() {
        if (!initialized) init();
        return combat;
    }

    public static boolean originsLoaded() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded(MOD_ORIGINS);
    }

    public static boolean skillsLoaded() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded(MOD_RUNIC_SKILLS);
    }

    public static List<String> diagnostics() {
        synchronized (DIAGNOSTICS) {
            return List.copyOf(DIAGNOSTICS);
        }
    }

    /**
     * Builds the {@code runicclasses:class} ResourceKey for {@link ClassIds#CLASS_LAYER}.
     * Uses Origins' real registry key when Origins is loaded; creates a matching neutral key otherwise
     * so {@link ClassIds} never links any Origins class at startup.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ResourceKey createClassLayerKey() {
        if (originsLoaded()) {
            try {
                return (ResourceKey) Class.forName("com.otectus.runicclasses.integration.origins.OriginsKeyFactory")
                        .getMethod("classLayer").invoke(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                RunicClasses.LOGGER.warn("Could not obtain Origins layer registry key via adapter: {}", e.toString());
            }
        }
        ResourceKey registry = ResourceKey.createRegistryKey(new ResourceLocation(MOD_ORIGINS, "origin_layer"));
        return ResourceKey.create(registry, new ResourceLocation(ClassIds.MOD_ID, "class"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ResourceKey createEmptyOriginKey() {
        if (originsLoaded()) {
            try {
                return (ResourceKey) Class.forName("com.otectus.runicclasses.integration.origins.OriginsKeyFactory")
                        .getMethod("emptyOrigin").invoke(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                RunicClasses.LOGGER.warn("Could not obtain Origins empty origin key via adapter: {}", e.toString());
            }
        }
        ResourceKey registry = ResourceKey.createRegistryKey(new ResourceLocation(MOD_ORIGINS, "origin"));
        return ResourceKey.create(registry, new ResourceLocation(MOD_ORIGINS, "empty"));
    }
}
