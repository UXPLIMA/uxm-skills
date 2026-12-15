package com.uxplima.skills.adapter.inbound.gui;

import java.util.Set;

import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class MenuWords {

    public static final Set<String> STYLED =
            Set.of("skill", "ability", "stat", "badge", "ability_description", "stat_description", "trait", "why");

    private MenuWords() {}

    public static CatalogueWords of(Messages messages, Styler styler) {
        return new CatalogueWords(messages, styler, CatalogueWords.Window.none(), STYLED);
    }
}
