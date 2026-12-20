package com.otectus.runicclasses.host;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.data.ClassKit;
import com.otectus.runicclasses.equipment.ClassEquipmentTags;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.kit.Perks;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.perk.handlers.FighterPerks;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Standalone Forge progression backend used when Runic Skills is absent.
 *
 * <p>Implements the specification's native single-track class progression (§6 1B):
 * permanent earned rank starts at 1 (stored as 0..28 increments above the level-8 floor), effective
 * training rank for a real class is {@code max(8, earned)} (8..36), promotions cost 2 vanilla XP
 * levels with hundredths-of-a-level discount accumulation for Bard/Wizard, perks unlock at 8/8/16/16/24/36,
 * and Mark/Seal/Crown unlock in sequence at 13/21/29.
 */
public final class NativeProgressionHost implements ProgressionHost {

    public static final String NATIVE_DURABILITY_TAG = "runicclasses.bonusDurability";

    private static final Set<String> VALID_SKILLS = Set.of(
            "strength", "constitution", "dexterity", "endurance", "intelligence",
            "building", "wisdom", "magic", "fortune", "tinkering");

    private final boolean healthy;
    private final Map<String, ClassKit.PerkSpec> perkSpecs = new HashMap<>();
    private final Map<String, ClassKit.PowerSpec> powerSpecs = new HashMap<>();
    private final Map<String, double[]> perkValues = new ConcurrentHashMap<>();
    private final Map<String, Integer> perkLevels = new ConcurrentHashMap<>();

    public NativeProgressionHost() {
        this(true);
    }

    public NativeProgressionHost(boolean healthy) {
        this.healthy = healthy;
        for (ClassKit.PerkSpec spec : ClassKit.PERKS) {
            perkSpecs.put(spec.path(), spec);
            double[] vals = new double[spec.values().size()];
            for (int i = 0; i < vals.length; i++) vals[i] = spec.values().get(i).value();
            perkValues.put(spec.path(), vals);
            perkLevels.put(spec.path(), spec.level());
        }
        for (ClassKit.PowerSpec spec : ClassKit.POWERS) {
            powerSpecs.put(spec.path(), spec);
        }
    }

    @Override
    public String id() {
        return healthy ? "native" : "runicskills(degraded)";
    }

    @Override
    public boolean isRunicSkills() {
        return false;
    }

    @Override
    public boolean isHealthy() {
        return healthy;
    }

    @Override
    public void registerCommon(IEventBus forgeBus) {
        if (healthy) {
            forgeBus.register(NativeEffectHooks.class);
        }
    }

    @Override
    public int baseSkillCap() {
        return NativeProgress.MAX_RANK;
    }

    @Override
    public boolean isValidSkill(ResourceLocation id) {
        return id != null && "runicskills".equals(id.getNamespace()) && VALID_SKILLS.contains(id.getPath());
    }

    @Override
    public List<ClassDefinitionValidator.Problem> validateClassBindings(Map<ResourceLocation, ClassDefinition> definitions) {
        List<ClassDefinitionValidator.Problem> problems = new ArrayList<>();
        Map<String, String> perkClaims = new HashMap<>();
        Map<String, String> powerClaims = new HashMap<>();
        for (ClassDefinition def : definitions.values()) {
            if (def.isClassless()) continue;
            String who = def.id().toString();
            for (ClassDefinition.PerkBinding binding : def.perks()) {
                ClassKit.PerkSpec spec = perkSpecs.get(binding.path());
                if (spec == null) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " is not known"));
                    continue;
                }
                if (!def.path().equals(spec.classId())) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " belongs to class " + spec.classId()));
                }
                String prior = perkClaims.putIfAbsent(binding.path(), who);
                if (prior != null && !prior.equals(who)) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            "perk " + binding.id() + " is claimed by " + prior + " and " + who));
                }
            }
            if (def.powers() != null) {
                checkPower(problems, who, def, def.powers().mark(), "MARK", powerClaims);
                checkPower(problems, who, def, def.powers().seal(), "SEAL", powerClaims);
                checkPower(problems, who, def, def.powers().crown(), "CROWN", powerClaims);
            }
        }
        return problems;
    }

    private void checkPower(List<ClassDefinitionValidator.Problem> problems, String who, ClassDefinition def,
                            ResourceLocation id, String tier, Map<String, String> claims) {
        ClassKit.PowerSpec spec = powerSpecs.get(id.getPath());
        if (spec == null) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is not known"));
            return;
        }
        if (!tier.equals(spec.tier())) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is tier " + spec.tier() + ", listed as " + tier));
        }
        if (!def.path().equals(spec.classId())) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " belongs to class " + spec.classId()));
        }
        String prior = claims.putIfAbsent(id.getPath(), who);
        if (prior != null && !prior.equals(who)) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    "power " + id + " is claimed by " + prior + " and " + who));
        }
    }

    @Override
    public void applyTunables(ClassDefinition definition) {
        for (ClassDefinition.PerkBinding binding : definition.perks()) {
            ClassKit.PerkSpec spec = perkSpecs.get(binding.path());
            if (spec == null) continue;
            double[] vals = new double[spec.values().size()];
            for (int i = 0; i < vals.length; i++) {
                ClassKit.ValueSpec v = spec.values().get(i);
                vals[i] = binding.values().getOrDefault(v.key(), v.value());
            }
            perkValues.put(binding.path(), vals);
            perkLevels.put(binding.path(), binding.level());
        }
    }

    @Override
    public boolean refreshPowerGatesIfChanged() {
        return false;
    }

    @Override
    public int registeredPerkCount() {
        return perkSpecs.size();
    }

    @Override
    public int registeredPowerCount() {
        return powerSpecs.size();
    }

    @Override
    public boolean perkOn(@Nullable Player player, String perkPath) {
        if (!healthy || player == null) return false;
        ClassKit.PerkSpec spec = perkSpecs.get(perkPath);
        if (spec == null) return false;
        if (!ClassHelper.isMember(player, spec.classId())) return false;
        ClassState state = RCCapabilities.get(player);
        if (state == null || state.futureSchemaQuarantined) return false;
        if (state.nativeProgress.disabledPerks.contains(perkPath)) return false;
        int required = perkLevels.getOrDefault(perkPath, spec.level());
        int effective = state.nativeProgress.effectiveRank(state.hasAppliedClass());
        return spec.starting() || effective >= required;
    }

    @Override
    public double perkValue(String perkPath, int index) {
        double[] vals = perkValues.get(perkPath);
        return vals != null && index >= 0 && index < vals.length ? vals[index] : 0.0;
    }

    @Override
    public boolean perkReady(Player player, String perkPath) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return false;
        long now = player.level().getGameTime();
        return state.cooldownDeadline(perkPath) <= now;
    }

    @Override
    public void startPerkCooldown(Player player, String perkPath, int ticks) {
        ClassState state = RCCapabilities.get(player);
        if (state == null || ticks <= 0) return;
        long now = player.level().getGameTime();
        state.setCooldownUntil(perkPath, now + ticks);
    }

    @Override
    public boolean surviveLocked(Player player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return true;
        return state.cooldownDeadline(Perks.SURVIVE_LOCKOUT) > player.level().getGameTime();
    }

    @Override
    public void lockSurvive(Player player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return;
        state.setCooldownUntil(Perks.SURVIVE_LOCKOUT, player.level().getGameTime() + Perks.SURVIVE_LOCKOUT_TICKS);
        if (player instanceof ServerPlayer sp) RCNetwork.syncState(sp);
    }

    @Override
    public boolean powerReady(@Nullable Player player, String powerPath) {
        if (!healthy || player == null) return false;
        ClassKit.PowerSpec spec = powerSpecs.get(powerPath);
        if (spec == null || !ClassHelper.isMember(player, spec.classId())) return false;
        ClassState state = RCCapabilities.get(player);
        if (state == null || state.futureSchemaQuarantined) return false;
        if (!state.nativeProgress.equippedPowers.contains(powerPath)) return false;
        return isPowerEligible(state, spec);
    }

    public boolean isPowerEligible(ClassState state, ClassKit.PowerSpec spec) {
        if (!state.hasAppliedClass() || !state.appliedPath().equals(spec.classId())) return false;
        int rank = state.nativeProgress.effectiveRank(true);
        return switch (spec.tier()) {
            case "MARK" -> rank >= NativeProgress.MARK_RANK;
            case "SEAL" -> rank >= NativeProgress.SEAL_RANK && hasTierEquipped(state, spec.classId(), "MARK");
            case "CROWN" -> rank >= NativeProgress.CROWN_RANK
                    && hasTierEquipped(state, spec.classId(), "MARK")
                    && hasTierEquipped(state, spec.classId(), "SEAL");
            default -> false;
        };
    }

    private boolean hasTierEquipped(ClassState state, String classId, String tier) {
        for (String equipped : state.nativeProgress.equippedPowers) {
            ClassKit.PowerSpec s = powerSpecs.get(equipped);
            if (s != null && classId.equals(s.classId()) && tier.equals(s.tier())) return true;
        }
        return false;
    }

    @Override
    public boolean startPowerCooldown(ServerPlayer player, String powerPath, long now) {
        ClassState state = RCCapabilities.get(player);
        ClassKit.PowerSpec spec = powerSpecs.get(powerPath);
        if (state == null || spec == null) return false;
        if (state.cooldownDeadline(powerPath) > now) return false;
        state.setCooldownUntil(powerPath, now + Math.max(1, spec.icdTicks()));
        return true;
    }

    @Override
    public void firePowerProc(ServerPlayer player, String powerPath, @Nullable Entity target) {
        // Lightweight native feedback without client coupling.
    }

    @Override
    public double powerValue(String powerPath, String key, double fallback) {
        return fallback;
    }

    @Override
    public int powerTicks(String powerPath, String key, int fallback) {
        return fallback;
    }

    @Override
    public boolean applyClass(ServerPlayer player, ClassState state, ClassDefinition def) {
        if (!healthy) return false;
        state.appliedClass = def.id().toString();
        state.appliedPrimary = def.primary() == null ? "" : def.primary().getPath();
        state.appliedSecondary = def.secondary() == null ? "" : def.secondary().getPath();
        state.appliedStartLevel = def.startLevel();
        state.appliedCapBonus = def.capBonus();
        state.grantPrimary = 0;
        state.grantSecondary = 0;
        state.appliedPerks.clear();
        for (ClassDefinition.PerkBinding b : def.perks()) state.appliedPerks.add(b.path());
        state.appliedPowers.clear();
        if (def.powers() != null) for (ResourceLocation id : def.powers().all()) state.appliedPowers.add(id.getPath());
        // Remove equipped powers belonging to another class.
        state.nativeProgress.equippedPowers.removeIf(p -> !state.appliedPowers.contains(p));
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());
        player.displayClientMessage(Component.translatable("message.runicclasses.class.applied",
                Component.translatable("origin." + def.id().getNamespace() + "." + def.path() + ".name")), true);
        return true;
    }

    @Override
    public void undoClass(ServerPlayer player, ClassState state) {
        // Preserve unexpired cooldownUntil entries and permanent earnedSteps; only unequip powers of old class.
        state.nativeProgress.equippedPowers.removeAll(state.appliedPowers);
        state.clearApplied();
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());
        PerkAttributes.refresh(player);
        player.displayClientMessage(Component.translatable("message.runicclasses.class.cleared"), true);
    }

    @Override
    public boolean ensureClass(ServerPlayer player, ClassState state, ClassDefinition def, boolean afterRespec) {
        boolean changed = state.nativeProgress.equippedPowers.removeIf(p -> !state.appliedPowers.contains(p));
        if (afterRespec && !state.nativeProgress.disabledPerks.isEmpty()) {
            for (ClassDefinition.PerkBinding b : def.perks()) {
                if (b.starting()) changed |= state.nativeProgress.disabledPerks.remove(b.path());
            }
        }
        return changed;
    }

    @Override
    public void onRespec(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return;
        state.nativeProgress.equippedPowers.clear();
        state.bumpRevision();
        PerkAttributes.refresh(player);
        RCNetwork.syncState(player);
    }

    @Override
    public void syncAfterClassChange(ServerPlayer player, ClassState state) {
        ClassHelper.invalidate(player.getUUID());
        PerkAttributes.refresh(player);
        RCNetwork.syncState(player);
    }

    @Override
    public void applyCraftDurabilityStamp(ItemStack stack, int percent) {
        if (!healthy || stack.isEmpty() || !stack.isDamageableItem() || percent <= 0) return;
        if (stack.is(ClassEquipmentTags.STARTER_GEAR)) return;
        int clamped = Math.min(90, percent);
        int existing = stack.getTag() == null ? 0 : stack.getTag().getInt(NATIVE_DURABILITY_TAG);
        if (clamped > existing) stack.getOrCreateTag().putInt(NATIVE_DURABILITY_TAG, clamped);
    }

    @Override
    public double nativeWearAvoidance(ServerPlayer user, ItemStack stack) {
        if (!healthy || user == null || stack.isEmpty()) return 0.0;
        double sum = 0.0;
        // Quartermaster: 10% wear avoidance on equipped armor.
        if (stack.getItem() instanceof ArmorItem && perkOn(user, FighterPerks.QUARTERMASTER)) {
            sum += perkValue(FighterPerks.QUARTERMASTER, 0) / 100.0;
        }
        // Native Keen Edge stamp on eligible crafted non-armor gear.
        if (!(stack.getItem() instanceof ArmorItem) && stack.hasTag()) {
            int stamped = stack.getTag().getInt(NATIVE_DURABILITY_TAG);
            if (stamped > 0) sum += stamped / 100.0;
        }
        // Native Steady Hands: 10% chance to save wear on verified non-starter digging/crafting tools.
        if (!stack.is(ClassEquipmentTags.STARTER_GEAR)
                && (stack.getItem() instanceof DiggerItem || stack.is(ClassEquipmentTags.ARTIFICER_TOOLS))
                && perkOn(user, "cls_artificer_steady_hands")) {
            sum += perkValue("cls_artificer_steady_hands", 0) / 100.0;
        }
        return Math.max(0.0, Math.min(0.90, sum));
    }

    // --- Server-authoritative native progression actions ----------------------------------------

    @Nullable
    public Component promote(ServerPlayer player) {
        if (!healthy) return Component.translatable("message.runicclasses.native.unavailable");
        ClassState state = RCCapabilities.get(player);
        if (state == null || state.futureSchemaQuarantined) {
            return Component.translatable("message.runicclasses.native.quarantined");
        }
        if (!state.hasAppliedClass()) {
            return Component.translatable("message.runicclasses.native.no_class");
        }
        if (!state.nativeProgress.canPromote()) {
            return Component.translatable("message.runicclasses.native.max_rank");
        }
        ClassDefinition def = ClassDataManager.server().byId(ResourceLocation.tryParse(state.appliedClass));
        String primaryName = def != null && def.primary() != null ? def.primary().getPath() : "";
        double discount = KitDispatcher.levelUpDiscount(player, primaryName);
        int cost = state.nativeProgress.nextPromotionCostLevels(discount);
        if (!player.getAbilities().instabuild && player.experienceLevel < cost) {
            return Component.translatable("message.runicclasses.native.need_xp", cost);
        }
        if (!player.getAbilities().instabuild) {
            player.giveExperienceLevels(-cost);
        }
        state.nativeProgress.recordPromotion(discount);
        state.bumpRevision();
        PerkAttributes.refresh(player);
        RCNetwork.syncState(player);
        return null;
    }

    @Nullable
    public Component togglePerk(ServerPlayer player, String perkPath) {
        if (!healthy) return Component.translatable("message.runicclasses.native.unavailable");
        ClassState state = RCCapabilities.get(player);
        if (state == null || state.futureSchemaQuarantined) {
            return Component.translatable("message.runicclasses.native.quarantined");
        }
        ClassKit.PerkSpec spec = perkSpecs.get(perkPath);
        if (spec == null || !state.hasAppliedClass() || !state.appliedPath().equals(spec.classId())) {
            return Component.translatable("message.runicclasses.native.invalid_perk");
        }
        int required = perkLevels.getOrDefault(perkPath, spec.level());
        int effective = state.nativeProgress.effectiveRank(true);
        if (!spec.starting() && effective < required) {
            return Component.translatable("message.runicclasses.native.locked_rank", required);
        }
        if (!state.nativeProgress.disabledPerks.remove(perkPath)) {
            state.nativeProgress.disabledPerks.add(perkPath);
        }
        state.bumpRevision();
        PerkAttributes.refresh(player);
        RCNetwork.syncState(player);
        return null;
    }

    @Nullable
    public Component togglePower(ServerPlayer player, String powerPath) {
        if (!healthy) return Component.translatable("message.runicclasses.native.unavailable");
        ClassState state = RCCapabilities.get(player);
        if (state == null || state.futureSchemaQuarantined) {
            return Component.translatable("message.runicclasses.native.quarantined");
        }
        ClassKit.PowerSpec spec = powerSpecs.get(powerPath);
        if (spec == null || !state.hasAppliedClass() || !state.appliedPath().equals(spec.classId())) {
            return Component.translatable("message.runicclasses.native.invalid_power");
        }
        if (state.nativeProgress.equippedPowers.remove(powerPath)) {
            // Unequipping a lower tier drops dependent higher tiers and clears consumable windows.
            if ("MARK".equals(spec.tier())) {
                state.nativeProgress.equippedPowers.removeIf(p -> {
                    ClassKit.PowerSpec other = powerSpecs.get(p);
                    return other != null && spec.classId().equals(other.classId())
                            && ("SEAL".equals(other.tier()) || "CROWN".equals(other.tier()));
                });
            } else if ("SEAL".equals(spec.tier())) {
                state.nativeProgress.equippedPowers.removeIf(p -> {
                    ClassKit.PowerSpec other = powerSpecs.get(p);
                    return other != null && spec.classId().equals(other.classId()) && "CROWN".equals(other.tier());
                });
            }
            com.otectus.runicclasses.kit.CombatMemory.of(player).closePowerWindows();
            state.bumpRevision();
            RCNetwork.syncState(player);
            return null;
        }
        if (!isPowerEligible(state, spec)) {
            int req = switch (spec.tier()) {
                case "MARK" -> NativeProgress.MARK_RANK;
                case "SEAL" -> NativeProgress.SEAL_RANK;
                default -> NativeProgress.CROWN_RANK;
            };
            return Component.translatable("message.runicclasses.native.locked_power", req);
        }
        // Only one per tier in the active class.
        state.nativeProgress.equippedPowers.removeIf(p -> {
            ClassKit.PowerSpec other = powerSpecs.get(p);
            return other != null && spec.classId().equals(other.classId()) && spec.tier().equals(other.tier());
        });
        state.nativeProgress.equippedPowers.add(powerPath);
        state.bumpRevision();
        RCNetwork.syncState(player);
        return null;
    }

    @Override
    public ProgressView describe(ServerPlayer player, ClassState state) {
        boolean hasClass = state.hasAppliedClass();
        int earned = state.nativeProgress.displayedEarnedRank();
        int effective = state.nativeProgress.effectiveRank(hasClass);
        ClassDefinition def = hasClass ? ClassDataManager.server().byId(ResourceLocation.tryParse(state.appliedClass)) : null;
        String primaryName = def != null && def.primary() != null ? def.primary().getPath() : "";
        double discount = hasClass ? KitDispatcher.levelUpDiscount(player, primaryName) : 0.0;
        int cost = state.nativeProgress.canPromote() ? state.nativeProgress.nextPromotionCostLevels(discount) : 0;

        List<String> enabled = new ArrayList<>();
        List<String> unlocked = new ArrayList<>();
        String nextPerk = "";
        int bestLocked = Integer.MAX_VALUE;
        if (def != null) {
            for (ClassDefinition.PerkBinding b : def.perks()) {
                int req = perkLevels.getOrDefault(b.path(), b.level());
                if (b.starting() || effective >= req) {
                    unlocked.add(b.path());
                    if (!state.nativeProgress.disabledPerks.contains(b.path())) enabled.add(b.path());
                } else if (req < bestLocked) {
                    bestLocked = req;
                    nextPerk = b.path() + "@" + req;
                }
            }
        }
        long now = player.level().getGameTime();
        Map<String, String> powerStates = new LinkedHashMap<>();
        Map<String, Long> remaining = new LinkedHashMap<>();
        if (def != null && def.powers() != null) {
            for (ResourceLocation pid : def.powers().all()) {
                String path = pid.getPath();
                ClassKit.PowerSpec spec = powerSpecs.get(path);
                long cd = Math.max(0L, state.cooldownDeadline(path) - now);
                if (cd > 0) remaining.put(path, cd);
                if (state.nativeProgress.equippedPowers.contains(path)) {
                    powerStates.put(path, cd > 0 ? "cooling" : "equipped");
                } else if (spec != null && isPowerEligible(state, spec)) {
                    powerStates.put(path, "eligible");
                } else {
                    powerStates.put(path, "locked");
                }
            }
        }
        return new ProgressView(id(), earned, effective, NativeProgress.MAX_RANK, cost,
                state.nativeProgress.discountBankHundredths, nextPerk,
                List.copyOf(enabled), List.copyOf(unlocked),
                List.copyOf(state.nativeProgress.equippedPowers),
                Collections.unmodifiableMap(powerStates),
                Collections.unmodifiableMap(remaining));
    }

    /** Optional Forge gameplay hooks active ONLY in native progression mode. */
    public static final class NativeEffectHooks {
        private NativeEffectHooks() {}

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onPickupXp(net.minecraftforge.event.entity.player.PlayerXpEvent.PickupXp event) {
            if (Hosts.progression().isRunicSkills()) return;
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            int value = event.getOrb() == null ? 0 : event.getOrb().value;
            if (value <= 0) return;
            double bonusPct = 0.0;
            if (Perks.on(player, "cls_artificer_field_notes")) {
                bonusPct += Perks.pct("cls_artificer_field_notes", 0);
            }
            if (!com.otectus.runicclasses.integration.irons.IronsSpellsBridge.active()
                    && Perks.on(player, "cls_wizard_arcane_focus")) {
                bonusPct += Perks.pct("cls_wizard_arcane_focus", 0);
            }
            if (bonusPct <= 0.0) return;
            com.otectus.runicclasses.kit.CombatMemory memory = com.otectus.runicclasses.kit.CombatMemory.of(player);
            double total = memory.xpCarry + value * bonusPct;
            int whole = (int) Math.floor(total);
            memory.xpCarry = total - whole;
            if (whole > 0) player.giveExperiencePoints(whole);
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onAnvilRepair(net.minecraftforge.event.entity.player.AnvilRepairEvent event) {
            if (Hosts.progression().isRunicSkills()) return;
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            if (!Perks.on(player, "cls_artificer_tinkers_eye")) return;
            float reduction = (float) Perks.pct("cls_artificer_tinkers_eye", 0);
            if (reduction > 0.0f) {
                event.setBreakChance(Math.max(0.0f, event.getBreakChance() - reduction));
            }
        }
    }
}
