package com.otectus.runicclasses;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterSpec;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies every starter item has its localized name, shared class lore, piece detail note, and
 * starter badge strings, and that all starter assets pass deterministic generator & strict checks.
 */
class TooltipParityTest {

    private static final Path EN_US = Path.of("src/main/resources/assets/runicclasses/lang/en_us.json");

    @Test
    void everyStarterItemHasNameLoreAndDetailTooltip() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(EN_US)).getAsJsonObject();
        assertTrue(lang.has("tooltip.runicclasses.starter"));
        assertTrue(lang.has("tooltip.runicclasses.starter.no_salvage"));
        for (StarterSpec spec : StarterCatalog.ALL) {
            assertNonBlank(lang, "item.runicclasses." + spec.emblemPath());
            assertNonBlank(lang, "item.runicclasses." + spec.weaponPath());
            assertNonBlank(lang, "tooltip.runicclasses." + spec.slug() + ".lore");
            assertNonBlank(lang, "tooltip.runicclasses." + spec.weaponPath() + ".detail");
            for (var aid : spec.armorIds()) {
                assertNonBlank(lang, "item.runicclasses." + aid.getPath());
                assertNonBlank(lang, "tooltip.runicclasses." + aid.getPath() + ".detail");
            }
        }
    }

    private static void assertNonBlank(JsonObject lang, String key) {
        assertTrue(lang.has(key), "missing lang key: " + key);
        assertFalse(lang.get(key).getAsString().trim().isEmpty(), "blank lang key: " + key);
    }

    @Test
    void starterAssetGeneratorAndStrictValidatorPass() throws IOException, InterruptedException {
        for (String[] cmd : new String[][]{
                {"python3", "tools/generate_starter_assets.py", "--check"},
                {"python3", "tools/validate_starters.py", "--strict"}
        }) {
            Process proc;
            try {
                proc = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            } catch (IOException noPython) {
                Assumptions.abort("python3 unavailable: " + noPython.getMessage());
                return;
            }
            String out = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(proc.waitFor(60, TimeUnit.SECONDS), "timed out: " + String.join(" ", cmd));
            assertEquals(0, proc.exitValue(), String.join(" ", cmd) + " failed:\n" + out);
        }
    }
}
