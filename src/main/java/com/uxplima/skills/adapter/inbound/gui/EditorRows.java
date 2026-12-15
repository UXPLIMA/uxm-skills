package com.uxplima.skills.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class EditorRows {

    private EditorRows() {}

    public record FolderRow(String folder, int files) {

        public FolderRow {
            Objects.requireNonNull(folder, "folder");
        }
    }

    public record FileRow(String folder, String file, int keys) {

        public FileRow {
            Objects.requireNonNull(folder, "folder");
            Objects.requireNonNull(file, "file");
        }
    }

    public record KeyRow(String folder, String file, String key, String value) {

        public KeyRow {
            Objects.requireNonNull(folder, "folder");
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }
    }

    public record LanguageRow(String language, int lines) {

        public LanguageRow {
            Objects.requireNonNull(language, "language");
        }
    }

    public record LineRow(String language, String key, String text) {

        public LineRow {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(text, "text");
        }
    }

    public sealed interface Page {

        record Folders(List<FolderRow> rows) implements Page {

            public Folders {
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Files(String folder, List<FileRow> rows) implements Page {

            public Files {
                Objects.requireNonNull(folder, "folder");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Keys(String folder, String file, List<KeyRow> rows) implements Page {

            public Keys {
                Objects.requireNonNull(folder, "folder");
                Objects.requireNonNull(file, "file");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Languages(List<LanguageRow> rows) implements Page {

            public Languages {
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Lines(String language, List<LineRow> rows) implements Page {

            public Lines {
                Objects.requireNonNull(language, "language");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }
    }

    public static Optional<Page> page(MenuContext context) {
        Objects.requireNonNull(context, "context");
        return context.subjectRaw().filter(Page.class::isInstance).map(Page.class::cast);
    }

    public static <T> Optional<T> row(MenuContext context, Class<T> type) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(type, "type");
        return context.entry().filter(type::isInstance).map(type::cast);
    }
}
