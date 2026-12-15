package com.uxplima.skills.application.port;

import com.uxplima.skills.domain.BlockRef;

public interface WorldMarks {

    enum Mark {
        PLACED,

        GENERATED
    }

    boolean has(BlockRef block, Mark mark);

    void remember(BlockRef block, Mark mark);

    void forget(BlockRef block);

    void move(BlockRef from, BlockRef to);

    int placedNeighbours(BlockRef block);
}
