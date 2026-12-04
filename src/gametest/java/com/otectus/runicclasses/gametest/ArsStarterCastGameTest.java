package com.otectus.runicclasses.gametest;

import com.hollingsworth.arsnouveau.api.util.ManaUtil;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;

@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArsStarterCastGameTest {
    @GameTest(template = "empty")
    public static void noviceBooksCastStraightFromTheKit(GameTestHelper helper) {
        if (ModList.get().isLoaded("ars_nouveau")) NativeCasts.check(helper);
        helper.succeed();
    }

    private static class NativeCasts {
        static void check(GameTestHelper helper) {
            for (String cid : List.of("cleric", "druid", "sorcerer", "warlock", "wizard")) {
                if (cid.equals("wizard") && ModList.get().isLoaded("irons_spellbooks")) continue;
                var player = TestPlayers.fresh(helper, "ars_" + cid);
                TestPlayers.completeOtherLayers(player);
                TestPlayers.choose(player, cid);
                StarterKits.openClassBags(player);
                ItemStack book = StarterKits.everything(player).stream()
                        .filter(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("ars_nouveau:novice_spell_book"))
                        .findFirst().orElseThrow();
                var level = player.serverLevel();
                BlockPos crop = player.blockPosition().below();
                level.setBlockAndUpdate(crop.below(), Blocks.FARMLAND.defaultBlockState());
                level.setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
                player.setXRot(90);
                player.xRotO = 90;
                player.xo = player.getX();
                player.yo = player.getY();
                player.zo = player.getZ();
                player.setItemInHand(InteractionHand.MAIN_HAND, book);
                var mana = CapabilityRegistry.getMana(player).resolve().orElseThrow();
                // First use records the novice tier. The mock player has no normal mana-regeneration ticks.
                book.use(level, player, InteractionHand.MAIN_HAND);
                mana.setMaxMana(ManaUtil.getMaxMana(player));
                mana.setMana(mana.getMaxMana());
                double before = mana.getCurrentMana();
                var result = book.use(level, player, InteractionHand.MAIN_HAND);
                expect(result.getResult().consumesAction() && mana.getCurrentMana() < before,
                        cid + " could not cast its first spell with " + before + " mana (" + result.getResult() + "), messages " + TestPlayers.chat(player));
            }
        }
    }
}
