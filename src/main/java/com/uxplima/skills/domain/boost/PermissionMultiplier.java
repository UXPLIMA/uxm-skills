package com.uxplima.skills.domain.boost;

import java.util.Objects;

public record PermissionMultiplier(String node, double factor) {

    public PermissionMultiplier {
        Objects.requireNonNull(node, "node");
        if (node.isBlank()) {
            throw new IllegalArgumentException("a permission multiplier needs a node");
        }
        if (!Double.isFinite(factor) || factor < 0.0d) {
            throw new IllegalArgumentException("the factor of " + node + " must be finite and at or above zero");
        }
    }
}
