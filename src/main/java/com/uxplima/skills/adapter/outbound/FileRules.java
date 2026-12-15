package com.uxplima.skills.adapter.outbound;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.skills.adapter.outbound.content.ContentFiles;
import com.uxplima.skills.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarmSettings;
import com.uxplima.skills.domain.boost.BoostCalendar;
import com.uxplima.skills.domain.boost.Multipliers;
import com.uxplima.skills.domain.resource.ResourceCatalogue;
import com.uxplima.skills.domain.source.SourceCatalogue;

public final class FileRules implements RulesSource {

    private final PluginSettings settings;
    private final ContentFiles files;
    private final CurrencyCheck currencies;
    private final Consumer<List<String>> report;

    private volatile SkillCatalogue catalogue;
    private volatile SourceCatalogue sources;
    private volatile ResourceCatalogue resources;

    private volatile Choices choices = player -> Set.of();

    public FileRules(
            PluginSettings settings, Path dataFolder, CurrencyCheck currencies, Consumer<List<String>> report) {
        this.settings = Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.report = Objects.requireNonNull(report, "report");
        this.files =
                new ContentFiles(dataFolder, settings.current().defaultLocale().getLanguage(), currencies);
        this.catalogue = SkillCatalogue.empty();
        this.sources = SourceCatalogue.empty();
        this.resources = ResourceCatalogue.empty();
        reload();
    }

    public void reload() {
        SkillCatalogue read = files.read(settings.current().defaultCurve());
        SourceCatalogue table = files.readSources(settings.current().categories());
        ResourceCatalogue pools = files.readResources();
        this.catalogue = read;
        this.sources = table;
        this.resources = pools;
        List<String> problems = new java.util.ArrayList<>(read.problems());
        problems.addAll(table.problems());
        problems.addAll(pools.problems());
        problems.addAll(levelUpProblems());
        report.accept(List.copyOf(problems));
    }

    private List<String> levelUpProblems() {
        List<String> found = new java.util.ArrayList<>();
        for (String line : settings.current().levelUpActions()) {
            currencies.problemInAction(line).ifPresent(problem -> found.add("config.conf level-up.actions " + problem));
        }
        for (String line : settings.current().capstoneActions()) {
            currencies.problemInAction(line).ifPresent(problem -> found.add("config.conf capstone.actions " + problem));
        }
        return found;
    }

    @Override
    public SkillCatalogue catalogue() {
        return catalogue;
    }

    @Override
    public SourceCatalogue sources() {
        return sources;
    }

    @Override
    public ResourceCatalogue resources() {
        return resources;
    }

    @Override
    public AntiFarmSettings antiFarm() {
        return settings.current().antiFarm();
    }

    @Override
    public Multipliers multipliers() {
        return settings.current().multipliers();
    }

    @Override
    public BoostCalendar calendar() {
        return settings.current().calendar();
    }

    @Override
    public com.uxplima.skills.domain.points.PointRules points() {
        return settings.current().points();
    }

    @Override
    public Map<String, Integer> specialisationNodes() {
        return settings.current().specialisation().nodes();
    }

    @Override
    public int specialisationDefault() {
        return settings.current().specialisation().fallback();
    }

    @Override
    public List<String> levelUpActions() {
        return settings.current().levelUpActions();
    }

    @Override
    public List<String> capstoneActions() {
        return settings.current().capstoneActions();
    }

    @Override
    public boolean cancelledEventsPay() {
        return settings.current().cancelledEventsPay();
    }

    @Override
    public Set<SkillId> chosenSkills(UUID player) {
        Objects.requireNonNull(player, "player");
        return choices.chosen(player);
    }

    public void reading(Choices from) {
        this.choices = Objects.requireNonNull(from, "from");
    }

    @FunctionalInterface
    public interface Choices {

        Set<SkillId> chosen(UUID player);
    }
}
