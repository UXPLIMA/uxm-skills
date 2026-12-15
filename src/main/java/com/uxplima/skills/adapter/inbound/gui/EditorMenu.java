package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.skills.adapter.inbound.command.EditorAnswers;
import com.uxplima.skills.adapter.outbound.content.ContentEditor;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class EditorMenu {

    public static final String MENU = "editor";

    public static final String FILES = "editor-files";

    public static final String KEYS = "editor-keys";

    public static final int ROWS = 6;

    private static final String INPUT_KEY = "editor.value";

    private static final String ICON_PREFIX = "icon-";
    private static final String DEFAULT_ICON = "BOOK";

    private final Windows windows;
    private final ContentEditor content;
    private final EditorAnswers answers;
    private final MessageMenu words;
    private final CatalogTextPrompt prompt;
    private final Scheduler scheduler;

    public EditorMenu(
            MenuBindings bindings,
            Windows windows,
            ContentEditor content,
            EditorAnswers answers,
            MessageMenu words,
            CatalogTextPrompt prompt,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.content = Objects.requireNonNull(content, "content");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.words = Objects.requireNonNull(words, "words");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:editor-folders", EditorMenu::folderRows);
        bindings.list("skills:editor-files", EditorMenu::fileRows);
        bindings.list("skills:editor-keys", EditorMenu::keyRows);
        bindings.action("skills:editor-folder", this::openClickedFolder);
        bindings.action("skills:editor-file", this::openClickedFile);
        bindings.action("skills:editor-value", this::askForAValue);
        bindings.action("skills:editor-back-folders", context -> open(context.player()));
        bindings.action("skills:editor-back-files", this::backToFiles);
        bindings.action("skills:editor-words", context -> openWords(context.player()));
        bindings.condition(
                "skills:editor-empty", (context, arguments) -> rowsOf(context).isEmpty());
        registerValues(bindings);
    }

    public void open(Player operator) {
        Objects.requireNonNull(operator, "operator");
        scheduler.async(() -> {
            List<EditorRows.FolderRow> rows = new ArrayList<>();
            for (String folder : ContentEditor.folders()) {
                rows.add(new EditorRows.FolderRow(folder, filesIn(folder).size()));
            }
            scheduler.entity(operator, () -> windows.open(operator, MENU, new EditorRows.Page.Folders(rows)));
        });
    }

    public void openWords(Player operator) {
        words.open(operator);
    }

    public void openFolder(Player operator, String folder) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(folder, "folder");
        scheduler.async(() -> {
            List<EditorRows.FileRow> rows = new ArrayList<>();
            for (String file : filesIn(folder)) {
                rows.add(new EditorRows.FileRow(
                        folder, file, entriesIn(folder, file).size()));
            }
            scheduler.entity(operator, () -> windows.open(operator, FILES, new EditorRows.Page.Files(folder, rows)));
        });
    }

    public void openFile(Player operator, String folder, String file) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(file, "file");
        scheduler.async(() -> {
            List<EditorRows.KeyRow> rows = new ArrayList<>();
            for (ContentEditor.Entry entry : entriesIn(folder, file)) {
                rows.add(new EditorRows.KeyRow(folder, file, entry.key(), entry.value()));
            }
            scheduler.entity(
                    operator, () -> windows.open(operator, KEYS, new EditorRows.Page.Keys(folder, file, rows)));
        });
    }

    private List<String> filesIn(String folder) {
        return content.list(folder) instanceof ContentEditor.Result.Listed listed ? listed.files() : List.of();
    }

    private List<ContentEditor.Entry> entriesIn(String folder, String file) {
        return content.keys(folder, file) instanceof ContentEditor.Result.Keys keys ? keys.entries() : List.of();
    }

    private void openClickedFolder(MenuActionContext context) {
        EditorRows.row(context.context(), EditorRows.FolderRow.class)
                .ifPresent(row -> openFolder(context.player(), row.folder()));
    }

    private void openClickedFile(MenuActionContext context) {
        EditorRows.row(context.context(), EditorRows.FileRow.class)
                .ifPresent(row -> openFile(context.player(), row.folder(), row.file()));
    }

    private void backToFiles(MenuActionContext context) {
        EditorRows.page(context.context())
                .filter(EditorRows.Page.Keys.class::isInstance)
                .map(EditorRows.Page.Keys.class::cast)
                .ifPresent(page -> openFolder(context.player(), page.folder()));
    }

    private void askForAValue(MenuActionContext context) {
        Optional<EditorRows.KeyRow> clicked = EditorRows.row(context.context(), EditorRows.KeyRow.class);
        if (clicked.isEmpty()) {
            return;
        }
        EditorRows.KeyRow row = clicked.get();
        Player operator = context.player();
        prompt.prompt(
                operator,
                InputRequest.withInitial(INPUT_KEY, Keys.EDIT_PROMPT_VALUE.path(), row.value()),
                written -> write(operator, row, written),
                () -> openFile(operator, row.folder(), row.file()));
    }

    private void write(Player operator, EditorRows.KeyRow row, String written) {
        scheduler.async(() -> {
            ContentEditor.Result result = content.set(row.folder(), row.file(), row.key(), written);
            scheduler.entity(operator, () -> {
                answers.send(operator, result);
                openFile(operator, row.folder(), row.file());
            });
        });
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder("editor_folder", EditorMenu::folderName);
        bindings.placeholder("editor_folder_icon", EditorMenu::folderIcon);
        bindings.placeholder(
                "editor_folder_files",
                context -> EditorRows.row(context, EditorRows.FolderRow.class)
                        .map(row -> String.valueOf(row.files()))
                        .orElse(""));
        bindings.placeholder(
                "editor_file",
                context -> EditorRows.row(context, EditorRows.FileRow.class)
                        .map(EditorRows.FileRow::file)
                        .orElseGet(() -> EditorRows.page(context)
                                .filter(EditorRows.Page.Keys.class::isInstance)
                                .map(EditorRows.Page.Keys.class::cast)
                                .map(EditorRows.Page.Keys::file)
                                .orElse("")));
        bindings.placeholder(
                "editor_file_keys",
                context -> EditorRows.row(context, EditorRows.FileRow.class)
                        .map(row -> String.valueOf(row.keys()))
                        .orElse(""));
        bindings.placeholder(
                "editor_key",
                context -> EditorRows.row(context, EditorRows.KeyRow.class)
                        .map(EditorRows.KeyRow::key)
                        .orElse(""));
        bindings.placeholder(
                "editor_value",
                context -> EditorRows.row(context, EditorRows.KeyRow.class)
                        .map(EditorRows.KeyRow::value)
                        .orElse(""));
    }

    private static String folderName(MenuContext context) {
        Optional<EditorRows.FolderRow> row = EditorRows.row(context, EditorRows.FolderRow.class);
        if (row.isPresent()) {
            return row.get().folder();
        }
        return EditorRows.page(context)
                .map(page -> switch (page) {
                    case EditorRows.Page.Files files -> files.folder();
                    case EditorRows.Page.Keys keys -> keys.folder();
                    default -> "";
                })
                .orElse("");
    }

    private static String folderIcon(MenuContext context) {
        return EditorRows.row(context, EditorRows.FolderRow.class)
                .map(row -> context.localPlaceholders().getOrDefault(ICON_PREFIX + row.folder(), DEFAULT_ICON))
                .orElse(DEFAULT_ICON);
    }

    private static List<EditorRows.FolderRow> folderRows(MenuContext context) {
        return EditorRows.page(context)
                .filter(EditorRows.Page.Folders.class::isInstance)
                .map(EditorRows.Page.Folders.class::cast)
                .map(EditorRows.Page.Folders::rows)
                .orElse(List.of());
    }

    private static List<EditorRows.FileRow> fileRows(MenuContext context) {
        return EditorRows.page(context)
                .filter(EditorRows.Page.Files.class::isInstance)
                .map(EditorRows.Page.Files.class::cast)
                .map(EditorRows.Page.Files::rows)
                .orElse(List.of());
    }

    private static List<EditorRows.KeyRow> keyRows(MenuContext context) {
        return EditorRows.page(context)
                .filter(EditorRows.Page.Keys.class::isInstance)
                .map(EditorRows.Page.Keys.class::cast)
                .map(EditorRows.Page.Keys::rows)
                .orElse(List.of());
    }

    private static List<?> rowsOf(MenuContext context) {
        return EditorRows.page(context)
                .map(page -> switch (page) {
                    case EditorRows.Page.Folders folders -> folders.rows();
                    case EditorRows.Page.Files files -> files.rows();
                    case EditorRows.Page.Keys keys -> keys.rows();
                    case EditorRows.Page.Languages languages -> languages.rows();
                    case EditorRows.Page.Lines lines -> lines.rows();
                })
                .orElse(List.of());
    }
}
