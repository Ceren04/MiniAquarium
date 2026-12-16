package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishNames;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Gives one fish a name (D-140), opened by "Name" on the fish card. The field only takes characters
 * that a name may have ({@link FishNames}) and that the game's font can draw, so what the child sees
 * is what is saved. An empty name gives the fish its number back ("Fish 2").
 */
final class FishNameScreen extends BaseScreen {

    static final String ID = "aquarium.name";

    private static final float FIELD_WIDTH = 520f;

    private final UiContext ui;
    private final AquariumWorld world;
    private final Supplier<FishEntity> target;
    private final Function<FishEntity, String> numberName;
    private final TextField field;
    private final Label hint;

    private FishEntity fish;

    /**
     * @param target     the fish to name, chosen just before this screen is shown
     * @param numberName the name a fish has without one of its own, for example "Fish 2"
     */
    FishNameScreen(UiContext ui, Supplier<FishEntity> target, Function<FishEntity, String> numberName) {
        super(ui.skin());
        this.ui = ui;
        this.world = ui.session().get(AquariumWorld.class);
        this.target = target;
        this.numberName = numberName;

        field = new TextField("", skin);
        field.setMaxLength(FishNames.MAX_LENGTH);
        field.setAlignment(Align.center);
        field.setTextFieldFilter((textField, c) -> FishNames.allowed(c)
                && textField.getStyle().font.getData().hasGlyph(c));
        field.setTextFieldListener((textField, c) -> {
            if (c == '\r' || c == '\n') {
                guarded(this::save);
            }
        });

        hint = new Label("", skin, UiSkin.SOFT);
        hint.setAlignment(Align.center);

        Table root = newRootTable();
        Label title = new Label(AquariumStrings.NAME_TITLE, skin, UiSkin.TITLE);
        title.setAlignment(Align.center);
        root.add(title).colspan(2).padBottom(UiConfig.GAP * 2).row();
        root.add(field).colspan(2).size(FIELD_WIDTH, UiTheme.BUTTON_HEIGHT).padBottom(UiConfig.GAP).row();
        root.add(hint).colspan(2).padBottom(UiConfig.GAP * 3).row();
        root.add(button(AquariumStrings.NAME_BACK, UiSkin.SECONDARY, this::close))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP);
        root.add(button(AquariumStrings.NAME_SAVE, this::save))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
    }

    @Override
    protected void onShow() {
        fish = target.get();
        if (fish == null) {
            ui.nav().back();
            return;
        }
        String name = fish.name();
        field.setText(name == null ? "" : name);
        field.setCursorPosition(field.getText().length());
        hint.setText(String.format(AquariumStrings.NAME_HINT, FishNames.MAX_LENGTH, numberName.apply(fish)));
        stage.setKeyboardFocus(field);
        // On a tablet the keyboard only opens by itself when the field is touched.
        Gdx.input.setOnscreenKeyboardVisible(true);
    }

    private void save() {
        if (fish != null && world.renameFish(fish.id(), field.getText())) {
            ui.session().requestSave();
        }
        close();
    }

    private void close() {
        Gdx.input.setOnscreenKeyboardVisible(false);
        stage.setKeyboardFocus(null);
        fish = null;
        ui.nav().back();
    }
}
