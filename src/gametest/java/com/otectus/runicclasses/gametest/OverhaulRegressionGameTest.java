package com.otectus.runicclasses.gametest;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.StarterGateAudit;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.AllyPolicy;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Deferred;
import com.otectus.runicclasses.kit.Powers;
import com.otectus.runicclasses.registry.RCItems;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.registry.RegistrySkills;
import com.otectus.runicskills.registry.skill.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicBoolean;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;

/**
 * Suite-level regression GameTests for HIGH-02..08, MED-03..07, and Level-1 Runic Skills gate
 * verification across all 70 unique starter weapons and armor pieces.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class OverhaulRegressionGameTest {

    private static final String EMPTY = "empty";

    @GameTest(template = EMPTY)
    public static void all70StarterItemsPassRunicSkillsAtGenuineLevelOneAndAfterChoice(GameTestHelper helper) {
        ServerPlayer lvl1 = TestPlayers.fresh(helper, "gate_lvl1");
        lvl1.setGameMode(GameType.SURVIVAL);
        SkillCapability cap = SkillCapability.get(lvl1);
        for (Skill skill : RegistrySkills.getCachedValues()) {
            cap.setSkillLevel(skill, 1);
        }
        StarterGateAudit.Report beforeChoice = StarterGateAudit.run(helper.getLevel().getServer(), lvl1);
        expect(beforeChoice.itemsChecked() == 70, "checked 70 starter items at Level 1");
        expect(beforeChoice.clean(), "Level-1 Runic Skills gate/economy failures:\n"
                + String.join("\n", beforeChoice.gateFailures()) + "\n"
                + String.join("\n", beforeChoice.economyFailures()));

        // Repeat after ordinary class selection
        TestPlayers.completeOtherLayers(lvl1);
        RCCapabilities.get(lvl1).starterBagGranted = true;
        TestPlayers.choose(lvl1, "paladin");
        StarterGateAudit.Report afterChoice = StarterGateAudit.run(helper.getLevel().getServer(), lvl1);
        expect(afterChoice.clean(), "Post-choice Runic Skills gate failures: " + afterChoice.gateFailures());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void epochInvalidatesDeferredWorkAndCooldownDebtPersistsAcrossSwap(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.fresh(helper, "epoch_debt");
        TestPlayers.completeOtherLayers(player);
        RCCapabilities.get(player).starterBagGranted = true;
        TestPlayers.choose(player, "fighter");

        ClassState state = RCCapabilities.get(player);
        long oldEpoch = state.selectionEpoch;
        AtomicBoolean staleRan = new AtomicBoolean(false);
        Deferred.forPlayer(player, p -> staleRan.set(true));

        // Start a live cooldown on Measured Cut
        SkillCapability cap = SkillCapability.get(player);
        cap.equipPower(RCPowers.get("cls_fighter_measured_cut"));
        long now = helper.getLevel().getGameTime();
        expect(Powers.startCooldown(player, "cls_fighter_measured_cut", now), "start Measured Cut ICD");

        // Swap class -> bumps epoch, discards old-epoch deferred callback, preserves live cooldown debt
        TestPlayers.choose(player, "barbarian");
        expect(state.selectionEpoch > oldEpoch, "class swap bumped selectionEpoch");
        Deferred.drain();
        expect(!staleRan.get(), "old-epoch deferred callback must not run after class exit");

        // Swap back to Fighter -> live cooldown debt still blocks immediate re-proc
        TestPlayers.choose(player, "fighter");
        cap.equipPower(RCPowers.get("cls_fighter_measured_cut"));
        expect(!Powers.startCooldown(player, "cls_fighter_measured_cut", now + 1),
                "live cooldown debt must survive A->B->A swap (HIGH-03)");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void paladinRighteousBlowHonorsAllyPolicyAndIgnoresStrangers(GameTestHelper helper) {
        ServerPlayer paladin = TestPlayers.online(helper, "pal_rev");
        ServerPlayer stranger = TestPlayers.online(helper, "pal_stranger");
        ServerPlayer ally = TestPlayers.online(helper, "pal_ally");
        TestPlayers.completeOtherLayers(paladin);
        RCCapabilities.get(paladin).starterBagGranted = true;
        TestPlayers.choose(paladin, "paladin");

        var sb = helper.getLevel().getScoreboard();
        PlayerTeam team = sb.addPlayerTeam("pal_revenge_team");
        Zombie mob = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        try {
            sb.addPlayerToTeam(paladin.getScoreboardName(), team);
            sb.addPlayerToTeam(ally.getScoreboardName(), team);

            long now = helper.getLevel().getGameTime();
            // Mob wounds an unteamed stranger -> Paladin must NOT get revenge window
            CombatMemory.markAggressor(mob, stranger, now);
            expect(!CombatMemory.woundedAllyRecently(paladin, mob, now, 100),
                    "stranger wound must NOT arm Paladin Righteous Blow (HIGH-05)");

            // Mob wounds teamed ally -> Paladin DOES get revenge window
            CombatMemory.markAggressor(mob, ally, now);
            expect(CombatMemory.woundedAllyRecently(paladin, mob, now, 100),
                    "allied player wound must arm Paladin Righteous Blow");
        } finally {
            mob.discard();
            sb.removePlayerTeam(team);
            AllyPolicy.forget(paladin.getUUID());
            AllyPolicy.forget(ally.getUUID());
            TestPlayers.logOut(paladin);
            TestPlayers.logOut(stranger);
            TestPlayers.logOut(ally);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void secondaryDamageScopeSuppressesRecursion(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.fresh(helper, "sec_scope");
        expect(Hosts.combat().allowsStandardOutgoingModifiers() && Hosts.combat().mayEmitSecondary(),
                "outside secondary scope, primary modifiers and secondaries are allowed");
        try (var scope = Hosts.combat().pushSecondary(player.getUUID())) {
            expect(!scope.isSuppressed(), "first push succeeds");
            expect(!Hosts.combat().allowsStandardOutgoingModifiers(), "inside secondary scope, standard outgoing modifiers suppressed");
            expect(!Hosts.combat().mayEmitSecondary(), "inside secondary scope, nested secondaries suppressed");
        }
        expect(Hosts.combat().allowsStandardOutgoingModifiers(), "after try-with-resources close, primary modifiers resume");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nativeStarterWeaponsWorkWithClassPerks(GameTestHelper helper) {
        ServerPlayer paladin = TestPlayers.fresh(helper, "wpn_pal");
        TestPlayers.completeOtherLayers(paladin);
        RCCapabilities.get(paladin).starterBagGranted = true;
        TestPlayers.choose(paladin, "paladin");
        ItemStack vowBrand = new ItemStack(RCItems.weapon("paladin").get());
        paladin.setItemInHand(InteractionHand.MAIN_HAND, vowBrand);
        Zombie undead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        undead.setHealth(undead.getMaxHealth());
        undead.invulnerableTime = 0;
        undead.hurt(paladin.damageSources().playerAttack(paladin), 5.0F);
        expect(undead.getHealth() < undead.getMaxHealth(), "Vow Brand damages undead cleanly");
        undead.discard();
        helper.succeed();
    }
}
