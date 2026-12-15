package com.uxplima.skills.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.source.ItemView;

public interface Players {

    boolean isOnline(UUID player);

    Optional<String> nameOf(UUID player);

    boolean hasPermission(UUID player, String node);

    boolean isStill(UUID player);

    ItemView heldItem(UUID player);

    List<ItemView> armour(UUID player);

    Optional<BlockRef> locationOf(UUID player);
}
