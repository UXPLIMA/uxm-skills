package com.uxplima.skills.bootstrap;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.migration.MigrationResources;

final class SchemaMigrations {

    static final String MIGRATIONS = "db/migration";

    private SchemaMigrations() {}

    static List<Migration> load(ClassLoader classLoader) {
        Objects.requireNonNull(classLoader, "classLoader");
        List<Migration> found = MigrationResources.load(classLoader, MIGRATIONS);
        if (found.isEmpty()) {
            throw new IllegalStateException("No schema migration was found under " + MIGRATIONS
                    + ". uxmSkills will not start without its tables.");
        }
        return List.copyOf(found);
    }
}
