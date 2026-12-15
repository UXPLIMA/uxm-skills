package com.uxplima.skills.domain.resource;

import java.util.Objects;
import java.util.Optional;

public record Pool(ResourceId id, double amount) {

    public Pool {
        Objects.requireNonNull(id, "id");
        if (Double.isNaN(amount) || amount < 0.0d) {
            throw new IllegalArgumentException("a pool holds nothing or more, got: " + amount);
        }
    }

    public static Pool empty(ResourceId id) {
        return new Pool(id, 0.0d);
    }

    public static Pool full(ResourceId id, double maximum) {
        return new Pool(id, Math.max(0.0d, maximum));
    }

    public Pool regenerated(double by, double maximum) {
        return at(amount + Math.max(0.0d, by), maximum);
    }

    public Optional<Pool> spending(double cost) {
        if (cost <= 0.0d) {
            return Optional.of(this);
        }
        if (amount + 1.0e-9d < cost) {
            return Optional.empty();
        }
        return Optional.of(new Pool(id, Math.max(0.0d, amount - cost)));
    }

    public Pool refunded(double by, double maximum) {
        return regenerated(by, maximum);
    }

    public Pool at(double wanted, double maximum) {
        double ceiling = Math.max(0.0d, maximum);
        return new Pool(id, Math.min(ceiling, Math.max(0.0d, wanted)));
    }

    public double fraction(double maximum) {
        return maximum <= 0.0d ? 0.0d : Math.min(1.0d, amount / maximum);
    }

    public boolean canPay(double cost) {
        return cost <= 0.0d || amount + 1.0e-9d >= cost;
    }
}
