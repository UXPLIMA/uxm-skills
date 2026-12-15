package com.uxplima.skills.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.skills.application.port.WorldMarks;
import com.uxplima.skills.domain.BlockRef;

public final class LedgerMaintenance {

    private final WorldMarks marks;

    private final Map<UUID, WorldMarks.Mark> falling = new ConcurrentHashMap<>();

    public LedgerMaintenance(WorldMarks marks) {
        this.marks = Objects.requireNonNull(marks, "marks");
    }

    public void pushed(List<BlockRef> blocks, int dx, int dy, int dz) {
        Objects.requireNonNull(blocks, "blocks");
        for (int index = blocks.size() - 1; index >= 0; index--) {
            BlockRef block = blocks.get(index);
            marks.move(block, block.offset(dx, dy, dz));
        }
    }

    public void startedFalling(UUID entity, BlockRef from) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(from, "from");
        for (WorldMarks.Mark mark : WorldMarks.Mark.values()) {
            if (marks.has(from, mark)) {
                falling.put(entity, mark);
            }
        }
        marks.forget(from);
    }

    public void landed(UUID entity, BlockRef at) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(at, "at");
        WorldMarks.Mark carried = falling.remove(entity);
        if (carried != null) {
            marks.remember(at, carried);
        }
    }

    public void supportBroken(BlockRef broken, int stackHeight) {
        Objects.requireNonNull(broken, "broken");
        if (stackHeight < 0) {
            throw new IllegalArgumentException("a stack height must not be negative, got: " + stackHeight);
        }
        marks.forget(broken);
        for (int step = 1; step <= stackHeight; step++) {
            marks.forget(broken.offset(0, step, 0));
        }
    }

    public void grew(BlockRef sapling, List<BlockRef> grown) {
        Objects.requireNonNull(sapling, "sapling");
        Objects.requireNonNull(grown, "grown");
        marks.forget(sapling);
        for (BlockRef block : grown) {
            marks.forget(block);
        }
    }

    public Optional<WorldMarks.Mark> carriedBy(UUID entity) {
        Objects.requireNonNull(entity, "entity");
        return Optional.ofNullable(falling.get(entity));
    }

    public int watching() {
        return falling.size();
    }
}
