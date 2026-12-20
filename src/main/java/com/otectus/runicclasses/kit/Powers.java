package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Host-independent Power helpers delegating to {@link Hosts#progression()}.
 */
public final class Powers {

    private Powers() {}

    public static boolean ready(@Nullable Player player, String path) {
        return Hosts.progression().powerReady(player, path);
    }

    public static boolean startCooldown(ServerPlayer player, String path, long now) {
        return Hosts.progression().startPowerCooldown(player, path, now);
    }

    public static void proc(ServerPlayer player, String path, @Nullable Entity target) {
        Hosts.progression().firePowerProc(player, path, target);
    }

    public static boolean trigger(ServerPlayer player, String path, long now, @Nullable Entity target) {
        if (!ready(player, path) || !startCooldown(player, path, now)) return false;
        proc(player, path, target);
        return true;
    }

    public static double value(String path, String key, double fallback) {
        return Hosts.progression().powerValue(path, key, fallback);
    }

    public static int ticks(String path, String key, int fallback) {
        return Hosts.progression().powerTicks(path, key, fallback);
    }
}
