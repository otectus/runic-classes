package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells a player, at most once a minute, that their kit came without a role; the operator log gets the
 * slot and the skip reasons. No stack trace ever reaches the player. Bounded log for grants without a
 * player context.
 */
public final class EquipmentNotices {

    private static final long PLAYER_INTERVAL_TICKS = 20 * 60;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    private static final Set<String> LOGGED_NO_PLAYER = ConcurrentHashMap.newKeySet();
    /** Set while a kit is rolled only to prove a bag opens to something: that roll gives nothing. */
    private static final ThreadLocal<Boolean> QUIET = ThreadLocal.withInitial(() -> false);

    private EquipmentNotices() {}

    /** Runs {@code roll} with the player notices off; the bag that is handed out reports when opened. */
    public static <T> T quietly(java.util.function.Supplier<T> roll) {
        boolean before = QUIET.get();
        QUIET.set(true);
        try {
            return roll.get();
        } finally {
            QUIET.set(before);
        }
    }

    public static void unresolved(ServerPlayer player, ResolvedLoadout resolved) {
        if (QUIET.get()) return;
        var missing = resolved.unresolvedRequired();
        if (missing.isEmpty()) return;
        for (ResolvedLoadout.SlotResult slot : missing) {
            RunicClasses.LOGGER.warn("Starter equipment for {} ({} kit): {} {} - {}", player.getGameProfile().getName(),
                    resolved.classId(), slot.label(), slot.status(), slot.traces());
        }
        long now = player.level().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < PLAYER_INTERVAL_TICKS) return;
        LAST.put(player.getUUID(), now);
        Set<String> roles = new LinkedHashSet<>();
        for (ResolvedLoadout.SlotResult slot : missing) roles.add(slot.slot().role().key());
        Component className = Component.translatable("origin." + resolved.classId().getNamespace() + "." + resolved.classId().getPath() + ".name");
        for (String role : roles) {
            player.displayClientMessage(Component.translatable("message.runicclasses.equipment.unresolved", className,
                    Component.translatable("message.runicclasses.equipment.role." + role)), false);
        }
    }

    public static void noPlayer(ResourceLocation classId, String why) {
        if (LOGGED_NO_PLAYER.size() < 64 && LOGGED_NO_PLAYER.add(classId + why)) {
            RunicClasses.LOGGER.warn("The {} class_equipment entry was rolled {}; equipment depends on the player, so none was emitted.", classId, why);
        }
    }

    public static void forget(UUID player) {
        LAST.remove(player);
    }

    public static void clearAll() {
        LAST.clear();
        LOGGED_NO_PLAYER.clear();
    }
}
