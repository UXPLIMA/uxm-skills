package com.uxplima.skills.adapter.outbound.economy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionParser;
import com.uxplima.uxmlib.condition.action.ActionType;
import com.uxplima.uxmlib.condition.action.ParsedAction;
import org.jspecify.annotations.Nullable;

public final class SkillsWallet implements Wallet, CurrencyCheck {

    private static final char SEPARATOR = ':';

    private volatile Map<String, CurrencyBackend> backends;

    public SkillsWallet(Collection<CurrencyBackend> backends) {
        this.backends = named(backends);
    }

    public void use(Collection<CurrencyBackend> rebuilt) {
        this.backends = named(rebuilt);
    }

    public List<String> names() {
        return List.copyOf(backends.keySet());
    }

    public List<String> answering() {
        return present(true);
    }

    public List<String> absent() {
        return present(false);
    }

    private List<String> present(boolean wanted) {
        List<String> found = new ArrayList<>();
        for (CurrencyBackend backend : backends.values()) {
            if (backend.isPresent() == wanted) {
                found.add(backend.id());
            }
        }
        return List.copyOf(found);
    }

    private static Map<String, CurrencyBackend> named(Collection<CurrencyBackend> backends) {
        Objects.requireNonNull(backends, "backends");
        Map<String, CurrencyBackend> byName = new LinkedHashMap<>();
        for (CurrencyBackend backend : backends) {
            if (byName.put(backend.id(), backend) != null) {
                throw new IllegalArgumentException("two currency backends are called " + backend.id());
            }
        }
        return Collections.unmodifiableMap(byName);
    }

    @Override
    public double balance(@Nullable Player player, String currency) {
        Objects.requireNonNull(currency, "currency");
        Named named = Named.of(currency);
        Optional<CurrencyBackend> backend = route(named);
        return backend.isEmpty() ? 0 : backend.get().wallet().balance(player, named.currency());
    }

    @Override
    public boolean withdraw(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Named named = Named.of(currency);
        Optional<CurrencyBackend> backend = route(named);
        return backend.isPresent() && backend.get().wallet().withdraw(player, named.currency(), amount);
    }

    public boolean canAfford(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Named named = Named.of(currency);
        return route(named).isPresent() && balance(player, currency) >= amount;
    }

    @Override
    public Optional<String> problemInCondition(String line) {
        Objects.requireNonNull(line, "line");
        Optional<String> written;
        try {
            RequirementLines.read(line);
            written = RequirementLines.currency(line);
        } catch (IllegalArgumentException unreadable) {
            return Optional.of("holds a line this plugin cannot read: " + unreadable.getMessage());
        }
        if (written.isEmpty()) {
            return Optional.empty();
        }
        return written.get().isEmpty()
                ? Optional.of("reads a balance and names no currency backend. Write the backend first, as in:"
                        + " money " + anyName() + " >= 500")
                : problemWith(written.get());
    }

    @Override
    public Optional<String> problemInAction(String line) {
        Objects.requireNonNull(line, "line");
        ParsedAction parsed;
        try {
            parsed = ActionParser.parse(line);
        } catch (IllegalArgumentException unreadable) {
            return Optional.of("holds a line this plugin cannot read: " + unreadable.getMessage());
        }
        if (parsed.type() != ActionType.TAKE_MONEY) {
            return Optional.empty();
        }
        List<String> parts = List.of(parsed.payload().strip().split("\\s+"));
        return parts.size() < 2
                ? Optional.of("names an amount and no currency backend. Write the backend first, as in:"
                        + " [take-money] " + anyName() + " 500")
                : problemWith(parts.get(0));
    }

    @Override
    public Optional<String> problemInCurrency(String written) {
        Objects.requireNonNull(written, "written");
        return written.isBlank() ? Optional.empty() : problemWith(written);
    }

    private Optional<String> problemWith(String written) {
        Named named = Named.of(written);
        if (named.backend().indexOf('%') >= 0) {
            return Optional.of("names its currency backend through a placeholder, and a name that is only known"
                    + " once a player is standing there is a name nothing can check at load: " + written);
        }
        CurrencyBackend backend = backends.get(named.backend());
        if (backend == null) {
            return Optional.of("names the currency backend " + named.backend() + ", which this plugin does not"
                    + " have. The ones it has are: " + String.join(", ", names()));
        }
        if (!backend.isPresent()) {
            return Optional.of("names the " + backend.id()
                    + " currency backend, which this server does not run. Install it or name another one.");
        }
        return problemWithCurrency(backend, named);
    }

    private static Optional<String> problemWithCurrency(CurrencyBackend backend, Named named) {
        if (named.written() && named.currency().isEmpty()) {
            return Optional.of("names the " + backend.id() + " backend with a colon and no currency after it");
        }
        return switch (backend.currencies()) {
            case NONE ->
                named.written()
                        ? Optional.of("names a currency on the " + backend.id() + " backend, which holds one"
                                + " balance and takes no currency name. Write it as " + backend.id() + " alone.")
                        : Optional.empty();
            case REQUIRED ->
                named.written()
                        ? unknownCurrency(backend, named)
                        : Optional.of("names the " + backend.id() + " backend and no currency, and that backend"
                                + " holds several. Write it as " + backend.id() + SEPARATOR + "the-currency");
            case OPTIONAL -> named.written() ? unknownCurrency(backend, named) : Optional.empty();
        };
    }

    private static Optional<String> unknownCurrency(CurrencyBackend backend, Named named) {
        if (backend.named().isEmpty()
                || named.currency().indexOf('%') >= 0
                || backend.named().contains(named.currency())) {
            return Optional.empty();
        }
        List<String> held = new ArrayList<>(backend.named());
        held.sort(String::compareTo);
        return Optional.of("names the currency " + named.currency() + ", which the " + backend.id()
                + " backend does not have. It has: " + String.join(", ", held));
    }

    private String anyName() {
        return backends.isEmpty() ? ServerCurrencies.VAULT : names().getFirst();
    }

    private Optional<CurrencyBackend> route(Named named) {
        CurrencyBackend backend = backends.get(named.backend());
        if (backend == null || problemWithCurrency(backend, named).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(backend);
    }

    private record Named(String backend, String currency, boolean written) {

        static Named of(String value) {
            String trimmed = value.strip();
            int at = trimmed.indexOf(SEPARATOR);
            if (at < 0) {
                return new Named(trimmed.toLowerCase(Locale.ROOT), "", false);
            }
            return new Named(
                    trimmed.substring(0, at).strip().toLowerCase(Locale.ROOT),
                    trimmed.substring(at + 1).strip(),
                    true);
        }
    }
}
