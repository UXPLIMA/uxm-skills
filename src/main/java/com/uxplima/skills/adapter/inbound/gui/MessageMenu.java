package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.skills.adapter.inbound.command.EditorAnswers;
import com.uxplima.skills.adapter.outbound.content.MessageEditor;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class MessageMenu {

    public static final String MENU = "editor-languages";

    public static final String LINES = "editor-lines";

    public static final int ROWS = 6;

    private static final String INPUT_KEY = "editor.message";

    private final Windows windows;
    private final MessageEditor words;
    private final EditorAnswers answers;
    private final CatalogTextPrompt prompt;
    private final Scheduler scheduler;

    public MessageMenu(
            MenuBindings bindings,
            Windows windows,
            MessageEditor words,
            EditorAnswers answers,
            CatalogTextPrompt prompt,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.words = Objects.requireNonNull(words, "words");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:editor-languages", MessageMenu::languageRows);
        bindings.list("skills:editor-lines", MessageMenu::lineRows);
        bindings.action("skills:editor-language", this::openClickedLanguage);
        bindings.action("skills:editor-reword", this::askForALine);
        bindings.action("skills:editor-back-languages", context -> open(context.player()));
        registerValues(bindings);
    }

    public void open(Player operator) {
        Objects.requireNonNull(operator, "operator");
        scheduler.async(() -> {
            List<EditorRows.LanguageRow> rows = new ArrayList<>();
            for (String language : words.languages()) {
                rows.add(new EditorRows.LanguageRow(language, words.count(language)));
            }
            scheduler.entity(operator, () -> windows.open(operator, MENU, new EditorRows.Page.Languages(rows)));
        });
    }

    public void openLanguage(Player operator, String language) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(language, "language");
        scheduler.async(() -> {
            List<EditorRows.LineRow> rows = new ArrayList<>();
            for (MessageEditor.Line line : words.readAll(operator.getUniqueId(), language)) {
                rows.add(new EditorRows.LineRow(language, line.key(), line.text()));
            }
            scheduler.entity(operator, () -> windows.open(operator, LINES, new EditorRows.Page.Lines(language, rows)));
        });
    }

    public void forget(java.util.UUID operator) {
        words.forget(operator);
    }

    private void openClickedLanguage(MenuActionContext context) {
        EditorRows.row(context.context(), EditorRows.LanguageRow.class)
                .ifPresent(row -> openLanguage(context.player(), row.language()));
    }

    private void askForALine(MenuActionContext context) {
        Optional<EditorRows.LineRow> clicked = EditorRows.row(context.context(), EditorRows.LineRow.class);
        if (clicked.isEmpty()) {
            return;
        }
        EditorRows.LineRow row = clicked.get();
        Player operator = context.player();
        prompt.prompt(
                operator,
                InputRequest.withInitial(INPUT_KEY, Keys.EDIT_PROMPT_LINE.path(), row.text()),
                written -> write(operator, row, written),
                () -> openLanguage(operator, row.language()));
    }

    private void write(Player operator, EditorRows.LineRow row, String written) {
        scheduler.async(() -> {
            MessageEditor.Result result = words.write(operator.getUniqueId(), row.language(), row.key(), written);
            scheduler.entity(operator, () -> {
                answers.send(operator, result, row.language());
                openLanguage(operator, row.language());
            });
        });
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder("editor_language", MessageMenu::languageName);
        bindings.placeholder(
                "editor_language_lines",
                context -> EditorRows.row(context, EditorRows.LanguageRow.class)
                        .map(row -> String.valueOf(row.lines()))
                        .orElse(""));
        bindings.placeholder(
                "editor_line_key",
                context -> EditorRows.row(context, EditorRows.LineRow.class)
                        .map(EditorRows.LineRow::key)
                        .orElse(""));
        bindings.placeholder(
                "editor_line",
                context -> EditorRows.row(context, EditorRows.LineRow.class)
                        .map(EditorRows.LineRow::text)
                        .orElse(""));
    }

    private static String languageName(MenuContext context) {
        Optional<EditorRows.LanguageRow> row = EditorRows.row(context, EditorRows.LanguageRow.class);
        if (row.isPresent()) {
            return row.get().language();
        }
        return EditorRows.page(context)
                .filter(EditorRows.Page.Lines.class::isInstance)
                .map(EditorRows.Page.Lines.class::cast)
                .map(EditorRows.Page.Lines::language)
                .orElse("");
    }

    private static List<EditorRows.LanguageRow> languageRows(MenuContext context) {
        return EditorRows.page(context)
                .filter(EditorRows.Page.Languages.class::isInstance)
                .map(EditorRows.Page.Languages.class::cast)
                .map(EditorRows.Page.Languages::rows)
                .orElse(List.of());
    }

    private static List<EditorRows.LineRow> lineRows(MenuContext context) {
        return EditorRows.page(context)
                .filter(EditorRows.Page.Lines.class::isInstance)
                .map(EditorRows.Page.Lines.class::cast)
                .map(EditorRows.Page.Lines::rows)
                .orElse(List.of());
    }
}
