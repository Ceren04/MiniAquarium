package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * What can come out of a surprise box, with each chance (D-145): a card in front of the darkened
 * shop with a scrolling list and "Close". The rows are built by the shop screen.
 */
final class ChancesPopup extends Group {

    private static final float WIDTH = 620f;
    private static final float LIST_HEIGHT = 420f;
    private static final Color DIM = new Color(0.04f, 0.10f, 0.18f, 0.55f);

    static void show(Stage stage, Skin skin, ShapeTextures shapes, String title, Table rows) {
        stage.addActor(new ChancesPopup(stage, skin, shapes, title, rows));
    }

    private ChancesPopup(Stage stage, Skin skin, ShapeTextures shapes, String title, Table rows) {
        setSize(stage.getWidth(), stage.getHeight());
        setTouchable(Touchable.enabled);
        Image dim = new Image(shapes.rect(4, 4, DIM));
        dim.setSize(getWidth(), getHeight());
        addActor(dim);

        Table box = new Table();
        box.setBackground(UiSkin.card(skin));
        box.pad(UiConfig.GAP * 1.5f);
        Label heading = new Label(title, skin, UiSkin.HEADING);
        heading.setAlignment(Align.center);
        box.add(heading).padBottom(UiConfig.GAP).row();
        rows.top();
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        box.add(scroll).width(WIDTH - UiConfig.GAP * 3).height(Math.min(LIST_HEIGHT, rows.getPrefHeight()))
                .padBottom(UiConfig.GAP).row();
        TextButton close = new TextButton(InventoryStrings.CLOSE, skin, UiSkin.SECONDARY);
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
            }
        });
        box.add(close).minSize(UiConfig.MIN_TOUCH_SIZE * 2.5f, UiConfig.MIN_TOUCH_SIZE);
        box.pack();
        box.setPosition(getWidth() / 2f, getHeight() / 2f, Align.center);
        addActor(box);
        stage.setScrollFocus(scroll);
    }
}
