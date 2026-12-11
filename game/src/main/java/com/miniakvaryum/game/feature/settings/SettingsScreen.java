package com.miniakvaryum.game.feature.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.SettingsManager;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/** Tablet-friendly settings with two large switches, aligned like the Tasks screen. */
final class SettingsScreen extends BaseScreen {

    private static final float CONTENT_WIDTH = 1000f;
    private static final float CONTENT_HEIGHT = 496f;
    private static final float TOGGLE_WIDTH = 520f;
    private static final float TOGGLE_HEIGHT = UiConfig.MIN_TOUCH_SIZE * 1.25f;

    SettingsScreen(UiContext ui) {
        super(ui.skin());

        Table root = newRootTable();
        Label title = new Label(SettingsStrings.TITLE, skin, UiSkin.TITLE);
        title.setAlignment(Align.center);
        root.add(title).padBottom(UiConfig.GAP * 2).row();

        Table content = new Table();
        SettingsManager settings = ui.settings();
        content.add(toggle(SettingsStrings.MUSIC, settings.musicEnabled(),
                settings::setMusicEnabled)).size(TOGGLE_WIDTH, TOGGLE_HEIGHT)
                .padBottom(UiConfig.GAP * 2).row();
        content.add(toggle(SettingsStrings.REDUCED_MOTION, settings.reducedMotion(),
                settings::setReducedMotion)).size(TOGGLE_WIDTH, TOGGLE_HEIGHT);
        root.add(content).size(CONTENT_WIDTH, CONTENT_HEIGHT).padBottom(UiConfig.GAP * 2).row();

        root.add(button(SettingsStrings.BACK, UiSkin.SECONDARY, ui.nav()::back))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
    }

    private TextButton toggle(String label, boolean enabled, java.util.function.Consumer<Boolean> onChange) {
        TextButton toggle = new TextButton(value(label, enabled), skin, UiSkin.TOGGLE);
        toggle.setChecked(enabled);
        toggle.getLabel().setAlignment(Align.center);
        toggle.getLabel().setFontScale(SharpFont.scaleFor(skin, 36f));
        toggle.getLabel().setWrap(false);
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                boolean next = toggle.isChecked();
                toggle.setText(value(label, next));
                guarded(() -> onChange.accept(next));
            }
        });
        return toggle;
    }

    private static String value(String label, boolean enabled) {
        return label + ": " + (enabled ? SettingsStrings.ON : SettingsStrings.OFF);
    }
}
