package com.uxplima.skills.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface BoostStore {

    record Boost(double multiplier, Instant expiresAt) {

        public Boost {
            Objects.requireNonNull(expiresAt, "expiresAt");
            if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
                throw new IllegalArgumentException("a boost multiplies by a finite number above zero");
            }
        }

        public boolean isLiveAt(Instant now) {
            Objects.requireNonNull(now, "now");
            return now.isBefore(expiresAt);
        }
    }

    Optional<Boost> find(UUID player);

    Optional<Boost> server();

    void put(UUID player, Boost boost);

    void putServer(Boost boost);

    void clear(UUID player);

    void clearServer();

    int clearEvery();
}
