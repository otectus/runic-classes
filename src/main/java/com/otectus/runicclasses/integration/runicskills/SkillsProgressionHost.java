package com.otectus.runicclasses.integration.runicskills;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.config.RCCommonConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.ClassEquipmentTags;
import com.otectus.runicclasses.host.ProgressionHost;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.kit.Perks;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.perk.handlers.FighterPerks;
import com.otectus.runicclasses.registry.RCPerks;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.common.durability.WearAvoidance;
import com.otectus.runicskills.common.powers.PowerCooldownDebt;
import com.otectus.runicskills.common.progression.ProgressionService;
import com.otectus.runicskills.common.progression.SkillCapHooks;
import com.otectus.runicskills.common.util.ItemBonusTags;
import com.otectus.runicskills.handler.HandlerCommonConfig;
import com.otectus.runicskills.network.packet.client.SyncSkillCapabilityCP;
import com.otectus.runicskills.registry.RegistryAttributes;
import com.otectus.runicskills.registry.RegistryPerks;
import com.otectus.runicskills.registry.RegistryPowers;
import com.otectus.runicskills.registry.RegistrySkills;
import com.otectus.runicskills.registry.RegistryTitles;
import com.otectus.runicskills.registry.perks.Perk;
import com.otectus.runicskills.registry.powers.Power;
import com.otectus.runicskills.registry.powers.PowerDispatch;
import com.otectus.runicskills.registry.powers.PowerEligibility;
import com.otectus.runicskills.registry.powers.PowerOverridesManager;
import com.otectus.runicskills.registry.powers.PowerTier;
import com.otectus.runicskills.registry.skill.Skill;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runic Skills progression backend. Loaded reflectively only when {@code runicskills} is installed.
 */
public final class SkillsProgressionHost implements ProgressionHost {

    @Override
    public String id() {
        return "runicskills";
    }

    @Override
    public boolean isRunicSkills() {
        return true;
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public void registerModBus(IEventBus modBus) {
        RCPerks.register(modBus);
        RCPowers.register(modBus);
    }

    @Override
    public void registerCommon(IEventBus forgeBus) {
        RunicSkillsHooksInstaller.install();
    }

    @Override
    public void onCommonSetup() {
        WearAvoidance.addContributor((user, stack) -> stack.getItem() instanceof ArmorItem
                && RCPerks.on(user, FighterPerks.QUARTERMASTER) ? RCPerks.value(FighterPerks.QUARTERMASTER, 0) / 100.0 : 0.0);
    }

    @Override
    public int baseSkillCap() {
        return HandlerCommonConfig.HANDLER.instance().skillMaxLevel;
    }

    @Override
    public boolean isValidSkill(ResourceLocation id) {
        return id != null && "runicskills".equals(id.getNamespace()) && RegistrySkills.getSkill(id.getPath()) != null;
    }

    @Override
    public List<ClassDefinitionValidator.Problem> validateClassBindings(Map<ResourceLocation, ClassDefinition> definitions) {
        List<ClassDefinitionValidator.Problem> problems = new ArrayList<>();
        Map<String, String> perkClaims = new HashMap<>();
        Map<String, String> powerClaims = new HashMap<>();
        int skillCap = baseSkillCap();

        for (ClassDefinition def : definitions.values()) {
            if (def.isClassless() || def.primary() == null || def.secondary() == null || def.powers() == null) continue;
            String who = def.id().toString();
            Skill primary = skill(def.primary());
            Skill secondary = skill(def.secondary());

            for (ClassDefinition.PerkBinding binding : def.perks()) {
                String path = binding.path();
                Perk perk = RegistryPerks.PERKS_REGISTRY.get().getValue(binding.id());
                if (perk == null) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " is not registered"));
                    continue;
                }
                if (!def.path().equals(RCPerks.ownerOf(path))) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " is registered for class " + RCPerks.ownerOf(path)));
                }
                Skill gate = binding.gate() == ClassDefinition.Gate.PRIMARY ? primary : secondary;
                if (gate != null && perk.getSkill() != gate) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " belongs to " + perk.getSkill().getName()
                                    + " but is gated on " + gate.getName()));
                }
                int ceiling = skillCap + Math.max(0, def.capBonus());
                if (binding.level() < 1 || binding.level() > ceiling) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            who + ": perk " + binding.id() + " level " + binding.level() + " is outside 1.." + ceiling));
                }
                String prior = perkClaims.putIfAbsent(path, who);
                if (prior != null && !prior.equals(who)) {
                    problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                            "perk " + binding.id() + " is claimed by " + prior + " and " + who));
                }
            }
            ClassDefinition.PowerSet set = def.powers();
            checkPower(problems, who, def, set.mark(), PowerTier.MARK, primary, powerClaims);
            checkPower(problems, who, def, set.seal(), PowerTier.SEAL, primary, powerClaims);
            checkPower(problems, who, def, set.crown(), PowerTier.CROWN, primary, powerClaims);
        }
        return problems;
    }

    private static void checkPower(List<ClassDefinitionValidator.Problem> problems, String who, ClassDefinition def,
                                   ResourceLocation id, PowerTier tier, @Nullable Skill primary, Map<String, String> claims) {
        Power power = RegistryPowers.POWERS_REGISTRY.get().getValue(id);
        if (power == null) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is not registered"));
            return;
        }
        if (power.getTier() != tier) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is a " + power.getTier() + ", listed as " + tier));
        }
        if (!ClassIds.id(def.path()).equals(power.getSchoolId())) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " has school " + power.getSchoolId() + ", expected " + ClassIds.id(def.path())));
        }
        if (primary != null && power.getGoverningSkill() != primary) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is governed by " + power.getGoverningSkill().getName()
                            + ", not the primary stat " + primary.getName()));
        }
        if (!def.path().equals(RCPowers.ownerOf(id.getPath()))) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    who + ": power " + id + " is registered for class " + RCPowers.ownerOf(id.getPath())));
        }
        String prior = claims.putIfAbsent(id.getPath(), who);
        if (prior != null && !prior.equals(who)) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.ERROR,
                    "power " + id + " is claimed by " + prior + " and " + who));
        }
    }

    @Override
    public void applyTunables(ClassDefinition definition) {
        RCPerks.applyTunables(definition);
    }

    @Override
    public boolean refreshPowerGatesIfChanged() {
        return RCPowers.refreshGatesIfChanged();
    }

    @Override
    public int registeredPerkCount() {
        return RCPerks.all().size();
    }

    @Override
    public int registeredPowerCount() {
        return RCPowers.all().size();
    }

    @Override
    public boolean perkOn(@Nullable Player player, String perkPath) {
        return RCPerks.on(player, perkPath);
    }

    @Override
    public double perkValue(String perkPath, int index) {
        return RCPerks.value(perkPath, index);
    }

    @Override
    public boolean perkReady(Player player, String perkPath) {
        SkillCapability cap = SkillCapability.get(player);
        Perk perk = RCPerks.get(perkPath);
        if (cap == null || perk == null || cap.getCooldown(perk) > 0) return false;
        ClassState state = RCCapabilities.get(player);
        return state == null || state.cooldownDeadline(perkPath) <= player.level().getGameTime();
    }

    @Override
    public void startPerkCooldown(Player player, String perkPath, int ticks) {
        SkillCapability cap = SkillCapability.get(player);
        Perk perk = RCPerks.get(perkPath);
        if (cap != null && perk != null && ticks > 0) cap.setCooldown(perk, ticks);
        ClassState state = RCCapabilities.get(player);
        if (state != null && ticks > 0) state.setCooldownUntil(perkPath, player.level().getGameTime() + ticks);
    }

    @Override
    public boolean surviveLocked(Player player) {
        SkillCapability cap = SkillCapability.get(player);
        if (cap == null || cap.getCooldown(Perks.SURVIVE_LOCKOUT) > 0) return true;
        ClassState state = RCCapabilities.get(player);
        return state != null && state.cooldownDeadline(Perks.SURVIVE_LOCKOUT) > player.level().getGameTime();
    }

    @Override
    public void lockSurvive(Player player) {
        SkillCapability cap = SkillCapability.get(player);
        if (cap != null) cap.setCooldown(Perks.SURVIVE_LOCKOUT, Perks.SURVIVE_LOCKOUT_TICKS);
        ClassState state = RCCapabilities.get(player);
        if (state != null) state.setCooldownUntil(Perks.SURVIVE_LOCKOUT, player.level().getGameTime() + Perks.SURVIVE_LOCKOUT_TICKS);
        if (player instanceof ServerPlayer serverPlayer) SyncSkillCapabilityCP.send(serverPlayer);
    }

    @Override
    public boolean powerReady(@Nullable Player player, String powerPath) {
        RegistryObject<Power> object = RCPowers.object(powerPath);
        return player != null && object != null && PowerDispatch.isEquipped(player, object);
    }

    @Override
    public boolean startPowerCooldown(ServerPlayer player, String powerPath, long now) {
        Power power = RCPowers.get(powerPath);
        if (power == null) return false;
        ClassState state = RCCapabilities.get(player);
        // Honor any unexpired persisted cooldown debt even after a class swap round trip (HIGH-03).
        if (state != null && state.cooldownDeadline(powerPath) > now) return false;
        if (!PowerDispatch.checkAndStartCooldown(player, power, now)) return false;
        if (state != null) {
            long rem = PowerCooldownDebt.remaining(player, power, now);
            int fallbackIcd = PowerOverridesManager.icdTicksOr(power, power.defaultIcdTicks);
            state.setCooldownUntil(powerPath, now + Math.max(rem, fallbackIcd));
        }
        return true;
    }

    @Override
    public void firePowerProc(ServerPlayer player, String powerPath, @Nullable Entity target) {
        Power power = RCPowers.get(powerPath);
        if (power != null) PowerDispatch.fireProc(player, power, target);
    }

    @Override
    public double powerValue(String powerPath, String key, double fallback) {
        Power power = RCPowers.get(powerPath);
        return power == null ? fallback : PowerOverridesManager.valueOr(power, key, fallback);
    }

    @Override
    public int powerTicks(String powerPath, String key, int fallback) {
        Power power = RCPowers.get(powerPath);
        return power == null ? fallback : PowerOverridesManager.intValueOr(power, key, fallback);
    }

    @Override
    public boolean applyClass(ServerPlayer player, ClassState state, ClassDefinition def) {
        SkillCapability skills = SkillCapability.get(player);
        Skill primary = skill(def.primary());
        Skill secondary = skill(def.secondary());
        if (skills == null || primary == null || secondary == null) return false;

        int beforeP = skills.getSkillLevel(primary);
        int beforeS = skills.getSkillLevel(secondary);

        // Install cap raise context so raises past baseCap (if configured) are permitted.
        state.appliedClass = def.id().toString();
        state.appliedPrimary = primary.getName();
        state.appliedSecondary = secondary.getName();
        state.appliedStartLevel = def.startLevel();
        state.appliedCapBonus = def.capBonus();
        state.grantPrimary = 0;
        state.grantSecondary = 0;
        ClassHelper.invalidate(player.getUUID());

        int deltaP = raise(player, skills, primary, def.startLevel());
        if (beforeP < def.startLevel() && skills.getSkillLevel(primary) < def.startLevel()) {
            // Refused primary floor: roll back so no partial grant looks settled (HIGH-07).
            if (deltaP > 0) ProgressionService.setSkillLevel(player, primary, beforeP, ProgressionService.Cause.CLASS);
            state.clearApplied();
            ClassHelper.invalidate(player.getUUID());
            return false;
        }
        int deltaS = raise(player, skills, secondary, def.startLevel());
        if (beforeS < def.startLevel() && skills.getSkillLevel(secondary) < def.startLevel()) {
            // Refused secondary floor: roll back both cleanly (HIGH-07).
            if (deltaS > 0) ProgressionService.setSkillLevel(player, secondary, beforeS, ProgressionService.Cause.CLASS);
            if (deltaP > 0) ProgressionService.setSkillLevel(player, primary, beforeP, ProgressionService.Cause.CLASS);
            state.clearApplied();
            ClassHelper.invalidate(player.getUUID());
            return false;
        }

        state.grantPrimary = deltaP;
        state.grantSecondary = deltaS;
        state.appliedPerks.clear();
        for (ClassDefinition.PerkBinding b : def.perks()) state.appliedPerks.add(b.path());
        state.appliedPowers.clear();
        if (def.powers() != null) for (ResourceLocation id : def.powers().all()) state.appliedPowers.add(id.getPath());
        state.pendingStartingPerks.clear();
        for (ClassDefinition.PerkBinding b : def.perks()) {
            if (b.starting()) state.pendingStartingPerks.add(b.path());
        }
        enableStartingPerks(player, skills, state, def, true);
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());

        log("{} became {} (+{} {}, +{} {})", player.getGameProfile().getName(), def.id(),
                state.grantPrimary, primary.getName(), state.grantSecondary, secondary.getName());
        player.displayClientMessage(Component.translatable("message.runicclasses.class.applied",
                Component.translatable("origin." + def.id().getNamespace() + "." + def.path() + ".name")), true);
        return true;
    }

    @Override
    public void undoClass(ServerPlayer player, ClassState state) {
        SkillCapability skills = SkillCapability.get(player);
        String old = state.appliedClass;
        String primaryName = state.appliedPrimary;
        String secondaryName = state.appliedSecondary;
        int grantPrimary = state.grantPrimary;
        int grantSecondary = state.grantSecondary;
        List<String> perks = new ArrayList<>(state.appliedPerks);
        List<String> powers = new ArrayList<>(state.appliedPowers);

        // Preserve any unexpired Power cooldown debt before clearing applied class (HIGH-03).
        long now = player.level().getGameTime();
        if (skills != null) {
            for (String path : powers) {
                Power p = RCPowers.get(path);
                if (p != null) {
                    long rem = PowerCooldownDebt.remaining(player, p, now);
                    if (rem > 0) state.setCooldownUntil(path, now + rem);
                }
            }
        }

        // Clear applied record first so SkillCapHooks reports the base cap during clamp.
        state.clearApplied();
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());

        if (skills != null) {
            lower(player, skills, RegistrySkills.getSkill(primaryName), grantPrimary);
            lower(player, skills, RegistrySkills.getSkill(secondaryName), grantSecondary);
            for (String path : perks) {
                Perk perk = RCPerks.get(path);
                if (perk != null && skills.getPerkRank(perk) > 0) skills.setPerkRank(perk, 0);
            }
            for (String path : powers) {
                skills.unequipUnknownPower(path);
                // Only clear active combat windows; NEVER erase live powerCooldowns (HIGH-03).
                skills.powerWindows.remove(path);
            }
        }
        log("{} left {} (-{} {}, -{} {})", player.getGameProfile().getName(), old,
                grantPrimary, primaryName, grantSecondary, secondaryName);
        player.displayClientMessage(Component.translatable("message.runicclasses.class.cleared"), true);
    }

    @Override
    public boolean ensureClass(ServerPlayer player, ClassState state, ClassDefinition def, boolean afterRespec) {
        SkillCapability skills = SkillCapability.get(player);
        Skill primary = skill(def.primary());
        Skill secondary = skill(def.secondary());
        if (skills == null || primary == null || secondary == null) return false;
        int cap = Math.max(0, def.startLevel() - 1);
        int beforeP = state.grantPrimary;
        int beforeS = state.grantSecondary;
        state.grantPrimary = Math.min(cap, state.grantPrimary + raise(player, skills, primary, def.startLevel()));
        state.grantSecondary = Math.min(cap, state.grantSecondary + raise(player, skills, secondary, def.startLevel()));
        state.grantPrimary = Math.min(state.grantPrimary, Math.max(0, skills.getSkillLevel(primary) - 1));
        state.grantSecondary = Math.min(state.grantSecondary, Math.max(0, skills.getSkillLevel(secondary) - 1));
        boolean changed = beforeP != state.grantPrimary || beforeS != state.grantSecondary;
        if (afterRespec) {
            for (ClassDefinition.PerkBinding b : def.perks()) {
                if (b.starting()) state.pendingStartingPerks.add(b.path());
            }
        }
        // Only retry explicitly pending starting perks — never override voluntary user toggles (HIGH-07).
        if (!state.pendingStartingPerks.isEmpty()) {
            changed |= enableStartingPerks(player, skills, state, def, false);
        }
        return changed;
    }

    @Override
    public void onRespec(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        SkillCapability skills = SkillCapability.get(player);
        if (state == null || skills == null || !state.hasAppliedClass()) return;
        ClassDefinition def = ClassHelper.selection(player).definition();
        if (def == null || def.isClassless() || !ClassReconciler.matches(state, def)) {
            ClassReconciler.reconcile(player);
            return;
        }
        state.grantPrimary = 0;
        state.grantSecondary = 0;
        ensureClass(player, state, def, true);
        syncAfterClassChange(player, state);
    }

    @Override
    public void syncAfterClassChange(ServerPlayer player, ClassState state) {
        ClassHelper.invalidate(player.getUUID());
        RegistryAttributes.modifierAttributes(player);
        RegistryTitles.syncTitles(player);
        PerkAttributes.refresh(player);
        SyncSkillCapabilityCP.send(player);
        RCNetwork.syncState(player);
    }

    @Override
    public void applyCraftDurabilityStamp(ItemStack stack, int percent) {
        if (stack.isEmpty() || percent <= 0 || stack.is(ClassEquipmentTags.STARTER_GEAR)) return;
        ItemBonusTags.stamp(stack, ItemBonusTags.BONUS_DURABILITY, percent);
    }

    @Override
    public ProgressView describe(ServerPlayer player, ClassState state) {
        SkillCapability skills = SkillCapability.get(player);
        ClassDefinition def = state.hasAppliedClass()
                ? ClassDataManager.server().byId(ResourceLocation.tryParse(state.appliedClass)) : null;
        int primaryLv = 1;
        int maxLv = baseSkillCap();
        List<String> enabled = new ArrayList<>();
        List<String> unlocked = new ArrayList<>();
        List<String> equipped = new ArrayList<>();
        Map<String, String> powerStates = new LinkedHashMap<>();
        Map<String, Long> cooldowns = new LinkedHashMap<>();
        String nextPerk = "";

        if (skills != null && def != null && !def.isClassless()) {
            Skill prim = skill(def.primary());
            if (prim != null) {
                primaryLv = skills.getSkillLevel(prim);
                maxLv = SkillCapHooks.skillCap(player, prim);
            }
            int smallestGap = Integer.MAX_VALUE;
            for (ClassDefinition.PerkBinding b : def.perks()) {
                Perk perk = RCPerks.get(b.path());
                if (perk == null) continue;
                int skillLv = skills.getSkillLevel(perk.getSkill());
                if (skillLv >= b.level()) {
                    unlocked.add(b.path());
                    if (skills.getPerkRank(perk) > 0) enabled.add(b.path());
                } else {
                    int gap = b.level() - skillLv;
                    if (gap < smallestGap) {
                        smallestGap = gap;
                        nextPerk = b.path() + " (" + perk.getSkill().getName() + " " + skillLv + "/" + b.level() + ")";
                    }
                }
            }
            long now = player.level().getGameTime();
            if (def.powers() != null) {
                for (ResourceLocation pid : def.powers().all()) {
                    String path = pid.getPath();
                    Power p = RCPowers.get(path);
                    if (p == null) continue;
                    long rem = Math.max(PowerCooldownDebt.remaining(player, p, now),
                            Math.max(0L, state.cooldownDeadline(path) - now));
                    if (rem > 0) cooldowns.put(path, rem);
                    boolean isEq = skills.isPowerEquipped(p);
                    if (isEq) equipped.add(path);
                    PowerEligibility.Result res = PowerEligibility.evaluateActive(player, p);
                    if (isEq) {
                        powerStates.put(path, rem > 0 ? "cooling" : (res.eligible() ? "equipped" : "inactive:" + res.reason().name().toLowerCase()));
                    } else if (res.eligible()) {
                        powerStates.put(path, "eligible");
                    } else {
                        powerStates.put(path, "locked:" + res.reason().name().toLowerCase() + "(" + res.actual() + "/" + res.required() + ")");
                    }
                }
            }
        }
        return new ProgressView(id(), primaryLv, primaryLv, maxLv, 0, 0, nextPerk,
                List.copyOf(enabled), List.copyOf(unlocked), List.copyOf(equipped),
                Collections.unmodifiableMap(powerStates), Collections.unmodifiableMap(cooldowns));
    }

    private static int raise(ServerPlayer player, SkillCapability skills, Skill skill, int startLevel) {
        int before = skills.getSkillLevel(skill);
        if (before >= startLevel) return 0;
        ProgressionService.Outcome outcome =
                ProgressionService.setSkillLevel(player, skill, startLevel, ProgressionService.Cause.CLASS);
        if (!outcome.changed()) {
            log("class grant of {} {} for {} was refused: {}", skill.getName(), startLevel,
                    player.getGameProfile().getName(), outcome.denial());
            return 0;
        }
        return Math.max(0, outcome.current() - before);
    }

    private static void lower(ServerPlayer player, SkillCapability skills, @Nullable Skill skill, int grant) {
        if (skill == null) return;
        int level = skills.getSkillLevel(skill);
        int target = Math.max(1, level - Math.max(0, grant));
        target = Math.min(target, SkillCapHooks.skillCap(player, skill));
        if (target != level) ProgressionService.setSkillLevel(player, skill, target, ProgressionService.Cause.CLASS);
    }

    private static boolean enableStartingPerks(ServerPlayer player, SkillCapability skills, ClassState state,
                                               ClassDefinition def, boolean initial) {
        boolean changed = false;
        for (ClassDefinition.PerkBinding binding : def.perks()) {
            if (!binding.starting()) continue;
            if (!initial && !state.pendingStartingPerks.contains(binding.path())) continue;
            Perk perk = RCPerks.get(binding.path());
            if (perk == null) {
                state.pendingStartingPerks.remove(binding.path());
                continue;
            }
            if (skills.getPerkRank(perk) > 0) {
                state.pendingStartingPerks.remove(binding.path());
                continue;
            }
            int cap = RegistryPerks.effectivePerkCap(skills);
            if (cap > 0 && RegistryPerks.countEnabledPerks(skills) >= cap) {
                state.pendingStartingPerks.add(binding.path());
                continue;
            }
            skills.setPerkRank(perk, 1);
            state.pendingStartingPerks.remove(binding.path());
            changed = true;
        }
        return changed;
    }

    @Nullable
    private static Skill skill(@Nullable ResourceLocation id) {
        return id == null ? null : RegistrySkills.getSkill(id.getPath());
    }

    private static void log(String message, Object... args) {
        if (RCCommonConfig.debug()) RunicClasses.LOGGER.info(message, args);
        else RunicClasses.LOGGER.debug(message, args);
    }
}
