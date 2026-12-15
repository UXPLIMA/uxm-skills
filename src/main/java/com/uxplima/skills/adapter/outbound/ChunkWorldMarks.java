package com.uxplima.skills.adapter.outbound;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.skills.application.port.WorldMarks;
import com.uxplima.skills.domain.BlockRef;
import org.jspecify.annotations.Nullable;

public final class ChunkWorldMarks implements WorldMarks, Listener {

    private static final int Y_BIAS = 2048;

    private static final int Y_SPAN = 4096;

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private record ChunkKey(String world, int x, int z, Mark mark) {}

    private final Server server;
    private final Map<Mark, NamespacedKey> keys;
    private final int limit;

    private final Map<ChunkKey, Set<Integer>> loaded = new ConcurrentHashMap<>();

    public ChunkWorldMarks(Server server, Map<Mark, NamespacedKey> keys, int limit) {
        this.server = Objects.requireNonNull(server, "server");
        Objects.requireNonNull(keys, "keys");
        if (keys.size() != Mark.values().length) {
            throw new IllegalArgumentException("every kind of mark needs a key of its own");
        }
        this.keys = new EnumMap<>(keys);
        if (limit < 1) {
            throw new IllegalArgumentException("a chunk holds at least one mark, got: " + limit);
        }
        this.limit = limit;
    }

    @Override
    public boolean has(BlockRef block, Mark mark) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(mark, "mark");
        if (!isPackable(block.y())) {
            return false;
        }
        Set<Integer> marks = marksOf(block, mark);
        return marks != null && marks.contains(pack(block));
    }

    @Override
    public void remember(BlockRef block, Mark mark) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(mark, "mark");
        if (!isPackable(block.y())) {
            return;
        }
        Set<Integer> marks = marksOf(block, mark);
        if (marks == null) {
            return;
        }
        Integer packed = pack(block);
        marks.remove(packed);
        marks.add(packed);
        evictOldest(marks);
        write(block, mark, marks);
    }

    @Override
    public void forget(BlockRef block) {
        Objects.requireNonNull(block, "block");
        if (!isPackable(block.y())) {
            return;
        }
        for (Mark mark : Mark.values()) {
            Set<Integer> marks = marksOf(block, mark);
            if (marks != null && marks.remove(pack(block))) {
                write(block, mark, marks);
            }
        }
    }

    @Override
    public void move(BlockRef from, BlockRef to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        for (Mark mark : Mark.values()) {
            if (has(from, mark)) {
                remember(to, mark);
            }
        }
        forget(from);
    }

    @Override
    public int placedNeighbours(BlockRef block) {
        Objects.requireNonNull(block, "block");
        int found = 0;
        for (int[] side : SIDES) {
            if (has(block.offset(side[0], side[1], side[2]), Mark.PLACED)) {
                found++;
            }
        }
        return found;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        for (Mark mark : Mark.values()) {
            loaded.remove(new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ(), mark));
        }
    }

    public int tracked() {
        return loaded.size();
    }

    private void evictOldest(Set<Integer> marks) {
        while (marks.size() > limit) {
            Iterator<Integer> oldest = marks.iterator();
            oldest.next();
            oldest.remove();
        }
    }

    private @Nullable Set<Integer> marksOf(BlockRef block, Mark mark) {
        Chunk chunk = chunkOf(block);
        if (chunk == null) {
            return null;
        }
        ChunkKey key = new ChunkKey(block.world(), chunk.getX(), chunk.getZ(), mark);
        return loaded.computeIfAbsent(key, ignored -> read(chunk, mark));
    }

    private @Nullable Chunk chunkOf(BlockRef block) {
        World world = server.getWorld(block.world());
        if (world == null) {
            return null;
        }
        int chunkX = block.x() >> 4;
        int chunkZ = block.z() >> 4;
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            return null;
        }
        return world.getChunkAt(chunkX, chunkZ);
    }

    private NamespacedKey keyOf(Mark mark) {
        NamespacedKey key = keys.get(mark);
        if (key == null) {
            throw new IllegalStateException("no key was given for the mark " + mark);
        }
        return key;
    }

    private Set<Integer> read(Chunk chunk, Mark mark) {
        int[] stored = chunk.getPersistentDataContainer().get(keyOf(mark), PersistentDataType.INTEGER_ARRAY);
        Set<Integer> marks = new LinkedHashSet<>();
        if (stored != null) {
            for (int packed : stored) {
                marks.add(packed);
            }
        }
        return marks;
    }

    private void write(BlockRef block, Mark mark, Set<Integer> marks) {
        Chunk chunk = chunkOf(block);
        if (chunk == null) {
            return;
        }
        if (marks.isEmpty()) {
            chunk.getPersistentDataContainer().remove(keyOf(mark));
            return;
        }
        int[] packed = new int[marks.size()];
        int index = 0;
        for (int held : marks) {
            packed[index++] = held;
        }
        chunk.getPersistentDataContainer().set(keyOf(mark), PersistentDataType.INTEGER_ARRAY, packed);
    }

    private static boolean isPackable(int y) {
        return y >= -Y_BIAS && y < Y_SPAN - Y_BIAS;
    }

    private static int pack(BlockRef block) {
        int localX = block.x() & 15;
        int localZ = block.z() & 15;
        return ((block.y() + Y_BIAS) << 8) | (localX << 4) | localZ;
    }
}
