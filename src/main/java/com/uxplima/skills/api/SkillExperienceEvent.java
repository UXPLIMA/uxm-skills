package com.uxplima.skills.api;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class SkillExperienceEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final String skill;
    private final String source;
    private final long amount;
    private final double money;
    private final double rate;

    public SkillExperienceEvent(UUID player, String skill, String source, long amount, double money, double rate) {
        super(true);
        this.player = Objects.requireNonNull(player, "player");
        this.skill = Objects.requireNonNull(skill, "skill");
        this.source = Objects.requireNonNull(source, "source");
        this.amount = amount;
        this.money = money;
        this.rate = rate;
    }

    public UUID player() {
        return player;
    }

    public String skill() {
        return skill;
    }

    public String source() {
        return source;
    }

    public long amount() {
        return amount;
    }

    public double money() {
        return money;
    }

    public double rate() {
        return rate;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
