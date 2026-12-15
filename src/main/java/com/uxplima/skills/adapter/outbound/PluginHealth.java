package com.uxplima.skills.adapter.outbound;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(where.get())
                        : HealthResult.fail(
                                "the storage did not answer: nobody earns, and nobody's levels can be read"));
    }

    public static HealthCheck skills(IntSupplier enabled) {
        return check("skills", () -> {
            int found = enabled.getAsInt();
            return found == 0
                    ? HealthResult.fail("no skill is switched on: nothing on this server earns anything")
                    : HealthResult.ok(found + " skills switched on");
        });
    }

    public static HealthCheck currencies(Supplier<List<String>> answering, Supplier<List<String>> absent) {
        return check("currencies", () -> {
            List<String> found = answering.get();
            List<String> missing = absent.get();
            String notHere = missing.isEmpty() ? "" : "; not on this server: " + String.join(", ", missing);
            return found.isEmpty()
                    ? HealthResult.warn("no economy answered: a reward that pays money pays nothing" + notHere)
                    : HealthResult.ok(String.join(", ", found) + notHere);
        });
    }

    public static HealthCheck placeholders(BooleanSupplier registered) {
        return check(
                "placeholders",
                () -> registered.getAsBoolean()
                        ? HealthResult.ok("the expansion is registered")
                        : HealthResult.warn(
                                "no expansion is registered: PlaceholderAPI is not installed, or it loaded after us"));
    }

    public static HealthCheck claims(BooleanSupplier installed) {
        return check(
                "claims",
                () -> installed.getAsBoolean()
                        ? HealthResult.ok("a claim plugin answered")
                        : HealthResult.ok("no claim plugin is installed, so the land rates do nothing"));
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail("no window was read: nothing this plugin draws can open")
                    : HealthResult.ok(count + " read");
        });
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
