package com.uxplima.skills.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    USAGE("admin.usage", "<tag:'SKILLS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'SKILLS'> <body>uxmSkills <value><version>"),
    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'SKILLS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_SKILLS("admin.doctor.check.skills", "skills"),
    DOCTOR_CHECK_CURRENCIES("admin.doctor.check.currencies", "currencies"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_CHECK_CLAIMS("admin.doctor.check.claims", "claims"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CURRENCIES_NONE("admin.doctor.currencies.none", "no economy plugin answered, so money rewards pay nothing"),
    DOCTOR_CURRENCIES_NONE_MISSING(
            "admin.doctor.currencies.none-missing",
            "no economy plugin answered, so money rewards pay nothing; not on this server: <missing>"),
    DOCTOR_CURRENCIES_FOUND("admin.doctor.currencies.found", "<found>"),
    DOCTOR_CURRENCIES_FOUND_MISSING("admin.doctor.currencies.found-missing", "<found>; not on this server: <missing>"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent",
            "the storage did not answer, so nobody earns experience and no level can be read"),
    DOCTOR_SKILLS_NONE("admin.doctor.skills.none", "no skill is turned on, so nobody earns anything"),
    DOCTOR_SKILLS_ON("admin.doctor.skills.on", "<found> turned on"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is missing or loaded after this plugin, so our placeholders show nothing"),
    DOCTOR_CLAIMS_PRESENT("admin.doctor.claims.present", "a claim plugin answered"),
    DOCTOR_CLAIMS_ABSENT("admin.doctor.claims.absent", "no claim plugin is installed, so the land rates do nothing"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    RELOADED("admin.reloaded", "<tag:'SKILLS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    ADMIN_GIVEN(
            "admin.given",
            "<tag:'SKILLS'> <body>Gave <value><amount><body> experience in <value><skill><body> to <value><player><body>."),
    ADMIN_TAKEN(
            "admin.taken",
            "<tag:'SKILLS'> <body>Took <value><amount><body> experience in <value><skill><body> from <value><player><body>."),
    ADMIN_SET(
            "admin.set",
            "<tag:'SKILLS'> <body><value><player><body> now holds <value><amount><body> experience in <value><skill><body>."),
    ADMIN_LEVEL_SET(
            "admin.level-set",
            "<tag:'SKILLS'> <body><value><player><body> is now level <level><skill_level><body> in <value><skill><body>."),
    ADMIN_RESET_ONE(
            "admin.reset-one",
            "<tag:'SKILLS'> <body><value><skill><body> is reset for <value><player><body>. A backup was written first."),
    ADMIN_RESET_ALL(
            "admin.reset-all",
            "<tag:'SKILLS'> <body>Every skill is reset for <value><player><body>. A backup was written first."),
    ADMIN_WIPE_WARNING(
            "admin.wipe-warning",
            "<etag:'ERROR'> <body>This clears every skill of every player. Run <value><command><body> to confirm."),
    ADMIN_WIPED(
            "admin.wiped",
            "<tag:'SKILLS'> <body>The season is reset. A backup was written to <value><file><body> first."),
    ADMIN_BACKUP_MADE(
            "admin.backup-made",
            "<tag:'SKILLS'> <body>A backup of <value><rows><body> rows was written to <value><file><body>."),
    ADMIN_BACKUP_LOADED(
            "admin.backup-loaded", "<tag:'SKILLS'> <body>Loaded <value><rows><body> rows from <value><file><body>."),
    ADMIN_BACKUP_FAILED(
            "admin.backup-failed", "<etag:'ERROR'> <body>That backup could not be read. Nothing was changed."),
    ADMIN_INSPECT_HEADER("admin.inspect-header", "<h:'Profile'> <value><player><body>, total level <level><total>"),
    ADMIN_INSPECT_LINE(
            "admin.inspect-line",
            "<dim>- <body><value><skill><dim>: <body>level <level><skill_level><dim>, <value><experience><body> experience"),
    ADMIN_DIAGNOSED("admin.diagnosed", "<tag:'SKILLS'> <body>The report is written to <value><file><body>."),
    ADMIN_IMPORTED(
            "admin.imported",
            "<tag:'SKILLS'> <body>Imported <value><players><body> players and <value><rows><body> rows."),
    ADMIN_IMPORT_FAILED(
            "admin.import-failed", "<etag:'ERROR'> <body>Nothing was imported. The console holds the reason."),
    ADMIN_MODIFIER_ADDED(
            "admin.modifier-added",
            "<tag:'SKILLS'> <body><value><player><body> now has <value><amount><body> more <value><stat><body>, under <value><id><body>."),
    ADMIN_ITEM_MARKED(
            "admin.item-marked",
            "<tag:'SKILLS'> <body>What you are holding now multiplies experience by <value><multiplier><body> while it is held or worn."),
    ADMIN_CURVES_HEADER("admin.curves-header", "<h:'Curves'>"),
    ADMIN_CURVES_PRESET("admin.curves-preset", "<accent><preset> <dim><formula> <subtext>base <value><base>"),
    ADMIN_CURVES_SAMPLE(
            "admin.curves-sample",
            "  <dim>level <value><at><dim>: <value><cost><dim> to reach it, <value><total><dim> in total"),

    ADMIN_ITEM_SKILL_MARKED(
            "admin.item-skill-marked",
            "<tag:'SKILLS'> <body>The item now multiplies <value><skill><body> by <value><multiplier><body>."),
    ADMIN_ITEM_STAT_MARKED(
            "admin.item-stat-marked",
            "<tag:'SKILLS'> <body>The item now adds <value><amount><body> to <value><stat><body>."),
    ADMIN_NOTHING_HELD("admin.nothing-held", "<etag:'ERROR'> <body>Hold the item you want to mark."),
    ADMIN_BAD_MULTIPLIER(
            "admin.bad-multiplier",
            "<etag:'ERROR'> <body><value><input><body> is not a multiplier. Write a number at or above zero, and 1.0 to take the mark off."),
    ADMIN_MODIFIER_REMOVED(
            "admin.modifier-removed",
            "<tag:'SKILLS'> <body>Took <value><id><body> off <value><player><body>'s <value><stat><body>."),
    ADMIN_RECALCULATED(
            "admin.recalculated", "<tag:'SKILLS'> <body>Rewrote the stored level of <value><rows><body> rows."),
    ADMIN_BOOST_PLAYER(
            "admin.boost-player",
            "<tag:'SKILLS'> <body><value><player><body> earns <value><multiplier><body> times for <value><time><body>."),
    ADMIN_BOOST_SERVER(
            "admin.boost-server",
            "<tag:'SKILLS'> <body>Everybody earns <value><multiplier><body> times for <value><time><body>."),
    ADMIN_BOOST_CLEARED(
            "admin.boost-cleared", "<tag:'SKILLS'> <body>Every boost is over. <value><count><body> were taken away."),
    EDIT_FILES("edit.files", "<h:'Files'> <value><folder><dim>: <body><files>"),
    EDIT_SHOWN("edit.shown", "<tag:'SKILLS'> <value><file><dim> / <value><key><dim>: <body><text>"),
    EDIT_WRITTEN(
            "edit.written",
            "<tag:'SKILLS'> <body>Wrote <value><key><body> in <value><file><body>. It now reads <value><text><body>."),
    EDIT_NO_FOLDER(
            "edit.no-folder",
            "<etag:'ERROR'> <body>Nothing is edited in <value><folder><body>. The folders are <value><folders><body>."),
    EDIT_NO_FILE("edit.no-file", "<etag:'ERROR'> <body>There is no file called <value><file><body>."),
    EDIT_NO_KEY(
            "edit.no-key",
            "<etag:'ERROR'> <body><value><file><body> has no key called <value><key><body>. An edit changes a key that is there."),
    EDIT_FAILED("edit.failed", "<etag:'ERROR'> <body><value><file><body> was left as it was: <subtext><reason>"),
    EDIT_CREATED(
            "edit.created",
            "<tag:'SKILLS'> <body><value><file><body> is written from the template. Open it and fill it in."),
    EDIT_EXISTS("edit.exists", "<etag:'ERROR'> <body>A file already carries the name <value><file><body>."),
    EDIT_BAD_NAME(
            "edit.bad-name",
            "<etag:'ERROR'> <body><value><file><body> will not do as a file name."
                    + " Use lower case letters, digits, a dash or an underscore."),
    EDIT_DELETED(
            "edit.deleted",
            "<tag:'SKILLS'> <body><value><file><body> is gone, and the content is read again without it."),
    EDIT_NO_TEMPLATE(
            "edit.no-template",
            "<etag:'ERROR'> <body>Nothing can be made or removed in <value><folder><body> from here."
                    + " Its files are the plugin's own."),
    EDIT_MESSAGE_READ("edit.message-read", "<tag:'SKILLS'> <value><key><dim>: <body><text>"),
    EDIT_MESSAGE_WRITTEN(
            "edit.message-written",
            "<tag:'SKILLS'> <body>Rewrote <value><key><body> into <value><file><body>. The shipped file is untouched."),
    EDIT_MESSAGE_NO_KEY(
            "edit.message-no-key", "<etag:'ERROR'> <body>No line answers to <value><key><body> in that language."),
    EDIT_MESSAGE_NOT_READ(
            "edit.message-not-read",
            "<etag:'ERROR'> <body>Read <value><key><body> first. A rewrite is checked against what you read."),
    EDIT_MESSAGE_CHANGED(
            "edit.message-changed",
            "<etag:'ERROR'> <body><value><key><body> has changed since you read it. Read it again before you rewrite it."),
    EDIT_MESSAGE_TOKENS(
            "edit.message-tokens",
            "<etag:'ERROR'> <body>Nothing fills <value><tokens><body> in this line. It may name <value><allowed><body>."),
    EDIT_PROMPT_VALUE("edit.prompt-value", "<body>Type what this key should say."),
    EDIT_PROMPT_LINE("edit.prompt-line", "<body>Type the new wording of this line."),
    UNKNOWN_SKILL("error.unknown-skill", "<etag:'ERROR'> <body>This server has no skill called <value><input><body>."),
    UNKNOWN_PLAYER("error.unknown-player", "<etag:'ERROR'> <body>Nobody here is called <value><input><body>."),
    UNKNOWN_STAT("error.unknown-stat", "<etag:'ERROR'> <body>This server has no stat called <value><input><body>."),
    STORAGE_INACTIVE(
            "error.storage-inactive",
            "<etag:'ERROR'> <body>Your profile could not be read, so nothing is being recorded. An operator has been told."),
    LEVEL_UP(
            "skills.level-up",
            "<tag:'SKILLS'> <body><value><skill><body> is now level <level><skill_level><body> of <level><maximum><body>."),
    CAPSTONE_REACHED(
            "skills.capstone",
            "<tag:'SKILLS'> <body>You have finished <value><skill><body>. You carry <value><caps><badge></caps><body>."),
    AWARD_POOLED("skills.award-pooled", "<value>+<amount> <body><skill>"),
    AWARD_POOLED_SLOWED(
            "skills.award-pooled-slowed",
            "<value>+<amount> <body><skill> <dim>(<value><rate><dim>% <subtext><reason><dim>)"),
    RANK("skills.rank", "<tag:'SKILLS'> <body>You are <value>#<position><body> in <value><skill><body>."),
    RANK_UNRANKED(
            "skills.rank-unranked", "<tag:'SKILLS'> <body>You are not on the board for <value><skill><body> yet."),
    TOP_HEADER("skills.top-header", "<h:'Top'> <value><skill>"),
    TOP_ENTRY(
            "skills.top-entry",
            "<dim><position>. <body><value><player><dim> - <body>level <level><skill_level><dim>, <value><experience><body> experience"),
    TOP_EMPTY("skills.top-empty", "<tag:'SKILLS'> <body>Nobody has earned anything here yet."),
    TOP_UNKNOWN("skills.top-unknown", "<etag:'ERROR'> <body>There is no board <value><board> <period><body>."),
    TOP_PERIOD_HEADER("skills.top-period-header", "<h:'Top'> <value><board><subtext>, <period>"),
    TOP_PERIOD_LINE("skills.top-period-line", "<dim><position>. <body><value><player><dim> - <value><score>"),
    BOARD_TOTAL("board.total", "Total level"),
    BOARD_AVERAGE("board.average", "Average level"),
    PERIOD_ALLTIME("period.alltime", "all time"),
    PERIOD_MONTHLY("period.monthly", "this month"),
    PERIOD_WEEKLY("period.weekly", "this week"),
    PERIOD_DAILY("period.daily", "today"),
    PLACEHOLDER_NOBODY("placeholder.nobody", "Nobody"),
    PLACEHOLDER_NONE("placeholder.none", "-"),
    PLACEHOLDER_RESETS_DAYS("placeholder.resets.days", "<days>d <hours>h"),
    PLACEHOLDER_RESETS_HOURS("placeholder.resets.hours", "<hours>h <minutes>m"),
    PLACEHOLDER_RESETS_MINUTES("placeholder.resets.minutes", "<minutes>m"),
    SKILL_CHOSEN("skills.chosen", "<tag:'SKILLS'> <body>You now earn in <value><skill><body>."),

    POINTS_DISABLED("points.disabled", "<etag:'ERROR'> <body>This server does not have skill points turned on."),
    POINTS_UNKNOWN_ABILITY(
            "points.unknown-ability", "<etag:'ERROR'> <body>No ability is called <value><caps><ability></caps><body>."),
    POINTS_LOCKED(
            "points.locked",
            "<etag:'ERROR'> <body>You have not levelled far enough for <value><caps><ability></caps><body> yet."),
    POINTS_AT_MAXIMUM(
            "points.at-maximum", "<etag:'ERROR'> <body><value><caps><ability></caps><body> is as high as it goes."),
    POINTS_TOO_EXPENSIVE(
            "points.too-expensive",
            "<etag:'ERROR'> <body>That costs <value><cost><body> and you have <value><left><body>."),
    POINTS_BOUGHT(
            "points.bought",
            "<tag:'SKILLS'> <body><value><caps><ability></caps><body> is now level <value><now><body>."
                    + " <subtext>You have <value><left><subtext> left."),
    POINTS_REFUNDED(
            "points.refunded", "<tag:'SKILLS'> <body><value><points><body> points are back in <value><skill><body>."),
    POINTS_NOTHING_TO_REFUND(
            "points.nothing-to-refund", "<tag:'SKILLS'> <body>You have spent nothing in <value><skill><body>."),
    SKILL_CHOICE_FULL(
            "skills.choice-full",
            "<etag:'ERROR'> <body>You already earn in <value><chosen><body> skills, which is all this server allows you."),
    SKILL_NOT_EARNING(
            "skills.not-earning", "<etag:'ERROR'> <body>You do not earn in <value><skill><body> on this server."),
    GATE_ITEM(
            "skills.gate-item",
            "<etag:'ERROR'> <body>You need <value><skill><body> level <level><skill_level><body> to use this. You have <level><held><body>."),
    GATE_BLOCK(
            "skills.gate-block",
            "<etag:'ERROR'> <body>Your <value><skill><body> is not far enough along to break this yet."),
    ANTIFARM_PLACED("antifarm.placed", "you put this block here"),
    ANTIFARM_REPLACED("antifarm.replaced", "this spot was just broken"),
    ANTIFARM_BONE_MEAL("antifarm.bone-meal", "this was forced with bone meal"),
    ANTIFARM_GENERATED("antifarm.generated", "a generator made this block"),
    ANTIFARM_HEAT("antifarm.heat", "you have worked this spot hard"),
    ANTIFARM_PRESSURE("antifarm.pressure", "you have done a lot of this lately"),
    ANTIFARM_STILLNESS("antifarm.stillness", "you have not moved"),
    ANTIFARM_ADJACENCY("antifarm.adjacency", "you are working beside what you built"),
    ANTIFARM_FIELD_CYCLE("antifarm.field-cycle", "this grew on its own"),
    ANTIFARM_SPAWNER("antifarm.spawner", "this came out of a spawner"),
    LANGUAGE_CURRENT("language.current", "<tag:'SKILLS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'SKILLS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'SKILLS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'SKILLS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'SKILLS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'SKILLS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'SKILLS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'SKILLS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'SKILLS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'SKILLS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),
    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),
    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),
    MENU_MISSING(
            "menu.missing", "<etag:'ERROR'> <body>This server has no <value><menu><body> window. Its file is gone."),
    MENU_NONE("menu.none", "none"),
    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),
    MENU_BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    MENU_BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    MENU_BUTTON_LEVELS("menu.button.levels", "<accent>Level track"),
    MENU_BUTTON_SOURCES("menu.button.sources", "<accent>How it is earned"),
    MENU_BUTTON_ABILITIES("menu.button.abilities", "<accent>Abilities"),
    MENU_BUTTON_STATS("menu.button.stats", "<accent>Stats"),
    MENU_BUTTON_TOP("menu.button.top", "<accent>Leaderboard"),
    MENU_BUTTON_ANTIFARM("menu.button.antifarm", "<accent>Your earning rate"),
    MENU_BUTTON_SORTER("menu.button.sorter", "<accent>Sorted by <value><sorter>"),
    MENU_MAIN_TITLE("menu.main.title", "Skills"),
    MENU_SKILL_TITLE("menu.skill.title", "<skill>"),
    MENU_LEVELS_TITLE("menu.levels.title", "Level track"),
    MENU_SOURCES_TITLE("menu.sources.title", "How it is earned"),
    MENU_ABILITIES_TITLE("menu.abilities.title", "Abilities"),
    MENU_STATS_TITLE("menu.stats.title", "Stats"),
    MENU_TOP_TITLE("menu.top.title", "Leaderboard"),
    MENU_ANTIFARM_TITLE("menu.antifarm.title", "Your earning rate"),
    MENU_SORTER_EXPERIENCE("menu.sorter.experience", "most experience"),
    MENU_SORTER_NAME("menu.sorter.name", "name"),
    MENU_SORTER_TYPE("menu.sorter.type", "kind"),
    MENU_TOP_EMPTY_TITLE("menu.top.empty.title", "Nobody yet"),
    MENU_TOP_EMPTY_CRUMB("menu.top.empty.crumb", "Leaderboard"),
    MENU_TOP_EMPTY_DESCRIPTION(
            "menu.top.empty.description", "Nobody has earned anything here yet.\nThe first place is open."),
    MENU_ANTIFARM_FULL_TITLE("menu.antifarm.full.title", "Full rate"),
    MENU_ANTIFARM_FULL_CRUMB("menu.antifarm.full.crumb", "Earning rate"),
    MENU_ANTIFARM_FULL_DESCRIPTION(
            "menu.antifarm.full.description", "Nothing is holding you back.\nYou earn everything you are paid."),
    MENU_ABILITY_LOCKED("menu.ability.locked", "Locked"),
    MENU_ABILITY_OPEN("menu.ability.open", "Open"),
    MENU_ABILITY_SUPPRESSED("menu.ability.suppressed", "Held back by another ability"),
    MENU_LEVEL_REACHED("menu.level.reached", "Reached"),
    MENU_LEVEL_AHEAD("menu.level.ahead", "Ahead of you"),
    MENU_BUTTON_WORDS("menu.button.words", "<accent>Words"),
    MENU_EDITOR_TITLE("menu.editor.title", "Editor"),
    MENU_EDITOR_FILES_TITLE("menu.editor.files-title", "<editor_folder>"),
    MENU_EDITOR_KEYS_TITLE("menu.editor.keys-title", "<editor_file>"),
    MENU_EDITOR_LANGUAGES_TITLE("menu.editor.languages-title", "Words"),
    MENU_EDITOR_LINES_TITLE("menu.editor.lines-title", "<editor_language>"),
    MENU_EDITOR_EMPTY_TITLE("menu.editor.empty.title", "Nothing here"),
    MENU_EDITOR_EMPTY_CRUMB("menu.editor.empty.crumb", "Editor"),
    MENU_EDITOR_EMPTY_DESCRIPTION(
            "menu.editor.empty.description", "There is nothing to edit here.\nGo back and pick another one.");

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
