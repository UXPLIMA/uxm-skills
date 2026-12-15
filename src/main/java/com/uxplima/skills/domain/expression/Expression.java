package com.uxplima.skills.domain.expression;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Expression {

    private final Node root;
    private final String source;
    private final Set<String> variables;

    private Expression(Node root, String source, Set<String> variables) {
        this.root = root;
        this.source = source;
        this.variables = variables;
    }

    public static Expression parse(String source) {
        Objects.requireNonNull(source, "source");
        if (source.isBlank()) {
            throw new ExpressionException("a formula must not be blank", source, 0);
        }
        Set<String> variables = new LinkedHashSet<>();
        Node root = new Parser(source, variables).parseWhole();
        return new Expression(root, source, Collections.unmodifiableSet(variables));
    }

    public String source() {
        return source;
    }

    public Set<String> variables() {
        return variables;
    }

    public double evaluate(Map<String, Double> values) {
        Objects.requireNonNull(values, "values");
        double answer = root.value(values, source);
        if (!Double.isFinite(answer)) {
            throw new ExpressionException("the formula has no finite answer for these values", source, 0);
        }
        return answer;
    }

    public double evaluateAtLevel(int level) {
        return evaluate(Map.of(Variables.LEVEL, (double) level));
    }

    @Override
    public String toString() {
        return source;
    }

    interface Node {
        double value(Map<String, Double> values, String source);
    }
}
