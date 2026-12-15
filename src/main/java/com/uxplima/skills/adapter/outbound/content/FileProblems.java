package com.uxplima.skills.adapter.outbound.content;

import java.util.List;
import java.util.Objects;

final class FileProblems extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> problems;

    FileProblems(List<String> problems) {
        super(String.join("; ", problems));
        this.problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
    }

    List<String> problems() {
        return problems;
    }
}
