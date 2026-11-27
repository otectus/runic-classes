package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.world.item.Item;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reads an Epic Knights weapon's configured two-handed level without compiling against the mod:
 * {@code com.magistuarmory.item.MedievalWeaponItem.type} (public, final) and
 * {@code WeaponType.getTwoHanded()}, as in Epic Knights 10.15. The value comes from the installed
 * weapon configuration, so a pack that edits it is judged by its own numbers. Anything else, or a
 * build whose shape differs, reads as one-handed (0) and is logged once.
 */
public final class Handedness {

    private static final String WEAPON_CLASS = "com.magistuarmory.item.MedievalWeaponItem";
    private static volatile Field typeField;
    private static volatile Method twoHanded;
    private static volatile boolean broken;

    private Handedness() {}

    /** Epic Knights' two-handed level: 0 one-handed, 1 or more penalised with an occupied off hand. */
    public static int twoHandedLevel(Item item) {
        if (broken || item == null) return 0;
        Class<?> owner = epicKnightsWeaponClass(item.getClass());
        if (owner == null) return 0;
        try {
            if (typeField == null) {
                Field field = owner.getField("type");
                Method method = field.getType().getMethod("getTwoHanded");
                twoHanded = method;
                typeField = field;
            }
            Object type = typeField.get(item);
            return type == null ? 0 : ((Number) twoHanded.invoke(type)).intValue();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken = true;
            RunicClasses.LOGGER.warn("Epic Knights' weapon type is not readable ({}); starter handedness checks are off.", e.toString());
            return 0;
        }
    }

    private static Class<?> epicKnightsWeaponClass(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            if (WEAPON_CLASS.equals(c.getName())) return c;
        }
        return null;
    }
}
