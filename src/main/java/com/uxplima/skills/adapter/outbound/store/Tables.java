package com.uxplima.skills.adapter.outbound.store;

import java.util.Objects;

import com.uxplima.uxmlib.storage.sql.StorageSettings;

public record Tables(String prefix) {

    public Tables {
        Objects.requireNonNull(prefix, "prefix");
        if (!prefix.matches("[A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("a table prefix holds letters, digits and underscores, got: " + prefix);
        }
    }

    public static Tables of(StorageSettings storage) {
        return new Tables(storage.tablePrefix());
    }

    public static Tables defaults() {
        return new Tables("uxmskills_");
    }

    public String progress() {
        return prefix + "progress";
    }

    public String names() {
        return prefix + "name";
    }

    public String ledger() {
        return prefix + "ledger";
    }

    public String boosts() {
        return prefix + "boost";
    }

    public String choices() {
        return prefix + "choice";
    }

    public String modifiers() {
        return prefix + "modifier";
    }

    public String resources() {
        return prefix + "resource";
    }

    public String points() {
        return prefix + "points";
    }

    public String board() {
        return prefix + "board";
    }
}
