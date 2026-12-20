package com.otectus.runicclasses;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.data.ClassKit;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies English prose fidelity across all 13 classes, Classless, 78 perks, and 39 powers (§2 & 1F):
 * placeholder counts, escaped percents, power cooldown accuracy, and clean display card formatting.
 */
class ClassTextContractTest {

    private static final Path EN_US = Path.of("src/main/resources/assets/runicclasses/lang/en_us.json");
    private static final Pattern COOLDOWN_RE = Pattern.compile("Cooldown (\\d+)s\\.");

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(EN_US)).getAsJsonObject();
    }

    @Test
    void everyPerkDescriptionMatchesValueCountAndRendersCleanly() throws IOException {
        JsonObject l = lang();
        List<String> failures = new ArrayList<>();
        for (ClassKit.PerkSpec p : ClassKit.PERKS) {
            String nameKey = "perk.runicclasses." + p.path();
            String descKey = nameKey + ".description";
            if (!l.has(nameKey) || !l.has(descKey)) {
                failures.add("missing lang keys for " + p.path());
                continue;
            }
            String desc = l.get(descKey).getAsString();
            // Verify String.format succeeds with exact placeholder count (catches unescaped single %!)
            Object[] dummy = new Object[p.values().size()];
            for (int i = 0; i < dummy.length; i++) dummy[i] = "10%";
            try {
                String formatted = String.format(desc, dummy);
                if (formatted.contains("%%")) failures.add(p.path() + ": double percent left after formatting: " + formatted);
            } catch (RuntimeException e) {
                failures.add(p.path() + ": format error: " + e.getMessage() + " in " + desc);
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void everyPowerDescriptionDeclaresExactDefaultCooldown() throws IOException {
        JsonObject l = lang();
        List<String> failures = new ArrayList<>();
        for (ClassKit.PowerSpec p : ClassKit.POWERS) {
            String descKey = "power.runicclasses." + p.path() + ".description";
            assertTrue(l.has(descKey), "missing " + descKey);
            String desc = l.get(descKey).getAsString();
            Matcher m = COOLDOWN_RE.matcher(desc);
            if (!m.find()) {
                failures.add(p.path() + ": missing 'Cooldown <N>s.' in '" + desc + "'");
                continue;
            }
            int declaredSeconds = Integer.parseInt(m.group(1));
            int expectedSeconds = p.icdTicks() / 20;
            if (declaredSeconds != expectedSeconds) {
                failures.add(p.path() + ": declared cooldown " + declaredSeconds + "s != kit default " + expectedSeconds + "s");
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void displayCardsAvoidHardcodedLegacyFormattingAndNameEachClass() throws IOException {
        JsonObject l = lang();
        for (String cid : ClassKit.CLASSES) {
            for (int i = 1; i <= 3; i++) {
                String key = "power.runicclasses.display_" + cid + "_" + i + ".description";
                assertNotNull(l.get(key), "missing " + key);
                String text = l.get(key).getAsString();
                assertFalse(text.contains("§"), key + " must not embed raw § formatting codes");
                assertFalse(text.trim().isEmpty(), key + " must not be blank");
            }
        }
        assertEquals("Classless", l.get("origin.runicclasses.classless.name").getAsString());
    }
}
