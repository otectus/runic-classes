package com.otectus.runicclasses.service;

import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Queries a player's chosen and applied class.
 *
 * <p>{@link #selection} delegates to the active {@link com.otectus.runicclasses.host.SelectionHost}
 * (Origins when installed, native Forge state otherwise). {@link #appliedClass} reads what Runic
 * Classes has applied and is memoised per tick per logical side. Preserves public static
 * {@link #appliedClass(Player)} and {@link #state(Player)} signatures for Runecraft Core.
 */
public final class ClassHelper {

    public enum Kind {
        NO_CONTAINER,
        EMPTY,
        CLASSLESS,
        CLASS,
        UNKNOWN
    }

    public record Selection(Kind kind, @Nullable ResourceLocation origin, @Nullable ClassDefinition definition) {
        public boolean isChosen() {
            return kind == Kind.CLASSLESS || kind == Kind.CLASS;
        }
    }

    private record Memo(long tick, int stateRev, String applied) {}

    private static final Map<UUID, Memo> SERVER_MEMO = new ConcurrentHashMap<>();
    private static final Map<UUID, Memo> CLIENT_MEMO = new ConcurrentHashMap<>();

    private ClassHelper() {}

    public static Selection selection(Player player) {
        return Hosts.selection().selection(player);
    }

    @Nullable
    public static ClassState state(@Nullable Player player) {
        return RCCapabilities.get(player);
    }

    /** The applied class's short name ({@code fighter}), or empty for none. Memoised per tick. */
    public static String appliedClass(@Nullable Player player) {
        if (player == null) return "";
        long tick = player.level().getGameTime();
        Map<UUID, Memo> memos = player.level().isClientSide() ? CLIENT_MEMO : SERVER_MEMO;
        ClassState state = RCCapabilities.get(player);
        int rev = state == null ? -1 : state.stateRevision;
        Memo memo = memos.get(player.getUUID());
        if (memo != null && memo.tick() == tick && memo.stateRev() == rev) return memo.applied();
        String applied = state == null ? "" : state.appliedPath();
        memos.put(player.getUUID(), new Memo(tick, rev, applied));
        return applied;
    }

    public static boolean isMember(@Nullable Player player, String classPath) {
        return !classPath.isEmpty() && classPath.equals(appliedClass(player));
    }

    public static void invalidate(UUID player) {
        SERVER_MEMO.remove(player);
        CLIENT_MEMO.remove(player);
    }

    public static void clearAll() {
        SERVER_MEMO.clear();
        CLIENT_MEMO.clear();
    }

    public static void clearServer() {
        SERVER_MEMO.clear();
    }

    public static void clearClient() {
        CLIENT_MEMO.clear();
    }

    public static int memoCount() {
        return SERVER_MEMO.size() + CLIENT_MEMO.size();
    }
}
