package com.uxplima.skills.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.command.CommandSender;

import com.uxplima.skills.adapter.outbound.content.ContentEditor;
import com.uxplima.skills.adapter.outbound.content.MessageEditor;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class EditorAnswers {

    private static final String SEPARATOR = ", ";

    private final Messages messages;
    private final MessageEditor words;

    public EditorAnswers(Messages messages, MessageEditor words) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.words = Objects.requireNonNull(words, "words");
    }

    public void send(CommandSender to, ContentEditor.Result result) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(result, "result");
        switch (result) {
            case ContentEditor.Result.Written written ->
                messages.send(
                        to,
                        Keys.EDIT_WRITTEN,
                        Text.placeholder("file", written.folder() + "/" + written.file()),
                        Text.placeholder("key", written.key()),
                        Text.placeholder("text", written.value()));
            case ContentEditor.Result.Read seen ->
                messages.send(
                        to,
                        Keys.EDIT_SHOWN,
                        Text.placeholder("file", seen.folder() + "/" + seen.file()),
                        Text.placeholder("key", seen.key()),
                        Text.placeholder("text", seen.value()));
            case ContentEditor.Result.Listed listed ->
                messages.send(
                        to,
                        Keys.EDIT_FILES,
                        Text.placeholder("folder", listed.folder()),
                        Text.placeholder("files", String.join(SEPARATOR, listed.files())));
            case ContentEditor.Result.Keys keys ->
                messages.send(
                        to,
                        Keys.EDIT_FILES,
                        Text.placeholder("folder", keys.folder() + "/" + keys.file()),
                        Text.placeholder("files", joined(keys)));
            case ContentEditor.Result.NoFolder wrong ->
                messages.send(
                        to,
                        Keys.EDIT_NO_FOLDER,
                        Text.placeholder("folder", wrong.folder()),
                        Text.placeholder("folders", String.join(SEPARATOR, ContentEditor.folders())));
            case ContentEditor.Result.NoFile gone ->
                messages.send(to, Keys.EDIT_NO_FILE, Text.placeholder("file", gone.folder() + "/" + gone.file()));
            case ContentEditor.Result.NoKey unknown ->
                messages.send(
                        to,
                        Keys.EDIT_NO_KEY,
                        Text.placeholder("key", unknown.key()),
                        Text.placeholder("file", unknown.folder() + "/" + unknown.file()));
            case ContentEditor.Result.Created made ->
                messages.send(to, Keys.EDIT_CREATED, Text.placeholder("file", made.folder() + "/" + made.file()));
            case ContentEditor.Result.Deleted gone ->
                messages.send(to, Keys.EDIT_DELETED, Text.placeholder("file", gone.folder() + "/" + gone.file()));
            case ContentEditor.Result.Exists already ->
                messages.send(to, Keys.EDIT_EXISTS, Text.placeholder("file", already.folder() + "/" + already.file()));
            case ContentEditor.Result.BadName refused ->
                messages.send(to, Keys.EDIT_BAD_NAME, Text.placeholder("file", refused.file()));
            case ContentEditor.Result.NoTemplate none ->
                messages.send(to, Keys.EDIT_NO_TEMPLATE, Text.placeholder("folder", none.folder()));
            case ContentEditor.Result.Failed failed ->
                messages.send(
                        to,
                        Keys.EDIT_FAILED,
                        Text.placeholder("file", failed.folder() + "/" + failed.file()),
                        Text.placeholder("reason", failed.reason()));
        }
    }

    public void send(CommandSender to, MessageEditor.Result result, String language) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(language, "language");
        switch (result) {
            case MessageEditor.Result.Read seen ->
                messages.send(
                        to,
                        Keys.EDIT_MESSAGE_READ,
                        Text.placeholder("key", seen.key()),
                        Text.placeholder("text", seen.text()));
            case MessageEditor.Result.Written written ->
                messages.send(
                        to,
                        Keys.EDIT_MESSAGE_WRITTEN,
                        Text.placeholder("key", written.key()),
                        Text.placeholder(
                                "file",
                                words.overrideFile(language).getFileName().toString()));
            case MessageEditor.Result.NoKey unknown ->
                messages.send(to, Keys.EDIT_MESSAGE_NO_KEY, Text.placeholder("key", unknown.key()));
            case MessageEditor.Result.NotRead first ->
                messages.send(to, Keys.EDIT_MESSAGE_NOT_READ, Text.placeholder("key", first.key()));
            case MessageEditor.Result.ChangedUnderneath moved ->
                messages.send(to, Keys.EDIT_MESSAGE_CHANGED, Text.placeholder("key", moved.key()));
            case MessageEditor.Result.UnknownTokens wrong ->
                messages.send(
                        to,
                        Keys.EDIT_MESSAGE_TOKENS,
                        Text.placeholder("tokens", String.join(SEPARATOR, wrong.unknown())),
                        Text.placeholder("allowed", String.join(SEPARATOR, wrong.allowed())));
            case MessageEditor.Result.Failed failed ->
                messages.send(
                        to,
                        Keys.EDIT_FAILED,
                        Text.placeholder("file", failed.key()),
                        Text.placeholder("reason", failed.reason()));
        }
    }

    private static String joined(ContentEditor.Result.Keys keys) {
        StringBuilder written = new StringBuilder();
        for (ContentEditor.Entry entry : keys.entries()) {
            if (written.length() > 0) {
                written.append(SEPARATOR);
            }
            written.append(entry.key());
        }
        return written.toString();
    }
}
