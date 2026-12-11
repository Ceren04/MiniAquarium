package com.miniakvaryum.game.feature.settings;

import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;

/** UI feature for persistent tablet and presentation settings. */
public final class SettingsGameFeature implements GameFeature {

    public static final String SCREEN = "settings";

    @Override
    public String id() {
        return "settings";
    }

    @Override
    public void install(UiContext ui) {
        ui.nav().register(SCREEN, () -> new SettingsScreen(ui));
        ui.main().addButton(SettingsStrings.TITLE, () -> ui.nav().show(SCREEN));
    }
}
