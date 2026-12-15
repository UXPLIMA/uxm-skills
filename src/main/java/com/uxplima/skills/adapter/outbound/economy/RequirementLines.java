package com.uxplima.skills.adapter.outbound.economy;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmlib.condition.Condition;
import com.uxplima.uxmlib.condition.ItemCondition;
import com.uxplima.uxmlib.condition.MoneyCondition;
import com.uxplima.uxmlib.condition.PlaceholderCondition;

public final class RequirementLines {

    private static final String MONEY = "money";
    private static final String ITEM = "item";

    private RequirementLines() {}

    public static Condition read(String line) {
        Objects.requireNonNull(line, "line");
        String trimmed = line.strip();
        String lowered = trimmed.toLowerCase(Locale.ROOT);
        if (lowered.startsWith(MONEY)) {
            return MoneyCondition.parse(trimmed.substring(MONEY.length()).strip());
        }
        if (lowered.startsWith(ITEM)) {
            return ItemCondition.parse(trimmed.substring(ITEM.length()).strip());
        }
        return PlaceholderCondition.parse(trimmed);
    }

    public static Optional<String> currency(String line) {
        Objects.requireNonNull(line, "line");
        String trimmed = line.strip();
        if (!trimmed.toLowerCase(Locale.ROOT).startsWith(MONEY)) {
            return Optional.empty();
        }
        return Optional.of(
                MoneyCondition.parse(trimmed.substring(MONEY.length()).strip())
                        .currencyTemplate()
                        .strip());
    }
}
