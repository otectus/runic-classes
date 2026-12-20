package com.otectus.runicclasses.gametest;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.registry.RCPerks;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.registry.powers.PowerEligibility;
import com.otectus.runicskills.registry.powers.PowerTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;
import static com.otectus.runicclasses.gametest.ClassGrantGameTest.skill;
import static com.otectus.runicclasses.gametest.ClassGrantGameTest.skills;

/**
 * The starter equipment working with the class mechanics: the Monk's tonfa branch (and nothing else
 * becoming "unarmed"), Spring Trap with the Artificer hammer and a real pickaxe but not a sword,
 * Weapon Drill on the Epic Knights short sword, real shield blocks with Epic Knights shields, and a
 * real longbow shot. A part whose item is not installed in this profile is skipped, not failed.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class EquipmentCombatGameTest {

    private static final String EMPTY = "empty";

    private static ItemStack item(String id) {
        ResourceLocation rl = new ResourceLocation(id);
        return BuiltInRegistries.ITEM.containsKey(rl) ? new ItemStack(BuiltInRegistries.ITEM.get(rl)) : ItemStack.EMPTY;
    }

    private static ServerPlayer member(GameTestHelper helper, String name, String cid) {
        ServerPlayer player = TestPlayers.connected(helper, name);
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        TestPlayers.completeOtherLayers(player);
        TestPlayers.choose(player, cid);
        player.getInventory().clearContent();
        return player;
    }

    private static float hit(GameTestHelper helper, ServerPlayer player, ItemStack held, float amount) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setHealth(zombie.getMaxHealth());
        float before = zombie.getHealth();
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), amount);
        float lost = before - zombie.getHealth();
        zombie.discard();
        return lost;
    }

    @GameTest(template = EMPTY)
    public static void theTonfaUsesOnlyTheWeaponBranchOfOpenHand(GameTestHelper helper) {
        ItemStack tonfa = item("runicclasses:reed_tonfa");
        expect(!tonfa.isEmpty(), "native Reed Tonfa must be registered");
        ServerPlayer monk = member(helper, "eq_monk", "monk");
        ServerPlayer plain = member(helper, "eq_monk_plain", "classless");
        ItemStack sword = new ItemStack(Items.STONE_SWORD);
        float swordDiff = hit(helper, monk, sword, 4.0f) - hit(helper, plain, sword, 4.0f);
        expect(Math.abs(swordDiff) < 0.3f, "an ordinary sword gets no Open Hand bonus: " + swordDiff);
        monk.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        expect(!Combat.monkTechniqueReady(monk), "a sword is not a Monk technique weapon");
        float fistDiff = hit(helper, monk, ItemStack.EMPTY, 4.0f) - hit(helper, plain, ItemStack.EMPTY, 4.0f);
        expect(fistDiff > 2.0f, "bare hands keep the +3 branch: " + fistDiff);
        float tonfaDiff = hit(helper, monk, tonfa, 4.0f) - hit(helper, plain, tonfa, 4.0f);
        expect(tonfaDiff > 0.5f && tonfaDiff < 1.5f, "the Reed Tonfa gets the +1 branch only: " + tonfaDiff);
        monk.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        float offhandDiff = hit(helper, monk, tonfa, 4.0f) - hit(helper, plain, tonfa, 4.0f);
        expect(Math.abs(offhandDiff) < 0.3f, "an occupied off hand removes the tonfa branch: " + offhandDiff);
        monk.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        plain.setItemInHand(InteractionHand.MAIN_HAND, tonfa.copy());
        expect(Combat.monkTechniqueReady(plain), "the predicate is class-blind; the Perks are not");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void flurryFollowsTheTonfaAndLeavesWithTheClass(GameTestHelper helper) {
        ItemStack tonfa = item("runicclasses:reed_tonfa");
        ServerPlayer monk = member(helper, "eq_flurry", "monk");
        SkillCapability cap = skills(monk);
        cap.setSkillLevel(skill("dexterity"), 24);
        cap.setPerkRank(RCPerks.get("cls_monk_flurry"), 1);
        java.util.function.BooleanSupplier hasFlurry = () -> {
            PerkAttributes.refresh(monk);
            for (AttributeModifier m : monk.getAttribute(Attributes.ATTACK_SPEED).getModifiers()) {
                if (m.getName().equals("runicclasses:cls_monk_flurry")) return true;
            }
            return false;
        };
        monk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        expect(hasFlurry.getAsBoolean(), "Flurry with bare hands");
        monk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        expect(!hasFlurry.getAsBoolean(), "no Flurry with a sword");
        monk.setItemInHand(InteractionHand.MAIN_HAND, tonfa.copy());
        expect(hasFlurry.getAsBoolean(), "Flurry with the Reed Tonfa and an empty off hand");
        monk.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        expect(!hasFlurry.getAsBoolean(), "no Flurry with the off hand occupied");
        monk.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        expect(hasFlurry.getAsBoolean(), "Flurry returns when the off hand empties");
        TestPlayers.choose(monk, "fighter");
        expect(!hasFlurry.getAsBoolean(), "a class re-pick removes the modifier");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void springTrapTakesTheHammerAndThePickaxeButNotASword(GameTestHelper helper) {
        ItemStack mallet = item("runicclasses:rivet_mallet");
        ItemStack lineSword = item("runicclasses:line_sword");
        ServerPlayer plain = member(helper, "eq_trap_plain", "classless");
        String[] names = {"eq_trap_mallet", "eq_trap_pick", "eq_trap_sword"};
        ItemStack[] held = {mallet, new ItemStack(Items.STONE_PICKAXE), lineSword};
        boolean[] boosted = {true, true, false};
        for (int i = 0; i < names.length; i++) {
            if (held[i].isEmpty()) continue;
            ServerPlayer artificer = member(helper, names[i], "artificer");
            SkillCapability cap = skills(artificer);
            cap.setSkillLevel(skill("intelligence"), Math.max(8, PowerEligibility.governingSkillRequirement(PowerTier.MARK)));
            cap.equipPower(RCPowers.get("cls_artificer_spring_trap"));
            float base = hit(helper, plain, held[i], 10.0f);
            float got = hit(helper, artificer, held[i], 10.0f);
            if (boosted[i]) expect(got > base * 1.12f, names[i] + ": Spring Trap should add about 20%: " + base + " -> " + got);
            else expect(got < base * 1.05f, names[i] + ": a sword never triggers Spring Trap: " + base + " -> " + got);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void weaponDrillCoversTheGrantedShortSword(GameTestHelper helper) {
        ItemStack lineSword = item("runicclasses:line_sword");
        expect(!lineSword.isEmpty(), "native Line Sword must be registered");
        ServerPlayer fighter = member(helper, "eq_drill", "fighter");
        ServerPlayer plain = member(helper, "eq_drill_plain", "classless");
        float base = hit(helper, plain, lineSword, 10.0f);
        float drilled = hit(helper, fighter, lineSword, 10.0f);
        expect(drilled > base * 1.03f && drilled < base * 1.09f, "Weapon Drill on Line Sword: " + base + " -> " + drilled);
        helper.succeed();
    }

    /** Raises a real shield (Forge's shield-block path) and takes a hit on it; returns the ShieldBlockEvents seen. */
    private static int blockWith(GameTestHelper helper, ServerPlayer player, ItemStack shield) {
        int[] seen = {0};
        java.util.function.Consumer<net.minecraftforge.event.entity.living.ShieldBlockEvent> counter = e -> {
            if (e.getEntity() == player) seen[0]++;
        };
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(counter);
        try {
            blockOnce(helper, player, shield);
        } finally {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(counter);
        }
        return seen[0];
    }

    private static void blockOnce(GameTestHelper helper, ServerPlayer player, ItemStack shield) {
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        ObfuscationReflectionHelper.setPrivateValue(LivingEntity.class, player, shield.getUseDuration() - 10, "f_20936_");
        expect(player.isBlocking(), "the shield is raised");
        // A mob hit: mob attacks scale with difficulty and are zeroed on a peaceful world before the shield
        // is consulted, so the hit lands on Easy and the difficulty is put back at once (same tick).
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        zombie.moveTo(player.getX() + 1.5, player.getY(), player.getZ());
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
        player.setYHeadRot(player.getYRot());
        player.invulnerableTime = 0;
        // A freshly constructed ServerPlayer has 60 ticks of spawn protection, which refuses the hit
        // before the shield is consulted.
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "f_8921_");
        var server = helper.getLevel().getServer();
        net.minecraft.world.Difficulty was = server.getWorldData().getDifficulty();
        server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
        try {
            player.hurt(player.damageSources().mobAttack(zombie), 6.0f);
        } finally {
            server.setDifficulty(was, true);
            zombie.discard();
        }
    }

    @GameTest(template = EMPTY)
    public static void epicKnightsShieldsBlockAndTriggerFighterAndPaladinEffects(GameTestHelper helper) {
        ItemStack heater = item("magistuarmory:wood_heatershield");
        ItemStack kite = item("magistuarmory:wood_kiteshield");
        if (heater.isEmpty() || kite.isEmpty()) {
            heater = new ItemStack(Items.SHIELD);
            kite = new ItemStack(Items.SHIELD);
        }
        expect(heater.canPerformAction(ToolActions.SHIELD_BLOCK) && kite.canPerformAction(ToolActions.SHIELD_BLOCK),
                "shields expose the shield-block action");
        ServerPlayer fighter = member(helper, "eq_riposte", "fighter");
        fighter.setGameMode(GameType.SURVIVAL);
        SkillCapability cap = skills(fighter);
        cap.setSkillLevel(skill("strength"), 16);   // Riposte: the third Perk, primary Aptitude at 16
        cap.setPerkRank(RCPerks.get("cls_fighter_riposte"), 1);
        int blocks = blockWith(helper, fighter, heater);
        expect(blocks == 1, "the heater shield blocks the hit through Forge's ShieldBlockEvent, once: " + blocks);
        long now = fighter.level().getGameTime();
        expect(RCPerks.on(fighter, "cls_fighter_riposte"), "Riposte is in effect for the test Fighter");
        expect(com.otectus.runicclasses.kit.CombatMemory.of(fighter).isOpen("riposte", now),
                "the block opened the Riposte window (now " + now + ")");
        fighter.stopUsingItem();
        ServerPlayer plain = member(helper, "eq_riposte_plain", "classless");
        ItemStack sword = new ItemStack(Items.STONE_SWORD);
        float base = hit(helper, plain, sword, 10.0f);
        float riposte = hit(helper, fighter, sword, 10.0f);
        expect(riposte > base * 1.2f, "Riposte opens once on a real block: " + base + " -> " + riposte);
        float after = hit(helper, fighter, sword, 10.0f);
        expect(after < riposte, "and is consumed by one hit, not doubled: " + riposte + " then " + after);

        ServerPlayer paladin = member(helper, "eq_bulwark", "paladin");
        paladin.setGameMode(GameType.SURVIVAL);
        SkillCapability pcap = skills(paladin);
        pcap.setSkillLevel(skill("constitution"), 24);
        pcap.setPerkRank(RCPerks.get("cls_paladin_bulwark"), 1);
        paladin.setHealth(10.0f);
        int paladinBlocks = blockWith(helper, paladin, kite);
        expect(paladinBlocks == 1, "the kite shield blocks the hit, once: " + paladinBlocks);
        expect(paladin.getHealth() > 10.0f, "Bulwark heals on the block: " + paladin.getHealth());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void theLongbowShootsAnOwnedCriticalArrow(GameTestHelper helper) {
        ItemStack hazelBow = item("runicclasses:hazel_bow");
        expect(!hazelBow.isEmpty(), "native Hazel Bow must be registered");
        ServerPlayer ranger = member(helper, "eq_longbow", "ranger");
        ranger.setGameMode(GameType.SURVIVAL);
        ranger.setItemInHand(InteractionHand.MAIN_HAND, hazelBow);
        ranger.getInventory().add(new ItemStack(Items.ARROW, 16));
        ItemStack bow = ranger.getMainHandItem();
        bow.releaseUsing(helper.getLevel(), ranger, bow.getUseDuration() - 100);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, ranger.getBoundingBox().inflate(16));
        expect(arrows.size() == 1, "one arrow per shot, no free extras: " + arrows.size() + " (arrows left "
                + ranger.getInventory().countItem(Items.ARROW) + ", may USE " + com.otectus.runicclasses.equipment.EquipmentEligibility.allows(ranger, bow,
                com.otectus.runicclasses.host.GateAction.USE) + ")");
        AbstractArrow arrow = arrows.get(0);
        expect(arrow.getOwner() == ranger, "the firing player owns the arrow");
        expect(arrow.isCritArrow(), "a full draw is a critical arrow (Deadeye's condition)");
        expect(Math.abs(arrow.getBaseDamage() - 1.60D) < 1e-6, "Hazel Bow scales arrow baseDamage to 1.60, got " + arrow.getBaseDamage());
        expect(Combat.isProjectile(ranger.damageSources().arrow(arrow, ranger), ranger), "its damage counts as the Ranger's projectile");
        int left = ranger.getInventory().countItem(Items.ARROW);
        expect(left == 15, "one arrow spent, got " + left);
        ranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_SWORD));
        expect(arrow.getOwner() == ranger, "swapping the held item does not move the attribution");
        arrow.discard();
        helper.succeed();
    }
}
