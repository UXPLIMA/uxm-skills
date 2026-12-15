package com.uxplima.skills.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.skills.adapter.outbound.SkillsSettings;
import com.uxplima.skills.application.GrantExperience;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.Notifications;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.uxmlib.text.message.Messages;

public final class SessionListener implements Listener {

    private static final String HIDDEN = "uxmskills.hidden";

    @FunctionalInterface
    public interface Names {

        void remember(UUID player, String name, boolean hidden);
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final GrantExperience grant;
    private final Notifications notifications;
    private final Supplier<SkillsSettings.Death> death;
    private final Consumer<UUID> forget;

    private final Consumer<UUID> arrive;
    private final Names names;
    private final Messages messages;

    private final Consumer<org.bukkit.entity.Player> retry;

    public SessionListener(
            RulesSource rules,
            ProgressRepository repository,
            GrantExperience grant,
            Notifications notifications,
            Supplier<SkillsSettings.Death> death,
            Consumer<UUID> forget,
            Consumer<UUID> arrive,
            Names names,
            Messages messages,
            Consumer<org.bukkit.entity.Player> retry) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.grant = Objects.requireNonNull(grant, "grant");
        this.notifications = Objects.requireNonNull(notifications, "notifications");
        this.death = Objects.requireNonNull(death, "death");
        this.forget = Objects.requireNonNull(forget, "forget");
        this.arrive = Objects.requireNonNull(arrive, "arrive");
        this.names = Objects.requireNonNull(names, "names");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.retry = Objects.requireNonNull(retry, "retry");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        if (!repository.isActiveFor(player)) {
            messages.send(event.getPlayer(), Keys.STORAGE_INACTIVE);
            retry.accept(event.getPlayer());
            return;
        }
        names.remember(player, event.getPlayer().getName(), event.getPlayer().hasPermission(HIDDEN));
        arrive.accept(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        notifications.flush(player);
        forget.accept(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        SkillsSettings.Death rule = death.get();
        if (!rule.enabled()) {
            return;
        }
        UUID player = event.getEntity().getUniqueId();
        if (!repository.isActiveFor(player)) {
            return;
        }
        for (Skill skill : rules.catalogue().enabledSkills()) {
            if (rule.covers(skill.id())) {
                grant.onDeath(player, skill.id(), rule.keepRatio(), rule.wholeLevel());
            }
        }
    }
}
