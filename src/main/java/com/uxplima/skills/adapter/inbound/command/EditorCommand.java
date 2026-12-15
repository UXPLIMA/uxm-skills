package com.uxplima.skills.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.adapter.outbound.content.ContentEditor;
import com.uxplima.skills.adapter.outbound.content.MessageEditor;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;

@FromConfig(value = EditorCommand.KEY, fallbackName = "skillsedit", description = "Edit content and words")
@Permission("uxmskills.admin.edit")
public final class EditorCommand {

    public static final String KEY = "skillsedit";

    private final ContentEditor content;
    private final MessageEditor words;
    private final EditorAnswers answers;
    private final EditorWindows windows;

    public EditorCommand(ContentEditor content, MessageEditor words, EditorAnswers answers, EditorWindows windows) {
        this.content = Objects.requireNonNull(content, "content");
        this.words = Objects.requireNonNull(words, "words");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.windows = Objects.requireNonNull(windows, "windows");
    }

    @FromConfig(value = "open", fallbackName = "open", description = "Open the editor window")
    @PlayerOnly
    public void open(Sender sender) {
        sender.player().ifPresent(windows::open);
    }

    @FromConfig(value = "files", fallbackName = "files", description = "List the files a folder holds")
    public void files(Sender sender, @Arg("folder") String folder) {
        answers.send(sender.bukkit(), content.list(folder.toLowerCase(Locale.ROOT)));
    }

    @FromConfig(value = "new", fallbackName = "new", description = "Make a new file from the template")
    public void create(Sender sender, @Arg("folder") String folder, @Arg("file") String file) {
        answers.send(sender.bukkit(), content.create(folder.toLowerCase(Locale.ROOT), file.toLowerCase(Locale.ROOT)));
    }

    @FromConfig(value = "delete", fallbackName = "delete", description = "Take one file away")
    public void delete(Sender sender, @Arg("folder") String folder, @Arg("file") String file) {
        answers.send(sender.bukkit(), content.delete(folder.toLowerCase(Locale.ROOT), file.toLowerCase(Locale.ROOT)));
    }

    @FromConfig(value = "keys", fallbackName = "keys", description = "List the keys a file holds")
    public void keys(Sender sender, @Arg("folder") String folder, @Arg("file") String file) {
        answers.send(sender.bukkit(), content.keys(folder.toLowerCase(Locale.ROOT), file));
    }

    @FromConfig(value = "show", fallbackName = "show", description = "Show one key of one file")
    public void show(Sender sender, @Arg("folder") String folder, @Arg("file") String file, @Arg("key") String key) {
        answers.send(sender.bukkit(), content.show(folder.toLowerCase(Locale.ROOT), file, key));
    }

    @FromConfig(value = "set", fallbackName = "set", description = "Change one key of one file")
    public void set(
            Sender sender,
            @Arg("folder") String folder,
            @Arg("file") String file,
            @Arg("key") String key,
            @Arg(value = "value", greedy = true) String value) {
        answers.send(sender.bukkit(), content.set(folder.toLowerCase(Locale.ROOT), file, key, value));
    }

    @FromConfig(value = "read", fallbackName = "read", description = "Read a line before rewriting it")
    @PlayerOnly
    public void read(
            Sender sender,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language,
            @Arg("key") String key) {
        sender.player()
                .ifPresent(operator ->
                        answers.send(sender.bukkit(), words.read(operator.getUniqueId(), language, key), language));
    }

    @FromConfig(value = "write", fallbackName = "write", description = "Rewrite a line that was read first")
    @PlayerOnly
    public void write(
            Sender sender,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language,
            @Arg("key") String key,
            @Arg(value = "text", greedy = true) String text) {
        sender.player().ifPresent(operator -> {
            UUID id = operator.getUniqueId();
            answers.send(sender.bukkit(), words.write(id, language, key, text), language);
        });
    }
}
