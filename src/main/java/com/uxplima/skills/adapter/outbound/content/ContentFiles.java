package com.uxplima.skills.adapter.outbound.content;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import com.uxplima.skills.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.LevelSeries;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.Stat;
import com.uxplima.skills.domain.StatId;
import com.uxplima.skills.domain.resource.Resource;
import com.uxplima.skills.domain.resource.ResourceCatalogue;
import com.uxplima.skills.domain.resource.ResourceId;
import com.uxplima.skills.domain.source.SourceCatalogue;
import com.uxplima.skills.domain.source.SourceTable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class ContentFiles {

    private static final String SUFFIX = ".conf";
    private static final String SKILLS = "skills";
    private static final String ABILITIES = "abilities";
    private static final String STATS = "stats";
    private static final String SOURCES = "sources";
    private static final String RESOURCES = "resources";

    private final Path dataFolder;
    private final String fallbackLanguage;
    private final CurrencyCheck currencies;

    public ContentFiles(Path dataFolder, String fallbackLanguage, CurrencyCheck currencies) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.fallbackLanguage = Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
    }

    public SkillCatalogue read(LevelSeries defaultCurve) {
        Objects.requireNonNull(defaultCurve, "defaultCurve");
        List<String> problems = new ArrayList<>();
        List<Ability> abilities = readAbilities(problems);
        List<Stat> stats = readStats(problems);
        List<Skill> skills = readSkills(defaultCurve, problems);

        return SkillCatalogue.of(skills, abilities, stats, problems);
    }

    public SourceCatalogue readSources(Map<String, Set<String>> categories) {
        Objects.requireNonNull(categories, "categories");
        SourceFileReader reader = new SourceFileReader(categories);
        List<String> problems = new ArrayList<>();
        Map<SkillId, SourceTable> tables = new LinkedHashMap<>();
        for (Path file : filesIn(SOURCES, problems)) {
            String name = nameOf(file);
            try {
                SkillId skill = SkillId.of(name);
                tables.put(skill, reader.read(skill, load(file)));
            } catch (RuntimeException | ConfigurateException unreadable) {
                problems.add(skipped(SOURCES, name, unreadable));
            }
        }
        return SourceCatalogue.of(tables, problems);
    }

    public ResourceCatalogue readResources() {
        ResourceFileReader reader = new ResourceFileReader(fallbackLanguage);
        List<String> problems = new ArrayList<>();
        List<Resource> resources = new ArrayList<>();
        for (Path file : filesIn(RESOURCES, problems)) {
            String name = nameOf(file);
            try {
                resources.add(reader.read(ResourceId.of(name), load(file)));
            } catch (RuntimeException | ConfigurateException unreadable) {
                problems.add(skipped(RESOURCES, name, unreadable));
            }
        }
        return ResourceCatalogue.of(resources, problems);
    }

    public static LevelSeries shippedCurve() {
        return SkillFileReader.shippedCurve();
    }

    private List<Skill> readSkills(LevelSeries defaultCurve, List<String> problems) {
        SkillFileReader reader = new SkillFileReader(fallbackLanguage, currencies);
        List<Skill> skills = new ArrayList<>();
        for (Path file : filesIn(SKILLS, problems)) {
            String name = nameOf(file);
            try {
                skills.add(reader.read(SkillId.of(name), load(file), defaultCurve));
            } catch (FileProblems wrong) {
                for (String problem : wrong.problems()) {
                    problems.add(skipped(SKILLS, name, problem));
                }
            } catch (RuntimeException | ConfigurateException unreadable) {
                problems.add(skipped(SKILLS, name, unreadable));
            }
        }
        return skills;
    }

    private List<Ability> readAbilities(List<String> problems) {
        AbilityFileReader reader = new AbilityFileReader(fallbackLanguage, currencies);
        List<Ability> abilities = new ArrayList<>();
        for (Path file : filesIn(ABILITIES, problems)) {
            String name = nameOf(file);
            try {
                abilities.add(reader.read(AbilityId.of(name), load(file)));
            } catch (FileProblems wrong) {
                for (String problem : wrong.problems()) {
                    problems.add(skipped(ABILITIES, name, problem));
                }
            } catch (RuntimeException | ConfigurateException unreadable) {
                problems.add(skipped(ABILITIES, name, unreadable));
            }
        }
        return abilities;
    }

    private List<Stat> readStats(List<String> problems) {
        StatFileReader reader = new StatFileReader(fallbackLanguage);
        List<Stat> stats = new ArrayList<>();
        for (Path file : filesIn(STATS, problems)) {
            String name = nameOf(file);
            try {
                stats.add(reader.read(StatId.of(name), load(file)));
            } catch (RuntimeException | ConfigurateException unreadable) {
                problems.add(skipped(STATS, name, unreadable));
            }
        }
        return stats;
    }

    private static String skipped(String folder, String name, Exception why) {
        String said = why.getMessage();
        return skipped(folder, name, said == null ? why.getClass().getSimpleName() : said);
    }

    private static String skipped(String folder, String name, String problem) {
        return folder + "/" + name + SUFFIX + " was skipped: " + problem;
    }

    private static ConfigurationNode load(Path file) throws ConfigurateException {
        return HoconConfigurationLoader.builder().path(file).build().load();
    }

    private List<Path> filesIn(String folder, List<String> problems) {
        Path directory = dataFolder.resolve(folder);
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(directory)) {
            return entries.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(SUFFIX))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            problems.add("the folder " + folder + " cannot be read: " + unreadable.getMessage());
            return List.of();
        }
    }

    private static String nameOf(Path file) {
        String name = file.getFileName().toString();
        return name.substring(0, name.length() - SUFFIX.length());
    }
}
