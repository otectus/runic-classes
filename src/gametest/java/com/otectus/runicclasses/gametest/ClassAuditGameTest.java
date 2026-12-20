package com.otectus.runicclasses.gametest;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionParser;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.data.ClassKit;
import com.otectus.runicclasses.integration.irons.IronsSpellsBridge;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Deferred;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.network.S2CClassDefinitionsSync;
import com.otectus.runicclasses.network.S2CClassStateSync;
import com.otectus.runicclasses.registry.RCItems;
import com.otectus.runicclasses.registry.RCPerks;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.common.progression.LevelCaps;
import com.otectus.runicskills.common.progression.SkillCapHooks;
import com.otectus.runicskills.handler.HandlerCommonConfig;
import com.otectus.runicskills.registry.ContentGateHooks;
import com.otectus.runicskills.registry.RegistrySkills;
import com.otectus.runicskills.registry.perks.Perk;
import com.otectus.runicskills.registry.powers.Power;
import com.otectus.runicskills.registry.powers.PowerEligibility;
import com.otectus.runicskills.registry.powers.PowerTier;
import com.otectus.runicskills.registry.skill.Skill;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;

/**
 * The rest of the class lifecycle, for every class: Aptitudes, caps and budget, all six Perks (gate,
 * owner, starting state), the Mark/Seal/Crown ladder, and what a swap removes, attribute modifiers
 * and Power state included. Also the behaviour switches, the two client sync packets, Iron's Spells'
 * branches, and regressions for effects found broken in the audit.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClassAuditGameTest {

    private static final String EMPTY = "empty";

    private static Skill skill(ResourceLocation id) {
        return RegistrySkills.getSkill(id.getPath());
    }

    /** Runic Classes' attribute modifiers on the player, by attribute and modifier name. */
    private static List<String> classModifiers(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Attribute attribute : ForgeRegistries.ATTRIBUTES) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) continue;
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (modifier.getName().startsWith("runicclasses:")) out.add(ForgeRegistries.ATTRIBUTES.getKey(attribute) + " " + modifier.getName());
            }
        }
        return out;
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void everyClassGrantsItsLadderAndLeavesNothingBehind(GameTestHelper helper) {
        int base = HandlerCommonConfig.HANDLER.instance().skillMaxLevel;
        ServerPlayer outsider = TestPlayers.fresh(helper, "life_outsider");
        TestPlayers.completeOtherLayers(outsider);
        TestPlayers.choose(outsider, "classless");
        List<String> failures = new ArrayList<>();
        for (String cid : ClassKit.CLASSES) {
            ClassDefinition def = ClassDataManager.server().byPath(cid);
            ServerPlayer player = TestPlayers.fresh(helper, "life_" + cid);
            TestPlayers.completeOtherLayers(player);
            RCCapabilities.get(player).starterBagGranted = true;
            TestPlayers.choose(player, cid);
            SkillCapability cap = SkillCapability.get(player);
            Skill primary = skill(def.primary());
            Skill secondary = skill(def.secondary());

            for (Skill each : RegistrySkills.getCachedValues()) {
                boolean classStat = each == primary || each == secondary;
                int level = cap.getSkillLevel(each);
                int skillCap = SkillCapHooks.skillCap(player, each);
                if (level != (classStat ? 8 : 1) || skillCap != (classStat ? base + 8 : base)) {
                    failures.add(cid + ": " + each.getName() + " level " + level + " cap " + skillCap);
                }
            }
            if (SkillCapHooks.globalCap(player) != LevelCaps.global() + 14) failures.add(cid + ": the global budget must grow by the 14 free levels");

            for (ClassDefinition.PerkBinding binding : def.perks()) {
                Perk perk = RCPerks.get(binding.path());
                if (perk == null) {
                    failures.add(cid + ": perk " + binding.path() + " is not registered");
                    continue;
                }
                Skill gate = binding.gate() == ClassDefinition.Gate.PRIMARY ? primary : secondary;
                if (perk.getSkill() != gate || perk.requiredLevel != binding.level()) {
                    failures.add(cid + ": " + binding.path() + " is gated on " + perk.getSkill().getName() + " " + perk.requiredLevel
                            + ", the class data says " + gate.getName() + " " + binding.level());
                }
                if (!ContentGateHooks.perkAvailable(player, perk)) failures.add(cid + ": a member cannot see " + binding.path());
                if (ContentGateHooks.perkAvailable(outsider, perk)) failures.add(cid + ": a Classless player can see " + binding.path());
                boolean on = cap.getPerkRank(perk) > 0;
                if (on != binding.starting() || perk.isEnabled(player) != binding.starting()) {
                    failures.add(cid + ": " + binding.path() + " starting=" + binding.starting() + " but rank " + cap.getPerkRank(perk));
                }
            }

            // The ladder: every gate met, the chain is the only thing between the Mark and the Crown.
            for (Skill each : RegistrySkills.getCachedValues()) cap.setSkillLevel(each, 20);
            cap.setSkillLevel(primary, PowerEligibility.governingSkillRequirement(PowerTier.CROWN));
            cap.setSkillLevel(secondary, 36);
            Power mark = RCPowers.get(def.powers().mark().getPath());
            Power seal = RCPowers.get(def.powers().seal().getPath());
            Power crown = RCPowers.get(def.powers().crown().getPath());
            PowerEligibility.Reason sealFirst = PowerEligibility.evaluateEquip(player, seal).reason();
            if (sealFirst != PowerEligibility.Reason.MISSING_PREREQUISITE) failures.add(cid + ": the Seal before the Mark gave " + sealFirst);
            if (!PowerEligibility.evaluateEquip(player, mark).eligible()) failures.add(cid + ": the Mark: " + PowerEligibility.evaluateEquip(player, mark).reason());
            cap.equipPower(mark);
            PowerEligibility.Reason sealNow = PowerEligibility.evaluateEquip(player, seal).reason();
            if (sealNow != PowerEligibility.Reason.ELIGIBLE && sealNow != PowerEligibility.Reason.INSUFFICIENT_POWER_POINTS) {
                failures.add(cid + ": the Seal with the Mark gave " + sealNow);
            }
            cap.equipPower(seal);
            PowerEligibility.Reason crownNow = PowerEligibility.evaluateEquip(player, crown).reason();
            if (crownNow != PowerEligibility.Reason.ELIGIBLE && crownNow != PowerEligibility.Reason.INSUFFICIENT_POWER_POINTS) {
                failures.add(cid + ": the Crown with the Seal gave " + crownNow);
            }
            cap.equipPower(crown);
            if (PowerEligibility.evaluateEquip(outsider, mark).reason() != PowerEligibility.Reason.CLASS_RESTRICTED) {
                failures.add(cid + ": a Classless player is not refused the Mark");
            }

            for (ClassDefinition.PerkBinding binding : def.perks()) cap.setPerkRank(RCPerks.get(binding.path()), 1);
            for (ResourceLocation power : def.powers().all()) cap.powerCooldowns.put(power.getPath(), player.level().getGameTime() + 1000);
            PerkAttributes.refresh(player);
            List<String> modifiers = classModifiers(player);

            TestPlayers.choose(player, "classless");
            for (ClassDefinition.PerkBinding binding : def.perks()) {
                if (cap.getPerkRank(RCPerks.get(binding.path())) != 0) failures.add(cid + ": " + binding.path() + " kept its rank after the swap");
            }
            for (ResourceLocation power : def.powers().all()) {
                Power p = RCPowers.get(power.getPath());
                if (cap.isPowerEquipped(p)) failures.add(cid + ": " + power + " is still equipped after swap");
                if (!cap.powerCooldowns.containsKey(power.getPath())) {
                    failures.add(cid + ": " + power + " lost live cooldown debt on swap (HIGH-03)");
                }
            }
            List<String> stale = classModifiers(player);
            if (!stale.isEmpty()) failures.add(cid + ": attribute modifiers outlived the class " + stale + " (had " + modifiers + ")");
            if (SkillCapHooks.skillCap(player, primary) != base || SkillCapHooks.globalCap(player) != LevelCaps.global()) {
                failures.add(cid + ": the cap raises outlived the class");
            }
            int expectedPrimary = Math.min(base, PowerEligibility.governingSkillRequirement(PowerTier.CROWN) - 7);
            if (cap.getSkillLevel(primary) != expectedPrimary || cap.getSkillLevel(secondary) != Math.min(base, 36 - 7)) {
                failures.add(cid + ": purchased levels after the swap " + cap.getSkillLevel(primary) + "/" + cap.getSkillLevel(secondary)
                        + ", expected " + expectedPrimary + "/" + Math.min(base, 29));
            }
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** allowRepick off refuses the orb; the two free-level switches move only the budget each names. */
    @GameTest(template = EMPTY)
    public static void theBehaviourSwitchesDoWhatTheySay(GameTestHelper helper) {
        try {
            ServerPlayer player = TestPlayers.fresh(helper, "switches");
            player.setGameMode(GameType.SURVIVAL);
            TestPlayers.completeOtherLayers(player);
            TestPlayers.choose(player, "fighter");
            RCServerConfig.overrideForTest(RCServerConfig.ALLOW_REPICK, false);
            ItemStack orb = new ItemStack(RCItems.CLASS_ORB.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, orb);
            orb.use(player.level(), player, InteractionHand.MAIN_HAND);
            expect(player.getMainHandItem().getCount() == 1 && "runicclasses:fighter".equals(RCCapabilities.get(player).appliedClass),
                    "allowRepick=false must refuse the orb and keep the class");

            RCServerConfig.overrideForTest(RCServerConfig.CLASS_FREE_LEVELS_EXTEND_GLOBAL_CAP, false);
            expect(SkillCapHooks.globalCap(player) == LevelCaps.global(), "classFreeLevelsExtendGlobalCap=false leaves the budget");
            RCServerConfig.overrideForTest(RCServerConfig.CLASS_FREE_LEVELS_EXTEND_GLOBAL_CAP, true);
            expect(SkillCapHooks.globalCap(player) == LevelCaps.global() + 14, "classFreeLevelsExtendGlobalCap=true adds the 14 free levels");

            RCServerConfig.overrideForTest(RCServerConfig.CLASS_FREE_LEVELS_COUNT_AS_EARNED, false);
            expect(SkillCapHooks.earnedLevelAdjust.applyAsInt(player) == 14, "free levels are taken out of the earned level");
            RCServerConfig.overrideForTest(RCServerConfig.CLASS_FREE_LEVELS_COUNT_AS_EARNED, true);
            expect(SkillCapHooks.earnedLevelAdjust.applyAsInt(player) == 0, "classFreeLevelsCountAsEarned=true counts them");
        } finally {
            RCServerConfig.clearOverride(RCServerConfig.ALLOW_REPICK);
            RCServerConfig.clearOverride(RCServerConfig.CLASS_FREE_LEVELS_EXTEND_GLOBAL_CAP);
            RCServerConfig.clearOverride(RCServerConfig.CLASS_FREE_LEVELS_COUNT_AS_EARNED);
        }
        helper.succeed();
    }

    /** What a client receives: the applied state and the server's class definitions, unchanged through the wire format. */
    @GameTest(template = EMPTY)
    public static void theSyncPacketsCarryTheServersState(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.fresh(helper, "sync_p");
        TestPlayers.completeOtherLayers(player);
        TestPlayers.choose(player, "paladin");
        ClassState state = RCCapabilities.get(player);
        state.pendingBagClass = "runicclasses:paladin";
        state.legacyAudited = true;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        S2CClassStateSync.encode(new S2CClassStateSync(1L, 1, state.selectionEpoch, state.serializeClientNBT()), buf);
        ClassState copy = new ClassState();
        copy.deserializeNBT(S2CClassStateSync.decode(buf).state());
        expect(copy.appliedClass.equals(state.appliedClass) && copy.pendingBagClass.equals(state.pendingBagClass)
                && copy.legacyAudited == state.legacyAudited, "the presentation state survives the wire");

        var snapshot = ClassDataManager.server();
        FriendlyByteBuf defs = new FriendlyByteBuf(Unpooled.buffer());
        S2CClassDefinitionsSync.encode(new S2CClassDefinitionsSync(1L, snapshot.rawJson(), snapshot.revision()), defs);
        S2CClassDefinitionsSync back = S2CClassDefinitionsSync.decode(defs);
        expect(back.revision() == snapshot.revision() && back.raw().equals(snapshot.rawJson()), "the definitions survive the wire");
        for (Map.Entry<ResourceLocation, String> entry : back.raw().entrySet()) {
            ClassDefinition parsed = ClassDefinitionParser.parse(entry.getKey(), com.google.gson.JsonParser.parseString(entry.getValue()));
            expect(parsed.equals(snapshot.byId(entry.getKey())), "the client parses " + entry.getKey() + " to the server's definition");
        }
        helper.succeed();
    }

    /**
     * Origins opens pending layers in order, so the class must come after every other active layer.
     * With Runic Races: heritage (family, 0) and race (10) are active, Origins' own layer is not, and
     * the class (20) follows them; without it, Origins' own layer comes first.
     */
    @GameTest(template = EMPTY)
    public static void theClassLayerComesAfterHeritageAndRace(GameTestHelper helper) {
        List<String> seen = new ArrayList<>();
        int classOrder = Integer.MIN_VALUE;
        int highestOther = Integer.MIN_VALUE;
        for (var layer : io.github.edwinmindcraft.origins.api.OriginsAPI.getActiveLayers()) {
            seen.add(layer.key().location() + "=" + layer.value().order());
            if (layer.key().equals(ClassIds.CLASS_LAYER)) classOrder = layer.value().order();
            else highestOther = Math.max(highestOther, layer.value().order());
        }
        expect(classOrder == 20 && highestOther < classOrder, "the class layer must be active and last: " + seen);
        if (ModList.get().isLoaded("runic_races")) {
            expect(seen.contains("runic_races:family=0") && seen.contains("runic_races:race=10"), "Runic Races' layers are active: " + seen);
            expect(seen.stream().noneMatch(s -> s.startsWith("origins:origin=")), "Runic Races replaces Origins' own layer: " + seen);
            ServerPlayer player = TestPlayers.fresh(helper, "layers_rr");
            TestPlayers.completeOtherLayers(player);
            var container = TestPlayers.container(player);
            expect(!container.hasAllOrigins() && !container.hasOrigin(ClassIds.CLASS_LAYER), "with heritage and race chosen, only the class is pending");
            TestPlayers.chooseViaOrigins(player, "druid");
            TestPlayers.periodicPass(player);
            expect(container.hasAllOrigins() && "runicclasses:druid".equals(RCCapabilities.get(player).appliedClass),
                    "the class confirm completes the selection and applies the class");
        }
        helper.succeed();
    }

    // ----------------------------------------------------------------------------- regressions

    /**
     * Surge returns the potion as it was thrown. 0.1.0 returned the copy Volatile Blood had just made
     * one level stronger, so each surge could raise a potion by a level, without bound.
     */
    @GameTest(template = EMPTY)
    public static void surgeRefundsThePotionAsThrown(GameTestHelper helper) {
        if (IronsSpellsBridge.active()) {
            helper.succeed();   // with spells, Surge and Volatile Blood use their spell branch
            return;
        }
        ServerPlayer sorcerer = TestPlayers.online(helper, "surge_p");
        sorcerer.setGameMode(GameType.SURVIVAL);
        TestPlayers.completeOtherLayers(sorcerer);
        RCCapabilities.get(sorcerer).starterBagGranted = true;
        TestPlayers.choose(sorcerer, "sorcerer");
        SkillCapability cap = SkillCapability.get(sorcerer);
        cap.setSkillLevel(RegistrySkills.MAGIC.get(), 24);
        cap.setPerkRank(RCPerks.get("cls_sorcerer_surge"), 1);
        cap.setPerkRank(RCPerks.get("cls_sorcerer_volatile_blood"), 1);
        ClassDefinition def = ClassDataManager.server().byPath("sorcerer");
        List<ClassDefinition.PerkBinding> certain = new ArrayList<>();
        for (ClassDefinition.PerkBinding b : def.perks()) {
            certain.add("cls_sorcerer_surge".equals(b.path()) ? new ClassDefinition.PerkBinding(b.id(), b.gate(), b.level(), b.starting(), Map.of("chance", 100.0)) : b);
        }
        RCPerks.applyTunables(new ClassDefinition(def.id(), def.origin(), def.iconItem(), def.color(), def.primary(), def.secondary(),
                def.startLevel(), def.capBonus(), List.copyOf(certain), def.powers(), def.starterBag()));
        ThrownPotion potion = new ThrownPotion(helper.getLevel(), sorcerer);
        try {
            long now = helper.getLevel().getGameTime();
            ItemStack thrownStack = PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.REGENERATION);
            CombatMemory.of(sorcerer).open("volatile_blood", now + 1200);
            // Record genuine paid potion throw receipt and consume stack from hand (HIGH-08).
            sorcerer.setItemInHand(InteractionHand.MAIN_HAND, thrownStack.copy());
            com.otectus.runicclasses.kit.UseReceipt.recordPotionThrowStart(sorcerer, InteractionHand.MAIN_HAND, thrownStack.copy());
            sorcerer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            potion.setItem(thrownStack.copy());
            helper.getLevel().addFreshEntity(potion);
            int inFlight = PotionUtils.getMobEffects(potion.getItem()).get(0).getAmplifier();
            Deferred.drain();
            ItemStack refund = sorcerer.getInventory().items.stream().filter(s -> s.is(Items.SPLASH_POTION)).findFirst().orElse(ItemStack.EMPTY);
            expect(inFlight == 1, "Volatile Blood makes the potion in flight one level stronger, amplifier " + inFlight);
            expect(!refund.isEmpty(), "Surge at 100% refunds the paid potion");
            List<MobEffectInstance> effects = PotionUtils.getMobEffects(refund);
            expect(!effects.isEmpty() && effects.stream().allMatch(e -> e.getAmplifier() == 0) && PotionUtils.getCustomEffects(refund).isEmpty(),
                    "the refund is the potion as thrown, not the stronger copy: " + effects);

            // An unreceipted throw (no paid consumption) must NOT refund a second potion (HIGH-08).
            sorcerer.getInventory().clearContent();
            ThrownPotion freePotion = new ThrownPotion(helper.getLevel(), sorcerer);
            freePotion.setItem(thrownStack.copy());
            helper.getLevel().addFreshEntity(freePotion);
            Deferred.drain();
            freePotion.discard();
            expect(sorcerer.getInventory().countItem(Items.SPLASH_POTION) == 0,
                    "Surge must not refund an unreceipted / free thrown potion");
        } finally {
            potion.discard();
            RCPerks.applyTunables(def);
            TestPlayers.logOut(sorcerer);
        }
        helper.succeed();
    }

    /** An arrow that rejoins the world as its chunk loads is not being fired: it must not spend an armed Volley. */
    @GameTest(template = EMPTY)
    public static void aChunkLoadedArrowDoesNotSpendAnArmedVolley(GameTestHelper helper) {
        ServerPlayer ranger = TestPlayers.fresh(helper, "volley_p");
        TestPlayers.completeOtherLayers(ranger);
        RCCapabilities.get(ranger).starterBagGranted = true;
        TestPlayers.choose(ranger, "ranger");
        SkillCapability rcap = SkillCapability.get(ranger);
        for (Skill each : RegistrySkills.getCachedValues()) rcap.setSkillLevel(each, 20);
        rcap.setSkillLevel(RegistrySkills.DEXTERITY.get(), PowerEligibility.governingSkillRequirement(PowerTier.CROWN));
        rcap.equipPower(RCPowers.get("cls_ranger_second_arrow"));
        rcap.equipPower(RCPowers.get("cls_ranger_pin"));
        rcap.equipPower(RCPowers.get("cls_ranger_volley_of_the_watch"));
        long now = helper.getLevel().getGameTime();
        CombatMemory memory = CombatMemory.of(ranger);
        memory.open("volley_armed", now + 600);
        Arrow old = new Arrow(helper.getLevel(), ranger);
        KitDispatcher.onJoin(new EntityJoinLevelEvent(old, helper.getLevel(), true));
        expect(memory.isOpen("volley_armed", now), "a chunk-loaded arrow must leave the Volley armed");
        Arrow fired = new Arrow(helper.getLevel(), ranger);
        fired.setPos(ranger.getX(), ranger.getY() + 1, ranger.getZ());
        KitDispatcher.onJoin(new EntityJoinLevelEvent(fired, helper.getLevel(), false));
        expect(!memory.isOpen("volley_armed", now), "a fired arrow spends the armed Volley");
        Deferred.drain();
        for (AbstractArrow arrow : helper.getLevel().getEntitiesOfClass(AbstractArrow.class, ranger.getBoundingBox().inflate(4))) arrow.discard();
        helper.succeed();
    }

    // --------------------------------------------------------------------------- Iron's Spells

    /**
     * The caster Perks' attribute halves follow the mod list: with Iron's Spells, Innate Reserves raises
     * max mana and Arcane Focus shortens cooldowns; without it, Arcane Focus becomes an experience bonus
     * and no Iron's attribute is touched. The typed bridge is live exactly when the mod is.
     */
    @GameTest(template = EMPTY)
    public static void casterPerksTakeTheirIronsBranchOnlyWithIronsSpells(GameTestHelper helper) {
        boolean irons = ModList.get().isLoaded(IronsSpellsBridge.MOD_ID);
        expect(IronsSpellsBridge.active() == irons, "the Iron's bridge is live exactly when the mod is, active=" + IronsSpellsBridge.active());
        ServerPlayer wizard = TestPlayers.fresh(helper, "irons_wiz");
        TestPlayers.completeOtherLayers(wizard);
        RCCapabilities.get(wizard).starterBagGranted = true;
        TestPlayers.choose(wizard, "wizard");
        PerkAttributes.refresh(wizard);
        UUID focus = UUID.nameUUIDFromBytes("runicclasses:cls_wizard_arcane_focus".getBytes(StandardCharsets.UTF_8));
        UUID focusXp = UUID.nameUUIDFromBytes("runicclasses:cls_wizard_arcane_focus#xp".getBytes(StandardCharsets.UTF_8));
        AttributeInstance xp = wizard.getAttribute(com.otectus.runicskills.registry.RegistryAttributes.XP_BONUS.get());
        Attribute cooldown = BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation("irons_spellbooks", "cooldown_reduction"));
        Attribute mana = BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation("irons_spellbooks", "max_mana"));
        if (irons) {
            expect(cooldown != null && wizard.getAttribute(cooldown).getModifier(focus) != null, "Arcane Focus shortens Iron's cooldowns");
            expect(xp.getModifier(focusXp) == null, "Arcane Focus is not an experience bonus with spells");
            ServerPlayer sorcerer = TestPlayers.fresh(helper, "irons_sorc");
            TestPlayers.completeOtherLayers(sorcerer);
            RCCapabilities.get(sorcerer).starterBagGranted = true;
            TestPlayers.choose(sorcerer, "sorcerer");
            PerkAttributes.refresh(sorcerer);
            UUID reserves = UUID.nameUUIDFromBytes("runicclasses:cls_sorcerer_innate_reserves".getBytes(StandardCharsets.UTF_8));
            AttributeModifier modifier = sorcerer.getAttribute(mana).getModifier(reserves);
            expect(modifier != null && Math.abs(modifier.getAmount() - 0.10) < 1e-9, "Innate Reserves raises max mana by 10%: " + modifier);
        } else {
            expect(xp.getModifier(focusXp) != null && Math.abs(xp.getModifier(focusXp).getAmount() - 0.05) < 1e-9,
                    "without spells Arcane Focus is a 5% experience bonus");
            expect(!IronsSpellsBridge.addManaFraction(wizard, 0.2), "no mana system: Cascade takes its vanilla branch");
        }
        SkillCapability cap = SkillCapability.get(wizard);
        cap.setSkillLevel(RegistrySkills.MAGIC.get(), 36);
        cap.setPerkRank(RCPerks.get("cls_wizard_archmage"), 1);
        expect(KitDispatcher.spellLevelBonus(wizard) == 1, "Archmage adds one spell level");
        helper.succeed();
    }
}
