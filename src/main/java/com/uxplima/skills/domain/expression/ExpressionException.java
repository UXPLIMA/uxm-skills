package com.uxplima.skills.domain.expression;

import java.util.Objects;

public final class ExpressionException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final String expression;
    private final int position;

    public ExpressionException(String reason, String expression, int position) {
        super(Objects.requireNonNull(reason, "reason") + ", in \"" + expression + "\" at character " + position);
        this.expression = expression;
        this.position = position;
    }

    public String expression() {
        return expression;
    }

    public int position() {
        return position;
    }
}
