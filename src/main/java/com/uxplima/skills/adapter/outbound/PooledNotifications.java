package com.uxplima.skills.adapter.outbound;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.bossbar.BossBar;

import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.message.TermKeys;
import com.uxplima.skills.application.port.Notifications;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.RateBreakdown;
import com.uxplima.skills.domain.antifarm.Term;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.hud.BossBarMode;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class PooledNotifications implements Notifications {

    public record Settings(
            Duration window,
            boolean actionBar,
            boolean chat,
            boolean bossBar,
            Duration bossBarLinger,
            double slowedBelow) {

        public Settings {
            Objects.requireNonNull(window, "window");
            Objects.requireNonNull(bossBarLinger, "bossBarLinger");
            if (window.isNegative()) {
                throw new IllegalArgumentException("a pooling window must not be negative");
            }
        }

        public static Settings shipped() {
            return new Settings(Duration.ofSeconds(2), true, false, false, Duration.ofSeconds(4), 0.95d);
        }
    }

    private static final class Pool {
        private final Map<SkillId, Long> amounts = new LinkedHashMap<>();
        private final Map<SkillId, Long> totals = new LinkedHashMap<>();
        private final Map<SkillId, Skill> skills = new LinkedHashMap<>();
        private double worstRate = 1.0d;
        private Term worstTerm = Term.PRESSURE;
        private boolean armed;
    }

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final ActionBarManager actionBars;
    private final BossBarManager bossBars;
    private final Supplier<Settings> settings;

    private final Map<UUID, Pool> pools = new ConcurrentHashMap<>();

    public PooledNotifications(
            Server server,
            Scheduler scheduler,
            Messages messages,
            ActionBarManager actionBars,
            BossBarManager bossBars,
            Supplier<Settings> settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.actionBars = Objects.requireNonNull(actionBars, "actionBars");
        this.bossBars = Objects.requireNonNull(bossBars, "bossBars");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public void pool(UUID player, Skill skill, long amount, long total, RateBreakdown rate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(rate, "rate");
        if (amount <= 0L) {
            return;
        }
        Settings live = settings.get();
        if (!live.actionBar() && !live.chat() && !live.bossBar()) {
            return;
        }
        boolean arm = false;
        Pool pool = pools.computeIfAbsent(player, ignored -> new Pool());
        synchronized (pool) {
            pool.amounts.merge(skill.id(), amount, Long::sum);
            pool.totals.put(skill.id(), total);
            pool.skills.put(skill.id(), skill);
            if (rate.rate() < pool.worstRate) {
                pool.worstRate = rate.rate();
                pool.worstTerm = rate.worst().orElse(pool.worstTerm);
            }
            if (!pool.armed) {
                pool.armed = true;
                arm = true;
            }
        }
        if (arm) {
            scheduler.asyncLater(live.window(), () -> flush(player));
        }
    }

    @Override
    public void flush(UUID player) {
        Objects.requireNonNull(player, "player");
        Pool pool = pools.remove(player);
        if (pool == null) {
            return;
        }
        Map<SkillId, Long> amounts;
        Map<SkillId, Long> totals;
        Map<SkillId, Skill> skills;
        double worstRate;
        Term worstTerm;
        synchronized (pool) {
            amounts = Map.copyOf(pool.amounts);
            totals = Map.copyOf(pool.totals);
            skills = Map.copyOf(pool.skills);
            worstRate = pool.worstRate;
            worstTerm = pool.worstTerm;
        }
        Player online = server.getPlayer(player);
        if (online == null || amounts.isEmpty()) {
            return;
        }
        scheduler.entity(online, () -> emit(online, amounts, totals, skills, worstRate, worstTerm));
    }

    private void emit(
            Player online,
            Map<SkillId, Long> amounts,
            Map<SkillId, Long> totals,
            Map<SkillId, Skill> skills,
            double worstRate,
            Term worstTerm) {
        Settings live = settings.get();
        Locale locale = messages.localeOf(online);
        for (Map.Entry<SkillId, Long> entry : amounts.entrySet()) {
            Skill skill = skills.get(entry.getKey());
            if (skill == null) {
                continue;
            }
            String name = skill.display().name().in(locale);
            if (live.actionBar()) {
                actionBars.show(
                        online,
                        line(online, name, entry.getValue(), worstRate, worstTerm, live.slowedBelow()),
                        live.window());
            }
            if (live.chat()) {
                messages.send(
                        online,
                        Keys.AWARD_POOLED,
                        Text.placeholder("skill", name),
                        Text.placeholder("amount", String.valueOf(entry.getValue())));
            }
            if (live.bossBar()) {
                showBar(online, skill, entry.getValue(), totals.getOrDefault(entry.getKey(), 0L), live);
            }
        }
    }

    private net.kyori.adventure.text.Component line(
            Player online, String skill, long amount, double worstRate, Term worstTerm, double slowedBelow) {
        if (worstRate >= Math.min(1.0d, slowedBelow)) {
            return messages.render(
                    online,
                    Keys.AWARD_POOLED,
                    Text.placeholder("skill", skill),
                    Text.placeholder("amount", String.valueOf(amount)));
        }
        return messages.render(
                online,
                Keys.AWARD_POOLED_SLOWED,
                Text.placeholder("skill", skill),
                Text.placeholder("amount", String.valueOf(amount)),
                Text.placeholder("rate", Numbers.rate(worstRate * 100.0d)),
                Text.component("reason", messages.render(online, TermKeys.of(worstTerm))));
    }

    private void showBar(Player online, Skill skill, long amount, long total, Settings live) {
        BossBar bar = BossBar.bossBar(
                messages.render(
                        online,
                        Keys.AWARD_POOLED,
                        Text.placeholder("skill", skill.display().name().in(messages.localeOf(online))),
                        Text.placeholder("amount", String.valueOf(amount))),
                (float) Math.max(0.0d, Math.min(1.0d, skill.curve().fractionInto(total))),
                colourOf(skill),
                BossBar.Overlay.PROGRESS);
        bossBars.show(online, bar, BossBarMode.PERMANENT, live.bossBarLinger());
        UUID player = online.getUniqueId();
        scheduler.entityLater(online, live.bossBarLinger(), () -> {
            if (bossBars.barOf(player) == bar) {
                bossBars.hide(player);
            }
        });
    }

    private static BossBar.Color colourOf(Skill skill) {
        return switch (skill.display().colour().toLowerCase(Locale.ROOT)) {
            case "warn", "bad", "error" -> BossBar.Color.RED;
            case "good" -> BossBar.Color.GREEN;
            case "info" -> BossBar.Color.BLUE;
            case "accent" -> BossBar.Color.PURPLE;
            case "value" -> BossBar.Color.YELLOW;
            default -> BossBar.Color.WHITE;
        };
    }

    public int pooling() {
        return pools.size();
    }
}
