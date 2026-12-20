package com.otectus.runicclasses;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterSpec;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the compiled {@link StarterCatalog} against all §3/§4 numerical budgets, uniqueness
 * invariants, Monk light-armor thresholds, Better Combat data files, and Runic Skills auto-gate
 * exclusions.
 */
class StarterManifestTest {

    private static final Path RES = Path.of("src/main/resources");

    @Test
    void catalogContainsAll14Classes14EmblemsAnd70UniqueGearItems() {
        assertEquals(14, StarterCatalog.ALL.size());
        assertEquals(14, StarterCatalog.ALL_EMBLEM_IDS.size());
        assertEquals(14, StarterCatalog.ALL_WEAPON_IDS.size());
        assertEquals(56, StarterCatalog.ALL_ARMOR_IDS.size());
        assertEquals(70, StarterCatalog.ALL_GEAR_IDS.size());
        for (var e : StarterCatalog.ALL_EMBLEM_IDS) {
            assertFalse(StarterCatalog.isStarterGear(e), "emblem must not be in starter gear: " + e);
        }
    }

    @Test
    void allArmorBudgetsAndMonkLightLimitsHold() {
        for (StarterSpec spec : StarterCatalog.ALL) {
            assertTrue(spec.totalDefense() >= 5 && spec.totalDefense() <= 8,
                    spec.slug() + ": total defense " + spec.totalDefense() + " outside [5, 8]");
            assertTrue(spec.weaponUses() >= 64 && spec.weaponUses() <= 96,
                    spec.slug() + ": weapon uses " + spec.weaponUses() + " outside early-game range");
            if (spec.bow()) {
                assertEquals(0.0, spec.deltaDamage(), 1e-6);
                assertEquals(0.0, spec.deltaSpeed(), 1e-6);
            } else {
                assertTrue(spec.damage() >= 3.0 && spec.damage() <= 5.0, spec.slug() + ": damage out of budget");
                assertTrue(spec.speed() >= 1.15 && spec.speed() <= 1.85, spec.slug() + ": speed out of budget");
            }
        }
        StarterSpec monk = StarterCatalog.bySlug("monk");
        assertNotNull(monk);
        assertTrue(monk.headDefense() < 2 && monk.chestDefense() < 6 && monk.legsDefense() < 5 && monk.feetDefense() < 2,
                "Monk armor must stay strictly below iron thresholds per slot");
    }

    @Test
    void autoGateExcludedContainsExactlyAll70LiteralStarterGearIds() throws IOException {
        Path excluded = RES.resolve("data/runicskills/tags/items/auto_gate/excluded.json");
        JsonObject doc = JsonParser.parseString(Files.readString(excluded)).getAsJsonObject();
        assertFalse(doc.get("replace").getAsBoolean());
        JsonArray arr = doc.getAsJsonArray("values");
        Set<String> listed = new HashSet<>();
        for (var el : arr) listed.add(el.getAsString());
        assertEquals(70, listed.size());
        for (var id : StarterCatalog.ALL_GEAR_IDS) {
            assertTrue(listed.contains(id.toString()), "missing from auto_gate/excluded.json: " + id);
        }
    }

    @Test
    void everyStarterWeaponHasMatchingBetterCombatParentFile() throws IOException {
        for (StarterSpec spec : StarterCatalog.ALL) {
            Path bc = RES.resolve("data/runicclasses/weapon_attributes/" + spec.weaponPath() + ".json");
            assertTrue(Files.isRegularFile(bc), "missing Better Combat file: " + bc);
            JsonObject doc = JsonParser.parseString(Files.readString(bc)).getAsJsonObject();
            assertEquals("bettercombat:" + spec.bcParent(), doc.get("parent").getAsString());
        }
    }
}
