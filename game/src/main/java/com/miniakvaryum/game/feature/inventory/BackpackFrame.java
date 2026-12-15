package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * The big open backpack drawn behind the inventory (D-118): a blue backpack with a handle on top,
 * shoulder straps peeking out at the sides, a darker flap at the top where the tabs sit, a zipper
 * with a golden pull below the flap, and the light inside of the bag where the things lie in
 * little boxes. Drawn in code from rounded shapes; the pieces are made once and only moved when
 * the size changes.
 *
 * <p>{@link #CONTENT_TOP}, {@link #CONTENT_SIDE} and {@link #CONTENT_BOTTOM} say where the inside
 * of the bag is; {@link #FLAP_HEIGHT} is the strip at the top for the tabs.
 */
final class BackpackFrame extends Group {

    /** Height of the flap at the top; the tabs stand on it. */
    static final float FLAP_HEIGHT = 92f;
    /** From the top edge down to the inside of the bag (flap and zipper). */
    static final float CONTENT_TOP = FLAP_HEIGHT + 30f;
    /** Room for the blue edge of the bag left and right of the inside. */
    static final float CONTENT_SIDE = 46f;
    /** Room for the blue edge at the bottom. */
    static final float CONTENT_BOTTOM = 36f;

    /** How far the handle sticks out above the top edge. */
    static final float HANDLE_ROOM = 34f;

    private static final float HANDLE_WIDTH = 150f;
    private static final float HANDLE_THICK = 16f;
    private static final float STRAP_WIDTH = 46f;
    private static final float INSIDE_INSET = 22f;
    private static final float PULL_WIDTH = 46f;
    private static final float PULL_HEIGHT = 30f;

    private static final Color INK = Color.valueOf("24283F");
    private static final Color BAG = Color.valueOf("3FA7D6");
    private static final Color BAG_DARK = Color.valueOf("2E86B5");
    private static final Color INSIDE = Color.valueOf("A9DAF2");
    private static final Color GOLD = Color.valueOf("FFC93C");
    private static final Color SHINE = new Color(1f, 1f, 1f, 0.35f);

    private final Image[] straps = new Image[2];
    private final Image[] strapEdges = new Image[2];
    /** The handle as an arch of three bars (left, right, top): their dark edges first, then the blue. */
    private final Image[] handleEdges = new Image[3];
    private final Image[] handleBars = new Image[3];
    private final Image bodyEdge;
    private final Image body;
    private final Image flap;
    private final Image zipper;
    private final Image pullEdge;
    private final Image pull;
    private final Image insideEdge;
    private final Image inside;
    private final Image shine;

    BackpackFrame(Skin skin, ShapeTextures shapes) {
        setTouchable(Touchable.disabled);
        for (int i = 0; i < 2; i++) {
            strapEdges[i] = add(UiSkin.rounded(skin, INK, 20));
            straps[i] = add(UiSkin.rounded(skin, BAG_DARK, 16));
        }
        // Sap üç çubuktan bir kemer: ortası boş kalır, arkadaki akvaryum görünür.
        for (int i = 0; i < 3; i++) {
            handleEdges[i] = add(UiSkin.rounded(skin, INK, 12));
        }
        for (int i = 0; i < 3; i++) {
            handleBars[i] = add(UiSkin.rounded(skin, BAG_DARK, 8));
        }
        bodyEdge = add(UiSkin.rounded(skin, INK, 60));
        body = add(UiSkin.rounded(skin, BAG, 54));
        flap = add(UiSkin.rounded(skin, BAG_DARK, 48));
        Image line = new Image(shapes.rect(4, 4, INK));
        addActor(line);
        zipper = line;
        pullEdge = add(UiSkin.rounded(skin, INK, 9));
        pull = add(UiSkin.rounded(skin, GOLD, 7));
        insideEdge = add(UiSkin.rounded(skin, INK, 30));
        inside = add(UiSkin.rounded(skin, INSIDE, 26));
        shine = add(UiSkin.rounded(skin, SHINE, 10));
    }

    private Image add(Drawable drawable) {
        Image image = new Image(drawable);
        addActor(image);
        return image;
    }

    @Override
    protected void sizeChanged() {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        // Omuz askıları: çantanın iki yanından biraz dışarı taşar.
        float strapHeight = h * 0.7f;
        strapEdges[0].setBounds(-STRAP_WIDTH / 2f - 4f, h * 0.12f - 4f, STRAP_WIDTH + 8f, strapHeight + 8f);
        straps[0].setBounds(-STRAP_WIDTH / 2f, h * 0.12f, STRAP_WIDTH, strapHeight);
        strapEdges[1].setBounds(w - STRAP_WIDTH / 2f - 4f, h * 0.12f - 4f, STRAP_WIDTH + 8f, strapHeight + 8f);
        straps[1].setBounds(w - STRAP_WIDTH / 2f, h * 0.12f, STRAP_WIDTH, strapHeight);

        // Üstteki sap: yarısı çantanın arkasında kalır.
        float hx = (w - HANDLE_WIDTH) / 2f;
        float[][] bars = {
            {hx, h - 20f, HANDLE_THICK, HANDLE_ROOM + 16f},
            {hx + HANDLE_WIDTH - HANDLE_THICK, h - 20f, HANDLE_THICK, HANDLE_ROOM + 16f},
            {hx, h + HANDLE_ROOM - HANDLE_THICK, HANDLE_WIDTH, HANDLE_THICK},
        };
        for (int i = 0; i < 3; i++) {
            handleEdges[i].setBounds(bars[i][0] - 5f, bars[i][1] - 5f, bars[i][2] + 10f, bars[i][3] + 10f);
            handleBars[i].setBounds(bars[i][0], bars[i][1], bars[i][2], bars[i][3]);
        }

        bodyEdge.setBounds(-6f, -6f, w + 12f, h + 12f);
        body.setBounds(0f, 0f, w, h);
        flap.setBounds(6f, h - FLAP_HEIGHT - 6f, w - 12f, FLAP_HEIGHT);

        // Fermuar çizgisi ve altın çekeceği
        float zipY = h - FLAP_HEIGHT - 16f;
        zipper.setBounds(30f, zipY, w - 60f, 5f);
        float px = w * 0.72f;
        pullEdge.setBounds(px - 4f, zipY - PULL_HEIGHT / 2f - 2f, PULL_WIDTH + 8f, PULL_HEIGHT + 8f);
        pull.setBounds(px, zipY - PULL_HEIGHT / 2f + 2f, PULL_WIDTH, PULL_HEIGHT);

        // Çantanın içi: eşyaların kutucuklarda durduğu açık mavi alan
        float ix = CONTENT_SIDE - INSIDE_INSET;
        float iy = CONTENT_BOTTOM - INSIDE_INSET;
        float iw = w - ix * 2f;
        float ih = h - CONTENT_TOP + INSIDE_INSET - iy;
        insideEdge.setBounds(ix - 5f, iy - 5f, iw + 10f, ih + 10f);
        inside.setBounds(ix, iy, iw, ih);
        shine.setBounds(14f, h * 0.25f, 12f, h * 0.35f);
    }
}
