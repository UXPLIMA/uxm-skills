package com.uxplima.skills.domain.points;

public record PointBudget(int earned, int spent) {

    public PointBudget {
        if (earned < 0) {
            throw new IllegalArgumentException("earned points are not negative, got: " + earned);
        }
        if (spent < 0) {
            throw new IllegalArgumentException("spent points are not negative, got: " + spent);
        }
    }

    public int available() {
        return Math.max(0, earned - spent);
    }

    public boolean canAfford(int cost) {
        return cost >= 0 && available() >= cost;
    }

    public boolean overspent() {
        return spent > earned;
    }

    public PointBudget spend(int cost) {
        if (cost < 0) {
            throw new IllegalArgumentException("a cost is not negative, got: " + cost);
        }
        return new PointBudget(earned, spent + cost);
    }

    public PointBudget refunded() {
        return new PointBudget(earned, 0);
    }
}
