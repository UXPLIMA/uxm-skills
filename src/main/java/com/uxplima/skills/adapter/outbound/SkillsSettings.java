package com.uxplima.skills.adapter.outbound;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.skills.adapter.outbound.economy.EconomyOptions;
import com.uxplima.skills.domain.LevelSeries;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarmSettings;
import com.uxplima.skills.domain.boost.BoostCalendar;
import com.uxplima.skills.domain.boost.Multipliers;
import com.uxplima.uxmlib.board.BoardCalendar;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardSettings;
import com.uxplima.uxmlib.claim.ClaimSettings;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;

public record SkillsSettings(
        LanguageSettings language,
        Storage storage,
        LevelSeries defaultCurve,
        Map<String, Set<String>> categories,
        Multipliers multipliers,
        BoostCalendar calendar,
        AntiFarmSettings antiFarm,
        SeamClaims.Rates claims,
        ClaimSettings claimSource,
        Board leaderboard,
        PooledNotifications.Settings notifications,
        List<String> levelUpActions,
        List<String> capstoneActions,
        Specialisation specialisation,
        Death death,
        Activator activator,
        Backups backups,
        boolean cancelledEventsPay,
        Duration movementPulse,
        EconomyOptions economy,
        boolean editorEnabled,
        com.uxplima.skills.domain.points.PointRules points,
        Bar bar,
        Duration placeholderRefresh,
        Duration editorWatch) {

    public SkillsSettings(
            LanguageSettings language,
            Storage storage,
            LevelSeries defaultCurve,
            Map<String, Set<String>> categories,
            Multipliers multipliers,
            BoostCalendar calendar,
            AntiFarmSettings antiFarm,
            SeamClaims.Rates claims,
            ClaimSettings claimSource,
            Board leaderboard,
            PooledNotifications.Settings notifications,
            List<String> levelUpActions,
            List<String> capstoneActions,
            Specialisation specialisation,
            Death death,
            Activator activator,
            Backups backups,
            boolean cancelledEventsPay,
            Duration movementPulse,
            EconomyOptions economy,
            boolean editorEnabled,
            com.uxplima.skills.domain.points.PointRules points,
            Bar bar) {
        this(
                language,
                storage,
                defaultCurve,
                categories,
                multipliers,
                calendar,
                antiFarm,
                claims,
                claimSource,
                leaderboard,
                notifications,
                levelUpActions,
                capstoneActions,
                specialisation,
                death,
                activator,
                backups,
                cancelledEventsPay,
                movementPulse,
                economy,
                editorEnabled,
                points,
                bar,
                Duration.ofSeconds(1),
                Duration.ofSeconds(3));
    }

    public SkillsSettings(
            LanguageSettings language,
            Storage storage,
            LevelSeries defaultCurve,
            Map<String, Set<String>> categories,
            Multipliers multipliers,
            BoostCalendar calendar,
            AntiFarmSettings antiFarm,
            SeamClaims.Rates claims,
            ClaimSettings claimSource,
            Board leaderboard,
            PooledNotifications.Settings notifications,
            List<String> levelUpActions,
            List<String> capstoneActions,
            Specialisation specialisation,
            Death death,
            Activator activator,
            Backups backups,
            boolean cancelledEventsPay,
            Duration movementPulse,
            EconomyOptions economy,
            boolean editorEnabled) {
        this(
                language,
                storage,
                defaultCurve,
                categories,
                multipliers,
                calendar,
                antiFarm,
                claims,
                claimSource,
                leaderboard,
                notifications,
                levelUpActions,
                capstoneActions,
                specialisation,
                death,
                activator,
                backups,
                cancelledEventsPay,
                movementPulse,
                economy,
                editorEnabled,
                com.uxplima.skills.domain.points.PointRules.off(),
                Bar.defaults());
    }

    public SkillsSettings(
            LanguageSettings language,
            Storage storage,
            LevelSeries defaultCurve,
            Map<String, Set<String>> categories,
            Multipliers multipliers,
            BoostCalendar calendar,
            AntiFarmSettings antiFarm,
            SeamClaims.Rates claims,
            ClaimSettings claimSource,
            Board leaderboard,
            PooledNotifications.Settings notifications,
            List<String> levelUpActions,
            List<String> capstoneActions,
            Specialisation specialisation,
            Death death,
            Activator activator,
            Backups backups,
            boolean cancelledEventsPay,
            Duration movementPulse,
            EconomyOptions economy,
            boolean editorEnabled,
            com.uxplima.skills.domain.points.PointRules points) {
        this(
                language,
                storage,
                defaultCurve,
                categories,
                multipliers,
                calendar,
                antiFarm,
                claims,
                claimSource,
                leaderboard,
                notifications,
                levelUpActions,
                capstoneActions,
                specialisation,
                death,
                activator,
                backups,
                cancelledEventsPay,
                movementPulse,
                economy,
                editorEnabled,
                points,
                Bar.defaults());
    }

    public SkillsSettings {
        Objects.requireNonNull(bar, "bar");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(defaultCurve, "defaultCurve");
        Objects.requireNonNull(categories, "categories");
        Objects.requireNonNull(multipliers, "multipliers");
        Objects.requireNonNull(calendar, "calendar");
        Objects.requireNonNull(antiFarm, "antiFarm");
        Objects.requireNonNull(claims, "claims");
        Objects.requireNonNull(claimSource, "claimSource");
        Objects.requireNonNull(leaderboard, "leaderboard");
        Objects.requireNonNull(notifications, "notifications");
        Objects.requireNonNull(levelUpActions, "levelUpActions");
        Objects.requireNonNull(capstoneActions, "capstoneActions");
        Objects.requireNonNull(points, "points");
        Objects.requireNonNull(specialisation, "specialisation");
        Objects.requireNonNull(death, "death");
        Objects.requireNonNull(activator, "activator");
        Objects.requireNonNull(backups, "backups");
        Objects.requireNonNull(movementPulse, "movementPulse");
        Objects.requireNonNull(economy, "economy");
        categories = Map.copyOf(categories);
        levelUpActions = List.copyOf(levelUpActions);
        capstoneActions = List.copyOf(capstoneActions);
    }

    public Locale defaultLocale() {
        return language.defaultLocale();
    }

    public record Storage(StorageSettings settings, Duration syncEvery) {

        public Storage {
            Objects.requireNonNull(settings, "settings");
            Objects.requireNonNull(syncEvery, "syncEvery");
        }
    }

    public record Bar(int width, String filled, String empty) {

        public static Bar defaults() {
            return new Bar(20, "|", ".");
        }

        public Bar {
            Objects.requireNonNull(filled, "filled");
            Objects.requireNonNull(empty, "empty");
            if (width < 1) {
                throw new IllegalArgumentException("a bar is at least one character wide, got: " + width);
            }
        }

        public String draw(double percent) {
            int lit = (int) Math.round(Math.max(0.0d, Math.min(100.0d, percent)) / 100.0d * width);
            return filled.repeat(lit) + empty.repeat(width - lit);
        }
    }

    public record Board(
            int size,
            int chatLines,
            Duration refresh,
            String emptyHead,
            Set<BoardPeriod> periods,
            ZoneId zone,
            DayOfWeek weekStart,
            int keepWindows) {

        public Board {
            Objects.requireNonNull(refresh, "refresh");
            Objects.requireNonNull(emptyHead, "emptyHead");
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(weekStart, "weekStart");
            periods = Set.copyOf(Objects.requireNonNull(periods, "periods"));
            if (size < 1) {
                throw new IllegalArgumentException("a leaderboard holds at least one place, got: " + size);
            }
            if (chatLines < 1) {
                throw new IllegalArgumentException("a chat board prints at least one place, got: " + chatLines);
            }
            if (refresh.isNegative() || refresh.isZero()) {
                throw new IllegalArgumentException("a refresh interval must be a positive length of time");
            }
            if (emptyHead.isBlank()) {
                throw new IllegalArgumentException("leaderboard.empty-head must name a head, got nothing");
            }
            if (keepWindows < 1) {
                throw new IllegalArgumentException("leaderboard.keep-windows must be at least 1, got: " + keepWindows);
            }
        }

        public BoardSettings shared() {
            return new BoardSettings(
                    size, refresh, periods, new BoardCalendar(zone, weekStart), keepWindows, emptyHead);
        }
    }

    public record Specialisation(int fallback, Map<String, Integer> nodes) {

        public Specialisation {
            Objects.requireNonNull(nodes, "nodes");
            nodes = Map.copyOf(nodes);
        }

        public boolean isOn() {
            return fallback > 0 || !nodes.isEmpty();
        }
    }

    public record Death(boolean enabled, boolean wholeLevel, double keepRatio, Set<SkillId> skills) {

        public Death {
            Objects.requireNonNull(skills, "skills");
            if (!Double.isFinite(keepRatio) || keepRatio < 0.0d || keepRatio > 1.0d) {
                throw new IllegalArgumentException("a keep ratio is between 0.0 and 1.0, got: " + keepRatio);
            }
            skills = Set.copyOf(skills);
        }

        public boolean covers(SkillId skill) {
            Objects.requireNonNull(skill, "skill");
            return skills.isEmpty() || skills.contains(skill);
        }
    }

    public record Activator(boolean enabled, String material, String name, boolean verticalFaces) {

        public Activator {
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(name, "name");
            material = material.trim().toUpperCase(Locale.ROOT);
        }
    }

    public record Backups(boolean onShutdown, Duration interval, int maximumPlayers, int keep) {

        public Backups {
            Objects.requireNonNull(interval, "interval");
            if (interval.isNegative()) {
                throw new IllegalArgumentException("a backup interval must not be negative");
            }
            if (keep < 1) {
                throw new IllegalArgumentException("at least one backup must be kept, got: " + keep);
            }
        }

        public boolean onATimer() {
            return !interval.isZero();
        }
    }
}
