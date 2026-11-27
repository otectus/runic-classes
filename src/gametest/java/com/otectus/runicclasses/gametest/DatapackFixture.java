package com.otectus.runicclasses.gametest;

import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * A real datapack in the test world's {@code datapacks} folder, loaded the way an operator loads one:
 * the pack repository is rediscovered and {@code MinecraftServer.reloadResources} runs with the pack
 * selected last (so it wins), exactly what {@code /reload} does for a newly added folder. Every reload
 * listener runs: Minecraft's loot tables, Runic Classes' class data and loadouts, Treasure Bags' types.
 */
final class DatapackFixture {

    static final String NAME = "runicclasses_gametest_fixture";
    static final String PACK_ID = "file/" + NAME;

    private DatapackFixture() {}

    static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(NAME);
    }

    /** Replaces the fixture with exactly these files (paths relative to the pack root, e.g. {@code data/...}). */
    static void write(MinecraftServer server, Map<String, String> files) {
        Path root = dir(server);
        try {
            delete(root);
            Files.createDirectories(root);
            Files.writeString(root.resolve("pack.mcmeta"),
                    "{\"pack\":{\"pack_format\":15,\"description\":\"Runic Classes GameTest fixture\"}}", StandardCharsets.UTF_8);
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path path = root.resolve(file.getKey());
                Files.createDirectories(path.getParent());
                Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new GameTestAssertException("cannot write the datapack fixture: " + e);
        }
    }

    static void remove(MinecraftServer server) {
        try {
            delete(dir(server));
        } catch (IOException e) {
            throw new GameTestAssertException("cannot remove the datapack fixture: " + e);
        }
    }

    /** {@code /reload}: rediscover packs, keep the selection, add the fixture last when it exists. */
    static CompletableFuture<Void> reload(MinecraftServer server) {
        PackRepository packs = server.getPackRepository();
        packs.reload();
        List<String> selected = new ArrayList<>(packs.getSelectedIds());
        selected.remove(PACK_ID);
        if (packs.isAvailable(PACK_ID)) selected.add(PACK_ID);
        return server.reloadResources(selected);
    }

    static boolean selected(MinecraftServer server) {
        return server.getPackRepository().getSelectedIds().contains(PACK_ID);
    }

    private static void delete(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
