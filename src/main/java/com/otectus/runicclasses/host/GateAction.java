package com.otectus.runicclasses.host;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Host-independent equipment action categories matching Runic Skills' {@code LockAction} names.
 * Common equipment code uses this enum so it never links {@code com.otectus.runicskills.*} directly.
 */
public enum GateAction {
    USE(true),
    ATTACK(true),
    EQUIP(true),
    CRAFT(true),
    TAKE(true),
    MINE(true),
    CAST(false),
    INTERACT_BLOCK(false),
    PLACE_BLOCK(false),
    MINE_BLOCK(false);

    private final boolean stackAction;

    GateAction(boolean stackAction) {
        this.stackAction = stackAction;
    }

    public boolean appliesToStack() {
        return stackAction;
    }

    @Nullable
    public static GateAction byName(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return null;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Converts either a {@link GateAction} or a foreign enum with the same constant name (e.g. LockAction). */
    @Nullable
    public static GateAction coerce(@Nullable Object obj) {
        if (obj instanceof GateAction action) return action;
        if (obj instanceof Enum<?> e) return byName(e.name());
        if (obj instanceof String s) return byName(s);
        return null;
    }
}
