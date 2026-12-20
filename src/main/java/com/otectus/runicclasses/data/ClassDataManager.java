package com.otectus.runicclasses.data;

import com.google.gson.JsonParser;
import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.host.Hosts;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The live class definitions, one immutable snapshot per logical side.
 * Rejects partial or malformed client snapshots (MED-02) and separates server/client teardown (MED-01).
 */
public final class ClassDataManager {

    public record Snapshot(Map<ResourceLocation, ClassDefinition> byId,
                           Map<ResourceLocation, ClassDefinition> byOrigin,
                           Map<ResourceLocation, String> rawJson,
                           int revision) {

        public static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), Map.of(), 0);

        @Nullable
        public ClassDefinition byOrigin(@Nullable ResourceLocation origin) {
            return origin == null ? null : byOrigin.get(origin);
        }

        @Nullable
        public ClassDefinition byId(@Nullable ResourceLocation id) {
            return id == null ? null : byId.get(id);
        }

        @Nullable
        public ClassDefinition byPath(String path) {
            return byId.get(ClassIds.id(path));
        }
    }

    private static volatile Snapshot server = Snapshot.EMPTY;
    private static volatile Snapshot client = Snapshot.EMPTY;
    private static volatile List<ClassDefinitionValidator.Problem> lastProblems = List.of();
    private static volatile boolean pendingServerReconcile = false;

    private ClassDataManager() {}

    public static Snapshot server() {
        return server;
    }

    public static Snapshot client() {
        return client;
    }

    public static Snapshot forSide(boolean clientSide) {
        return clientSide ? client : server;
    }

    public static Snapshot forLevel(@Nullable Level level) {
        return level != null && level.isClientSide() ? client : server;
    }

    public static List<ClassDefinitionValidator.Problem> lastProblems() {
        return lastProblems;
    }

    public static boolean takePendingReconcile() {
        boolean pending = pendingServerReconcile;
        pendingServerReconcile = false;
        return pending;
    }

    static Snapshot build(Map<ResourceLocation, ClassDefinition> definitions, Map<ResourceLocation, String> raw, int revision) {
        Map<ResourceLocation, ClassDefinition> byId = new LinkedHashMap<>(definitions);
        Map<ResourceLocation, ClassDefinition> byOrigin = new LinkedHashMap<>();
        for (ClassDefinition def : definitions.values()) byOrigin.put(def.origin(), def);
        return new Snapshot(Collections.unmodifiableMap(byId), Collections.unmodifiableMap(byOrigin),
                Collections.unmodifiableMap(new LinkedHashMap<>(raw)), revision);
    }

    static void commitServer(Map<ResourceLocation, ClassDefinition> definitions, Map<ResourceLocation, String> raw,
                             List<ClassDefinitionValidator.Problem> problems) {
        Snapshot next = build(definitions, raw, server.revision() + 1);
        server = next;
        lastProblems = List.copyOf(problems);
        adopt(next);
        pendingServerReconcile = true;
    }

    static void rejectServer(List<ClassDefinitionValidator.Problem> problems) {
        lastProblems = List.copyOf(problems);
    }

    /**
     * Client side: parses all entries atomically and commits ONLY if every definition is valid and
     * belongs to the {@code runicclasses} namespace with a monotonic revision (MED-02).
     */
    public static boolean commitClient(Map<ResourceLocation, String> raw, int revision) {
        if (revision < client.revision() && client.revision() > 0) {
            RunicClasses.LOGGER.warn("Ignoring stale class definition snapshot revision {} (current {}).", revision, client.revision());
            return false;
        }
        Map<ResourceLocation, ClassDefinition> parsed = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        for (Map.Entry<ResourceLocation, String> entry : raw.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (id == null || !ClassIds.MOD_ID.equals(id.getNamespace())) {
                failures.add("invalid namespace: " + id);
                continue;
            }
            try {
                parsed.put(id, ClassDefinitionParser.parse(id, JsonParser.parseString(entry.getValue())));
            } catch (RuntimeException e) {
                failures.add(id + ": " + e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            RunicClasses.LOGGER.warn("Rejected malformed/partial class definitions snapshot revision {}; keeping previous snapshot: {}",
                    revision, failures);
            return false;
        }
        Snapshot next = build(parsed, raw, revision);
        client = next;
        adopt(next);
        return true;
    }

    public static void clearServer() {
        server = Snapshot.EMPTY;
        lastProblems = List.of();
        pendingServerReconcile = false;
    }

    public static void clearClient() {
        client = Snapshot.EMPTY;
    }

    private static void adopt(Snapshot snapshot) {
        for (ClassDefinition def : snapshot.byId().values()) {
            try {
                Hosts.progression().applyTunables(def);
            } catch (RuntimeException e) {
                RunicClasses.LOGGER.warn("Could not adopt perk numbers for {}: {}", def.id(), e.toString());
            }
        }
    }
}
