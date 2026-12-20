package com.otectus.runicclasses.service;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.equipment.EquipmentEligibility;
import com.otectus.runicclasses.host.GateAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Physical delivery sink for essential starter equipment (§4 Commit & Overflow).
 *
 * <p>Handles auto-equip into empty legal armor slots (never overwriting occupied or cursed slots),
 * empty hotbar insertion for primary weapons without changing hotbar selection, main-inventory
 * insertion, and policy-controlled overflow ({@code SAFE_DROP} vs {@code HOLD}).
 *
 * <p>A dropped overflow item is counted as committed ONLY when {@code addFreshEntity} returns
 * {@code true} and the entity was not immediately removed/cancelled, on a verified safe loaded floor,
 * with default finite lifespan (never {@code setUnlimitedLifetime}).
 */
public final class DeliverySink {

    public record Outcome(int equippedOrStored, int dropped, ItemStack remainder) {
        public int committedTotal() {
            return equippedOrStored + dropped;
        }

        public boolean fullyCommitted() {
            return remainder.isEmpty();
        }
    }

    private DeliverySink() {}

    public static Outcome deliver(
            ServerPlayer player,
            ItemStack stack,
            @Nullable EquipmentSlot autoEquipArmorSlot,
            boolean primaryWeapon,
            boolean allowAutoEquip,
            RCServerConfig.OverflowMode overflowMode
    ) {
        if (stack.isEmpty()) return new Outcome(0, 0, ItemStack.EMPTY);
        ItemStack working = stack.copy();
        int initialCount = working.getCount();
        int stored = 0;

        // 1. Auto-equip empty legal armor slot (rechecked at commit time)
        if (allowAutoEquip && autoEquipArmorSlot != null && autoEquipArmorSlot.getType() == EquipmentSlot.Type.ARMOR
                && working.getCount() == 1 && player.getItemBySlot(autoEquipArmorSlot).isEmpty()) {
            if (EquipmentEligibility.refused(player, working, List.of(GateAction.EQUIP, GateAction.USE, GateAction.TAKE)).isEmpty()) {
                player.setItemSlot(autoEquipArmorSlot, working.copy());
                return new Outcome(1, 0, ItemStack.EMPTY);
            }
        }

        // 2. Primary weapon -> first empty hotbar slot (0..8) without changing selected slot
        if (allowAutoEquip && primaryWeapon && working.getCount() == 1) {
            Inventory inv = player.getInventory();
            for (int hotbar = 0; hotbar < Inventory.getSelectionSize(); hotbar++) {
                if (inv.getItem(hotbar).isEmpty()) {
                    inv.setItem(hotbar, working.copy());
                    return new Outcome(1, 0, ItemStack.EMPTY);
                }
            }
        }

        // 3. Main inventory insertion (stacks merged cleanly; offhand/armor/curios untouched)
        ItemStack afterMain = ItemHandlerHelper.insertItemStacked(
                new PlayerMainInvWrapper(player.getInventory()), working, false);
        stored += initialCount - afterMain.getCount();
        if (afterMain.isEmpty()) {
            return new Outcome(stored, 0, ItemStack.EMPTY);
        }

        // 4. Overflow: HOLD or SAFE_DROP
        if (overflowMode == RCServerConfig.OverflowMode.HOLD) {
            return new Outcome(stored, 0, afterMain);
        }

        int dropped = trySafeDrop(player, afterMain);
        if (dropped >= afterMain.getCount()) {
            return new Outcome(stored, dropped, ItemStack.EMPTY);
        }
        ItemStack leftover = afterMain.copy();
        leftover.shrink(dropped);
        return new Outcome(stored, dropped, leftover);
    }

    /**
     * Attempts a safe, owner-targeted, low-velocity finite-lifespan drop at the player's feet.
     * Returns the item count actually accepted into the world, or 0 if unsafe or cancelled.
     */
    public static int trySafeDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        ServerLevel level = player.serverLevel();
        if (!isSafeDropLocation(level, player.blockPosition())) {
            return 0;
        }
        ItemStack copy = stack.copy();
        ItemEntity drop = new ItemEntity(level, player.getX(), player.getY() + 0.25D, player.getZ(), copy);
        drop.setNoPickUpDelay();
        drop.setTarget(player.getUUID());
        drop.setDeltaMovement(0.0D, 0.05D, 0.0D);
        // Default finite lifespan (6000 ticks) — never unlimited lifetime per §4 Overflow.
        boolean added = level.addFreshEntity(drop);
        if (!added || drop.isRemoved() || drop.getItem().isEmpty()) {
            return 0;
        }
        return copy.getCount();
    }

    /**
     * Verifies the target drop position is in a loaded chunk, above the void, free of lava/fire/portals,
     * and not sealed inside a solid suffocating block.
     */
    public static boolean isSafeDropLocation(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        if (pos.getY() <= level.getMinBuildHeight() + 1) return false;
        BlockState here = level.getBlockState(pos);
        if (isHazard(here) || here.isCollisionShapeFullBlock(level, pos)) return false;
        FluidState fluidHere = level.getFluidState(pos);
        if (fluidHere.is(Fluids.LAVA) || fluidHere.is(Fluids.FLOWING_LAVA)) return false;
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (isHazard(belowState)) return false;
        FluidState fluidBelow = level.getFluidState(below);
        if (fluidBelow.is(Fluids.LAVA) || fluidBelow.is(Fluids.FLOWING_LAVA)) return false;
        // Require either solid support nearby or non-void standing space (at least one solid block within 3 below)
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos probe = pos.below(dy);
            if (probe.getY() < level.getMinBuildHeight()) return false;
            BlockState st = level.getBlockState(probe);
            if (isHazard(st)) return false;
            if (!st.getCollisionShape(level, probe).isEmpty()) return true;
        }
        return false;
    }

    private static boolean isHazard(BlockState state) {
        return state.is(Blocks.LAVA)
                || state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE)
                || state.is(Blocks.CAMPFIRE)
                || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS)
                || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_GATEWAY)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.WITHER_ROSE);
    }
}
