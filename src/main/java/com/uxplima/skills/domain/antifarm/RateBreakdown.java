package com.uxplima.skills.domain.antifarm;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class RateBreakdown {

    private static final RateBreakdown UNCHANGED = new RateBreakdown(new EnumMap<>(Term.class), 1.0d);

    private final Map<Term, Double> factors;
    private final double total;

    private RateBreakdown(Map<Term, Double> factors, double total) {
        this.factors = factors;
        this.total = total;
    }

    public static RateBreakdown unchanged() {
        return UNCHANGED;
    }

    public static Builder builder() {
        return new Builder();
    }

    public double rate() {
        return total;
    }

    public boolean isUnchanged() {
        return total == 1.0d;
    }

    public boolean paysNothing() {
        return total <= 0.0d;
    }

    public Map<Term, Double> factors() {
        return factors;
    }

    public Optional<Double> factorOf(Term term) {
        Objects.requireNonNull(term, "term");
        return Optional.ofNullable(factors.get(term));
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

    @Override
    public String toString() {
        return "rate=" + total + " " + factors;
    }

    public static final class Builder {

        private final Map<Term, Double> factors = new LinkedHashMap<>();
        private double total = 1.0d;

        private Builder() {}

        public Builder with(Term term, double factor) {
            Objects.requireNonNull(term, "term");
            if (!Double.isFinite(factor) || factor < 0.0d) {
                throw new IllegalArgumentException("the factor of " + term + " must be finite and at or above zero");
            }
            factors.put(term, factor);
            total *= factor;
            return this;
        }

        public RateBreakdown build(double ceiling) {
            if (!Double.isFinite(ceiling) || ceiling <= 0.0d) {
                throw new IllegalArgumentException("a ceiling must be a finite number above zero");
            }
            return new RateBreakdown(Map.copyOf(factors), Math.min(total, ceiling));
        }
    }
}
