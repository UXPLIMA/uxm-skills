package com.uxplima.skills.adapter.inbound.command;

import org.bukkit.entity.Player;

import com.uxplima.skills.domain.Skill;

@FunctionalInterface
public interface SkillWindows {

    void open(Player player, Skill skill);

    static SkillWindows none() {
        return (player, skill) -> {};
    }
}
