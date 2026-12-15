package com.uxplima.skills.domain.antifarm;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.skills.domain.BlockRef;

public final class AntiFarm {

    private static final class Player {
        private final HeatMap heat;
        private final Pressure pressure;

        private Player(java.util.function.Supplier<AntiFarmSettings> live) {
            this.heat = new HeatMap(() -> live.get().heat());
            this.pressure = new Pressure(() -> live.get().pressure());
        }
    }

    private static final int STAMP_LIMIT = 65_536;

    private final java.util.function.Supplier<AntiFarmSettings> live;
    private final Map<UUID, Player> players = new ConcurrentHashMap<>();

    private final Object spots = new Object();

    private final SpotStamps breaks = new SpotStamps(STAMP_LIMIT);
    private final SpotStamps boneMeal = new SpotStamps(STAMP_LIMIT);
    private final SpotStamps harvests = new SpotStamps(STAMP_LIMIT);

    public AntiFarm(java.util.function.Supplier<AntiFarmSettings> live) {
        this.live = Objects.requireNonNull(live, "live");
    }

    public AntiFarm(AntiFarmSettings settings) {
        this(() -> settings);
    }

    public AntiFarmSettings settings() {
        return live.get();
    }

    public RateBreakdown rateFor(UUID player, Situation situation, long nowMillis) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(situation, "situation");
        if (!settings().enabled()) {
            return RateBreakdown.unchanged();
        }
        RateBreakdown.Builder rate = RateBreakdown.builder();
        situation.block().ifPresent(block -> blockTerms(rate, situation, block, nowMillis));
        if (settings().spawner().enabled() && situation.fromSpawner()) {
            rate.with(Term.SPAWNER, settings().spawner().factor());
        }
        Player state = stateOf(player);
        synchronized (state) {
            situation.block().ifPresent(block -> rate.with(Term.HEAT, state.heat.record(block, nowMillis)));
            rate.with(Term.PRESSURE, state.pressure.record(situation.pressureKey(), nowMillis));
        }
        if (settings().stillness().enabled() && situation.still()) {
            rate.with(Term.STILLNESS, settings().stillness().factor());
        }
        return rate.build(settings().ceiling());
    }

    private void blockTerms(RateBreakdown.Builder rate, Situation situation, BlockRef block, long nowMillis) {
        if (settings().ledger().enabled() && situation.placedByPlayer()) {
            rate.with(Term.PLACED, settings().ledger().factor());
        }
        if (settings().generated().enabled() && situation.generated()) {
            rate.with(Term.GENERATED, settings().generated().factor());
        }
        synchronized (spots) {
            if (settings().replaceWindow().enabled()
                    && breaks.isStamped(
                            block,
                            nowMillis,
                            settings().replaceWindow().lifetime().toMillis())) {
                rate.with(Term.REPLACED, settings().replaceWindow().factor());
            }
            if (settings().boneMeal().enabled()
                    && boneMeal.isStamped(
                            block, nowMillis, settings().boneMeal().lifetime().toMillis())) {
                rate.with(Term.BONE_MEAL, settings().boneMeal().factor());
            }
            if (settings().fieldCycle().enabled() && situation.cropHarvest()) {
                rate.with(Term.FIELD_CYCLE, fieldCycleFactor(block, nowMillis));
                harvests.stamp(block, nowMillis);
            }
        }
        if (settings().adjacency().enabled()
                && !situation.placedByPlayer()
                && situation.placedNeighbours() >= settings().adjacency().minimumNeighbours()) {
            rate.with(Term.ADJACENCY, settings().adjacency().factor());
        }
    }

    private double fieldCycleFactor(BlockRef block, long nowMillis) {
        Optional<Long> since =
                harvests.ageOf(block, nowMillis, settings().fieldCycle().cycle().toMillis() * 4L);
        if (since.isEmpty() || since.get() >= settings().fieldCycle().cycle().toMillis()) {
            return settings().fieldCycle().grownFactor();
        }
        return settings().fieldCycle().rushedFactor();
    }

    public RateBreakdown peek(UUID player, Situation situation, long nowMillis) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(situation, "situation");
        if (!settings().enabled()) {
            return RateBreakdown.unchanged();
        }
        RateBreakdown.Builder rate = RateBreakdown.builder();
        Player state = stateOf(player);
        synchronized (state) {
            situation.block().ifPresent(block -> rate.with(Term.HEAT, state.heat.peek(block, nowMillis)));
            rate.with(Term.PRESSURE, state.pressure.peek(situation.pressureKey(), nowMillis));
        }
        if (settings().stillness().enabled() && situation.still()) {
            rate.with(Term.STILLNESS, settings().stillness().factor());
        }
        return rate.build(settings().ceiling());
    }

    public void stampBreak(BlockRef block, long nowMillis) {
        Objects.requireNonNull(block, "block");
        if (!settings().enabled() || !settings().replaceWindow().enabled()) {
            return;
        }
        synchronized (spots) {
            breaks.stamp(block, nowMillis);
        }
    }

    public void stampBoneMeal(BlockRef block, long nowMillis) {
        Objects.requireNonNull(block, "block");
        if (!settings().enabled() || !settings().boneMeal().enabled()) {
            return;
        }
        synchronized (spots) {
            boneMeal.stamp(block, nowMillis);
        }
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        players.remove(player);
    }

    public void clear() {
        players.clear();
        synchronized (spots) {
            breaks.clear();
            boneMeal.clear();
            harvests.clear();
        }
    }

    public int trackedPlayers() {
        return players.size();
    }

    public int trackedSpots() {
        synchronized (spots) {
            return breaks.size() + boneMeal.size() + harvests.size();
        }
    }

    private Player stateOf(UUID player) {
        return players.computeIfAbsent(player, ignored -> new Player(live));
    }
}
