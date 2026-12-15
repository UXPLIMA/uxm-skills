package com.uxplima.skills.domain;

import java.util.Objects;

public record BlockRef(String world, int x, int y, int z) {

    public BlockRef {
        Objects.requireNonNull(world, "world");
    }

    public BlockRef offset(int dx, int dy, int dz) {
        return new BlockRef(world, x + dx, y + dy, z + dz);
    }

    public boolean touches(BlockRef other) {
        Objects.requireNonNull(other, "other");
        if (!world.equals(other.world)) {
            return false;
        }
        int distance = Math.abs(x - other.x) + Math.abs(y - other.y) + Math.abs(z - other.z);
        return distance == 1;
    }

    @Override
    public String toString() {
        return world + " " + x + " " + y + " " + z;
    }
}
