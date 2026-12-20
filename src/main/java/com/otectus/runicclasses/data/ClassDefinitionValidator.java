package com.otectus.runicclasses.data;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates class definitions before commit, without linking Origins or Runic Skills directly.
 * Enforces numeric bounds (MED-03: finite nonnegative values, radii <= 16, Grove radius <= 4,
 * Grove interval >= 10s, percentages/reductions <= 100%, durations <= 600s, hit counts 1..64).
 */
public final class ClassDefinitionValidator {

    public static final double MAX_RADIUS = 16.0;
    public static final double MAX_GROVE_RADIUS = 4.0;
    public static final double MIN_GROVE_INTERVAL_SECONDS = 10.0;
    public static final double MAX_DURATION_SECONDS = 600.0;
    public static final double MAX_PERCENT_CHANCE = 100.0;

    public enum Severity { ERROR, WARNING }

    public record Problem(Severity severity, String message) {
        @Override
        public String toString() {
            return severity + " " + message;
        }
    }

    private ClassDefinitionValidator() {}

    public static boolean hasErrors(List<Problem> problems) {
        return problems.stream().anyMatch(p -> p.severity() == Severity.ERROR);
    }

    public static List<Problem> validate(Map<ResourceLocation, ClassDefinition> definitions) {
        List<Problem> problems = new ArrayList<>();
        int skillCap = Hosts.progression().baseSkillCap();

        for (ClassDefinition def : definitions.values()) {
            String who = def.id().toString();
            if (!ClassIds.MOD_ID.equals(def.id().getNamespace())) {
                error(problems, who + ": class ids live in the runicclasses namespace");
                continue;
            }
            if (def.starterBag() == null) error(problems, who + ": starter_bag is required");

            if (def.isClassless()) {
                if (def.primary() != null || def.secondary() != null || !def.perks().isEmpty() || def.powers() != null) {
                    error(problems, who + ": Classless must omit stats, perks and powers");
                }
                continue;
            }
            if (def.primary() == null || def.secondary() == null || def.powers() == null) {
                error(problems, who + ": only classless.json may omit stats, perks or powers");
                continue;
            }
            if (!Hosts.progression().isValidSkill(def.primary())) {
                error(problems, who + ": primary stat " + def.primary() + " is not a valid Aptitude");
            }
            if (!Hosts.progression().isValidSkill(def.secondary())) {
                error(problems, who + ": secondary stat " + def.secondary() + " is not a valid Aptitude");
            }
            if (def.primary().equals(def.secondary())) error(problems, who + ": the two stats must differ");
            if (def.startLevel() < 1) error(problems, who + ": start_level must be at least 1");
            if (def.capBonus() < 0) error(problems, who + ": cap_bonus must not be negative");

            if (def.perks().size() != 6) {
                error(problems, who + ": exactly 6 perks are required, found " + def.perks().size());
            }
            Set<String> seen = new HashSet<>();
            int ceiling = skillCap + Math.max(0, def.capBonus());
            for (ClassDefinition.PerkBinding binding : def.perks()) {
                String path = binding.path();
                if (!seen.add(path)) error(problems, who + ": perk " + binding.id() + " is listed twice");
                if (!ClassIds.MOD_ID.equals(binding.id().getNamespace())) {
                    error(problems, who + ": perk " + binding.id() + " must be in the runicclasses namespace");
                    continue;
                }
                if (binding.level() < 1 || binding.level() > ceiling) {
                    error(problems, who + ": perk " + binding.id() + " level " + binding.level() + " is outside 1.." + ceiling);
                }
                validatePerkValues(problems, who, binding);
            }
        }

        // Delegate host-specific perk/power registry checks to the active ProgressionHost.
        problems.addAll(Hosts.progression().validateClassBindings(definitions));

        for (String path : ClassKit.CLASSES) {
            if (!definitions.containsKey(ClassIds.id(path))) {
                warn(problems, "class " + path + " has no definition; its members are quarantined until repaired");
            }
        }
        if (!definitions.containsKey(ClassIds.CLASSLESS)) {
            warn(problems, "classless has no definition; Classless players get no starter kit");
        }
        return problems;
    }

    private static void validatePerkValues(List<Problem> problems, String who, ClassDefinition.PerkBinding binding) {
        String path = binding.path();
        ClassKit.PerkSpec spec = findSpec(path);
        for (Map.Entry<String, Double> entry : binding.values().entrySet()) {
            String key = entry.getKey();
            double val = entry.getValue();
            if (!Double.isFinite(val) || val < 0.0) {
                error(problems, who + ": perk " + binding.id() + " value " + key + " must be finite and nonnegative, got " + val);
                continue;
            }
            if (spec != null && spec.values().stream().noneMatch(v -> v.key().equals(key))) {
                warn(problems, who + ": perk " + binding.id() + " has an unknown value key " + key);
            }
            if ("radius".equals(key)) {
                double max = "cls_druid_lord_of_the_grove".equals(path) ? MAX_GROVE_RADIUS : MAX_RADIUS;
                if (val > max || val != Math.rint(val)) {
                    error(problems, who + ": perk " + binding.id() + " radius must be a whole number in 0.." + (int) max + ", got " + val);
                }
            } else if ("interval".equals(key) && "cls_druid_lord_of_the_grove".equals(path)) {
                if (val < MIN_GROVE_INTERVAL_SECONDS || val > MAX_DURATION_SECONDS) {
                    error(problems, who + ": perk " + binding.id() + " interval must be " + (int) MIN_GROVE_INTERVAL_SECONDS
                            + ".." + (int) MAX_DURATION_SECONDS + "s, got " + val);
                }
            } else if ("duration".equals(key) || "cooldown".equals(key) || "window".equals(key)
                    || "delay".equals(key) || "interval".equals(key)) {
                if (val > MAX_DURATION_SECONDS) {
                    error(problems, who + ": perk " + binding.id() + " " + key + " exceeds " + (int) MAX_DURATION_SECONDS + "s");
                }
            } else if ("chance".equals(key) || "reduction".equals(key) || "threshold".equals(key) || "discount".equals(key)) {
                if (val > MAX_PERCENT_CHANCE) {
                    error(problems, who + ": perk " + binding.id() + " " + key + " exceeds 100%, got " + val);
                }
            } else if ("hits".equals(key)) {
                if (val < 1.0 || val > 64.0 || val != Math.rint(val)) {
                    error(problems, who + ": perk " + binding.id() + " hits must be whole 1..64, got " + val);
                }
            }
        }
    }

    private static ClassKit.PerkSpec findSpec(String path) {
        for (ClassKit.PerkSpec s : ClassKit.PERKS) {
            if (s.path().equals(path)) return s;
        }
        return null;
    }

    public static List<Problem> validateOrigins(Map<ResourceLocation, ClassDefinition> definitions) {
        return Hosts.selection().validateSelectionLayer(definitions);
    }

    private static void error(List<Problem> problems, String message) {
        problems.add(new Problem(Severity.ERROR, message));
    }

    private static void warn(List<Problem> problems, String message) {
        problems.add(new Problem(Severity.WARNING, message));
    }
}
