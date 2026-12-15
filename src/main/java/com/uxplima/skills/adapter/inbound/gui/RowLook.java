package com.uxplima.skills.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.skills.application.ViewProgress;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

final class RowLook {

    private static final String REACHED_ICON = "reached_icon";

    private static final String REACHED_TONE = "reached_tone";

    private static final String AHEAD_ICON = "ahead_icon";

    private static final String AHEAD_TONE = "ahead_tone";

    private static final String LOCKED_ICON = "locked_icon";

    private static final String LOCKED_TONE = "locked_tone";

    private static final String OPEN_TONE = "open_tone";

    private static final String SUPPRESSED_ICON = "suppressed_icon";

    private static final String SUPPRESSED_TONE = "suppressed_tone";

    private RowLook() {}

    static String levelIcon(MenuContext context, boolean reached) {
        return local(context, reached ? REACHED_ICON : AHEAD_ICON);
    }

    static String levelTone(MenuContext context, boolean reached) {
        return local(context, reached ? REACHED_TONE : AHEAD_TONE);
    }

    static String abilityIcon(MenuContext context, ViewProgress.AbilityView view) {
        Objects.requireNonNull(view, "view");
        if (!view.unlocked()) {
            return local(context, LOCKED_ICON);
        }
        return view.suppressed()
                ? local(context, SUPPRESSED_ICON)
                : view.ability().display().icon();
    }

    static String abilityTone(MenuContext context, ViewProgress.AbilityView view) {
        Objects.requireNonNull(view, "view");
        if (!view.unlocked()) {
            return local(context, LOCKED_TONE);
        }
        return local(context, view.suppressed() ? SUPPRESSED_TONE : OPEN_TONE);
    }

    static String abilityGlow(ViewProgress.AbilityView view) {
        Objects.requireNonNull(view, "view");
        return String.valueOf(view.unlocked() && !view.suppressed());
    }

    private static String local(MenuContext context, String name) {
        Objects.requireNonNull(context, "context");
        return context.localPlaceholders().getOrDefault(name, "");
    }
}
