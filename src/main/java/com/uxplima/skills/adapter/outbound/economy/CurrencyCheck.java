package com.uxplima.skills.adapter.outbound.economy;

import java.util.Optional;

public interface CurrencyCheck {

    Optional<String> problemInCondition(String line);

    Optional<String> problemInAction(String line);

    Optional<String> problemInCurrency(String written);

    static CurrencyCheck none() {
        return new CurrencyCheck() {

            @Override
            public Optional<String> problemInCondition(String line) {
                return Optional.empty();
            }

            @Override
            public Optional<String> problemInAction(String line) {
                return Optional.empty();
            }

            @Override
            public Optional<String> problemInCurrency(String written) {
                return Optional.empty();
            }
        };
    }
}
