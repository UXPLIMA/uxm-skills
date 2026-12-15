package com.uxplima.skills.adapter.outbound.economy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import com.uxplima.skills.adapter.outbound.economy.CurrencyBackend.Currencies;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.condition.wallet.EconomyBinding;
import com.uxplima.uxmlib.condition.wallet.EconomyProviders;
import com.uxplima.uxmlib.condition.wallet.ExperienceWallet;
import com.uxplima.uxmlib.condition.wallet.PlaceholderWallet;
import com.uxplima.uxmlib.condition.wallet.PlayerArguments;
import com.uxplima.uxmlib.condition.wallet.ServerEconomyProviders;
import com.uxplima.uxmlib.condition.wallet.ServerPlaceholders;
import com.uxplima.uxmlib.condition.wallet.TreasuryWallet;

public final class ServerCurrencies {

    public static final String VAULT = "vault";

    public static final String VAULT_UNLOCKED = "vault-unlocked";

    public static final String PLAYER_POINTS = "playerpoints";

    public static final String ECOBITS = "ecobits";

    public static final String TREASURY = "treasury";

    public static final String PLACEHOLDER = "placeholder";

    public static final String EXPERIENCE = "exp";

    public static final String LEVELS = "levels";

    public static final List<String> SHIPPED =
            List.of(VAULT, VAULT_UNLOCKED, PLAYER_POINTS, ECOBITS, TREASURY, PLACEHOLDER, EXPERIENCE, LEVELS);

    public static final List<String> WITHOUT_A_PLUGIN = List.of(EXPERIENCE, LEVELS);

    private ServerCurrencies() {}

    public static List<CurrencyBackend> of(
            EconomyOptions options, String caller, System.Logger log, Consumer<String> problems) {
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(caller, "caller");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(problems, "problems");
        EconomyProviders providers = new ServerEconomyProviders(log);
        List<CurrencyBackend> found = new ArrayList<>();
        found.add(bridged(VAULT, Economies.vault(), Currencies.NONE, providers, log));
        found.add(bridged(VAULT_UNLOCKED, Economies.vaultUnlocked(caller), Currencies.NONE, providers, log));
        found.add(bridged(PLAYER_POINTS, Economies.playerPoints(), Currencies.NONE, providers, log));
        found.add(bridged(ECOBITS, Economies.ecoBits(), Currencies.REQUIRED, providers, log));
        found.add(treasury(options, providers, log));
        found.add(placeholder(options, problems));
        found.add(CurrencyBackend.always(EXPERIENCE, ExperienceWallet.ofPoints(), Currencies.NONE));
        found.add(CurrencyBackend.always(LEVELS, ExperienceWallet.ofLevels(), Currencies.NONE));
        found.addAll(bridges(options, providers, log, problems));
        return List.copyOf(found);
    }

    private static CurrencyBackend bridged(
            String id, EconomyBinding binding, Currencies currencies, EconomyProviders providers, System.Logger log) {
        return new CurrencyBackend(
                id,
                new BridgedWallet(binding, providers, PlayerArguments.ofServer(), log),
                currencies,
                Set.of(),
                () -> providers.provider(binding).isPresent());
    }

    private static CurrencyBackend treasury(EconomyOptions options, EconomyProviders providers, System.Logger log) {
        Duration waitFor = Duration.ofMillis(options.treasuryWaitMillis());
        return new CurrencyBackend(
                TREASURY,
                TreasuryWallet.ofServer(waitFor, log),
                Currencies.OPTIONAL,
                Set.of(),
                () -> providers
                        .service(TreasuryWallet.PLUGIN, TreasuryWallet.PROVIDER)
                        .isPresent());
    }

    private static CurrencyBackend placeholder(EconomyOptions options, Consumer<String> problems) {
        Map<String, PlaceholderWallet.Pool> pools = new LinkedHashMap<>();
        for (EconomyOptions.PlaceholderCurrency currency : options.placeholderCurrencies()) {
            try {
                pools.put(
                        currency.id(),
                        new PlaceholderWallet.Pool(currency.balance(), currency.take(), currency.thousands()));
            } catch (IllegalArgumentException undescribed) {
                problems.accept("config.conf economy.placeholder." + currency.id() + " could not be read: "
                        + undescribed.getMessage());
            }
        }
        return new CurrencyBackend(
                PLACEHOLDER,
                PlaceholderWallet.ofServer(pools),
                Currencies.REQUIRED,
                pools.keySet(),
                () -> !pools.isEmpty() && ServerEconomyProviders.isPresent(ServerPlaceholders.PLUGIN));
    }

    private static List<CurrencyBackend> bridges(
            EconomyOptions options, EconomyProviders providers, System.Logger log, Consumer<String> problems) {
        List<CurrencyBackend> found = new ArrayList<>();
        Set<String> taken = new HashSet<>(SHIPPED);
        for (EconomyOptions.Bridge bridge : options.bridges()) {
            String id = bridge.id().strip().toLowerCase(Locale.ROOT);
            if (!taken.add(id)) {
                problems.accept("config.conf economy.bridges." + id + " is named twice, or it takes a name this"
                        + " plugin already has. It is ignored.");
                continue;
            }
            try {
                found.add(bridged(id, binding(bridge), rule(bridge), providers, log));
            } catch (IllegalArgumentException undescribed) {
                problems.accept(
                        "config.conf economy.bridges." + id + " could not be read: " + undescribed.getMessage());
            }
        }
        return found;
    }

    private static EconomyBinding binding(EconomyOptions.Bridge bridge) {
        require(bridge.plugin(), "plugin");
        require(bridge.providerClass(), "class");
        require(bridge.balanceMethod(), "balance-method");
        require(bridge.takeMethod(), "take-method");
        String accessor = bridge.accessor().isBlank() ? null : bridge.accessor().strip();
        String caller = bridge.caller().isBlank() ? null : bridge.caller().strip();
        return new EconomyBinding(
                bridge.plugin(),
                bridge.providerClass(),
                access(bridge.access()),
                accessor,
                bridge.balanceMethod(),
                bridge.takeMethod(),
                argument(bridge.argument()),
                answer(bridge.answer()),
                pools(bridge),
                new EconomyBinding.Calls(bridge.takeNegates(), caller));
    }

    private static Currencies rule(EconomyOptions.Bridge bridge) {
        return pools(bridge).style() == EconomyBinding.Pools.Style.ONE ? Currencies.NONE : Currencies.REQUIRED;
    }

    private static EconomyBinding.Pools pools(EconomyOptions.Bridge bridge) {
        return switch (keyword(bridge.currencies())) {
            case "by-name" -> EconomyBinding.Pools.byName();
            case "by-object" -> byObject(bridge);
            case "one" -> EconomyBinding.Pools.one();
            default ->
                throw new IllegalArgumentException(
                        "currencies is one, by-name or by-object, and it says: " + bridge.currencies());
        };
    }

    private static EconomyBinding.Pools byObject(EconomyOptions.Bridge bridge) {
        if (bridge.currencyClass().isBlank() || bridge.currencyLookup().isBlank()) {
            throw new IllegalArgumentException(
                    "by-object needs currency-class and currency-lookup, and one of them is empty");
        }
        return EconomyBinding.Pools.byObject(
                bridge.currencyClass().strip(), bridge.currencyLookup().strip());
    }

    private static EconomyBinding.Access access(String written) {
        return switch (keyword(written)) {
            case "service" -> EconomyBinding.Access.SERVICE;
            case "static" -> EconomyBinding.Access.STATIC;
            case "plugin" -> EconomyBinding.Access.PLUGIN;
            case "class" -> EconomyBinding.Access.CLASS;
            default ->
                throw new IllegalArgumentException(
                        "access is service, static, plugin or class, and it says: " + written);
        };
    }

    private static EconomyBinding.Argument argument(String written) {
        return switch (keyword(written)) {
            case "offline-player" -> EconomyBinding.Argument.OFFLINE_PLAYER;
            case "player-id" -> EconomyBinding.Argument.PLAYER_ID;
            case "player-name" -> EconomyBinding.Argument.PLAYER_NAME;
            default ->
                throw new IllegalArgumentException(
                        "argument is offline-player, player-id or player-name, and it says: " + written);
        };
    }

    private static EconomyBinding.Answer answer(String written) {
        return switch (keyword(written)) {
            case "boolean" -> EconomyBinding.Answer.BOOLEAN;
            case "vault-response" -> EconomyBinding.Answer.VAULT_RESPONSE;
            case "nothing" -> EconomyBinding.Answer.NOTHING;
            default ->
                throw new IllegalArgumentException(
                        "answer is boolean, vault-response or nothing, and it says: " + written);
        };
    }

    private static void require(String written, String named) {
        if (written.isBlank()) {
            throw new IllegalArgumentException(named + " is empty, and a bridge cannot be built without it");
        }
    }

    private static String keyword(String written) {
        return written.strip().toLowerCase(Locale.ROOT);
    }
}
