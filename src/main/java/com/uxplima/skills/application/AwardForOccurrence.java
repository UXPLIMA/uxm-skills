package com.uxplima.skills.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;

import com.uxplima.skills.application.port.Claims;
import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.Conditions;
import com.uxplima.skills.application.port.Drops;
import com.uxplima.skills.application.port.Ledgers;
import com.uxplima.skills.application.port.MobOrigin;
import com.uxplima.skills.application.port.Players;
import com.uxplima.skills.application.port.Publication;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.application.port.WorldMarks;
import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.LevelChange;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarm;
import com.uxplima.skills.domain.antifarm.RateBreakdown;
import com.uxplima.skills.domain.antifarm.Situation;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceCatalogue;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.skills.domain.source.XpSource;

public final class AwardForOccurrence {

    public record Award(SkillId skill, String source, long amount, double money, RateBreakdown rate) {

        public Award {
            Objects.requireNonNull(skill, "skill");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(rate, "rate");
        }
    }

    private final RulesSource rules;
    private final AntiFarm antiFarm;
    private final WorldMarks marks;
    private final MobOrigin origins;
    private final Players players;
    private final Claims claims;
    private final MultiplierFor multipliers;
    private final Conditions conditions;
    private final Ledgers ledgers;
    private final GrantExperience grant;
    private final Clock clock;
    private final DoubleSupplier roll;
    private final Publication publication;
    private final Drops drops;
    private final LuckSource luck;

    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    public AwardForOccurrence(
            RulesSource rules,
            AntiFarm antiFarm,
            WorldMarks marks,
            MobOrigin origins,
            Players players,
            Claims claims,
            MultiplierFor multipliers,
            Conditions conditions,
            Ledgers ledgers,
            GrantExperience grant,
            Clock clock,
            DoubleSupplier roll,
            Publication publication,
            Drops drops,
            LuckSource luck) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.antiFarm = Objects.requireNonNull(antiFarm, "antiFarm");
        this.marks = Objects.requireNonNull(marks, "marks");
        this.origins = Objects.requireNonNull(origins, "origins");
        this.players = Objects.requireNonNull(players, "players");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.multipliers = Objects.requireNonNull(multipliers, "multipliers");
        this.conditions = Objects.requireNonNull(conditions, "conditions");
        this.ledgers = Objects.requireNonNull(ledgers, "ledgers");
        this.grant = Objects.requireNonNull(grant, "grant");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.roll = Objects.requireNonNull(roll, "roll");
        this.publication = Objects.requireNonNull(publication, "publication");
        this.drops = Objects.requireNonNull(drops, "drops");
        this.luck = Objects.requireNonNull(luck, "luck");
    }

    @FunctionalInterface
    public interface LuckSource {

        double luckOf(UUID player);

        static LuckSource none() {
            return player -> 0.0d;
        }
    }

    public List<Award> award(UUID player, Occurrence occurrence, Optional<BlockRef> where, Optional<UUID> mob) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(mob, "mob");
        if (occurrence.cancelled() && !rules.cancelledEventsPay()) {
            return List.of();
        }
        SourceCatalogue sources = rules.sources();
        List<SourceCatalogue.Payer> payers = sources.payersFor(occurrence);
        if (payers.isEmpty()) {
            return List.of();
        }
        List<Award> paid = new ArrayList<>(payers.size());
        for (SourceCatalogue.Payer payer : payers) {
            payFor(player, occurrence, where, mob, payer).ifPresent(paid::add);
        }
        List<Award> awarded = List.copyOf(paid);
        publication.announce(player, awarded);
        return awarded;
    }

    private Optional<Award> payFor(
            UUID player,
            Occurrence occurrence,
            Optional<BlockRef> where,
            Optional<UUID> mob,
            SourceCatalogue.Payer payer) {
        Optional<Skill> found = rules.catalogue().skill(payer.skill()).filter(Skill::enabled);
        if (found.isEmpty() || !mayEarn(player, found.get())) {
            return Optional.empty();
        }
        XpSource source = payer.source();
        if (!passesChanceAndCooldown(player, payer.skill(), source)) {
            return Optional.empty();
        }
        if (occurrence.type() == SourceType.DISCOVERY
                && !ledgers.claimFirstTime(player, payer.skill(), occurrence.key())) {
            return Optional.empty();
        }
        RateBreakdown rate = antiFarm.rateFor(player, situation(player, payer, occurrence, where, mob), clock.millis());
        if (rate.paysNothing()) {
            return Optional.empty();
        }
        double multiplier = multipliers.forPlayer(player, payer.skill(), where).value();
        long amount = Numbers.asAmount(source.experienceFor(occurrence) * rate.rate() * multiplier);
        if (amount <= 0L) {
            return Optional.empty();
        }
        Optional<LevelChange> change = grant.grant(player, payer.skill(), amount, rate);
        if (change.isEmpty()) {
            return Optional.empty();
        }
        rollLoot(player, found.get(), source.id());
        return Optional.of(
                new Award(payer.skill(), source.id(), change.get().delta(), source.moneyFor(occurrence), rate));
    }

    private void rollLoot(UUID player, Skill skill, String source) {
        if (skill.loot().isEmpty()) {
            return;
        }
        double held = luck.luckOf(player);
        for (com.uxplima.skills.domain.Loot.Pool pool : skill.loot().poolsFor(source)) {
            pool.roll(held, roll.getAsDouble(), roll.getAsDouble())
                    .ifPresent(entry -> drops.give(player, entry.item(), entry.amount()));
        }
    }

    private boolean mayEarn(UUID player, Skill skill) {
        if (!players.hasPermission(player, skill.earnPermission())) {
            return false;
        }
        if (!withinSpecialisation(player, skill.id())) {
            return false;
        }
        return skill.earnConditions().isEmpty() || conditions.pass(player, skill.earnConditions());
    }

    private boolean withinSpecialisation(UUID player, SkillId skill) {
        int limit = specialisationLimit(player);
        if (limit <= 0) {
            return true;
        }
        java.util.Set<SkillId> chosen = rules.chosenSkills(player);
        return chosen.isEmpty() || chosen.contains(skill);
    }

    private int specialisationLimit(UUID player) {
        int limit = rules.specialisationDefault();
        for (Map.Entry<String, Integer> node : rules.specialisationNodes().entrySet()) {
            if (players.hasPermission(player, node.getKey())) {
                limit = Math.max(limit, node.getValue());
            }
        }
        return limit;
    }

    private boolean passesChanceAndCooldown(UUID player, SkillId skill, XpSource source) {
        if (source.payout().chance() < 1.0d
                && roll.getAsDouble() >= source.payout().chance()) {
            return false;
        }
        if (source.payout().cooldown().isZero()) {
            return true;
        }
        String key = skill.value() + "/" + source.id();
        long now = clock.millis();
        Map<String, Long> mine = cooldowns.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>());
        Long last = mine.get(key);
        if (last != null && now - last < source.payout().cooldown().toMillis()) {
            return false;
        }
        mine.put(key, now);
        return true;
    }

    private Situation situation(
            UUID player,
            SourceCatalogue.Payer payer,
            Occurrence occurrence,
            Optional<BlockRef> where,
            Optional<UUID> mob) {
        Situation situation = Situation.of(payer.skill(), payer.source().id())
                .whileStill(players.isStill(player))
                .fromASpawner(mob.map(origins::isFromSpawner).orElse(false));
        if (where.isEmpty()) {
            return situation;
        }
        BlockRef block = where.get();
        return situation
                .at(block)
                .withLedger(marks.has(block, WorldMarks.Mark.PLACED), marks.placedNeighbours(block))
                .asGenerated(marks.has(block, WorldMarks.Mark.GENERATED))
                .asCropHarvest(
                        !occurrence.states().isEmpty() && occurrence.type().isAboutABlock());
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        cooldowns.remove(player);
    }

    public boolean claimsInstalled() {
        return claims.anyInstalled();
    }
}
