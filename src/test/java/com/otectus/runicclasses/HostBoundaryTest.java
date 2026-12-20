package com.otectus.runicclasses;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies host-boundary isolation (CRIT-03): no common production class outside the isolated
 * Origins / Runic Skills adapter packages references any optional-host class constant.
 */
class HostBoundaryTest {

    private static final Path MAIN_CLASSES = Path.of("build/classes/java/main/com/otectus/runicclasses");

    private static final List<String> ALLOWED_ADAPTER_FRAGMENTS = List.of(
            "integration/origins/",
            "integration/runicskills/",
            "registry/RCPerks",
            "registry/RCPowers",
            "client/SkillsScreenClassBadge"
    );

    private static final List<String> FORBIDDEN_PREFIXES = List.of(
            "io/github/edwinmindcraft/origins/",
            "io/github/edwinmindcraft/apoli/",
            "io/github/edwinmindcraft/calio/",
            "com/otectus/runicskills/"
    );

    @Test
    void noOptionalHostTypesLeakIntoCommonBytecode() throws IOException {
        assertTrue(Files.isDirectory(MAIN_CLASSES), "compiled main classes must exist at " + MAIN_CLASSES);
        List<String> leaks = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(MAIN_CLASSES)) {
            for (Path p : walk.filter(f -> f.toString().endsWith(".class")).toList()) {
                String rel = MAIN_CLASSES.relativize(p).toString().replace('\\', '/');
                if (ALLOWED_ADAPTER_FRAGMENTS.stream().anyMatch(rel::contains)) continue;
                String bytesAsLatin = new String(Files.readAllBytes(p), StandardCharsets.ISO_8859_1);
                for (String forbidden : FORBIDDEN_PREFIXES) {
                    if (bytesAsLatin.contains(forbidden)) {
                        leaks.add(rel + " references " + forbidden);
                    }
                }
            }
        }
        assertTrue(leaks.isEmpty(), "Optional host type(s) leaked into common bytecode:\n" + String.join("\n", leaks));
    }
}
