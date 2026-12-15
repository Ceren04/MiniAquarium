package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * A small yes / no question in front of the screen: the screen behind goes dark and cannot be
 * touched until "Yes" or "No" is pressed.
 */
final class ConfirmPopup extends Group {

    private static final float WIDTH = 560f;
    private static final Color DIM = new Color(0.04f, 0.10f, 0.18f, 0.55f);

    /**
     * @param onYes runs after "Yes"; "No" only closes the question
     */
    static void show(Stage stage, Skin skin, ShapeTextures shapes, String question, Runnable onYes) {
        stage.addActor(new ConfirmPopup(stage, skin, shapes, question, onYes));
    }

    private ConfirmPopup(Stage stage, Skin skin, ShapeTextures shapes, String question, Runnable onYes) {
        setSize(stage.getWidth(), stage.getHeight());
        setTouchable(Touchable.enabled);

        // Arka planı karartır ve arkadaki düğmelere dokunulmasını engeller.
        Image dim = new Image(shapes.rect(4, 4, DIM));
        dim.setSize(getWidth(), getHeight());
        addActor(dim);

        Table box = new Table();
        box.setBackground(UiSkin.card(skin));
        box.pad(UiConfig.GAP * 2);
        Label text = new Label(question, skin, UiSkin.HEADING);
        text.setWrap(true);
        text.setAlignment(Align.center);
        box.add(text).width(WIDTH - UiConfig.GAP * 4).colspan(2).padBottom(UiConfig.GAP * 2).row();
        box.add(answer(skin, InventoryStrings.YES, UiSkin.REWARD, onYes))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2.5f, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP);
        box.add(answer(skin, InventoryStrings.NO, UiSkin.SECONDARY, () -> { }))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2.5f, UiConfig.MIN_TOUCH_SIZE);
        box.pack();
        box.setWidth(WIDTH);
        box.setPosition(getWidth() / 2f, getHeight() / 2f, Align.center);
        box.setTransform(true);
        box.setOrigin(Align.center);
        addActor(box);

        if (!UiMotion.reduced()) {
            // Kutu hafifçe büyüyerek açılır.
            box.setScale(0.85f);
            box.addAction(Actions.scaleTo(1f, 1f, 0.15f));
            getColor().a = 0f;
            addAction(Actions.fadeIn(0.15f));
        }
    }

    private TextButton answer(Skin skin, String text, String style, Runnable action) {
        TextButton button = new TextButton(text, skin, style);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
                action.run();
            }
        });
        return button;
    }
}
