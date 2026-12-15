package com.uxplima.skills.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

import com.uxplima.skills.api.PublishedSource;
import com.uxplima.skills.api.SkillExperienceEvent;
import com.uxplima.skills.api.SkillsPublication;
import com.uxplima.skills.application.AwardForOccurrence;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.source.SourceTable;
import com.uxplima.skills.domain.source.XpSource;

public final class PublishedSkills implements SkillsPublication {

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final Server server;

    public PublishedSkills(RulesSource rules, ProgressRepository repository, Server server) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.server = Objects.requireNonNull(server, "server");
    }

    public void register(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        server.getServicesManager().register(SkillsPublication.class, this, plugin, ServicePriority.Normal);
    }

    public void unregister() {
        server.getServicesManager().unregister(SkillsPublication.class, this);
    }

    @Override
    public int version() {
        return VERSION;
    }

    @Override
    public List<PublishedSource> sources() {
        List<PublishedSource> published = new ArrayList<>();
        for (SourceTable table : rules.sources().tables()) {
            for (XpSource source : table.all()) {
                published.add(new PublishedSource(
                        source.id(),
                        table.skill().value(),
                        source.type().key(),
                        source.match().keys(),
                        source.payout().experience(),
                        source.payout().money()));
            }
        }
        return List.copyOf(published);
    }

    @Override
    public List<String> skills() {
        List<String> names = new ArrayList<>();
        for (Skill skill : rules.catalogue().enabledSkills()) {
            names.add(skill.id().value());
        }
        return List.copyOf(names);
    }

    @Override
    public int levelOf(UUID player, String skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        try {
            SkillId id = SkillId.of(skill);
            return rules.catalogue()
                    .skill(id)
                    .filter(Skill::enabled)
                    .map(found -> found.levelFor(repository.find(player, id).experience()))
                    .orElse(0);
        } catch (IllegalArgumentException notAName) {
            return 0;
        }
    }

    @Override
    public int totalLevelOf(UUID player) {
        Objects.requireNonNull(player, "player");
        java.util.Map<SkillId, Long> experience = new java.util.LinkedHashMap<>();
        repository.findAll(player).forEach((skill, progress) -> experience.put(skill, progress.experience()));
        return rules.catalogue().totalLevel(experience);
    }

    public void announce(UUID player, List<AwardForOccurrence.Award> awards) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(awards, "awards");
        if (awards.isEmpty() || SkillExperienceEvent.getHandlerList().getRegisteredListeners().length == 0) {
            return;
        }
        for (AwardForOccurrence.Award award : awards) {
            server.getPluginManager()
                    .callEvent(new SkillExperienceEvent(
                            player,
                            award.skill().value(),
                            award.source(),
                            award.amount(),
                            award.money(),
                            award.rate().rate()));
        }
    }
}
