package com.uxplima.skills.adapter.outbound.economy;

import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmlib.condition.Wallet;

public record CurrencyBackend(
        String id, Wallet wallet, Currencies currencies, Set<String> named, BooleanSupplier present) {

    public enum Currencies {
        NONE,

        OPTIONAL,

        REQUIRED
    }

    public CurrencyBackend {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(wallet, "wallet");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(present, "present");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a currency backend needs a name a content file can write");
        }
        named = Set.copyOf(named);
    }

    public static CurrencyBackend always(String id, Wallet wallet, Currencies currencies) {
        return new CurrencyBackend(id, wallet, currencies, Set.of(), () -> true);
    }

    public boolean isPresent() {
        return present.getAsBoolean();
    }
}
