package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Host-independent Perk helpers delegating to {@link Hosts#progression()}.
 */
public final class Perks {

    public static final String SURVIVE_LOCKOUT = "runicskills.survive_lethal";
    public static final int SURVIVE_LOCKOUT_TICKS = 1200;

    private Perks() {}

    public static boolean on(Player player, String path) {
        return Hosts.progression().perkOn(player, path);
    }

    public static double v(String path, int index) {
        return Hosts.progression().perkValue(path, index);
    }

    public static double pct(String path, int index) {
        return Hosts.progression().perkValue(path, index) / 100.0;
    }

    public static int ticks(String path, int index) {
        return (int) Math.round(Hosts.progression().perkValue(path, index) * 20.0);
    }

    public static boolean ready(Player player, String path) {
        return Hosts.progression().perkReady(player, path);
    }

    public static void startCooldown(Player player, String path, int ticks) {
        Hosts.progression().startPerkCooldown(player, path, ticks);
    }

    public static boolean surviveLocked(Player player) {
        return Hosts.progression().surviveLocked(player);
    }

    public static void lockSurvive(Player player) {
        Hosts.progression().lockSurvive(player);
    }

    public static boolean unsurvivable(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }
}
