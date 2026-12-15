package com.uxplima.skills.adapter.inbound.listener;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;

import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.source.BlockStates;
import com.uxplima.uxmlib.content.ContentNames;

public final class Blocks {

    private static final java.util.regex.Pattern COMMA = java.util.regex.Pattern.compile(",");

    private Blocks() {}

    public static BlockRef refOf(Block block) {
        Objects.requireNonNull(block, "block");
        return new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public static BlockRef refOf(Location location) {
        Objects.requireNonNull(location, "location");
        return new BlockRef(
                location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public static BlockStates statesOf(BlockData data) {
        Objects.requireNonNull(data, "data");
        String text = data.getAsString(false);
        int open = text.indexOf('[');
        if (open < 0 || !text.endsWith("]")) {
            return BlockStates.none();
        }
        Map<String, String> states = new LinkedHashMap<>();
        for (String pair : COMMA.split(text.substring(open + 1, text.length() - 1), -1)) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                states.put(
                        pair.substring(0, equals).trim().toLowerCase(Locale.ROOT),
                        pair.substring(equals + 1).trim().toLowerCase(Locale.ROOT));
            }
        }
        return new BlockStates(states);
    }

    public static BlockFace faceOf(String name) {
        Objects.requireNonNull(name, "name");
        try {
            return BlockFace.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException notAFace) {
            return BlockFace.SELF;
        }
    }

    public static String materialOf(Block block) {
        Objects.requireNonNull(block, "block");
        return ContentNames.upperOf(block);
    }
}
