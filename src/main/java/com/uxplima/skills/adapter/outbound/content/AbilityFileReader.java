package com.uxplima.skills.adapter.outbound.content;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.skills.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.AbilityKind;
import com.uxplima.skills.domain.expression.Expression;
import org.spongepowered.configurate.ConfigurationNode;

final class AbilityFileReader {

    private final String fallbackLanguage;

    private final CurrencyCheck currencies;

    AbilityFileReader(String fallbackLanguage, CurrencyCheck currencies) {
        this.fallbackLanguage = Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
    }

    Ability read(AbilityId id, ConfigurationNode root) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(root, "root");
        AbilityKind kind = kindOf(root.node("kind"), id);
        Ability.Builder builder = new Ability.Builder()
                .id(id)
                .kind(kind)
                .display(Nodes.display(root.node("display"), fallbackLanguage, id.value(), "BOOK", 0))
                .enabled(root.node("enabled").getBoolean(true))
                .unlockLevel(root.node("unlock-level").getInt(1))
                .levelInterval(root.node("level-interval").getInt(10))
                .pointCost(root.node("point-cost").getInt(1))
                .pointCostPerLevel(root.node("point-cost-per-level").getInt(0))
                .maximumLevel(root.node("maximum-level").getInt(5))
                .baseValue(root.node("base-value").getDouble(0.0d))
                .valuePerLevel(root.node("value-per-level").getDouble(0.0d))
                .particles(root.node("particles").getBoolean(true))
                .sounds(root.node("sounds").getBoolean(true))
                .conflicts(conflicts(root.node("conflicts")));
        return numbers(root, builder).build();
    }

    private Ability.Builder numbers(ConfigurationNode root, Ability.Builder builder) {
        builder.cooldown(millis(root, "cooldown-ms"))
                .duration(millis(root, "duration-ms"))
                .radius(root.node("radius").getDouble(0.0d))
                .chance(root.node("chance").getDouble(0.0d))
                .threshold(root.node("threshold").getDouble(0.0d))
                .experienceOnUse(root.node("experience-on-use").getLong(0L))
                .experienceCooldown(millis(root, "experience-cooldown-ms"))
                .cost(cost(root.node("cost")));
        formula(root.node("level-formula")).ifPresent(builder::levelFormula);
        formula(root.node("value-formula")).ifPresent(builder::valueFormula);
        return builder;
    }

    private Ability.Cost cost(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Ability.Cost.free();
        }
        String currency = node.node("currency").getString("").strip();
        double money = node.node("money").getDouble(0.0d);
        List<String> wrong = new ArrayList<>();
        currencies.problemInCurrency(currency).ifPresent(problem -> wrong.add("cost.currency " + problem));
        if (currency.isEmpty() && money > 0.0d) {
            wrong.add("cost.money is " + money + " and cost.currency is empty, so nothing at all would be"
                    + " taken. Name the backend the money comes out of, or take the figure off.");
        }
        if (!wrong.isEmpty()) {
            throw new FileProblems(wrong);
        }
        return new Ability.Cost(
                node.node("hunger").getInt(0),
                node.node("durability").getInt(0),
                node.node("item").getString(""),
                node.node("amount").getInt(0),
                node.node("resource").getString(""),
                node.node("resource-amount").getDouble(0.0d),
                currency,
                money);
    }

    private static AbilityKind kindOf(ConfigurationNode node, AbilityId id) {
        if (node.virtual() || node.empty()) {
            throw new IllegalArgumentException(
                    "the ability " + id + " names no kind; it must name one of " + AbilityKind.listed());
        }
        String written = String.valueOf(node.raw());
        return AbilityKind.named(written)
                .orElseThrow(() -> new IllegalArgumentException("the ability " + id + " names the kind " + written
                        + ", and the kinds are " + AbilityKind.listed()));
    }

    private static Set<AbilityId> conflicts(ConfigurationNode node) {
        Set<AbilityId> found = new LinkedHashSet<>();
        for (String name : Nodes.identifiers(node)) {
            found.add(AbilityId.of(name));
        }
        return found;
    }

    private static java.util.Optional<Expression> formula(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(Expression.parse(String.valueOf(node.raw()).trim()));
    }

    private static Duration millis(ConfigurationNode root, String key) {
        return Duration.ofMillis(root.node(key).getLong(0L));
    }

    static List<String> keys() {
        return List.of(
                "kind",
                "enabled",
                "display",
                "unlock-level",
                "level-interval",
                "maximum-level",
                "base-value",
                "value-per-level",
                "level-formula",
                "value-formula",
                "cooldown-ms",
                "duration-ms",
                "radius",
                "chance",
                "threshold",
                "particles",
                "sounds",
                "conflicts",
                "experience-on-use",
                "experience-cooldown-ms",
                "cost");
    }
}
