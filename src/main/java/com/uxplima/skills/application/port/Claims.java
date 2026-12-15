package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.BlockRef;

public interface Claims {

    double multiplierFor(UUID player, BlockRef block);

    boolean mayUse(UUID player, BlockRef block);

    boolean anyInstalled();
}
