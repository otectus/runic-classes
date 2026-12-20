package com.otectus.runicclasses.gametest;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.StarterGateAudit;
import com.otectus.runicclasses.item.starter.StarterArmorItem;
import com.otectus.runicclasses.item.starter.StarterBowItem;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterMeleeItem;
import com.otectus.runicclasses.item.starter.StarterSpec;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.registry.RCItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Host-independent GameTests verifying complete registry presence, starter weapon/armor budgets,
 * bow damage scaling, repair ingredients, Level-1 gate audit, and recipe/salvage exclusion on both
 * bare Forge and full suite runtimes (zero Origins or Runic Skills imports).
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class NativeBootstrapGameTest {

    private static final String EMPTY = "empty";

    static void expect(boolean cond, String msg) {
        if (!cond) throw new GameTestAssertException(msg);
    }

    @GameTest(template = EMPTY)
    public static void all85ItemsAnd14DefinitionsAreRegisteredAndValid(GameTestHelper helper) {
        expect(RCItems.CLASS_ORB.isPresent(), "Class Orb registered");
        expect(ClassDataManager.server().byId().size() == 14,
                "14 class definitions loaded, got " + ClassDataManager.server().byId().size());
        expect(LoadoutManager.snapshot().byClass().size() == 14,
                "14 normalized loadouts loaded, got " + LoadoutManager.snapshot().byClass().size());

        List<String> failures = new ArrayList<>();
        for (StarterSpec spec : StarterCatalog.ALL) {
            Item emblem = ForgeRegistries.ITEMS.getValue(spec.emblemId());
            if (emblem == null || emblem == Items.AIR) failures.add("missing emblem " + spec.emblemId());

            Item weapon = ForgeRegistries.ITEMS.getValue(spec.weaponId());
            if (weapon == null || weapon == Items.AIR) {
                failures.add("missing weapon " + spec.weaponId());
                continue;
            }
            ItemStack wStack = new ItemStack(weapon);
            if (wStack.getMaxStackSize() != 1) failures.add(spec.weaponPath() + ": maxStack != 1");
            if (wStack.getMaxDamage() != spec.weaponUses()) {
                failures.add(spec.weaponPath() + ": uses " + wStack.getMaxDamage() + " != " + spec.weaponUses());
            }
            if (weapon.getEnchantmentValue() != StarterSpec.ENCHANTABILITY) {
                failures.add(spec.weaponPath() + ": enchantability != 5");
            }
            Item repairItem = ForgeRegistries.ITEMS.getValue(spec.weaponRepair());
            if (repairItem == null || !weapon.isValidRepairItem(wStack, new ItemStack(repairItem))) {
                failures.add(spec.weaponPath() + ": repair ingredient " + spec.weaponRepair() + " rejected");
            }
            if (weapon.isValidRepairItem(wStack, new ItemStack(Items.DIAMOND))) {
                failures.add(spec.weaponPath() + ": unexpectedly accepts diamond repair");
            }

            if (spec.bow()) {
                if (!(weapon instanceof StarterBowItem bow)) {
                    failures.add(spec.weaponPath() + ": not StarterBowItem");
                } else {
                    Arrow arrow = new Arrow(helper.getLevel(), 0, 64, 0);
                    arrow.setBaseDamage(2.0D);
                    bow.customArrow(arrow);
                    if (Math.abs(arrow.getBaseDamage() - 1.60D) > 1e-6) {
                        failures.add("hazel_bow: expected 1.60 baseDamage, got " + arrow.getBaseDamage());
                    }
                    arrow.discard();
                }
            } else {
                if (!(weapon instanceof StarterMeleeItem melee)) {
                    failures.add(spec.weaponPath() + ": not StarterMeleeItem");
                } else {
                    double dmg = melee.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                            .get(Attributes.ATTACK_DAMAGE).stream().mapToDouble(AttributeModifier::getAmount).sum();
                    double spd = melee.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                            .get(Attributes.ATTACK_SPEED).stream().mapToDouble(AttributeModifier::getAmount).sum();
                    if (Math.abs(dmg - spec.deltaDamage()) > 1e-4) {
                        failures.add(spec.weaponPath() + ": deltaDamage " + dmg + " != " + spec.deltaDamage());
                    }
                    if (Math.abs(spd - spec.deltaSpeed()) > 1e-4) {
                        failures.add(spec.weaponPath() + ": deltaSpeed " + spd + " != " + spec.deltaSpeed());
                    }
                    if (wStack.canPerformAction(ToolActions.AXE_STRIP)
                            || wStack.canPerformAction(ToolActions.PICKAXE_DIG)
                            || wStack.canPerformAction(ToolActions.HOE_TILL)) {
                        failures.add(spec.weaponPath() + ": starter melee must not expose harvest/strip/till tool actions");
                    }
                }
            }

            Item armorRepair = ForgeRegistries.ITEMS.getValue(spec.armorRepair());
            int totalDef = 0;
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                ResourceLocation aid = spec.armorId(type);
                Item aItem = ForgeRegistries.ITEMS.getValue(aid);
                if (!(aItem instanceof StarterArmorItem armor)) {
                    failures.add("missing or wrong armor " + aid);
                    continue;
                }
                ItemStack aStack = new ItemStack(armor);
                if (aStack.getMaxDamage() != spec.durabilityFor(type)) {
                    failures.add(aid + ": durability " + aStack.getMaxDamage() + " != " + spec.durabilityFor(type));
                }
                if (armor.getDefense() != spec.defenseFor(type)) {
                    failures.add(aid + ": defense " + armor.getDefense() + " != " + spec.defenseFor(type));
                }
                if (armor.getToughness() != 0.0F || armor.getMaterial().getKnockbackResistance() != 0.0F) {
                    failures.add(aid + ": toughness/KB resist must be 0");
                }
                if (!armor.getMaterial().getName().equals(spec.materialName())) {
                    failures.add(aid + ": material name " + armor.getMaterial().getName() + " != " + spec.materialName());
                }
                if (armorRepair == null || !armor.isValidRepairItem(aStack, new ItemStack(armorRepair))) {
                    failures.add(aid + ": armor repair ingredient " + spec.armorRepair() + " rejected");
                }
                if ("monk".equals(spec.slug()) && !Combat.lightPiece(aStack)) {
                    failures.add("monk piece " + aid + " must satisfy Combat.lightPiece");
                }
                totalDef += armor.getDefense();
            }
            if (totalDef != spec.totalDefense() || totalDef > 8) {
                failures.add(spec.slug() + ": total defense " + totalDef + " != " + spec.totalDefense());
            }
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void all70StarterItemsPassLevelOneGateAndEconomyAudit(GameTestHelper helper) {
        StarterGateAudit.Report report = StarterGateAudit.run(helper.getLevel().getServer(), null);
        expect(report.itemsChecked() == 70, "expected 70 starter items checked, got " + report.itemsChecked());
        expect(report.gateFailures().isEmpty(), "Level-1 gate failures:\n" + String.join("\n", report.gateFailures()));
        expect(report.economyFailures().isEmpty(), "Recipe/salvage economy failures:\n" + String.join("\n", report.economyFailures()));
        helper.succeed();
    }
}
