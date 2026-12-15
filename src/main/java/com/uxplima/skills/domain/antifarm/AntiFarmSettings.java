package com.uxplima.skills.domain.antifarm;

import java.time.Duration;
import java.util.Objects;

public record AntiFarmSettings(
        boolean enabled,
        Ledger ledger,
        Window replaceWindow,
        Window boneMeal,
        Generated generated,
        Heat heat,
        PressureRule pressure,
        Stillness stillness,
        Adjacency adjacency,
        FieldCycle fieldCycle,
        Spawner spawner,
        double ceiling) {

    public AntiFarmSettings {
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(replaceWindow, "replaceWindow");
        Objects.requireNonNull(boneMeal, "boneMeal");
        Objects.requireNonNull(generated, "generated");
        Objects.requireNonNull(heat, "heat");
        Objects.requireNonNull(pressure, "pressure");
        Objects.requireNonNull(stillness, "stillness");
        Objects.requireNonNull(adjacency, "adjacency");
        Objects.requireNonNull(fieldCycle, "fieldCycle");
        Objects.requireNonNull(spawner, "spawner");
        if (!Double.isFinite(ceiling) || ceiling <= 0.0d) {
            throw new IllegalArgumentException("the ceiling must be a finite number above zero");
        }
    }

    public record Ledger(boolean enabled, double factor, int marksPerChunk) {

        public Ledger {
            if (marksPerChunk < 1) {
                throw new IllegalArgumentException("a chunk holds at least one mark, got: " + marksPerChunk);
            }
            requireFactor(factor, "the ledger factor");
        }
    }

    public record Window(boolean enabled, double factor, Duration lifetime) {

        public Window {
            Objects.requireNonNull(lifetime, "lifetime");
            if (lifetime.isNegative()) {
                throw new IllegalArgumentException("a lifetime must not be negative");
            }
            requireFactor(factor, "a window factor");
        }
    }

    public record Generated(boolean enabled, double factor) {

        public Generated {
            requireFactor(factor, "the generated factor");
        }
    }

    public record Heat(
            boolean enabled,
            int cubeSize,
            int freeRepeats,
            double decayPerRepeat,
            double floor,
            Duration lifetime,
            int cubesPerPlayer) {

        public Heat {
            Objects.requireNonNull(lifetime, "lifetime");
            if (cubeSize < 1) {
                throw new IllegalArgumentException("a cube is at least one block on a side, got: " + cubeSize);
            }
            if (freeRepeats < 0) {
                throw new IllegalArgumentException("free repeats must not be negative, got: " + freeRepeats);
            }
            if (cubesPerPlayer < 1) {
                throw new IllegalArgumentException("a player is remembered in at least one cube");
            }
            requireFraction(decayPerRepeat, "the heat decay");
            requireFraction(floor, "the heat floor");
        }
    }

    public record PressureRule(boolean enabled, double decayPerEvent, Duration recovery, double floor) {

        public PressureRule {
            Objects.requireNonNull(recovery, "recovery");
            if (recovery.isNegative() || recovery.isZero()) {
                throw new IllegalArgumentException("the recovery constant must be a positive length of time");
            }
            requireFraction(decayPerEvent, "the pressure decay");
            requireFraction(floor, "the pressure floor");
        }
    }

    public record Stillness(boolean enabled, Duration after, double factor) {

        public Stillness {
            Objects.requireNonNull(after, "after");
            if (after.isNegative()) {
                throw new IllegalArgumentException("a stillness delay must not be negative");
            }
            requireFactor(factor, "the stillness factor");
        }
    }

    public record Adjacency(boolean enabled, int minimumNeighbours, double factor) {

        public Adjacency {
            if (minimumNeighbours < 1) {
                throw new IllegalArgumentException("at least one neighbour must be asked for");
            }
            requireFactor(factor, "the adjacency factor");
        }
    }

    public record FieldCycle(boolean enabled, Duration cycle, double grownFactor, double rushedFactor) {

        public FieldCycle {
            Objects.requireNonNull(cycle, "cycle");
            if (cycle.isNegative()) {
                throw new IllegalArgumentException("a field cycle must not be negative");
            }
            requireFactor(grownFactor, "the grown factor");
            requireFactor(rushedFactor, "the rushed factor");
        }
    }

    public record Spawner(boolean enabled, double factor) {

        public Spawner {
            requireFactor(factor, "the spawner factor");
        }
    }

    private static void requireFactor(double value, String what) {
        if (!Double.isFinite(value) || value < 0.0d) {
            throw new IllegalArgumentException(what + " must be a finite number at or above zero, got: " + value);
        }
    }

    private static void requireFraction(double value, String what) {
        if (!Double.isFinite(value) || value < 0.0d || value > 1.0d) {
            throw new IllegalArgumentException(what + " is between 0.0 and 1.0, got: " + value);
        }
    }

    public static AntiFarmSettings shipped() {
        return new AntiFarmSettings(
                true,
                new Ledger(true, 0.0d, 4096),
                new Window(true, 0.0d, Duration.ofMinutes(5)),
                new Window(true, 0.2d, Duration.ofMinutes(10)),
                new Generated(true, 0.05d),
                new Heat(true, 16, 32, 0.97d, 0.01d, Duration.ofMinutes(10), 64),
                new PressureRule(true, 0.9995d, Duration.ofMinutes(20), 0.05d),
                new Stillness(true, Duration.ofMinutes(3), 0.25d),
                new Adjacency(true, 3, 1.1d),
                new FieldCycle(true, Duration.ofMinutes(2), 1.0d, 0.35d),
                new Spawner(true, 0.1d),
                2.0d);
    }

    public AntiFarmSettings off() {
        return new AntiFarmSettings(
                false,
                ledger,
                replaceWindow,
                boneMeal,
                generated,
                heat,
                pressure,
                stillness,
                adjacency,
                fieldCycle,
                spawner,
                ceiling);
    }
}
