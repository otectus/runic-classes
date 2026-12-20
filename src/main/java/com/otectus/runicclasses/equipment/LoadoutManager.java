package com.otectus.runicclasses.equipment;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

import javax.annotation.Nullable;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The live starter loadouts: one immutable snapshot per server, the class definitions' pattern.
 *
 * <p>A reload parses the whole set first and commits only if every file parses; otherwise the last
 * valid snapshot stays live and each problem is logged with its file and field. On the first load of
 * a server there is no last snapshot, so the defaults bundled in this mod's own jar are read straight
 * from the jar (not through the resource stack the bad override came from) and committed instead.
 * Reloading changes unopened bags and future grants only; it never touches an item already given.
 */
public final class LoadoutManager extends SimpleJsonResourceReloadListener {

    public static final String FOLDER = "starter_loadouts";
    private static final Gson GSON = new GsonBuilder().create();

    /**
     * @param sources  the pack each definition came from ({@code bundled default} for jar fallbacks)
     * @param problems what the last reload reported, committed or not
     */
    public record Snapshot(Map<ResourceLocation, LoadoutDefinition> byClass, Map<ResourceLocation, String> sources,
                           int revision, List<String> problems, boolean lastReloadRejected) {

        public static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), 0, List.of(), false);

        @Nullable
        public LoadoutDefinition get(ResourceLocation classId) {
            return byClass.get(classId);
        }
    }

    private static volatile Snapshot current = Snapshot.EMPTY;
    private static volatile NormalizedCache normalizedCache;

    private record NormalizedCache(Snapshot raw, com.otectus.runicclasses.config.RCServerConfig.DeliveryMode mode,
                                   boolean includeShield, Snapshot normalized) {}

    public LoadoutManager() {
        super(GSON, FOLDER);
    }

    /** Policy-normalized live snapshot (read by runtime delivery, commands, and Runecraft Core preview). */
    public static Snapshot snapshot() {
        Snapshot raw = current;
        if (raw.byClass().isEmpty()) return raw;
        var mode = StarterPolicy.deliveryMode();
        boolean shield = StarterPolicy.includeLegacyShield();
        NormalizedCache cache = normalizedCache;
        if (cache != null && cache.raw() == raw && cache.mode() == mode && cache.includeShield() == shield) {
            return cache.normalized();
        }
        Snapshot norm = StarterPolicy.normalizeSnapshot(raw);
        normalizedCache = new NormalizedCache(raw, mode, shield, norm);
        return norm;
    }

    /** Unnormalized raw datapack snapshot before StarterPolicy projection. */
    public static Snapshot rawSnapshot() {
        return current;
    }

    /** Puts a snapshot back (the reload GameTest restores the live data after exercising a reload). */
    public static synchronized void restore(Snapshot snapshot) {
        current = snapshot;
        normalizedCache = null;
    }

    /** Server stop: the next server starts from its own data. */
    public static void clear() {
        current = Snapshot.EMPTY;
        normalizedCache = null;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> own = new LinkedHashMap<>();
        files.entrySet().stream().filter(e -> ClassIds.MOD_ID.equals(e.getKey().getNamespace()))
                .sorted(Map.Entry.comparingByKey()).forEach(e -> own.put(e.getKey(), e.getValue()));
        Map<ResourceLocation, String> sources = new LinkedHashMap<>();
        for (ResourceLocation id : own.keySet()) {
            ResourceLocation file = new ResourceLocation(id.getNamespace(), FOLDER + "/" + id.getPath() + ".json");
            sources.put(id, manager.getResource(file).map(Resource::sourcePackId).orElse("?"));
        }
        commit(own, sources, false);
    }

    /** Parses and commits a candidate set (the reload path; public for the reload GameTest). */
    public static synchronized Snapshot commit(Map<ResourceLocation, JsonElement> files, Map<ResourceLocation, String> sources, boolean quiet) {
        Map<ResourceLocation, LoadoutDefinition> parsed = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            try {
                LoadoutDefinition def = LoadoutParser.parse(entry.getKey(), entry.getValue());
                parsed.put(def.classId(), def);
            } catch (RuntimeException e) {
                problems.add("ERROR " + e.getMessage() + " [" + sources.getOrDefault(entry.getKey(), "?") + "]");
            }
        }
        boolean rejected = !problems.isEmpty();
        Snapshot previous = current;
        Snapshot next;
        if (!rejected) {
            for (ResourceLocation id : LoadoutParser.knownClasses()) {
                if (!parsed.containsKey(id)) problems.add("WARNING " + id + " has no starter loadout; its bag gives no equipment");
            }
            next = new Snapshot(Collections.unmodifiableMap(parsed), Map.copyOf(sources), previous.revision() + 1, List.copyOf(problems), false);
        } else if (previous.revision() > 0 && !previous.byClass().isEmpty()) {
            next = new Snapshot(previous.byClass(), previous.sources(), previous.revision(), List.copyOf(problems), true);
        } else {
            Map<ResourceLocation, LoadoutDefinition> bundled = new LinkedHashMap<>();
            Map<ResourceLocation, String> bundledSources = new LinkedHashMap<>();
            for (ResourceLocation id : LoadoutParser.knownClasses()) {
                try {
                    JsonElement json = bundledJson(id);
                    if (json == null) continue;
                    bundled.put(id, LoadoutParser.parse(id, json));
                    bundledSources.put(id, "bundled default");
                } catch (RuntimeException e) {
                    problems.add("ERROR bundled default " + id + ": " + e.getMessage());
                }
            }
            problems.add("WARNING the first load was rejected; the " + bundled.size() + " loadouts bundled with Runic Classes are live");
            next = new Snapshot(Collections.unmodifiableMap(bundled), Map.copyOf(bundledSources), previous.revision() + 1, List.copyOf(problems), true);
        }
        current = next;
        normalizedCache = null;
        if (!quiet) {
            for (String problem : problems) {
                if (problem.startsWith("ERROR")) RunicClasses.LOGGER.error("Starter loadouts: {}", problem);
                else RunicClasses.LOGGER.warn("Starter loadouts: {}", problem);
            }
            if (rejected) RunicClasses.LOGGER.error("Starter loadouts rejected; revision {} ({} loadouts) stays live.", next.revision(), next.byClass().size());
            else RunicClasses.LOGGER.info("Loaded {} starter loadout(s), revision {}.", next.byClass().size(), next.revision());
        }
        return next;
    }

    /** Reads a default loadout from Runic Classes' own jar, bypassing every datapack. */
    @Nullable
    public static JsonElement bundledJson(ResourceLocation classId) {
        try {
            IModFileInfo info = ModList.get().getModFileById(ClassIds.MOD_ID);
            if (info == null) return null;
            Path path = info.getFile().findResource("data", ClassIds.MOD_ID, FOLDER, classId.getPath() + ".json");
            if (!Files.isRegularFile(path)) return null;
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader);
            }
        } catch (Exception e) {
            RunicClasses.LOGGER.warn("Could not read the bundled starter loadout for {}: {}", classId, e.toString());
            return null;
        }
    }
}
