package com.otectus.runicclasses.host;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.registry.RCItems;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.RepickService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nullable;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Standalone Forge selection host used when Origins is absent.
 *
 * <p>Persists the player's chosen class in {@link ClassState#selectedId} and gates client-initiated
 * confirmation behind a short-lived server-issued nonce bound to the player's epoch, data revision,
 * mode, and optional Class Orb hand. Closing the native chooser screen is a no-op and never consumes
 * an Orb or clears an existing class.
 */
public final class NativeSelectionHost implements SelectionHost {

    public enum Mode { INITIAL, ORB_REPICK, ADMIN_CHOOSE }

    public record PendingSelection(long nonce, long epoch, int dataRevision, Mode mode,
                                   @Nullable InteractionHand orbHand, long expiresAtTick) {
        public boolean matches(long nonce, long epoch, int dataRevision, long now) {
            return this.nonce == nonce && this.epoch == epoch && this.dataRevision == dataRevision && now <= expiresAtTick;
        }
    }

    /** Server-side selection nonce lifetime: 5 minutes. */
    private static final long NONCE_LIFETIME_TICKS = 20L * 60 * 5;
    private static final SecureRandom RNG = new SecureRandom();
    private static final Map<UUID, PendingSelection> PENDING = new ConcurrentHashMap<>();

    @Override
    public String id() {
        return "native";
    }

    @Override
    public boolean isOrigins() {
        return false;
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public ClassHelper.Selection selection(Player player) {
        if (player instanceof FakePlayer) return new ClassHelper.Selection(ClassHelper.Kind.NO_CONTAINER, null, null);
        ClassState state = RCCapabilities.get(player);
        if (state == null) return new ClassHelper.Selection(ClassHelper.Kind.NO_CONTAINER, null, null);
        if (state.selectedId.isEmpty()) return new ClassHelper.Selection(ClassHelper.Kind.EMPTY, null, null);
        ResourceLocation origin = ResourceLocation.tryParse(state.selectedId);
        if (origin == null || ClassIds.EMPTY_ORIGIN_ID.equals(origin)) {
            return new ClassHelper.Selection(ClassHelper.Kind.EMPTY, null, null);
        }
        ClassDefinition def = ClassDataManager.forLevel(player.level()).byOrigin(origin);
        if (def == null) return new ClassHelper.Selection(ClassHelper.Kind.UNKNOWN, origin, null);
        return new ClassHelper.Selection(def.isClassless() ? ClassHelper.Kind.CLASSLESS : ClassHelper.Kind.CLASS, origin, def);
    }

    @Override
    public boolean hasCompletedOtherLayers(ServerPlayer player) {
        return true;
    }

    @Override
    public boolean isValidChoice(ServerPlayer player, ResourceLocation classId) {
        return ClassDataManager.server().byId(classId) != null;
    }

    @Override
    public boolean setClass(ServerPlayer player, ResourceLocation classId, boolean notifyChosen) {
        ClassState state = RCCapabilities.get(player);
        ClassDefinition def = ClassDataManager.server().byId(classId);
        if (state == null || def == null) return false;
        PENDING.remove(player.getUUID());
        state.selectedId = def.origin().toString();
        state.selectionHost = "native";
        state.selectionEpoch++;
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());
        ClassReconciler.reconcile(player);
        RCNetwork.syncState(player);
        return true;
    }

    @Override
    public boolean clearClass(ServerPlayer player, boolean prompt) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return false;
        PENDING.remove(player.getUUID());
        state.selectedId = "";
        state.selectionHost = "native";
        state.selectionEpoch++;
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());
        ClassReconciler.reconcile(player);
        RCNetwork.syncState(player);
        if (prompt) openChooser(player, Mode.ADMIN_CHOOSE, null);
        return true;
    }

    @Override
    public RepickService.Result reopenSelection(ServerPlayer player, boolean fromOrb, @Nullable InteractionHand hand) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) {
            return new RepickService.Result(Component.translatable("message.runicclasses.orb.unavailable"));
        }
        long now = player.level().getGameTime();
        if (fromOrb) {
            if (!RCServerConfig.get(RCServerConfig.ALLOW_REPICK, true)) {
                return new RepickService.Result(Component.translatable("message.runicclasses.orb.disabled"));
            }
            if (state.selectedId.isEmpty()) {
                return new RepickService.Result(Component.translatable("message.runicclasses.orb.incomplete"));
            }
            int cooldown = RCServerConfig.get(RCServerConfig.REPICK_COOLDOWN_TICKS, 0);
            if (cooldown > 0 && state.lastRepickGameTime != Long.MIN_VALUE) {
                long remaining = state.lastRepickGameTime + cooldown - now;
                if (remaining > 0) {
                    return new RepickService.Result(Component.translatable("message.runicclasses.orb.cooldown", (remaining + 19) / 20));
                }
            }
            openChooser(player, Mode.ORB_REPICK, hand);
            return new RepickService.Result(null);
        }
        openChooser(player, Mode.ADMIN_CHOOSE, null);
        return new RepickService.Result(null);
    }

    /** Opens the native chooser for an unchosen player (self-only `/runicclasses select` or first login). */
    public boolean openIfUnchosen(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null || !state.selectedId.isEmpty() || !player.isAlive() || player instanceof FakePlayer) return false;
        openChooser(player, Mode.INITIAL, null);
        return true;
    }

    public long pendingNonce(UUID playerId) {
        PendingSelection p = PENDING.get(playerId);
        return p == null ? 0L : p.nonce();
    }

    public void openChooser(ServerPlayer player, Mode mode, @Nullable InteractionHand orbHand) {
        ClassState state = RCCapabilities.get(player);
        if (state == null || player.connection == null) return;
        long now = player.level().getGameTime();
        long nonce = nextNonce();
        int rev = ClassDataManager.server().revision();
        PendingSelection pending = new PendingSelection(nonce, state.selectionEpoch, rev, mode, orbHand, now + NONCE_LIFETIME_TICKS);
        PENDING.put(player.getUUID(), pending);
        RCNetwork.sendNativeChooser(player, nonce, state.selectionEpoch, rev, mode.ordinal());
    }

    /** Server-authoritative confirmation handler invoked by {@code C2SClassAction}. */
    public Component confirmFromClient(ServerPlayer player, ResourceLocation classId, long nonce, int clientRevision) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return Component.translatable("message.runicclasses.orb.unavailable");
        if (state.futureSchemaQuarantined) {
            return Component.translatable("message.runicclasses.native.quarantined");
        }
        PendingSelection pending = PENDING.get(player.getUUID());
        long now = player.level().getGameTime();
        int serverRev = ClassDataManager.server().revision();
        if (pending == null || !pending.matches(nonce, state.selectionEpoch, serverRev, now) || clientRevision != serverRev) {
            PENDING.remove(player.getUUID());
            return Component.translatable("message.runicclasses.native.stale_selection");
        }
        ClassDefinition def = ClassDataManager.server().byId(classId);
        if (def == null) {
            return Component.translatable("commands.runicclasses.set.unknown", classId.toString());
        }
        if (pending.mode() == Mode.ORB_REPICK) {
            if (!RCServerConfig.get(RCServerConfig.ALLOW_REPICK, true)) {
                PENDING.remove(player.getUUID());
                return Component.translatable("message.runicclasses.orb.disabled");
            }
            int cooldown = RCServerConfig.get(RCServerConfig.REPICK_COOLDOWN_TICKS, 0);
            if (cooldown > 0 && state.lastRepickGameTime != Long.MIN_VALUE) {
                long remaining = state.lastRepickGameTime + cooldown - now;
                if (remaining > 0) {
                    PENDING.remove(player.getUUID());
                    return Component.translatable("message.runicclasses.orb.cooldown", (remaining + 19) / 20);
                }
            }
            if (!player.getAbilities().instabuild) {
                InteractionHand hand = pending.orbHand() != null ? pending.orbHand() : InteractionHand.MAIN_HAND;
                ItemStack held = player.getItemInHand(hand);
                if (!held.is(RCItems.CLASS_ORB.get())) {
                    // Check the other hand as a safe fallback in case slot didn't change item identity.
                    InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    if (!player.getItemInHand(other).is(RCItems.CLASS_ORB.get())) {
                        PENDING.remove(player.getUUID());
                        return Component.translatable("message.runicclasses.native.missing_orb");
                    }
                    hand = other;
                    held = player.getItemInHand(hand);
                }
                // Consume the single pending selection, apply the transition, then shrink the Orb on success.
                if (!PENDING.remove(player.getUUID(), pending)) {
                    return Component.translatable("message.runicclasses.native.stale_selection");
                }
                state.selectedId = def.origin().toString();
                state.selectionHost = "native";
                state.selectionEpoch++;
                state.lastRepickGameTime = now;
                state.bumpRevision();
                ClassHelper.invalidate(player.getUUID());
                ClassReconciler.reconcile(player);
                held.shrink(1);
                RCNetwork.syncState(player);
                return null;
            }
        }

        if (!PENDING.remove(player.getUUID(), pending)) {
            return Component.translatable("message.runicclasses.native.stale_selection");
        }
        state.selectedId = def.origin().toString();
        state.selectionHost = "native";
        state.selectionEpoch++;
        if (pending.mode() == Mode.ORB_REPICK) state.lastRepickGameTime = now;
        state.bumpRevision();
        ClassHelper.invalidate(player.getUUID());
        ClassReconciler.reconcile(player);
        RCNetwork.syncState(player);
        return null;
    }

    @Override
    public void onPlayerLogin(ServerPlayer player) {
        openIfUnchosen(player);
    }

    @Override
    public void onPlayerLogout(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    @Override
    public void clearAll() {
        PENDING.clear();
    }

    @Override
    public List<ClassDefinitionValidator.Problem> validateSelectionLayer(Map<ResourceLocation, ClassDefinition> definitions) {
        return List.of();
    }

    public static void invalidatePending(UUID player) {
        PENDING.remove(player);
    }

    private static long nextNonce() {
        long n = RNG.nextLong();
        return n == 0L ? 1L : n;
    }
}
