package com.uxplima.skills.adapter.outbound.economy;

import java.util.List;
import java.util.Objects;

public record EconomyOptions(
        long treasuryWaitMillis, List<PlaceholderCurrency> placeholderCurrencies, List<Bridge> bridges) {

    public EconomyOptions {
        if (treasuryWaitMillis < 1) {
            throw new IllegalArgumentException("a Treasury call waits longer than nothing, got: " + treasuryWaitMillis);
        }
        placeholderCurrencies = List.copyOf(placeholderCurrencies);
        bridges = List.copyOf(bridges);
    }

    public static EconomyOptions of(long treasuryWaitMillis) {
        return new EconomyOptions(treasuryWaitMillis, List.of(), List.of());
    }

    public record PlaceholderCurrency(String id, String balance, String take, String thousands) {

        public PlaceholderCurrency {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(balance, "balance");
            Objects.requireNonNull(take, "take");
            Objects.requireNonNull(thousands, "thousands");
        }
    }

    public record Bridge(
            String id,
            String plugin,
            String providerClass,
            String access,
            String accessor,
            String balanceMethod,
            String takeMethod,
            String argument,
            String answer,
            String currencies,
            String currencyClass,
            String currencyLookup,
            boolean takeNegates,
            String caller) {

        public Bridge {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(providerClass, "providerClass");
            Objects.requireNonNull(access, "access");
            Objects.requireNonNull(accessor, "accessor");
            Objects.requireNonNull(balanceMethod, "balanceMethod");
            Objects.requireNonNull(takeMethod, "takeMethod");
            Objects.requireNonNull(argument, "argument");
            Objects.requireNonNull(answer, "answer");
            Objects.requireNonNull(currencies, "currencies");
            Objects.requireNonNull(currencyClass, "currencyClass");
            Objects.requireNonNull(currencyLookup, "currencyLookup");
            Objects.requireNonNull(caller, "caller");
        }
    }
}
