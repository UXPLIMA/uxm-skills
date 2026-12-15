package com.uxplima.skills.domain;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.expression.Variables;

public sealed interface LevelSeries {

    double valueAt(int level);

    String written();

    record Formula(Expression formula, Map<String, Double> constants) implements LevelSeries {

        public Formula {
            Objects.requireNonNull(formula, "formula");
            Objects.requireNonNull(constants, "constants");
            constants = Map.copyOf(constants);
            for (String variable : formula.variables()) {
                if (!Variables.LEVEL.equals(variable) && !constants.containsKey(variable)) {
                    throw new IllegalArgumentException("the formula \"" + formula.source() + "\" names " + variable
                            + ", and no value beside it declares one");
                }
            }
        }

        @Override
        public double valueAt(int level) {
            Map<String, Double> values = new HashMap<>(constants);
            values.put(Variables.LEVEL, (double) level);
            return formula.evaluate(values);
        }

        @Override
        public String written() {
            return formula.source();
        }
    }

    record Literal(List<Double> values) implements LevelSeries {

        public Literal {
            Objects.requireNonNull(values, "values");
            if (values.isEmpty()) {
                throw new IllegalArgumentException("a list of values must hold at least one number");
            }
            values = List.copyOf(values);
        }

        @Override
        public double valueAt(int level) {
            if (level < 1) {
                throw new IllegalArgumentException("a level starts at 1, got: " + level);
            }
            int index = Math.min(level, values.size()) - 1;
            return values.get(index);
        }

        @Override
        public String written() {
            StringBuilder text = new StringBuilder("[");
            for (int index = 0; index < values.size(); index++) {
                if (index > 0) {
                    text.append(", ");
                }
                text.append(Numbers.plain(values.get(index)));
            }
            return text.append(']').toString();
        }
    }

    static LevelSeries of(String formula) {
        return new Formula(Expression.parse(formula), Map.of());
    }

    static LevelSeries of(String formula, Map<String, Double> constants) {
        return new Formula(Expression.parse(formula), new LinkedHashMap<>(constants));
    }

    static LevelSeries flat(double value) {
        return new Literal(List.of(value));
    }
}
