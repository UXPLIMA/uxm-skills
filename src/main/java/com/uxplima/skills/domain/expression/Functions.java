package com.uxplima.skills.domain.expression;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class Functions {

    public record Function(String name, int minimumArguments, int maximumArguments, Body body) {}

    @FunctionalInterface
    public interface Body {
        double apply(List<Double> arguments);
    }

    private static final Map<String, Function> BY_NAME = build();

    private Functions() {}

    public static Optional<Function> named(String name) {
        return Optional.ofNullable(BY_NAME.get(name.toLowerCase(Locale.ROOT)));
    }

    public static List<String> names() {
        return List.copyOf(BY_NAME.keySet());
    }

    private static Map<String, Function> build() {
        Map<String, Function> functions = new LinkedHashMap<>();
        put(
                functions,
                "min",
                2,
                Integer.MAX_VALUE,
                arguments -> arguments.stream()
                        .mapToDouble(Double::doubleValue)
                        .min()
                        .orElseThrow());
        put(
                functions,
                "max",
                2,
                Integer.MAX_VALUE,
                arguments -> arguments.stream()
                        .mapToDouble(Double::doubleValue)
                        .max()
                        .orElseThrow());
        put(functions, "floor", 1, 1, arguments -> Math.floor(arguments.get(0)));
        put(functions, "ceil", 1, 1, arguments -> Math.ceil(arguments.get(0)));
        put(functions, "round", 1, 1, arguments -> (double) Math.round(arguments.get(0)));
        put(functions, "abs", 1, 1, arguments -> Math.abs(arguments.get(0)));
        put(functions, "sqrt", 1, 1, arguments -> Math.sqrt(arguments.get(0)));
        put(functions, "pow", 2, 2, arguments -> Math.pow(arguments.get(0), arguments.get(1)));
        put(functions, "ln", 1, 1, arguments -> Math.log(arguments.get(0)));
        put(functions, "log", 1, 1, arguments -> Math.log10(arguments.get(0)));
        put(functions, "exp", 1, 1, arguments -> Math.exp(arguments.get(0)));
        put(
                functions,
                "clamp",
                3,
                3,
                arguments -> Math.min(Math.max(arguments.get(0), arguments.get(1)), arguments.get(2)));
        return Map.copyOf(functions);
    }

    private static void put(Map<String, Function> into, String name, int minimum, int maximum, Body body) {
        into.put(name, new Function(name, minimum, maximum, body));
    }

    static boolean accepts(Function function, int count) {
        return count >= function.minimumArguments() && count <= function.maximumArguments();
    }

    static String arity(Function function) {
        if (function.maximumArguments() == Integer.MAX_VALUE) {
            return "at least " + function.minimumArguments();
        }
        if (function.minimumArguments() == function.maximumArguments()) {
            return String.valueOf(function.minimumArguments());
        }
        return function.minimumArguments() + " to " + function.maximumArguments();
    }

    static String listed() {
        String[] names = BY_NAME.keySet().toArray(new String[0]);
        Arrays.sort(names);
        return String.join(", ", names);
    }
}
