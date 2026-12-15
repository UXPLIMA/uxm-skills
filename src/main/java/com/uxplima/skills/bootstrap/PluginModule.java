package com.uxplima.skills.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.skills.adapter.inbound.Awards;
import com.uxplima.skills.adapter.inbound.command.AdminCommand;
import com.uxplima.skills.adapter.inbound.command.AdminOperations;
import com.uxplima.skills.adapter.inbound.command.BoardSuggestions;
import com.uxplima.skills.adapter.inbound.command.EditorAnswers;
import com.uxplima.skills.adapter.inbound.command.EditorCommand;
import com.uxplima.skills.adapter.inbound.command.EditorWindows;
import com.uxplima.skills.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.skills.adapter.inbound.command.SkillShortcuts;
import com.uxplima.skills.adapter.inbound.command.SkillSuggestions;
import com.uxplima.skills.adapter.inbound.command.SkillsCommand;
import com.uxplima.skills.adapter.inbound.command.StatSuggestions;
import com.uxplima.skills.adapter.inbound.gui.AntiFarmMenu;
import com.uxplima.skills.adapter.inbound.gui.EditorMenu;
import com.uxplima.skills.adapter.inbound.gui.LeaderboardMenu;
import com.uxplima.skills.adapter.inbound.gui.MainMenu;
import com.uxplima.skills.adapter.inbound.gui.MenuWords;
import com.uxplima.skills.adapter.inbound.gui.MessageMenu;
import com.uxplima.skills.adapter.inbound.gui.SkillScreens;
import com.uxplima.skills.adapter.inbound.gui.SkillText;
import com.uxplima.skills.adapter.inbound.gui.StatsMenu;
import com.uxplima.skills.adapter.inbound.gui.Windows;
import com.uxplima.skills.adapter.inbound.listener.ActivatorListener;
import com.uxplima.skills.adapter.inbound.listener.BlockListener;
import com.uxplima.skills.adapter.inbound.listener.Brewers;
import com.uxplima.skills.adapter.inbound.listener.CombatAbilities;
import com.uxplima.skills.adapter.inbound.listener.CombatListener;
import com.uxplima.skills.adapter.inbound.listener.CraftListener;
import com.uxplima.skills.adapter.inbound.listener.GateListener;
import com.uxplima.skills.adapter.inbound.listener.HarvestAbilities;
import com.uxplima.skills.adapter.inbound.listener.MovementTicker;
import com.uxplima.skills.adapter.inbound.listener.PlayerAbilities;
import com.uxplima.skills.adapter.inbound.listener.SessionListener;
import com.uxplima.skills.adapter.outbound.ActionListRunner;
import com.uxplima.skills.adapter.outbound.AllTimeBoard;
import com.uxplima.skills.adapter.outbound.AuraSkillsImport;
import com.uxplima.skills.adapter.outbound.BoardPlaceholders;
import com.uxplima.skills.adapter.outbound.BukkitPlayers;
import com.uxplima.skills.adapter.outbound.ChunkWorldMarks;
import com.uxplima.skills.adapter.outbound.ConditionListChecker;
import com.uxplima.skills.adapter.outbound.EntityMobOrigin;
import com.uxplima.skills.adapter.outbound.FileRules;
import com.uxplima.skills.adapter.outbound.FileWatcher;
import com.uxplima.skills.adapter.outbound.PdcItemBonuses;
import com.uxplima.skills.adapter.outbound.PlayerAbilityCosts;
import com.uxplima.skills.adapter.outbound.PlayerDrops;
import com.uxplima.skills.adapter.outbound.PluginHealth;
import com.uxplima.skills.adapter.outbound.PluginSettings;
import com.uxplima.skills.adapter.outbound.PooledNotifications;
import com.uxplima.skills.adapter.outbound.PublishedSkills;
import com.uxplima.skills.adapter.outbound.SeamClaims;
import com.uxplima.skills.adapter.outbound.SkillNodes;
import com.uxplima.skills.adapter.outbound.SkillsBoardText;
import com.uxplima.skills.adapter.outbound.SkillsPlaceholders;
import com.uxplima.skills.adapter.outbound.SystemClock;
import com.uxplima.skills.adapter.outbound.content.ContentEditor;
import com.uxplima.skills.adapter.outbound.content.ContentLines;
import com.uxplima.skills.adapter.outbound.content.LayeredLanguages;
import com.uxplima.skills.adapter.outbound.content.MessageEditor;
import com.uxplima.skills.adapter.outbound.economy.CurrencyBackend;
import com.uxplima.skills.adapter.outbound.economy.ServerCurrencies;
import com.uxplima.skills.adapter.outbound.economy.SkillsWallet;
import com.uxplima.skills.adapter.outbound.store.BackupFiles;
import com.uxplima.skills.adapter.outbound.store.CachedLeaderboard;
import com.uxplima.skills.adapter.outbound.store.Maintenance;
import com.uxplima.skills.adapter.outbound.store.SkillsBoardStore;
import com.uxplima.skills.adapter.outbound.store.SqlAbilityPurchases;
import com.uxplima.skills.adapter.outbound.store.SqlBoostStore;
import com.uxplima.skills.adapter.outbound.store.SqlChoices;
import com.uxplima.skills.adapter.outbound.store.SqlLedgers;
import com.uxplima.skills.adapter.outbound.store.SqlProgressRepository;
import com.uxplima.skills.adapter.outbound.store.SqlResources;
import com.uxplima.skills.adapter.outbound.store.SqlStatModifiers;
import com.uxplima.skills.adapter.outbound.store.Tables;
import com.uxplima.skills.application.AbilityUse;
import com.uxplima.skills.application.AdministerSkills;
import com.uxplima.skills.application.AwardForOccurrence;
import com.uxplima.skills.application.CheckGates;
import com.uxplima.skills.application.ExperienceBoards;
import com.uxplima.skills.application.GrantExperience;
import com.uxplima.skills.application.LedgerMaintenance;
import com.uxplima.skills.application.ManageResources;
import com.uxplima.skills.application.MultiplierFor;
import com.uxplima.skills.application.SkillBoards;
import com.uxplima.skills.application.SpendAbilityPoints;
import com.uxplima.skills.application.ViewAntiFarm;
import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.WorldMarks;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.antifarm.AntiFarm;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardPresence;
import com.uxplima.uxmlib.board.BoardRecorder;
import com.uxplima.uxmlib.board.Standings;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimProviders;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.command.CommandGates;
import com.uxplima.uxmlib.command.GateVisibility;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.ContentNames;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.PlaceholderApi;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.item.ItemConfig;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private record Window(String id, int rows) {}

    private static final List<Window> WINDOWS = List.of(
            new Window(MainMenu.MENU, MainMenu.ROWS),
            new Window(SkillScreens.SKILL, 5),
            new Window(SkillScreens.LEVELS, SkillScreens.ROWS),
            new Window(SkillScreens.SOURCES, SkillScreens.ROWS),
            new Window(SkillScreens.ABILITIES, SkillScreens.ROWS),
            new Window(StatsMenu.MENU, StatsMenu.ROWS),
            new Window(LeaderboardMenu.MENU, LeaderboardMenu.ROWS),
            new Window(AntiFarmMenu.MENU, AntiFarmMenu.ROWS));

    private static final List<Window> EDITOR_WINDOWS = List.of(
            new Window(EditorMenu.MENU, EditorMenu.ROWS),
            new Window(EditorMenu.FILES, EditorMenu.ROWS),
            new Window(EditorMenu.KEYS, EditorMenu.ROWS),
            new Window(MessageMenu.MENU, MessageMenu.ROWS),
            new Window(MessageMenu.LINES, MessageMenu.ROWS));

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private final List<java.util.function.Supplier<String>> reportLines = new java.util.ArrayList<>();

    private @Nullable Scheduler scheduler;

    private @Nullable ActionBarManager actionBars;

    private @Nullable BossBarManager bossBars;

    private @Nullable Runnable unpublish;

    private @Nullable Styler styler;
    private @Nullable Messages messages;
    private volatile LayeredLanguages languages;
    private @Nullable FilePlayerLanguages store;
    private @Nullable FileRules rules;

    private boolean placeholdersRegistered;

    private @Nullable SeamClaims claimSeam;

    private @Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @Nullable DataSynchronizer sync;

    private @Nullable CachedLeaderboard leaderboard;

    private com.uxplima.uxmlib.board.@Nullable Leaderboard periodBoards;

    private @Nullable Standings boardStandings;

    private @Nullable ExperienceBoards experienceBoards;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle boardTask;

    private @Nullable MovementTicker movement;
    private @Nullable MenuListener menuClicks;
    private @Nullable Windows windows;
    private @Nullable Maintenance maintenance;
    private @Nullable SkillsPlaceholders placeholders;
    private @Nullable SpendAbilityPoints spending;

    private @Nullable PublishedSkills published;
    private @Nullable TaskHandle saveTask;
    private @Nullable TaskHandle backupTask;
    private @Nullable TaskHandle watchTask;
    private @Nullable TaskHandle regenerationTask;
    private @Nullable ManageResources resources;
    private @Nullable SkillsWallet wallet;
    private @Nullable EditorMenu editor;
    private @Nullable MessageMenu editorWords;
    private @Nullable EditorAnswers editorAnswers;
    private @Nullable ContentEditor contentEditor;
    private @Nullable MessageEditor messageEditor;
    private @Nullable AnvilInput anvil;
    private @Nullable Runnable uninstallTextInput;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"), dataFolder.resolve("boosts.conf"));
        this.languages = readLanguages();
        ContentLines.use(languages.entries());
    }

    void wire() {
        ContentHooks.nameItemsInFiles(ContentHooks.customItems(plugin.getServer()));
        ContentNames.namedBy(
                ContentHooks.customItems(plugin.getServer()),
                ContentHooks.customMobs(plugin.getServer()),
                ContentHooks.customHarvests(plugin.getServer()));
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        if (ContentNames.active()) {
            plugin.getSLF4JLogger().info("Custom content is named by its own id: another plugin answered.");
        }
        reportLines.clear();
        Scheduler scheduler = new PaperScheduler(plugin);
        this.scheduler = scheduler;
        reportLanguageProblems();
        Messages words = buildMessages(scheduler);

        Path dataFolder = plugin.getDataFolder().toPath();
        SkillsWallet money = new SkillsWallet(currencyBackends());
        this.wallet = money;
        FileRules content = new FileRules(settings, dataFolder, money, this::reportContentProblems);
        this.rules = content;
        SkillNodes.declare(
                plugin.getServer().getPluginManager(), content.catalogue().allSkills());

        Tables tables = Tables.of(settings.current().storage().settings());
        Database opened = openDatabase();
        this.database = opened;
        DataSynchronizer sync = DataSynchronizers.forStore(
                settings.current().storage().settings(),
                opened,
                scheduler,
                settings.current().storage().syncEvery());
        this.sync = sync;

        SqlProgressRepository repository =
                new SqlProgressRepository(opened, tables, content, plugin.getSLF4JLogger(), sync);
        SqlLedgers ledgers = new SqlLedgers(opened, tables, new SystemClock());
        SqlBoostStore boosts = new SqlBoostStore(opened, tables);
        SqlChoices choices = new SqlChoices(opened, tables, plugin.getSLF4JLogger(), sync);
        content.reading(choices::chosen);
        CachedLeaderboard board = new CachedLeaderboard(
                opened,
                tables,
                content,
                scheduler,
                plugin.getSLF4JLogger(),
                settings.current().leaderboard().size(),
                settings.current().leaderboard().refresh());
        this.leaderboard = board;
        reportLines.add(() -> "leaderboard table: " + board.table() + ", " + board.size() + " places deep");
        java.time.Clock boardClock = java.time.Clock.systemUTC();
        SkillsBoardStore store = new SkillsBoardStore(opened, tables, plugin.getLogger(), plugin.getSLF4JLogger());
        SkillBoards skillBoards = new SkillBoards(content, (kind, skill) -> new AllTimeBoard(board, kind, skill));
        com.uxplima.uxmlib.board.Leaderboard periods = new com.uxplima.uxmlib.board.Leaderboard(
                store,
                skillBoards::boards,
                this::nameOf,
                () -> settings.current().leaderboard().shared(),
                boardClock);
        this.periodBoards = periods;
        Standings standings = new Standings(store, periods);
        this.boardStandings = standings;
        BoardRecorder recorder = new BoardRecorder(store, periods, standings, scheduler::async, boardClock);
        this.experienceBoards = new ExperienceBoards(skillBoards, recorder::add, player -> {
            store.erase(player);
            if (standings.loaded(player)) {
                standings.load(player);
            }
            periods.refresh();
        });
        BoardPresence presence = new BoardPresence(standings, store);
        register(presence);
        presence.loadOnline(plugin.getServer().getOnlinePlayers(), scheduler::async);
        this.boardTask = scheduler.asyncTimer(
                Duration.ZERO, settings.current().leaderboard().refresh(), handle -> periods.refresh());

        wireGame(scheduler, words, content, repository, ledgers, boosts, choices, board, tables, opened);
    }

    private void wireGame(
            Scheduler scheduler,
            Messages words,
            FileRules content,
            SqlProgressRepository repository,
            SqlLedgers ledgers,
            SqlBoostStore boosts,
            SqlChoices choices,
            CachedLeaderboard board,
            Tables tables,
            Database opened) {
        SystemClock clock = new SystemClock();
        AntiFarm antiFarm = new AntiFarm(() -> settings.current().antiFarm());
        BukkitPlayers players = new BukkitPlayers(
                plugin.getServer(),
                () -> settings.current().antiFarm().stillness().after());
        ChunkWorldMarks marks = new ChunkWorldMarks(
                plugin.getServer(),
                markKeys(),
                settings.current().antiFarm().ledger().marksPerChunk());
        reportLines.add(() -> "chunks holding anti-farm marks: " + marks.tracked());
        EntityMobOrigin origins = new EntityMobOrigin(plugin.getServer(), key("spawner"));
        PdcItemBonuses items = new PdcItemBonuses(plugin.getServer(), key("multiplier"));
        SeamClaims claims = new SeamClaims(
                plugin.getServer(), detectClaims(), () -> settings.current().claims());
        this.claimSeam = claims;
        SkillsWallet money = Objects.requireNonNull(wallet, "wallet");
        ItemStore inventory = ItemStore.inventory();
        ActionListRunner actions =
                new ActionListRunner(plugin.getServer(), scheduler, words, money, inventory, styler());
        ConditionListChecker conditions = new ConditionListChecker(plugin.getServer(), money, inventory);
        reportLines.add(() -> "condition lines parsed: " + conditions.cached());
        reportLines.add(
                () -> "specialisation: " + (settings.current().specialisation().isOn() ? "on" : "off"));
        ActionBarManager actionBars = new ActionBarManager(scheduler, plugin.getServer());
        BossBarManager bossBars = new BossBarManager(scheduler, plugin.getServer());
        this.actionBars = actionBars;
        this.bossBars = bossBars;
        PooledNotifications notifications = new PooledNotifications(
                plugin.getServer(),
                scheduler,
                words,
                actionBars,
                bossBars,
                () -> settings.current().notifications());
        reportLines.add(() -> "players with an award waiting: " + notifications.pooling());

        GrantExperience grant = new GrantExperience(
                content,
                repository,
                ledgers,
                actions,
                notifications,
                Objects.requireNonNull(experienceBoards, "experienceBoards"));
        MultiplierFor multipliers = new MultiplierFor(content, players, items, boosts, claims, clock);
        SqlStatModifiers statModifiers = new SqlStatModifiers(opened, tables, clock, items);
        SqlAbilityPurchases purchases =
                new SqlAbilityPurchases(Objects.requireNonNull(database, "database"), tables, plugin.getSLF4JLogger());
        SpendAbilityPoints spending = new SpendAbilityPoints(content, repository, purchases);
        this.spending = spending;
        ViewProgress views = new ViewProgress(content, repository, multipliers, statModifiers, spending::levelOf);
        ViewAntiFarm rates = new ViewAntiFarm(content, antiFarm, players, clock);
        PublishedSkills published = new PublishedSkills(content, repository, plugin.getServer());
        published.register(plugin);
        this.published = published;
        AwardForOccurrence awards = new AwardForOccurrence(
                content,
                antiFarm,
                marks,
                origins,
                players,
                claims,
                multipliers,
                conditions,
                ledgers,
                grant,
                clock,
                () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble(),
                published::announce,
                new PlayerDrops(plugin.getServer()),
                player -> views.traitValue(player, com.uxplima.skills.domain.Trait.FISHING_LUCK));
        reportLines.add(() -> "players held in memory: " + repository.loaded());
        reportLines.add(() -> "claim plugin installed: " + (awards.claimsInstalled() ? "yes" : "no"));
        SqlResources poolStore = new SqlResources(opened, tables, plugin.getSLF4JLogger());
        ManageResources resources = new ManageResources(content::resources, poolStore, views::totalLevel);
        AdministerSkills admin = new AdministerSkills(
                content,
                repository,
                grant,
                ledgers,
                boosts,
                poolStore,
                clock,
                java.util.Objects.requireNonNull(experienceBoards, "experienceBoards"));
        this.resources = resources;
        startRegenerating(scheduler, content, resources);
        AbilityUse abilityUse = new AbilityUse(
                content, views, grant, players, new PlayerAbilityCosts(plugin.getServer(), resources, money), clock);

        MainMenu menu = buildMenus(scheduler, words, content, views, rates, board);
        Maintenance work = new Maintenance(
                opened,
                tables,
                new BackupFiles(plugin.getDataFolder().toPath().resolve("backups"), tables),
                repository,
                content,
                new AuraSkillsImport(pluginsFolder()),
                this::runtimeReport);
        this.maintenance = work;

        Awards awardsOnTheLane = new Awards(awards::award, scheduler);
        registerListeners(
                scheduler,
                content,
                repository,
                choices,
                marks,
                origins,
                players,
                awardsOnTheLane,
                awards,
                antiFarm,
                grant,
                notifications,
                claims,
                menu,
                abilityUse,
                new CheckGates(content, repository, conditions),
                words);
        registerCommands(
                scheduler, words, content, board, menu, admin, work, repository, choices, statModifiers, items);
        registerPlaceholders(scheduler, content, views, rates, board, resources);
        startBackups(scheduler);
        startWatching(scheduler);
    }

    private Messages buildMessages(Scheduler scheduler) {
        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;
        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        Messages built = new Messages(styledCatalog(), resolver);
        this.messages = built;
        settings.afterReload(this::reload);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(new com.uxplima.skills.adapter.inbound.listener.LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        return built;
    }

    private MainMenu buildMenus(
            Scheduler scheduler,
            Messages words,
            FileRules content,
            ViewProgress views,
            ViewAntiFarm rates,
            CachedLeaderboard board) {
        MenuBindings bindings = new MenuBindings();
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(MenuWords.of(words, styler()), () -> styler().theme(), bindings.placeholders()),
                bindings.conditions());
        Menus engine = Menus.builder(renderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        Windows opened = new Windows(engine, words, plugin.getDataFolder().toPath(), Log.of(plugin.getLogger()));
        this.windows = opened;
        SkillText text = new SkillText(words);
        SkillScreens screens = new SkillScreens(bindings, opened, views, content, text);
        LeaderboardMenu top = new LeaderboardMenu(
                bindings, opened, board, settings.current().leaderboard().size());
        StatsMenu stats = new StatsMenu(bindings, opened, views, text);
        AntiFarmMenu rate = new AntiFarmMenu(bindings, opened, rates, words);
        MainMenu main = new MainMenu(bindings, opened, views, text, screens, top);
        buildEditor(bindings, opened, words, scheduler);
        this.screens = screens;
        this.stats = stats;
        this.rate = rate;
        this.top = top;
        readWindows();
        for (String unanswered : bindings.validate(opened.specs())) {
            plugin.getSLF4JLogger().warn("A window of this plugin names '{}', and nothing answers it.", unanswered);
        }
        return main;
    }

    private @Nullable SkillScreens screens;
    private @Nullable StatsMenu stats;
    private @Nullable AntiFarmMenu rate;
    private @Nullable LeaderboardMenu top;

    private void registerListeners(
            Scheduler scheduler,
            FileRules content,
            SqlProgressRepository repository,
            SqlChoices choices,
            ChunkWorldMarks marks,
            EntityMobOrigin origins,
            BukkitPlayers players,
            Awards awards,
            AwardForOccurrence paying,
            AntiFarm antiFarm,
            GrantExperience grant,
            PooledNotifications notifications,
            SeamClaims claims,
            MainMenu menu,
            AbilityUse abilityUse,
            CheckGates gates,
            Messages words) {
        MovementTicker ticker = new MovementTicker(
                plugin.getServer(),
                scheduler,
                awards,
                content::sources,
                () -> settings.current().movementPulse());
        this.movement = ticker;
        register(repository);
        register(choices);
        register(marks);
        register(origins);
        register(players);
        LedgerMaintenance ledgerWork = new LedgerMaintenance(marks);
        reportLines.add(() -> "falling blocks watched: " + ledgerWork.watching());
        register(new BlockListener(awards, content::sources, marks, ledgerWork, antiFarm, scheduler));
        register(new CombatListener(awards, content::sources));
        Brewers brewers = new Brewers();
        reportLines.add(() -> "brewing stands watched: " + brewers.tracked());
        register(new CraftListener(awards, brewers));
        register(new HarvestAbilities(abilityUse));
        register(new CombatAbilities(abilityUse, scheduler));
        register(new PlayerAbilities(abilityUse, brewers));
        register(new GateListener(gates, words));
        register(new ActivatorListener(() -> settings.current().activator(), claims, menu::open));
        register(new SessionListener(
                content,
                repository,
                grant,
                notifications,
                () -> settings.current().death(),
                player -> {
                    paying.forget(player);
                    antiFarm.forget(player);
                    ticker.forget(player);
                    abilityUse.forget(player);
                    forgetPools(player);
                    forgetReadLines(player);
                },
                this::bringPoolsIn,
                repository::rememberName,
                words,
                player -> retryProfile(scheduler, repository, player)));
    }

    private static final Duration RETRY_PERIOD = Duration.ofSeconds(30);

    private void retryProfile(Scheduler scheduler, SqlProgressRepository repository, Player player) {
        UUID id = player.getUniqueId();
        scheduler.asyncTimer(RETRY_PERIOD, RETRY_PERIOD, handle -> {
            if (!player.isOnline() || repository.tryAgainFor(id)) {
                handle.cancel();
            }
        });
    }

    private void startRegenerating(Scheduler scheduler, FileRules content, ManageResources pools) {
        if (content.resources().isEmpty()) {
            return;
        }
        Duration beat = shortestPeriod(content);
        this.regenerationTask = scheduler.globalTimer(beat, beat, handle -> regenerate(scheduler, pools));
    }

    private Duration shortestPeriod(FileRules content) {
        Duration shortest = Duration.ofSeconds(1);
        for (var resource : content.resources().enabled()) {
            if (resource.period().compareTo(shortest) < 0) {
                shortest = resource.period();
            }
        }
        return shortest;
    }

    private void regenerate(Scheduler scheduler, ManageResources pools) {
        List<UUID> online = onlinePlayers();
        scheduler.async(() -> pools.tick(online));
    }

    private List<UUID> onlinePlayers() {
        List<UUID> here = new java.util.ArrayList<>();
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            here.add(online.getUniqueId());
        }
        return here;
    }

    private void bringPoolsIn(UUID player) {
        ManageResources pools = resources;
        if (pools == null) {
            return;
        }
        pools.arrive(player);
    }

    private void forgetReadLines(UUID player) {
        MessageMenu words = editorWords;
        if (words != null) {
            words.forget(player);
        }
    }

    private void forgetPools(UUID player) {
        ManageResources pools = resources;
        if (pools != null) {
            pools.forget(player);
        }
    }

    private static List<String> boardWords(FileRules content) {
        List<String> words = new java.util.ArrayList<>();
        for (Skill skill : content.catalogue().enabledSkills()) {
            words.add(skill.id().value());
        }
        words.add(SkillBoards.TOTAL);
        words.add("average");
        return List.copyOf(words);
    }

    private String nameOf(UUID player) {
        String name = plugin.getServer().getOfflinePlayer(player).getName();
        return name == null ? player.toString() : name;
    }

    private String wordFor(Keys key, org.bukkit.@Nullable OfflinePlayer viewer, Map<String, String> values) {
        Player online = viewer == null ? null : viewer.getPlayer();
        net.kyori.adventure.audience.Audience reader =
                online == null ? net.kyori.adventure.audience.Audience.empty() : online;
        net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[] filled = values.entrySet().stream()
                .map(entry -> com.uxplima.uxmlib.text.Text.placeholder(entry.getKey(), entry.getValue()))
                .toArray(net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]::new);
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(Objects.requireNonNull(messages, "messages").render(reader, key, filled));
    }

    private List<String> runtimeReport() {
        List<String> lines = new java.util.ArrayList<>(reportLines.size());
        for (java.util.function.Supplier<String> line : reportLines) {
            lines.add(line.get());
        }
        return List.copyOf(lines);
    }

    private void register(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void registerCommands(
            Scheduler scheduler,
            Messages words,
            FileRules content,
            CachedLeaderboard board,
            MainMenu menu,
            AdministerSkills admin,
            Maintenance work,
            SqlProgressRepository repository,
            SqlChoices chosen,
            SqlStatModifiers statModifiers,
            PdcItemBonuses items) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        LanguageChoices choices = new LanguageChoices(
                this::foundLocales,
                new LanguageResolver(
                        () -> settings.current().language(),
                        Objects.requireNonNull(store, "store"),
                        LanguageServices::registered),
                settings.current().language());
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(words))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(SkillSuggestions.KEY, new SkillSuggestions(content))
                .suggestions(BoardSuggestions.BOARD, new BoardSuggestions(() -> boardWords(content)))
                .suggestions(
                        BoardSuggestions.PERIOD,
                        new BoardSuggestions(() -> settings.current().leaderboard().periods().stream()
                                .sorted()
                                .map(BoardPeriod::word)
                                .toList()))
                .suggestions(StatSuggestions.KEY, new StatSuggestions(content));

        if (commands.isEnabled(SkillsCommand.KEY, "skills")) {
            AnnotatedCommands.register(
                    plugin,
                    new SkillsCommand(
                            content,
                            board,
                            Objects.requireNonNull(periodBoards, "periodBoards"),
                            settings.current().leaderboard().chatLines(),
                            Objects.requireNonNull(top, "top"),
                            menu,
                            Objects.requireNonNull(screens, "screens"),
                            Objects.requireNonNull(stats, "stats"),
                            Objects.requireNonNull(rate, "rate"),
                            chosen,
                            Objects.requireNonNull(spending, "spending"),
                            words),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmskills")) {
            AdminOperations operations = new AdminOperations(
                    admin,
                    work,
                    repository,
                    content,
                    content,
                    words,
                    scheduler,
                    plugin.getServer(),
                    settings::current,
                    plugin.getDataFolder().toPath(),
                    statModifiers,
                    items,
                    plugin.getSLF4JLogger());
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            words,
                            choices,
                            plugin.getPluginMeta().getVersion(),
                            operations,
                            this::healthChecks,
                            scheduler),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(EditorCommand.KEY, "skillsedit")) {
            EditorMenu window = editor;
            AnnotatedCommands.register(
                    plugin,
                    new EditorCommand(
                            Objects.requireNonNull(contentEditor, "contentEditor"),
                            Objects.requireNonNull(messageEditor, "messageEditor"),
                            Objects.requireNonNull(editorAnswers, "editorAnswers"),
                            window == null ? EditorWindows.none() : window::open),
                    resolvers,
                    scheduler);
        }
        registerShortcuts(commands, content, words);
    }

    private void registerShortcuts(ConfiguredCommands commands, FileRules content, Messages words) {
        SkillShortcuts shortcuts = new SkillShortcuts(
                commands,
                content,
                (player, skill) -> Objects.requireNonNull(screens, "screens").openSkill(player, skill),
                words,
                Log.of(plugin.getLogger()));
        AtomicInteger registered = new AtomicInteger();
        GateVisibility gates = GateVisibility.listen(plugin);
        CommandGates.Refusal refusal =
                (source, gate) -> words.send(Sender.audience(source), Keys.COMMAND_NO_PERMISSION);
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands registrar = Objects.requireNonNull(event.registrar(), "registrar");
            List<SkillShortcuts.Shortcut> family = shortcuts.shortcuts();
            gates.clear();
            for (SkillShortcuts.Shortcut shortcut : family) {
                LiteralCommandNode<CommandSourceStack> sealed = CommandGates.seal(shortcut.node(), refusal);
                registrar.register(sealed, shortcut.description(), shortcut.aliases());
                gates.add(sealed, shortcut.aliases());
            }
            registered.set(family.size());
        });
        reportLines.add(() -> "per-skill shortcut commands: " + registered.get());
    }

    private void registerPlaceholders(
            Scheduler scheduler,
            FileRules content,
            ViewProgress views,
            ViewAntiFarm rates,
            CachedLeaderboard board,
            ManageResources pools) {
        if (!PlaceholderApi.isAvailable()) {
            this.placeholdersRegistered = false;
            return;
        }
        SkillsPlaceholders published = new SkillsPlaceholders(
                content,
                views,
                rates,
                board,
                pools,
                new BoardPlaceholders(
                        new BoardAnswers(
                                Objects.requireNonNull(periodBoards, "periodBoards"),
                                Objects.requireNonNull(boardStandings, "boardStandings"),
                                new SkillsBoardText(
                                        (key, reader, values) -> wordFor(
                                                key,
                                                reader == null
                                                        ? null
                                                        : plugin.getServer().getOfflinePlayer(reader),
                                                values),
                                        content),
                                () -> settings.current().leaderboard().emptyHead()),
                        Objects.requireNonNull(periodBoards, "periodBoards"),
                        views,
                        content),
                scheduler,
                plugin.getServer(),
                settings.current().bar(),
                settings.current().placeholderRefresh());
        this.unpublish = PlaceholderExpansions.registered(
                        "uxmskills",
                        new PlaceholderRegistry().fallback(published),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
        this.placeholdersRegistered = unpublish != null;
        if (!placeholdersRegistered) {
            published.close();
            return;
        }
        this.placeholders = published;
    }

    private void startWatching(Scheduler scheduler) {
        if (!settings.current().editorEnabled()) {
            return;
        }
        Path dataFolder = plugin.getDataFolder().toPath();
        FileWatcher watcher = new FileWatcher(
                List.of(
                        dataFolder.resolve("config.conf"),
                        dataFolder.resolve("boosts.conf"),
                        dataFolder.resolve("skills"),
                        dataFolder.resolve("abilities"),
                        dataFolder.resolve("stats"),
                        dataFolder.resolve("sources"),
                        dataFolder.resolve("menus"),
                        dataFolder.resolve(MESSAGES)),
                this::reloadFromDisk);
        reportLines.add(() -> "content files watched: " + watcher.watching());
        Duration look = settings.current().editorWatch();
        this.watchTask = scheduler.asyncTimer(look, look, handle -> watcher.look());
    }

    private void reloadFromDisk() {
        try {
            settings.reload();
            plugin.getSLF4JLogger().info("A file changed on disk, so uxmSkills read its files again.");
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger()
                    .warn("A file changed on disk and could not be read. Nothing was changed.", unreadable);
        }
    }

    private void startBackups(Scheduler scheduler) {
        if (!settings.current().backups().onATimer()) {
            return;
        }
        Duration interval = settings.current().backups().interval();
        this.backupTask = scheduler.globalTimer(interval, interval, handle -> countThenBackUp(scheduler));
    }

    private void countThenBackUp(Scheduler scheduler) {
        int online = plugin.getServer().getOnlinePlayers().size();
        scheduler.async(() -> backupNow("scheduled", online));
    }

    private void backupNow(String reason, int online) {
        Maintenance work = maintenance;
        if (work == null) {
            return;
        }
        int ceiling = settings.current().backups().maximumPlayers();
        if (ceiling > 0 && online > ceiling) {
            return;
        }
        try {
            work.backup(reason, settings.current().backups().keep());
        } catch (IOException | RuntimeException failed) {
            plugin.getSLF4JLogger().warn("The {} backup could not be written.", reason, failed);
        }
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    void shutdown() {
        takeThePlaceholdersDown();
        ItemConfig.forgetItemSource();
        ContentNames.forgetEverything();
        Operands.forgetEverything();
        stopWhatRuns();
        if (settings.current().backups().onShutdown()) {
            backupNow("shutdown", plugin.getServer().getOnlinePlayers().size());
        }
        takeTheWindowsDown();
        saveChoices();
        store = null;
        if (sync != null) {
            sync.close();
            sync = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void stopWhatRuns() {
        if (actionBars != null) {
            actionBars.close();
            actionBars = null;
        }
        if (bossBars != null) {
            bossBars.close();
            bossBars = null;
        }
        cancel(watchTask);
        watchTask = null;
        cancel(regenerationTask);
        regenerationTask = null;
        cancel(backupTask);
        backupTask = null;
        cancel(saveTask);
        saveTask = null;
        if (movement != null) {
            movement.close();
            movement = null;
        }
    }

    private void takeTheWindowsDown() {
        if (placeholders != null) {
            placeholders.close();
            placeholders = null;
        }
        if (published != null) {
            published.unregister();
            published = null;
        }
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (uninstallTextInput != null) {
            uninstallTextInput.run();
            uninstallTextInput = null;
        }
        if (anvil != null) {
            anvil.uninstall();
            anvil = null;
        }
        if (boardTask != null) {
            boardTask.cancel();
            boardTask = null;
        }
        if (leaderboard != null) {
            leaderboard.close();
            leaderboard = null;
        }
    }

    private static void cancel(@Nullable TaskHandle task) {
        if (task != null) {
            task.cancel();
        }
    }

    private Database openDatabase() {
        StorageSettings storage = settings.current().storage().settings();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = storage;
        Consumer<Database> migrate =
                into -> storage.migrate(into, SchemaMigrations.load(getClass().getClassLoader()), "progress");
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private ClaimProvider detectClaims() {
        Log log = Log.of(plugin.getLogger());
        return ClaimProviders.detectAll(
                ClaimProvidersConfig.from(settings.current().claimSource(), log), plugin, plugin.getServer(), log);
    }

    private Map<WorldMarks.Mark, NamespacedKey> markKeys() {
        Map<WorldMarks.Mark, NamespacedKey> keys = new EnumMap<>(WorldMarks.Mark.class);
        keys.put(WorldMarks.Mark.PLACED, key("placed"));
        keys.put(WorldMarks.Mark.GENERATED, key("generated"));
        return keys;
    }

    private NamespacedKey key(String name) {
        return new NamespacedKey(plugin, name);
    }

    private Path pluginsFolder() {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path parent = dataFolder.getParent();
        return parent == null ? dataFolder : parent;
    }

    private void readWindows() {
        Windows opened = windows;
        if (opened == null) {
            return;
        }
        for (Window window : WINDOWS) {
            opened.read(window.id(), window.rows());
        }
        if (editor == null) {
            return;
        }
        for (Window window : EDITOR_WINDOWS) {
            opened.read(window.id(), window.rows());
        }
    }

    private void buildEditor(MenuBindings bindings, Windows opened, Messages words, Scheduler scheduler) {
        Path dataFolder = plugin.getDataFolder().toPath();
        ContentEditor content = new ContentEditor(dataFolder, this::reload);
        MessageEditor lines = new MessageEditor(dataFolder.resolve(MESSAGES));
        EditorAnswers answers = new EditorAnswers(words, lines);
        this.contentEditor = content;
        this.messageEditor = lines;
        this.editorAnswers = answers;
        if (!settings.current().editorEnabled()) {
            return;
        }
        AnvilInput anvilInput = new AnvilInput(plugin);
        anvilInput.install();
        this.anvil = anvilInput;
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                dataFolder,
                anvilInput,
                MenuWords.of(words, styler()),
                scheduler,
                Log.of(plugin.getLogger()),
                BedrockDetector.forServer(plugin.getServer()),
                BedrockScreen.forServer(plugin.getServer()));
        this.uninstallTextInput = input.uninstall();
        MessageMenu messages = new MessageMenu(bindings, opened, lines, answers, input.textInput()::prompt, scheduler);
        this.editorWords = messages;
        this.editor =
                new EditorMenu(bindings, opened, content, answers, messages, input.textInput()::prompt, scheduler);
    }

    private List<CurrencyBackend> currencyBackends() {
        return ServerCurrencies.of(
                settings.current().economy(),
                plugin.getName(),
                System.getLogger(plugin.getName()),
                problem -> plugin.getSLF4JLogger().warn("uxmSkills economy: {}", problem));
    }

    private List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Windows drawn = this.windows;
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        FileRules content = this.rules;
        SkillsWallet money = this.wallet;
        SeamClaims land = this.claimSeam;
        return List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.skills(() -> content == null
                        ? 0
                        : content.catalogue().enabledSkills().size()),
                PluginHealth.currencies(
                        () -> money == null ? List.of() : money.answering(),
                        () -> money == null ? List.of() : money.absent()),
                PluginHealth.placeholders(() -> placeholdersRegistered),
                PluginHealth.claims(() -> land != null && land.anyInstalled()),
                PluginHealth.windows(() -> drawn == null ? 0 : drawn.specs().size()));
    }

    private void reportContentProblems(List<String> problems) {
        for (String problem : problems) {
            plugin.getSLF4JLogger().warn("uxmSkills content: {}", problem);
        }
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private LayeredLanguages readLanguages() {
        return LayeredLanguages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        if (wallet != null) {
            wallet.use(currencyBackends());
        }
        this.languages = readLanguages();
        ContentLines.use(languages.entries());
        reportLanguageProblems();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        if (rules != null) {
            rules.reload();
            SkillNodes.declare(
                    plugin.getServer().getPluginManager(), rules.catalogue().allSkills());
        }
        readWindows();
        if (leaderboard != null) {
            leaderboard.refresh();
        }
        restartTimers();
    }

    private void restartTimers() {
        Scheduler running = scheduler;
        if (running == null) {
            return;
        }
        MovementTicker ticker = movement;
        if (ticker != null) {
            ticker.close();
            this.movement = ticker.again(() -> settings.current().movementPulse());
        }
        cancel(backupTask);
        this.backupTask = null;
        startBackups(running);
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void splitFeatureFiles(Path dataFolder) {
        try {
            List<String> moved = FeatureFiles.moveOut(dataFolder.resolve("config.conf"), PluginSettings.FEATURE_FILES);
            if (!moved.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info("Moved these settings out of config.conf into their own files: {}.", moved);
            }
            for (String block : PluginSettings.FEATURE_FILES) {
                saveIfAbsent(dataFolder, FeatureFiles.file(block));
            }
            List<String> added = PluginSettings.bringFeatureFilesUpToDate(
                    dataFolder, getClass().getClassLoader());
            if (!added.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info(
                                "{} have the keys this release adds. Nothing you wrote changed, and each file as it"
                                        + " was is in backups/.",
                                added);
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger()
                    .warn("The feature files could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        splitFeatureFiles(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "boosts.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
        extractFolder(dataFolder, "skills");
        extractFolder(dataFolder, "abilities");
        extractFolder(dataFolder, "stats");
        extractFolder(dataFolder, "sources");
        extractFolder(dataFolder, "menus");
        extractFolder(dataFolder, "resources");
        saveIfAbsent(dataFolder, "text-input.conf");
    }

    private void extractFolder(Path dataFolder, String folder) {
        Path target = dataFolder.resolve(folder);
        if (Files.isDirectory(target)) {
            return;
        }
        for (String name : ShippedResources.namesIn(getClass().getClassLoader(), folder)) {
            saveIfAbsent(dataFolder, folder + "/" + name);
        }
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
