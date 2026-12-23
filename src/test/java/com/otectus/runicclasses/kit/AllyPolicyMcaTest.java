package com.otectus.runicclasses.kit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.ZombieVillager;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies zero-static-linkage MCA Reborn ally resolution in {@link AllyPolicy} (SE-016):
 * probes all four MCA package roots, recognizes spouses/family/allied guards/mercenaries/friends,
 * and strictly excludes hostile outlaws, negative-standing villagers, deceased nodes, and
 * {@code ZombieVillagerEntityMCA}.
 */
class AllyPolicyMcaTest {

    @Test
    void probeIsInactiveWhenMcaAbsentAndBytecodeHasZeroStaticMcaLinkage() throws IOException {
        AllyPolicy.McaBridge absent = AllyPolicy.McaBridge.probe(AllyPolicyMcaTest.class.getClassLoader());
        assertFalse(absent.operational(), "MCA bridge must be inactive when MCA is absent from classpath");
        assertNull(absent.resolvedRoot());

        Path kitClasses = Path.of("build/classes/java/main/com/otectus/runicclasses/kit");
        assertTrue(Files.isDirectory(kitClasses), "Compiled kit classes must exist at " + kitClasses);
        List<String> forbiddenDescriptors = List.of(
                "Lforge/net/conczin/mca/",
                "Lforge/net/mca/",
                "Lnet/conczin/mca/",
                "Lnet/mca/"
        );
        try (Stream<Path> walk = Files.list(kitClasses)) {
            List<Path> allyClasses = walk
                    .filter(p -> p.getFileName().toString().startsWith("AllyPolicy") && p.toString().endsWith(".class"))
                    .toList();
            assertFalse(allyClasses.isEmpty(), "Expected compiled AllyPolicy class files");
            for (Path cls : allyClasses) {
                String latin = new String(Files.readAllBytes(cls), StandardCharsets.ISO_8859_1);
                for (String desc : forbiddenDescriptors) {
                    assertFalse(latin.contains(desc),
                            cls.getFileName() + " must not statically link MCA descriptor " + desc);
                }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "forge.net.conczin.mca.",
            "forge.net.mca.",
            "net.conczin.mca.",
            "net.mca."
    })
    void probesAllFourPackageRootsAndEvaluatesSpouseFamilyGuardsAndExclusions(String root, @TempDir Path tempDir)
            throws Exception {
        Path compiledDir = compileSyntheticMcaRoot(root, tempDir);
        try (URLClassLoader loader = new URLClassLoader(
                new URL[]{compiledDir.toUri().toURL()},
                AllyPolicyMcaTest.class.getClassLoader())) {

            AllyPolicy.McaBridge bridge = AllyPolicy.McaBridge.probe(loader);
            assertTrue(bridge.operational(), "Bridge must activate for root " + root);
            assertEquals(root, bridge.resolvedRoot(), "Bridge must report exact resolved root");

            Class<?> villagerCls = Class.forName(root + "entity.VillagerEntityMCA", true, loader);
            Class<?> zombieCls = Class.forName(root + "entity.ZombieVillagerEntityMCA", true, loader);
            Class<?> relStateCls = Class.forName(root + "entity.ai.relationship.RelationshipState", true, loader);
            Class<?> nodeCls = Class.forName(root + "server.world.data.FamilyTreeNode", true, loader);
            Class<?> memoriesCls = Class.forName(root + "entity.ai.Memories", true, loader);

            Object stateSingle = Enum.valueOf(relStateCls.asSubclass(Enum.class), "SINGLE");
            Object stateMarried = Enum.valueOf(relStateCls.asSubclass(Enum.class), "MARRIED_TO_PLAYER");
            Object stateEngaged = Enum.valueOf(relStateCls.asSubclass(Enum.class), "ENGAGED");
            Object statePromised = Enum.valueOf(relStateCls.asSubclass(Enum.class), "PROMISED");
            Object stateWidow = Enum.valueOf(relStateCls.asSubclass(Enum.class), "WIDOW");

            UUID bardId = UUID.randomUUID();
            UUID teammateId = UUID.randomUUID();
            UUID strangerId = UUID.randomUUID();
            BiPredicate<UUID, UUID> partyCheck = (a, b) -> a.equals(b)
                    || (a.equals(bardId) && b.equals(teammateId));

            // 1. Married spouse qualifies as ally.
            Object spouse = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, bardId, stateMarried, false, Set.of(), false, Map.of(bardId, 100));
            assertTrue(bridge.isLivingVillager(spouse));
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), spouse, null, partyCheck),
                    "Married MCA spouse must qualify as ally under " + root);

            // 2. Engaged and promised partners qualify as allies.
            Object engaged = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, bardId, stateEngaged, false, Set.of(), false, Map.of(bardId, 80));
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), engaged, null, partyCheck),
                    "Engaged MCA partner must qualify as ally");
            Object promised = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, bardId, statePromised, false, Set.of(), false, Map.of(bardId, 60));
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), promised, null, partyCheck),
                    "Promised MCA partner must qualify as ally");

            // 3. Allied teammate's spouse qualifies as ally.
            Object teammateSpouse = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "librarian"),
                    false, teammateId, stateMarried, false, Set.of(), false, Map.of());
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), teammateSpouse, null, partyCheck),
                    "Spouse of an allied teammate must qualify as ally");

            // 4. Child (player is parent) and blood relative qualify as allies.
            Object child = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "none"),
                    false, null, stateSingle, true, Set.of(), false, Map.of(bardId, 50));
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), child, null, partyCheck),
                    "MCA child must qualify as ally");
            Object parent = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, null, stateSingle, false, Set.of(bardId), false, Map.of());
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), parent, null, partyCheck),
                    "MCA parent must qualify as ally");

            // 5. Allied guard, archer, and hired mercenary qualify as allies.
            Object guard = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, true, new ResourceLocation("mca", "guard"),
                    false, null, stateSingle, false, Set.of(), false, Map.of());
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), guard, null, partyCheck),
                    "Friendly MCA guard must qualify as ally");
            Object mercenary = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("mca", "mercenary"),
                    false, null, stateSingle, false, Set.of(), false, Map.of());
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), mercenary, null, partyCheck),
                    "Hired MCA mercenary must qualify as ally");

            // 6. Befriended villager (>= 40 hearts) qualifies; stranger civilian (0 hearts) does NOT.
            Object friend = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "cleric"),
                    false, null, stateSingle, false, Set.of(), false, Map.of(bardId, 40));
            assertTrue(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), friend, null, partyCheck),
                    "Befriended MCA villager at friend threshold must qualify as ally");
            Object stranger = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, strangerId, stateMarried, false, Set.of(), false, Map.of(bardId, 0));
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), stranger, null, partyCheck),
                    "Unmarried stranger civilian must NOT qualify as ally");

            // 7. Divorced/widowed historical partner UUID and deceased entries must NOT qualify.
            Object widow = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    false, bardId, stateWidow, false, Set.of(), false, Map.of());
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), widow, null, partyCheck),
                    "Historical partner in WIDOW state must NOT qualify as spouse ally");
            Object deceasedSpouse = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("minecraft", "farmer"),
                    true, bardId, stateMarried, false, Set.of(), false, Map.of());
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), deceasedSpouse, null, partyCheck),
                    "Deceased FamilyTreeNode must NOT qualify as ally");

            // 8. Hostile outlaws (by isHostile() or profession mca:outlaw) are NEVER allies even if married/guard.
            Object outlaw = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    true, true, new ResourceLocation("mca", "outlaw"),
                    false, bardId, stateMarried, false, Set.of(), false, Map.of(bardId, 100));
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), outlaw, null, partyCheck),
                    "Hostile MCA outlaw must NEVER qualify as ally");
            Object outlawByProf = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, false, new ResourceLocation("mca", "outlaw"),
                    false, bardId, stateMarried, false, Set.of(), false, Map.of(bardId, 100));
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), outlawByProf, null, partyCheck),
                    "Villager with mca:outlaw profession must NEVER qualify as ally");

            // 9. Villager with negative hearts toward player is NOT an ally even if guard or family.
            Object angryGuard = newStubVillager(villagerCls, nodeCls, memoriesCls,
                    false, true, new ResourceLocation("mca", "guard"),
                    false, null, stateSingle, false, Set.of(), false, Map.of(bardId, -15));
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), angryGuard, null, partyCheck),
                    "Guard with negative hearts toward player must NOT qualify as ally");

            // 10. ZombieVillagerEntityMCA is NEVER an ally, even if still marked married!
            Object zombieSpouse = zombieCls.getDeclaredConstructor().newInstance();
            assertFalse(bridge.isLivingVillager(zombieSpouse),
                    "ZombieVillagerEntityMCA must NOT be classified as a living MCA villager");
            assertFalse(bridge.evaluateCandidate(bardId, null, null, UUID.randomUUID(), zombieSpouse, null, partyCheck),
                    "ZombieVillagerEntityMCA must NEVER qualify as ally under " + root);
        }
    }

    @Test
    void probesEveryMemberAgainstRealMca776UniversalJarWhenPresent() throws Exception {
        Path jar = findRealMca776Jar().orElse(null);
        Assumptions.assumeTrue(jar != null, "Real MCA 7.7.6+1.20.1 jar not cached on this machine");

        try (URLClassLoader loader = new URLClassLoader(
                new URL[]{jar.toUri().toURL()},
                AllyPolicyMcaTest.class.getClassLoader())) {
            AllyPolicy.McaBridge bridge = AllyPolicy.McaBridge.probe(loader);
            assertTrue(bridge.operational(), "McaBridge must bind against real MCA 7.7.6 jar: " + jar);
            assertEquals("forge.net.conczin.mca.", bridge.resolvedRoot());

            assertNotNull(bridge.villagerClass);
            assertNotNull(bridge.zombieClass);
            assertNotEquals(bridge.villagerClass, bridge.zombieClass);
            assertFalse(bridge.villagerClass.isAssignableFrom(bridge.zombieClass));
            assertTrue(Enemy.class.isAssignableFrom(bridge.zombieClass));
            assertTrue(ZombieVillager.class.isAssignableFrom(bridge.zombieClass));

            assertNotNull(bridge.mhIsHostile);
            assertNotNull(bridge.mhIsGuard);
            assertNotNull(bridge.mhGetProfessionId);
            assertNotNull(bridge.mhGetVillagerBrain);
            assertNotNull(bridge.mhGetResidency);
            assertNotNull(bridge.mhGetRelationships);
            assertNotNull(bridge.mhRelOf);
            assertNotNull(bridge.mhRelIsMarriedTo);
            assertNotNull(bridge.mhRelIsEngagedWith);
            assertNotNull(bridge.mhRelIsPromisedTo);
            assertNotNull(bridge.mhRelGetPartnerUUID);
            assertNotNull(bridge.mhRelIsMarried);
            assertNotNull(bridge.mhRelIsEngaged);
            assertNotNull(bridge.mhRelIsPromised);
            assertNotNull(bridge.mhRelGetFamilyEntry);
            assertNotNull(bridge.mhFamilyTreeGet);
            assertNotNull(bridge.mhFamilyTreeGetOrEmpty);
            assertNotNull(bridge.mhNodeIsDeceased);
            assertNotNull(bridge.mhNodePartner);
            assertNotNull(bridge.mhNodeRelState);
            assertNotNull(bridge.mhNodeIsParent);
            assertNotNull(bridge.mhNodeChildren);
            assertNotNull(bridge.mhNodeIsRelative);
            assertNotNull(bridge.mhBrainGetMemories);
            assertNotNull(bridge.mhBrainGetJobAssigner);
            assertNotNull(bridge.mhMemoriesGetHearts);
            assertNotNull(bridge.mhResidencyGetHomeVillage);
            assertNotNull(bridge.mhVillageGetReputation);
            assertNotNull(bridge.mhGuardIsEnemy);
            assertNotNull(bridge.playerFollowingField);
            assertNotNull(bridge.mhConfigGetInstance);
            assertNotNull(bridge.mhConfigHeartsFriend);
        }
    }

    private static Object newStubVillager(Class<?> villagerCls, Class<?> nodeCls, Class<?> memoriesCls,
                                          boolean hostile, boolean guard, ResourceLocation professionId,
                                          boolean deceased, UUID partner, Object relState,
                                          boolean playerIsParent, Set<UUID> children, boolean bloodRelative,
                                          Map<UUID, Integer> heartsByPlayer) throws Exception {
        Object villager = villagerCls.getDeclaredConstructor().newInstance();
        setField(villager, "hostile", hostile);
        setField(villager, "guard", guard);
        setField(villager, "professionId", professionId);

        Object node = nodeCls.getDeclaredConstructor().newInstance();
        setField(node, "deceased", deceased);
        setField(node, "partner", partner);
        setField(node, "state", relState);
        setField(node, "parentFlag", playerIsParent);
        setField(node, "children", children);
        setField(node, "relativeFlag", bloodRelative);
        setField(villager, "familyNode", node);

        @SuppressWarnings("unchecked")
        Map<UUID, Object> memMap = (Map<UUID, Object>) villagerCls.getField("memoryMap").get(villager);
        for (Map.Entry<UUID, Integer> entry : heartsByPlayer.entrySet()) {
            Object mem = memoriesCls.getDeclaredConstructor(int.class).newInstance(entry.getValue());
            memMap.put(entry.getKey(), mem);
        }
        return villager;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getField(name);
        f.set(target, value);
    }

    private static Path compileSyntheticMcaRoot(String rootWithDot, Path tempDir) throws IOException {
        String pkg = rootWithDot.substring(0, rootWithDot.length() - 1);
        Path srcDir = tempDir.resolve("src");
        Path outDir = tempDir.resolve("classes");
        Files.createDirectories(outDir);

        List<Path> sources = new ArrayList<>();
        sources.add(writeSource(srcDir, pkg + ".entity.ai.relationship", "RelationshipState", """
                package %s.entity.ai.relationship;
                public enum RelationshipState {
                    SINGLE, PROMISED, ENGAGED, MARRIED_TO_VILLAGER, MARRIED_TO_PLAYER, WIDOW;
                    public boolean isMarried() { return this == MARRIED_TO_PLAYER || this == MARRIED_TO_VILLAGER; }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg + ".server.world.data", "FamilyTreeNode", """
                package %s.server.world.data;
                import %s.entity.ai.relationship.RelationshipState;
                import java.util.Set;
                import java.util.UUID;
                public class FamilyTreeNode {
                    public boolean deceased;
                    public UUID partner;
                    public RelationshipState state = RelationshipState.SINGLE;
                    public boolean parentFlag;
                    public Set<UUID> children = Set.of();
                    public boolean relativeFlag;
                    public boolean isDeceased() { return deceased; }
                    public UUID partner() { return partner; }
                    public RelationshipState getRelationshipState() { return state; }
                    public boolean isParent(UUID id) { return parentFlag; }
                    public Set<UUID> children() { return children; }
                    public boolean isRelative(UUID id) { return relativeFlag; }
                }
                """.formatted(pkg, pkg)));

        sources.add(writeSource(srcDir, pkg + ".server.world.data", "FamilyTree", """
                package %s.server.world.data;
                import net.minecraft.server.level.ServerLevel;
                import java.util.Optional;
                import java.util.UUID;
                public class FamilyTree {
                    public static FamilyTree get(ServerLevel level) { return null; }
                    public Optional<FamilyTreeNode> getOrEmpty(UUID id) { return Optional.empty(); }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity.ai.relationship", "EntityRelationship", """
                package %s.entity.ai.relationship;
                import %s.server.world.data.FamilyTreeNode;
                import net.minecraft.world.entity.Entity;
                import java.util.Optional;
                import java.util.UUID;
                public interface EntityRelationship {
                    FamilyTreeNode getFamilyEntry();
                    default Optional<UUID> getPartnerUUID() {
                        return Optional.ofNullable(getFamilyEntry() == null ? null : getFamilyEntry().partner());
                    }
                    default boolean isMarried() {
                        return getFamilyEntry() != null && getFamilyEntry().getRelationshipState().isMarried();
                    }
                    default boolean isEngaged() {
                        return getFamilyEntry() != null && getFamilyEntry().getRelationshipState() == RelationshipState.ENGAGED;
                    }
                    default boolean isPromised() {
                        return getFamilyEntry() != null && getFamilyEntry().getRelationshipState() == RelationshipState.PROMISED;
                    }
                    default boolean isMarriedTo(UUID id) {
                        return isMarried() && getPartnerUUID().map(id::equals).orElse(false);
                    }
                    default boolean isEngagedWith(UUID id) {
                        return isEngaged() && getPartnerUUID().map(id::equals).orElse(false);
                    }
                    default boolean isPromisedTo(UUID id) {
                        return isPromised() && getPartnerUUID().map(id::equals).orElse(false);
                    }
                    static Optional<EntityRelationship> of(Entity entity) { return Optional.empty(); }
                }
                """.formatted(pkg, pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity.ai", "Memories", """
                package %s.entity.ai;
                public class Memories {
                    private final int hearts;
                    public Memories(int hearts) { this.hearts = hearts; }
                    public int getHearts() { return hearts; }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity.ai.brain", "VillagerBrain", """
                package %s.entity.ai.brain;
                import %s.entity.ai.Memories;
                import net.minecraft.world.entity.player.Player;
                import java.util.Map;
                import java.util.Optional;
                import java.util.UUID;
                public class VillagerBrain {
                    private final Map<UUID, Memories> memories;
                    public VillagerBrain(Map<UUID, Memories> memories) { this.memories = memories; }
                    public Map<UUID, Memories> getMemories() { return memories; }
                    public Optional<Player> getJobAssigner() { return Optional.empty(); }
                }
                """.formatted(pkg, pkg)));

        sources.add(writeSource(srcDir, pkg + ".server.world.data", "Village", """
                package %s.server.world.data;
                import net.minecraft.world.entity.player.Player;
                public class Village {
                    public int reputation;
                    public int getReputation(Player p) { return reputation; }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity.ai", "Residency", """
                package %s.entity.ai;
                import %s.server.world.data.Village;
                import java.util.Optional;
                public class Residency {
                    public Village village;
                    public Optional<Village> getHomeVillage() { return Optional.ofNullable(village); }
                }
                """.formatted(pkg, pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity.ai.brain.sensor", "GuardEnemiesSensor", """
                package %s.entity.ai.brain.sensor;
                import net.minecraft.world.entity.LivingEntity;
                public class GuardEnemiesSensor {
                    public static boolean isGuardEnemy(LivingEntity target, LivingEntity guard) { return false; }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg, "Config", """
                package %s;
                public class Config {
                    private static final Config INSTANCE = new Config();
                    public int heartsToBeConsideredAsFriend = 40;
                    public static Config getInstance() { return INSTANCE; }
                }
                """.formatted(pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity", "VillagerEntityMCA", """
                package %s.entity;
                import %s.entity.ai.Memories;
                import %s.entity.ai.Residency;
                import %s.entity.ai.brain.VillagerBrain;
                import %s.entity.ai.relationship.EntityRelationship;
                import %s.server.world.data.FamilyTreeNode;
                import net.minecraft.resources.ResourceLocation;
                import java.util.HashMap;
                import java.util.Map;
                import java.util.UUID;
                public class VillagerEntityMCA {
                    public boolean hostile;
                    public boolean guard;
                    public ResourceLocation professionId = new ResourceLocation("minecraft", "none");
                    public FamilyTreeNode familyNode = new FamilyTreeNode();
                    public final Map<UUID, Memories> memoryMap = new HashMap<>();
                    public final Residency residency = new Residency();
                    public boolean isHostile() { return hostile; }
                    public boolean isGuard() { return guard; }
                    public ResourceLocation getProfessionId() { return professionId; }
                    public VillagerBrain getVillagerBrain() { return new VillagerBrain(memoryMap); }
                    public Residency getResidency() { return residency; }
                    public EntityRelationship getRelationships() { return () -> familyNode; }
                }
                """.formatted(pkg, pkg, pkg, pkg, pkg, pkg)));

        sources.add(writeSource(srcDir, pkg + ".entity", "ZombieVillagerEntityMCA", """
                package %s.entity;
                public class ZombieVillagerEntityMCA {
                    public boolean isHostile() { return true; }
                }
                """.formatted(pkg)));

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK JavaCompiler required to compile synthetic MCA test stubs");
        List<String> args = new ArrayList<>();
        args.add("-cp");
        args.add(System.getProperty("java.class.path"));
        args.add("-d");
        args.add(outDir.toString());
        for (Path s : sources) args.add(s.toString());
        int rc = compiler.run(null, null, null, args.toArray(String[]::new));
        assertEquals(0, rc, "Failed to compile synthetic MCA stubs for root " + rootWithDot);
        return outDir;
    }

    private static Path writeSource(Path srcRoot, String pkg, String className, String content) throws IOException {
        Path file = srcRoot.resolve(pkg.replace('.', '/')).resolve(className + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private static Optional<Path> findRealMca776Jar() throws IOException {
        List<Path> directCandidates = List.of(
                Path.of("../MCAGUIPlus/Dependencies/minecraft-comes-alive-7.7.6+1.20.1-universal.jar"),
                Path.of("../RunecraftCore/libs/mca-7.7.6.jar")
        );
        for (Path p : directCandidates) {
            if (Files.isRegularFile(p)) return Optional.of(p.toAbsolutePath().normalize());
        }
        Path cacheRoot = Path.of(System.getProperty("user.home"), ".gradle", "caches", "modules-2", "files-2.1",
                "maven.modrinth", "minecraft-comes-alive-reborn");
        if (Files.isDirectory(cacheRoot)) {
            try (Stream<Path> walk = Files.walk(cacheRoot)) {
                Optional<Path> found = walk
                        .filter(p -> p.getFileName().toString().equals("minecraft-comes-alive-reborn-7.7.6+1.20.1.jar"))
                        .findFirst();
                if (found.isPresent()) return found;
            }
        }
        return Optional.empty();
    }
}
