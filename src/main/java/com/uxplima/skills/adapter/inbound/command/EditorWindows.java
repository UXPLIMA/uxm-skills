package com.uxplima.skills.adapter.inbound.command;

import org.bukkit.entity.Player;

@FunctionalInterface
public interface EditorWindows {

    void open(Player operator);

    static EditorWindows none() {
        return operator -> {};
    }
}
