package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.host.EquipmentGate;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicclasses.host.Hosts;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Host-independent equipment eligibility façade.
 *
 * <p>Preserves exact binary method signature
 * {@code refused(Player, ItemStack, List) -> List} for Runecraft Core's {@code ClassPreviewEquipment},
 * accepting both {@link GateAction} elements and foreign enum elements of matching name.
 */
public final class EquipmentEligibility {

    private EquipmentEligibility() {}

    /** Returns the subset of {@code actions} refused for {@code player} and {@code stack}; empty when all pass. */
    public static List<GateAction> refused(Player player, ItemStack stack, List<?> actions) {
        if (actions == null || actions.isEmpty()) return List.of();
        List<GateAction> normalized = new ArrayList<>(actions.size());
        for (Object raw : actions) {
            GateAction coerced = GateAction.coerce(raw);
            if (coerced != null) normalized.add(coerced);
        }
        return Hosts.equipmentGate().refused(player, stack, normalized);
    }

    public static boolean allows(@Nullable Player player, ItemStack stack, GateAction action) {
        return Hosts.equipmentGate().allows(player, stack, action);
    }

    public static EquipmentGate.Verdict inspect(Player player, ItemStack stack, GateAction action) {
        return Hosts.equipmentGate().inspect(player, stack, action);
    }
}
