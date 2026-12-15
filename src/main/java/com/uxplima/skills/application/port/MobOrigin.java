package com.uxplima.skills.application.port;

import java.util.UUID;

public interface MobOrigin {

    boolean isFromSpawner(UUID entity);

    void markFromSpawner(UUID entity);
}
