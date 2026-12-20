package com.otectus.runicclasses.host;

import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Abstraction for class progression, perk/power activation, cooldown storage, and class reconciliation.
 * Implemented by Runic Skills when installed, and by {@link NativeProgressionHost} on standalone Forge.
 */
public interface ProgressionHost {

    /** Summary of a player's progression for UI, tooltips, and diagnostics. */
    record ProgressView(
            String hostId,
            int earnedRank,
            int effectiveRank,
            int maxRank,
            int promotionCostLevels,
            int discountBankHundredths,
            String nextEligiblePerk,
            List<String> enabledPerks,
            List<String> unlockedPerks,
            List<String> equippedPowers,
            Map<String, String> powerStates,
            Map<String, Long> cooldownRemainingTicks
    ) {}

    String id();

    boolean isRunicSkills();

    boolean isHealthy();

    /** Registers mod-bus registries (e.g., RCPerks/RCPowers into Runic Skills) when applicable. */
    default void registerModBus(IEventBus modBus) {}

    /** Installs Forge-bus / runtime hooks (e.g., RunicSkillsHooksInstaller) when applicable. */
    default void registerCommon(IEventBus forgeBus) {}

    /** Installs setup-phase integrations (e.g., WearAvoidance). */
    default void onCommonSetup() {}

    int baseSkillCap();

    boolean isValidSkill(ResourceLocation id);

    List<ClassDefinitionValidator.Problem> validateClassBindings(Map<ResourceLocation, ClassDefinition> definitions);

    void applyTunables(ClassDefinition definition);

    boolean refreshPowerGatesIfChanged();

    int registeredPerkCount();

    int registeredPowerCount();

    boolean perkOn(@Nullable Player player, String perkPath);

    double perkValue(String perkPath, int index);

    boolean perkReady(Player player, String perkPath);

    void startPerkCooldown(Player player, String perkPath, int ticks);

    boolean surviveLocked(Player player);

    void lockSurvive(Player player);

    boolean powerReady(@Nullable Player player, String powerPath);

    boolean startPowerCooldown(ServerPlayer player, String powerPath, long now);

    void firePowerProc(ServerPlayer player, String powerPath, @Nullable Entity target);

    double powerValue(String powerPath, String key, double fallback);

    int powerTicks(String powerPath, String key, int fallback);

    /** Applies a class definition to the player; returns true if anything changed. */
    boolean applyClass(ServerPlayer player, ClassState state, ClassDefinition def);

    /** Undoes the currently applied class from the player, preserving unexpired cooldown debt. */
    void undoClass(ServerPlayer player, ClassState state);

    /** Periodic repair for the currently applied class; returns true if anything changed. */
    boolean ensureClass(ServerPlayer player, ClassState state, ClassDefinition def, boolean afterRespec);

    /** Called on a host respec event. */
    void onRespec(ServerPlayer player);

    /** Reconciles downstream host attributes/titles and syncs the host capability. */
    void syncAfterClassChange(ServerPlayer player, ClassState state);

    /** Stamps crafting bonus durability onto an eligible non-starter item. */
    void applyCraftDurabilityStamp(ItemStack stack, int percent);

    /** Computes wear avoidance fraction [0.0, 0.9] in native mode; 0.0 when Runic Skills owns wear. */
    default double nativeWearAvoidance(ServerPlayer user, ItemStack stack) {
        return 0.0;
    }

    /** Returns an immutable view of progression for commands and native screens. */
    ProgressView describe(ServerPlayer player, ClassState state);

    /** Returns perk paths currently disabled by user choice on this host, if applicable. */
    default Set<String> disabledPerks(ClassState state) {
        return state.nativeProgress.disabledPerks;
    }
}
