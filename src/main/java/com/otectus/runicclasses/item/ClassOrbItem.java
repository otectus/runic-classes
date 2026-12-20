package com.otectus.runicclasses.item;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.service.RepickService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Class Orb: re-opens class selection without resetting heritage or race.
 * In Origins mode, clears the class layer immediately and consumes the Orb on use (outside creative).
 * In native Forge mode, opens the server-authorized chooser and consumes the Orb only upon confirmation
 * so canceling the screen never wastes the item.
 */
public class ClassOrbItem extends Item {

    public ClassOrbItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            RepickService.Result result = RepickService.repick(serverPlayer, true, hand);
            if (!result.ok()) {
                serverPlayer.displayClientMessage(result.refusal().copy().withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            // In native mode, consumption happens on server-validated confirmation (closing is a no-op).
            if (Hosts.selection().isOrigins() && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.runicclasses.class_orb.tooltip").withStyle(ChatFormatting.GRAY));
        if (Hosts.progression().isRunicSkills()) {
            tooltip.add(Component.translatable("item.runicclasses.class_orb.tooltip.cap").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("item.runicclasses.class_orb.tooltip.native").withStyle(ChatFormatting.DARK_GRAY));
        }
        RCServerConfig.GrantPolicy policy = RCServerConfig.get(RCServerConfig.GRANT_POLICY, RCServerConfig.GrantPolicy.ONCE);
        String policyKey = policy == RCServerConfig.GrantPolicy.ADMIN_RECOVERY
                ? "item.runicclasses.class_orb.tooltip.policy_recovery"
                : "item.runicclasses.class_orb.tooltip.policy_once";
        tooltip.add(Component.translatable(policyKey).withStyle(ChatFormatting.DARK_GRAY));
    }
}
