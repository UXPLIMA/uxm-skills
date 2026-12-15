package com.uxplima.skills.domain.boost;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import com.uxplima.skills.domain.SkillId;

public record Multipliers(
        double global,
        Map<SkillId, Double> perSkill,
        List<PermissionMultiplier> permissions,
        Mode mode,
        double maximum) {

    public enum Mode {
        HIGHEST,

        MULTIPLY;

        public static Mode named(String text) {
            return "multiply".equalsIgnoreCase(text.trim()) ? MULTIPLY : HIGHEST;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Total(
            double global,
            double skill,
            double permission,
            double item,
            double armour,
            double boost,
            double region,
            double applied) {

        public double value() {
            return applied;
        }
    }

    public Multipliers {
        Objects.requireNonNull(perSkill, "perSkill");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(mode, "mode");
        perSkill = Map.copyOf(perSkill);
        permissions = List.copyOf(permissions);
        requirePositive(global, "the global multiplier");
        if (!Double.isFinite(maximum) || maximum <= 0.0d) {
            throw new IllegalArgumentException("the maximum multiplier must be a finite number above zero");
        }
    }

    public static Multipliers none() {
        return new Multipliers(1.0d, Map.of(), List.of(), Mode.HIGHEST, 100.0d);
    }

    public Total totalFor(
            SkillId skill, Predicate<String> holds, double item, double armour, double boost, double region) {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(holds, "holds");
        double ofSkill = perSkill.getOrDefault(skill, 1.0d);
        double ofPermission = permissionFactor(holds);
        double product = global * ofSkill * ofPermission * item * armour * boost * region;
        return new Total(global, ofSkill, ofPermission, item, armour, boost, region, Math.min(product, maximum));
    }

    public double permissionFactor(Predicate<String> holds) {
        Objects.requireNonNull(holds, "holds");
        if (permissions.isEmpty()) {
            return 1.0d;
        }
        double best = Double.NaN;
        double product = 1.0d;
        boolean any = false;
        for (PermissionMultiplier entry : permissions) {
            if (!holds.test(entry.node())) {
                continue;
            }
            any = true;
            product *= entry.factor();
            if (Double.isNaN(best) || entry.factor() > best) {
                best = entry.factor();
            }
        }
        if (!any) {
            return 1.0d;
        }
        return mode == Mode.MULTIPLY ? product : best;
    }

    public Optional<Double> forSkill(SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return Optional.ofNullable(perSkill.get(skill));
    }

    public Set<String> nodes() {
        java.util.Set<String> found = new java.util.LinkedHashSet<>();
        for (PermissionMultiplier entry : permissions) {
            found.add(entry.node());
        }
        return Set.copyOf(found);
    }

    private static void requirePositive(double value, String what) {
        if (!Double.isFinite(value) || value < 0.0d) {
            throw new IllegalArgumentException(what + " must be a finite number at or above zero, got: " + value);
        }
    }
}
