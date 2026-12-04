package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

/**
 * Optional-mod boundary for starter spell items. Common code never links a magic-mod type: each
 * implementation is loaded by name only after Forge confirms its mod is present, then uses that
 * mod's public, typed API to create and read back the authored preset.
 */
public final class StarterMagicItems {

    public interface Impl {
        void initialize(ItemStack stack, LoadoutDefinition.Candidate candidate);

        @Nullable
        String verify(ItemStack stack, LoadoutDefinition.Candidate candidate);

    }

    private static final Map<String, Impl> IMPLEMENTATIONS = new HashMap<>();

    private StarterMagicItems() {}

    public static void init() {
        installIfLoaded("ars_nouveau", "com.otectus.runicclasses.integration.ars.ArsStarterItems");
        installIfLoaded("irons_spellbooks", "com.otectus.runicclasses.integration.irons.IronsStarterItems");
    }

    private static void installIfLoaded(String modId, String className) {
        if (!ModList.get().isLoaded(modId)) return;
        try {
            Class.forName(className).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            Throwable cause = e instanceof InvocationTargetException invocation && invocation.getCause() != null
                    ? invocation.getCause() : e;
            RunicClasses.LOGGER.error("{} is installed but its starter-magic bridge failed to load; "
                    + "affected focus candidates will be skipped.", modId, cause);
        }
    }

    public static void register(String modId, Impl implementation) {
        IMPLEMENTATIONS.put(modId, implementation);
    }

    /** Returns {@code null} on success, otherwise why the resolver skipped this candidate. */
    @Nullable
    public static String initialize(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        Impl implementation = implementation(candidate);
        if (implementation == null) return candidate.arsSpell() == null && candidate.ironsSpells().isEmpty()
                ? null : "starter magic bridge is unavailable";
        ItemStack working = stack.copy();
        try {
            implementation.initialize(working, candidate);
            String mismatch = implementation.verify(working, candidate);
            if (mismatch != null) throw new IllegalArgumentException(mismatch);
            stack.setTag(working.getTag() == null ? null : working.getTag().copy());
            return null;
        } catch (LinkageError | RuntimeException e) {
            return problem("cannot initialize starter magic", e);
        }
    }

    /** Native readback used by resolution and runtime tests. */
    @Nullable
    public static String verify(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        Impl implementation = implementation(candidate);
        if (implementation == null) return candidate.arsSpell() == null && candidate.ironsSpells().isEmpty()
                ? null : "starter magic bridge is unavailable";
        try {
            return implementation.verify(stack, candidate);
        } catch (LinkageError | RuntimeException e) {
            return problem("native preset readback failed", e);
        }
    }

    @Nullable
    private static Impl implementation(LoadoutDefinition.Candidate candidate) {
        if (candidate.arsSpell() != null) return IMPLEMENTATIONS.get("ars_nouveau");
        if (!candidate.ironsSpells().isEmpty()) return IMPLEMENTATIONS.get("irons_spellbooks");
        return null;
    }

    private static String problem(String prefix, Throwable failure) {
        return prefix + ": " + failure.getClass().getSimpleName()
                + (failure.getMessage() == null ? "" : " (" + failure.getMessage() + ")");
    }
}
