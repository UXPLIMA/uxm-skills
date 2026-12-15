package com.uxplima.skills.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.Players;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarm;
import com.uxplima.skills.domain.antifarm.RateBreakdown;
import com.uxplima.skills.domain.antifarm.Situation;
import com.uxplima.skills.domain.antifarm.Term;

public final class ViewAntiFarm {

    public record Rate(double total, Map<Term, Double> factors, boolean layerEnabled) {

        public Rate {
            factors = Map.copyOf(Objects.requireNonNull(factors, "factors"));
        }

        public boolean isFull() {
            return total >= 1.0d;
        }

        public Optional<Term> worst() {
            Term found = null;
            double lowest = 1.0d;
            for (Map.Entry<Term, Double> entry : factors.entrySet()) {
                if (entry.getValue() < lowest) {
                    lowest = entry.getValue();
                    found = entry.getKey();
                }
            }
            return Optional.ofNullable(found);
        }
    }

    private final RulesSource rules;
    private final AntiFarm antiFarm;
    private final Players players;
    private final Clock clock;

    public ViewAntiFarm(RulesSource rules, AntiFarm antiFarm, Players players, Clock clock) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.antiFarm = Objects.requireNonNull(antiFarm, "antiFarm");
        this.players = Objects.requireNonNull(players, "players");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Rate of(UUID player) {
        Objects.requireNonNull(player, "player");
        Rate lowest = new Rate(1.0d, Map.of(), rules.antiFarm().enabled());
        for (Skill skill : rules.catalogue().enabledSkills()) {
            Rate rate = of(player, skill.id());
            if (rate.total() < lowest.total()) {
                lowest = rate;
            }
        }
        return lowest;
    }

    public Rate of(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Situation situation = Situation.of(skill, "any").whileStill(players.isStill(player));
        Situation placed = players.locationOf(player).map(situation::at).orElse(situation);
        RateBreakdown breakdown = antiFarm.peek(player, placed, clock.millis());
        return new Rate(breakdown.rate(), breakdown.factors(), rules.antiFarm().enabled());
    }
}
