package com.uxplima.skills.domain;

import java.util.Objects;

public record Display(Localised name, Localised description, String icon, int menuSlot, String colour) {

    public static final String DEFAULT_COLOUR = "accent";

    public Display {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(colour, "colour");
        if (icon.isBlank()) {
            throw new IllegalArgumentException("an icon must not be blank");
        }
        if (menuSlot < 0) {
            throw new IllegalArgumentException("a menu slot must not be negative, got: " + menuSlot);
        }
        if (colour.isBlank()) {
            throw new IllegalArgumentException("a colour role must not be blank");
        }
    }

    public static Display of(String name, String icon, int menuSlot) {
        return new Display(Localised.of(name), Localised.of(""), icon, menuSlot, DEFAULT_COLOUR);
    }
}
