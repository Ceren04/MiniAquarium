package com.miniakvaryum.game.feature.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.SettingsManager;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.badlogic.gdx.utils.Align;

/** Tablet-friendly settings with two large switches. */
final class SettingsScreen extends BaseScreen {

    private final UiContext ui;

    SettingsScreen(UiContext ui) {
        super(ui.skin());
        this.ui = ui;

        Table root = newRootTable();
        root.top();
        root.add(new Label(SettingsStrings.TITLE, skin, UiSkin.TITLE)).left().padBottom(UiConfig.GAP * 3).row();

        SettingsManager settings = ui.settings();
        root.add(toggle(SettingsStrings.MUSIC, settings.musicEnabled(),
                settings::setMusicEnabled)).size(520f, UiConfig.MIN_TOUCH_SIZE * 1.25f)
                .left().padBottom(UiConfig.GAP * 2).row();
        root.add(toggle(SettingsStrings.REDUCED_MOTION, settings.reducedMotion(),
                settings::setReducedMotion)).size(520f, UiConfig.MIN_TOUCH_SIZE * 1.25f)
                .left().expandY().top().row();

        root.add(button(SettingsStrings.BACK, UiSkin.SECONDARY, ui.nav()::back))
                .size(300f, UiConfig.MIN_TOUCH_SIZE * 1.25f).left().bottom();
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
