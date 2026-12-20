package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.Perks;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic, source-driven English/localized text formatting for class cards, perks, powers, and native UI (1F, MED-06).
 * Computes formatted perk descriptions from live adopted definition values rather than hard-coded defaults.
 */
public final class ClassText {

    private ClassText() {}

    public static Component className(String slug) {
        return Component.translatable("origin." + ClassIds.MOD_ID + "." + slug + ".name");
    }

    public static Component classLore(String slug) {
        return Component.translatable("origin." + ClassIds.MOD_ID + "." + slug + ".description");
    }

    public static Component perkName(String path) {
        return Component.translatable("perk." + ClassIds.MOD_ID + "." + path);
    }

    public static Component powerName(String path) {
        return Component.translatable("power." + ClassIds.MOD_ID + "." + path);
    }

    public static Component powerDescription(String path) {
        return Component.translatable("power." + ClassIds.MOD_ID + "." + path + ".description");
    }

    /** Formats a perk description using its live effective definition values. */
    public static Component perkDescription(ClassDefinition.PerkBinding binding) {
        String key = "perk." + ClassIds.MOD_ID + "." + binding.path() + ".description";
        List<Object> args = new ArrayList<>();
        int count = binding.values().size();
        for (int i = 0; i < count; i++) {
            double v = Perks.v(binding.path(), i);
            args.add(formatPerkArg(binding.path(), i, v));
        }
        return Component.translatable(key, args.toArray());
    }

    private static String formatPerkArg(String path, int index, double value) {
        com.otectus.runicclasses.data.ClassKit.PerkSpec spec = null;
        for (var s : com.otectus.runicclasses.data.ClassKit.PERKS) {
            if (s.path().equals(path)) {
                spec = s;
                break;
            }
        }
        String num = value == Math.rint(value) ? Long.toString(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value);
        if (spec == null || index < 0 || index >= spec.values().size()) return num;
        String type = spec.values().get(index).type();
        return switch (type) {
            case "PERCENT" -> num + "%";
            case "DURATION" -> num + "s";
            default -> num;
        };
    }

    /** Elides text to fit {@code maxWidth} pixels with an ellipsis, preserving full text for tooltips (LOW-03). */
    public static Component elide(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        int avail = Math.max(0, maxWidth - font.width(ellipsis));
        String cut = font.plainSubstrByWidth(text.getString(), avail);
        return Component.literal(cut + ellipsis).setStyle(text.getStyle());
    }

    /** Builds the mode-aware class summary line shown in the native chooser. */
    public static MutableComponent modeSummary(ClassDefinition def) {
        if (def.isClassless()) {
            return Component.translatable("power.runicclasses.display_classless_1.description");
        }
        if (Hosts.progression().isRunicSkills()) {
            return Component.translatable("power.runicclasses.display_" + def.path() + "_1.description");
        }
        return Component.translatable("screen.runicclasses.native.track_summary",
                def.startLevel(), 36, 13, 21, 29);
    }
}
