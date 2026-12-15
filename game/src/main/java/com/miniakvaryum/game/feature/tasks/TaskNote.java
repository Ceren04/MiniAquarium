package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * A task as a coloured paper note pinned to the board (D-121): a soft shadow, the paper with a
 * dark edge, a red pin at the top and the task's contents on it. The note leans a little, as if
 * it was pinned by hand; buttons on it still work.
 */
final class TaskNote extends Group {

    private static final Color INK = Color.valueOf("24283F");
    private static final Color SHADOW = new Color(0f, 0f, 0f, 0.18f);
    private static final Color PIN = Color.valueOf("E5503E");
    private static final float EDGE = 3f;
    private static final float PIN_SIZE = 22f;

    /**
     * @param paper    paper colour
     * @param lean     degrees the note is turned (small, e.g. -1.5 to 1.5)
     * @param contents what is written on the note; it fills the note
     */
    TaskNote(Skin skin, ShapeTextures shapes, float width, float height, Color paper, float lean, Table contents) {
        setSize(width, height);
        setOrigin(Align.center);
        setRotation(lean);

        Image shadow = new Image(UiSkin.rounded(skin, SHADOW, 3));
        shadow.setBounds(4f, -6f, width, height);
        shadow.setTouchable(Touchable.disabled);
        addActor(shadow);
        Image edge = new Image(UiSkin.rounded(skin, INK, 4));
        edge.setBounds(0f, 0f, width, height);
        edge.setTouchable(Touchable.disabled);
        addActor(edge);
        Image sheet = new Image(UiSkin.rounded(skin, paper, 2));
        sheet.setBounds(EDGE, EDGE, width - EDGE * 2, height - EDGE * 2);
        sheet.setTouchable(Touchable.disabled);
        addActor(sheet);

        contents.setBounds(EDGE, EDGE, width - EDGE * 2, height - EDGE * 2 - PIN_SIZE / 3f);
        addActor(contents);

        // Kırmızı raptiye: koyu kenarlı daire, notun üst ortasında.
        Image pinEdge = new Image(shapes.circle(64, INK));
        pinEdge.setSize(PIN_SIZE, PIN_SIZE);
        pinEdge.setPosition(width / 2f, height - 4f, Align.center);
        pinEdge.setTouchable(Touchable.disabled);
        addActor(pinEdge);
        Image pin = new Image(shapes.circle(64, PIN));
        pin.setSize(PIN_SIZE - EDGE * 2, PIN_SIZE - EDGE * 2);
        pin.setPosition(width / 2f, height - 4f, Align.center);
        pin.setTouchable(Touchable.disabled);
        addActor(pin);
    }
}
