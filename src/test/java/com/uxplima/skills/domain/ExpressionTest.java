package com.uxplima.skills.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;

import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.expression.ExpressionException;
import org.junit.jupiter.api.Test;

class ExpressionTest {

    private static double at(String formula, int level) {
        return Expression.parse(formula).evaluateAtLevel(level);
    }

    @Test
    void theOperatorsFollowTheUsualPrecedence() {
        assertThat(at("2 + 3 * 4", 1)).isEqualTo(14.0);
        assertThat(at("(2 + 3) * 4", 1)).isEqualTo(20.0);
        assertThat(at("10 - 4 - 3", 1)).isEqualTo(3.0);
        assertThat(at("2 ^ 3 ^ 2", 1)).isEqualTo(512.0);
        assertThat(at("7 % 3", 1)).isEqualTo(1.0);
        assertThat(at("100 * level ^ 1.5", 4)).isEqualTo(800.0);
    }

    @Test
    void theFunctionsAnswerAsTheirNamesSay() {
        assertThat(at("max(1, level, 3)", 5)).isEqualTo(5.0);
        assertThat(at("min(4, 2)", 1)).isEqualTo(2.0);
        assertThat(at("floor(2.7) + ceil(2.1) + round(2.5)", 1)).isEqualTo(8.0);
        assertThat(at("sqrt(16) + abs(-3)", 1)).isEqualTo(7.0);
        assertThat(at("clamp(level * 10, 0, 25)", 9)).isEqualTo(25.0);
        assertThat(at("log(1000)", 1)).isCloseTo(3.0, within(1e-9));
    }

    @Test
    void aFormulaListsItsVariables() {
        Expression formula = Expression.parse("base * level + bonus");

        assertThat(formula.variables()).containsExactlyInAnyOrder("base", "level", "bonus");
        assertThat(formula.evaluate(Map.of("base", 2.0, "level", 3.0, "bonus", 1.0)))
                .isEqualTo(7.0);
    }

    @Test
    void aBrokenFormulaIsRefusedAtParse() {
        assertThatThrownBy(() -> Expression.parse("2 +")).isInstanceOf(ExpressionException.class);
        assertThatThrownBy(() -> Expression.parse("(2 + 3")).isInstanceOf(ExpressionException.class);
        assertThatThrownBy(() -> Expression.parse("nosuch(2)")).isInstanceOf(ExpressionException.class);
        assertThatThrownBy(() -> Expression.parse("sqrt(1, 2)")).isInstanceOf(ExpressionException.class);
    }

    @Test
    void anAnswerThatIsNotFiniteIsRefused() {
        assertThatThrownBy(() -> at("1 / (level - 1)", 1)).isInstanceOf(ExpressionException.class);
    }

    @Test
    void aCurveAddsEachLevelCost() {
        LevelCurve curve = LevelCurve.of(4, new LevelSeries.Literal(List.of(100.0, 200.0, 400.0)));

        assertThat(curve.totalFor(4)).isEqualTo(700);
        assertThat(curve.levelFor(299)).isEqualTo(2);
        assertThat(curve.levelFor(300)).isEqualTo(3);
        assertThat(curve.remainingToNext(350)).isEqualTo(350);
        assertThat(curve.fractionInto(700)).isEqualTo(1.0);
    }

    @Test
    void aLiteralListRepeatsItsLastValue() {
        LevelSeries series = new LevelSeries.Literal(List.of(10.0, 20.0));

        assertThat(series.valueAt(1)).isEqualTo(10.0);
        assertThat(series.valueAt(9)).isEqualTo(20.0);
    }

    @Test
    void aFormulaCurveNeedsAValueForEveryName() {
        assertThatThrownBy(() -> new LevelSeries.Formula(Expression.parse("base * level"), Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        LevelSeries series = new LevelSeries.Formula(Expression.parse("base * level"), Map.of("base", 50.0));
        assertThat(LevelCurve.of(3, series).totalFor(3)).isEqualTo(150);
    }
}
