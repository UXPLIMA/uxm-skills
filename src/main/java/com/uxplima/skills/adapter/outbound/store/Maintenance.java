package com.uxplima.skills.adapter.outbound.store;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.skills.adapter.outbound.AuraSkillsImport;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.uxmlib.storage.sql.Database;
import org.spongepowered.configurate.ConfigurateException;

public final class Maintenance {

    private final Database database;
    private final Tables tables;
    private final BackupFiles backups;
    private final ProgressRepository repository;
    private final RulesSource rules;
    private final AuraSkillsImport imports;
    private final Supplier<List<String>> runtime;

    public Maintenance(
            Database database,
            Tables tables,
            BackupFiles backups,
            ProgressRepository repository,
            RulesSource rules,
            AuraSkillsImport imports,
            Supplier<List<String>> runtime) {
        this.database = Objects.requireNonNull(database, "database");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.backups = Objects.requireNonNull(backups, "backups");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.imports = Objects.requireNonNull(imports, "imports");
        this.runtime = Objects.requireNonNull(runtime, "runtime");
    }

    public BackupFiles.Result backup(String reason, int keep) throws IOException, ConfigurateException {
        BackupFiles.Result written = backups.write(database, reason);
        backups.prune(keep);
        return written;
    }

    public BackupFiles.Result restore(Path file) throws ConfigurateException {
        return backups.read(
                database,
                file,
                (owner, progress) -> repository.apply(
                        owner,
                        progress.skill(),
                        row -> new SkillProgress(owner, progress.skill(), progress.experience())));
    }

    public BackupFiles.Result wipe(int keep) throws IOException, ConfigurateException {
        BackupFiles.Result written = backup("wipe", keep);
        database.inTransaction(sql -> {
            sql.execute("DELETE FROM " + tables.progress());
            sql.execute("DELETE FROM " + tables.ledger());
            sql.execute("DELETE FROM " + tables.boosts());
        });
        return written;
    }

    public record Imported(int players, int rows, List<String> problems) {

        public Imported {
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    public Imported importFrom(String folderName, int keep) throws IOException, ConfigurateException {
        backup("before-import", keep);
        AuraSkillsImport.Found found = imports.read(folderName);
        List<String> problems = new ArrayList<>(found.problems());
        int written = 0;
        for (AuraSkillsImport.Row row : found.rows()) {
            if (rules.catalogue().skill(row.skill()).filter(Skill::enabled).isEmpty()) {
                problems.add("the skill " + row.skill() + " is not one this server has, and it was skipped");
                continue;
            }
            repository.apply(
                    row.player(), row.skill(), held -> new SkillProgress(row.player(), row.skill(), row.experience()));
            written++;
        }
        return new Imported(found.players(), written, problems);
    }

    public Path diagnose(Path folder) throws IOException {
        Files.createDirectories(folder);
        Path file = folder.resolve("diagnostic-" + Instant.now().toEpochMilli() + ".txt");
        List<String> lines = new ArrayList<>();
        lines.add("uxmSkills diagnostic report");
        lines.add("written at " + Instant.now());
        lines.add("");
        lines.add("skills: " + rules.catalogue().enabledSkills().size() + " enabled of "
                + rules.catalogue().allSkills().size());
        lines.add("abilities: " + rules.catalogue().allAbilities().size());
        lines.add("stats: " + rules.catalogue().enabledStats().size());
        lines.add("source lines: " + rules.sources().size());
        lines.add("anti-farm: " + (rules.antiFarm().enabled() ? "on" : "off"));
        lines.add("rows: " + rowCount());
        lines.add("");
        lines.add("what the plugin is holding:");
        for (String line : runtime.get()) {
            lines.add("  " + line);
        }
        lines.add("");
        lines.add("problems the files reported:");
        List<String> problems = new ArrayList<>(rules.catalogue().problems());
        problems.addAll(rules.sources().problems());
        if (problems.isEmpty()) {
            lines.add("  none");
        } else {
            for (String problem : problems) {
                lines.add("  " + problem);
            }
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    private long rowCount() {
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT COUNT(*) AS total FROM " + tables.progress(),
                        statement -> {},
                        row -> row.getLong("total"))
                .orElse(0L));
    }
}
