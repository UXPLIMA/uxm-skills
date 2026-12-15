package com.uxplima.skills.domain.expression;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

final class Parser {

    private final String source;
    private final Set<String> variables;
    private int at;

    Parser(String source, Set<String> variables) {
        this.source = source;
        this.variables = variables;
    }

    Expression.Node parseWhole() {
        Expression.Node node = readSum();
        skipSpace();
        if (at < source.length()) {
            throw fail("this is left over after the formula ends");
        }
        return node;
    }

    private Expression.Node readSum() {
        Expression.Node left = readProduct();
        while (true) {
            skipSpace();
            if (take('+')) {
                Expression.Node right = readProduct();
                left = binary(left, right, Double::sum);
            } else if (take('-')) {
                Expression.Node right = readProduct();
                left = binary(left, right, (a, b) -> a - b);
            } else {
                return left;
            }
        }
    }

    private Expression.Node readProduct() {
        Expression.Node left = readUnary();
        while (true) {
            skipSpace();
            int operator = at;
            if (take('*')) {
                Expression.Node right = readUnary();
                left = binary(left, right, (a, b) -> a * b);
            } else if (take('/')) {
                Expression.Node right = readUnary();
                left = divide(left, right, operator);
            } else if (take('%')) {
                Expression.Node right = readUnary();
                left = remainder(left, right, operator);
            } else {
                return left;
            }
        }
    }

    private Expression.Node readUnary() {
        skipSpace();
        if (take('-')) {
            Expression.Node inner = readUnary();
            return (values, text) -> -inner.value(values, text);
        }
        if (take('+')) {
            return readUnary();
        }
        return readPower();
    }

    private Expression.Node readPower() {
        Expression.Node base = readAtom();
        skipSpace();
        if (!take('^')) {
            return base;
        }
        Expression.Node exponent = readUnary();
        return (values, text) -> Math.pow(base.value(values, text), exponent.value(values, text));
    }

    private Expression.Node readAtom() {
        skipSpace();
        if (at >= source.length()) {
            throw fail("the formula stops where a number or a name was expected");
        }
        char here = source.charAt(at);
        if (here == '(') {
            at++;
            Expression.Node inner = readSum();
            skipSpace();
            if (!take(')')) {
                throw fail("this bracket is never closed");
            }
            return inner;
        }
        if (Character.isDigit(here) || here == '.') {
            return readNumber();
        }
        if (Character.isLetter(here) || here == '_') {
            return readNameOrCall();
        }
        throw fail("this character belongs to no number, name or operator");
    }

    private Expression.Node readNumber() {
        int start = at;
        while (at < source.length() && (Character.isDigit(source.charAt(at)) || source.charAt(at) == '.')) {
            at++;
        }
        String text = source.substring(start, at);
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException notANumber) {
            throw new ExpressionException(text + " is not a number", source, start);
        }
        return (values, ignored) -> value;
    }

    private Expression.Node readNameOrCall() {
        int start = at;
        while (at < source.length() && (Character.isLetterOrDigit(source.charAt(at)) || source.charAt(at) == '_')) {
            at++;
        }
        String name = source.substring(start, at);
        skipSpace();
        if (take('(')) {
            return readCall(name, start);
        }
        variables.add(name);
        return (values, text) -> {
            Double value = values.get(name);
            if (value == null) {
                throw new ExpressionException("the variable " + name + " has no value here", text, start);
            }
            return value;
        };
    }

    private Expression.Node readCall(String name, int start) {
        Optional<Functions.Function> found = Functions.named(name);
        if (found.isEmpty()) {
            throw new ExpressionException(
                    name + " is not a function; the formula may call " + Functions.listed(), source, start);
        }
        Functions.Function function = found.get();
        List<Expression.Node> arguments = readArguments();
        if (!Functions.accepts(function, arguments.size())) {
            throw new ExpressionException(
                    name.toLowerCase(Locale.ROOT) + " takes " + Functions.arity(function) + " arguments, not "
                            + arguments.size(),
                    source,
                    start);
        }
        List<Expression.Node> fixed = List.copyOf(arguments);
        return (values, text) -> {
            List<Double> worked = new ArrayList<>(fixed.size());
            for (Expression.Node argument : fixed) {
                worked.add(argument.value(values, text));
            }
            return function.body().apply(worked);
        };
    }

    private List<Expression.Node> readArguments() {
        List<Expression.Node> arguments = new ArrayList<>();
        skipSpace();
        if (take(')')) {
            return arguments;
        }
        do {
            arguments.add(readSum());
            skipSpace();
        } while (take(','));
        if (!take(')')) {
            throw fail("this call is never closed");
        }
        return arguments;
    }

    private Expression.Node divide(Expression.Node left, Expression.Node right, int operator) {
        return (values, text) -> {
            double divisor = right.value(values, text);
            if (divisor == 0.0d) {
                throw new ExpressionException("this divides by zero", text, operator);
            }
            return left.value(values, text) / divisor;
        };
    }

    private Expression.Node remainder(Expression.Node left, Expression.Node right, int operator) {
        return (values, text) -> {
            double divisor = right.value(values, text);
            if (divisor == 0.0d) {
                throw new ExpressionException("this takes a remainder by zero", text, operator);
            }
            return left.value(values, text) % divisor;
        };
    }

    private static Expression.Node binary(Expression.Node left, Expression.Node right, Combine combine) {
        return (values, text) -> combine.of(left.value(values, text), right.value(values, text));
    }

    @FunctionalInterface
    private interface Combine {
        double of(double left, double right);
    }

    private boolean take(char wanted) {
        if (at < source.length() && source.charAt(at) == wanted) {
            at++;
            return true;
        }
        return false;
    }

    private void skipSpace() {
        while (at < source.length() && Character.isWhitespace(source.charAt(at))) {
            at++;
        }
    }

    private ExpressionException fail(String reason) {
        return new ExpressionException(reason, source, Math.min(at, source.length()));
    }
}
