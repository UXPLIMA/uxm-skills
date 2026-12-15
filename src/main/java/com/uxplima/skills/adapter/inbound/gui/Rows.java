package com.uxplima.skills.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.antifarm.Term;
import com.uxplima.skills.domain.source.XpSource;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class Rows {

    private Rows() {}

    public record SkillRow(int index, ViewProgress.SkillView view) {

        public SkillRow {
            Objects.requireNonNull(view, "view");
            if (index < 0) {
                throw new IllegalArgumentException("a row index starts at zero, got: " + index);
            }
        }
    }

    public record LevelRow(int level, long cost, String stats, String ability, boolean reached) {

        public LevelRow {
            Objects.requireNonNull(stats, "stats");
            Objects.requireNonNull(ability, "ability");
        }
    }

    public record SourceRow(XpSource source) {

        public SourceRow {
            Objects.requireNonNull(source, "source");
        }
    }

    public record TermRow(Term term, double factor) {

        public TermRow {
            Objects.requireNonNull(term, "term");
        }
    }

    public enum Sorter {
        EXPERIENCE,

        NAME,

        TYPE;

        public Sorter next() {
            return switch (this) {
                case EXPERIENCE -> NAME;
                case NAME -> TYPE;
                case TYPE -> EXPERIENCE;
            };
        }

        public com.uxplima.skills.application.message.Keys word() {
            return switch (this) {
                case EXPERIENCE -> com.uxplima.skills.application.message.Keys.MENU_SORTER_EXPERIENCE;
                case NAME -> com.uxplima.skills.application.message.Keys.MENU_SORTER_NAME;
                case TYPE -> com.uxplima.skills.application.message.Keys.MENU_SORTER_TYPE;
            };
        }
    }

    public sealed interface Page {

        Optional<Skill> about();

        record OfSkill(Skill skill) implements Page {

            public OfSkill {
                Objects.requireNonNull(skill, "skill");
            }

            @Override
            public Optional<Skill> about() {
                return Optional.of(skill);
            }
        }

        record Sources(Skill skill, List<SourceRow> rows, Sorter sorter) implements Page {

            public Sources {
                Objects.requireNonNull(skill, "skill");
                Objects.requireNonNull(sorter, "sorter");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }

            @Override
            public Optional<Skill> about() {
                return Optional.of(skill);
            }
        }

        record Top(Optional<Skill> about, Leaderboard.Board board, List<Leaderboard.Standing> rows) implements Page {

            public Top {
                Objects.requireNonNull(about, "about");
                Objects.requireNonNull(board, "board");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Rate(List<TermRow> rows, double total) implements Page {

            public Rate {
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }

            @Override
            public Optional<Skill> about() {
                return Optional.empty();
            }
        }

        record Stats() implements Page {

            @Override
            public Optional<Skill> about() {
                return Optional.empty();
            }
        }
    }

    public static Optional<SkillRow> skillRowOf(MenuContext context) {
        return entry(context, SkillRow.class);
    }

    public static Optional<LevelRow> levelRowOf(MenuContext context) {
        return entry(context, LevelRow.class);
    }

    public static Optional<SourceRow> sourceRowOf(MenuContext context) {
        return entry(context, SourceRow.class);
    }

    public static Optional<ViewProgress.AbilityView> abilityRowOf(MenuContext context) {
        return entry(context, ViewProgress.AbilityView.class);
    }

    public static Optional<ViewProgress.StatView> statRowOf(MenuContext context) {
        return entry(context, ViewProgress.StatView.class);
    }

    public static Optional<Leaderboard.Standing> standingOf(MenuContext context) {
        return entry(context, Leaderboard.Standing.class);
    }

    public static Optional<TermRow> termRowOf(MenuContext context) {
        return entry(context, TermRow.class);
    }

    public static Optional<Skill> skillOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        Optional<Skill> ofRow = skillRowOf(context).map(row -> row.view().skill());
        if (ofRow.isPresent()) {
            return ofRow;
        }
        return subject(context).flatMap(Page::about);
    }

    public static Optional<Page> subject(MenuContext context) {
        Objects.requireNonNull(context, "context");
        return context.subjectRaw().filter(Page.class::isInstance).map(Page.class::cast);
    }

    private static <T> Optional<T> entry(MenuContext context, Class<T> type) {
        Objects.requireNonNull(context, "context");
        return context.entry().filter(type::isInstance).map(type::cast);
    }
}
