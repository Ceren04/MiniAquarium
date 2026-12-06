package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * Picture of the fish made from a complete part set (D-091).
 *
 * <p><b>TODO:</b> the real picture of the set fish is not made yet. Until then the plain fish
 * ({@link FishPicture}) stands here with a "TODO" sticker on it; the team draws the real one.
 */
final class SetFishPicture extends Group {

    SetFishPicture(ShapeTextures shapes, Skin skin, String set, float width, float height) {
        setSize(width, height);
        setTouchable(Touchable.disabled);
        // Gerçek resim gelene kadar düz balık görünür...
        addActor(new FishPicture(shapes, width, height));
        // ...üstünde de "TODO" etiketi durur.
        Label todo = new Label("TODO", skin, UiSkin.LIGHT);
        todo.setAlignment(Align.center);
        Group sticker = new Group();
        float w = todo.getPrefWidth() + 16f;
        float h = todo.getPrefHeight() + 4f;
        sticker.setSize(w, h);
        Image back = new Image(UiSkin.rounded(skin, UiTheme.ACCENT_DOWN));
        back.setSize(w, h);
        sticker.addActor(back);
        todo.setSize(w, h);
        sticker.addActor(todo);
        sticker.setPosition(width - w, height - h);
        addActor(sticker);
    }
}
