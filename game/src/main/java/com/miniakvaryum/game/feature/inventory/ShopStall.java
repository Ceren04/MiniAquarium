package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * The wooden market stall drawn behind the shop (D-117): a plank back wall between two posts, a
 * red plank roof with round log ends, a wooden "SHOP" sign with a starfish and a shell, and a
 * stone ledge at the bottom. Everything is drawn in code from plain shapes; the pieces are made
 * once and only moved when the size changes, so a new window size makes no new textures.
 *
 * <p>The sign sticks out above the top edge of this group, into the empty middle of the header.
 * {@link #CONTENT_TOP}, {@link #CONTENT_SIDE} and {@link #CONTENT_BOTTOM} say how far the tabs and
 * cards must stay away from the edges.
 */
final class ShopStall extends Group {

    /** Room for the roof above the content. */
    static final float CONTENT_TOP = 78f;
    /** Room for a post left and right of the content. */
    static final float CONTENT_SIDE = 70f;
    /** Room for the stone ledge below the content. */
    static final float CONTENT_BOTTOM = 34f;

    private static final float ROOF_HEIGHT = 70f;
    private static final float ROOF_OVERHANG = 34f;
    private static final float POST_WIDTH = 50f;
    private static final float LEDGE_HEIGHT = 28f;
    private static final float LOG_SIZE = 62f;
    private static final float SIGN_WIDTH = 330f;
    private static final float SIGN_HEIGHT = 100f;
    private static final float SIGN_RISE = 64f;
    private static final float SIGN_DECOR = 66f;
    private static final int WALL_PLANKS = 26;
    /**
     * Scale of the "SHOP" text. Label.setFontScale replaces the font's own scale (UiFonts), so this
     * is the absolute scale of the baked font, the size the product owner approved.
     */
    private static final float SIGN_TEXT_SCALE = 1.35f;
    private static final int ROOF_PLANKS = 12;

    private static final Color WALL = Color.valueOf("6E4224");
    private static final Color WALL_LIGHT = Color.valueOf("7A4A29");
    private static final Color SEAM = Color.valueOf("46280F");
    private static final Color POST = Color.valueOf("87522C");
    private static final Color ROOF = Color.valueOf("B23428");
    private static final Color ROOF_DARK = Color.valueOf("8E2419");
    private static final Color ROOF_SHINE = Color.valueOf("D25A46");
    private static final Color LOG = Color.valueOf("8C562E");
    private static final Color LOG_RING = Color.valueOf("5A3418");
    private static final Color SIGN = Color.valueOf("96603A");
    private static final Color SIGN_EDGE = Color.valueOf("46280F");
    private static final Color SIGN_INNER = Color.valueOf("CDAA78");
    private static final Color GOLD = Color.valueOf("FFCD3C");
    private static final Color GOLD_SHADOW = Color.valueOf("6E3C0A");
    private static final Color STONE = Color.valueOf("787C84");
    private static final Color STONE_EDGE = Color.valueOf("464850");

    private final Image wall;
    private final Image[] planks = new Image[WALL_PLANKS];
    private final Image[] seams = new Image[WALL_PLANKS];
    private final Image leftPost;
    private final Image rightPost;
    private final Image[] roofShadows = new Image[ROOF_PLANKS];
    private final Image[] roofPlanks = new Image[ROOF_PLANKS];
    private final Image[] roofShines = new Image[ROOF_PLANKS];
    private final Image[] logs = new Image[2];
    private final Image[] logRings = new Image[2];
    private final Image[] logCores = new Image[2];
    private final Image ledge;
    private final Image ledgeTop;
    private final Image signEdge;
    private final Image sign;
    private final Image signInner;
    private final Image signFace;
    private final Label signShadow;
    private final Label signText;
    private final Image starfish;
    private final Image shell;

    ShopStall(Skin skin, ShapeTextures shapes, InventoryPictures pictures) {
        this(skin, shapes, pictures, true);
    }

    /**
     * @param withSign false for the little stall on the shop door, which has the title "Shop"
     *                 above it instead (D-119)
     */
    ShopStall(Skin skin, ShapeTextures shapes, InventoryPictures pictures, boolean withSign) {
        setTouchable(Touchable.disabled);
        Texture white = shapes.rect(4, 4, Color.WHITE);

        wall = add(new Image(white), WALL);
        for (int i = 0; i < WALL_PLANKS; i++) {
            // Tahtalar biraz farklı tonlarda, aralarında koyu bir çizgi var.
            planks[i] = add(new Image(white), i % 3 == 1 ? WALL_LIGHT : WALL);
            seams[i] = add(new Image(white), SEAM);
        }
        leftPost = add(new Image(UiSkin.rounded(skin, POST, 6)), Color.WHITE);
        rightPost = add(new Image(UiSkin.rounded(skin, POST, 6)), Color.WHITE);

        ledge = add(new Image(UiSkin.rounded(skin, STONE_EDGE, 10)), Color.WHITE);
        ledgeTop = add(new Image(UiSkin.rounded(skin, STONE, 8)), Color.WHITE);

        for (int i = 0; i < ROOF_PLANKS; i++) {
            roofShadows[i] = add(new Image(UiSkin.rounded(skin, ROOF_DARK, 8)), Color.WHITE);
            roofPlanks[i] = add(new Image(UiSkin.rounded(skin, ROOF, 6)), Color.WHITE);
            roofShines[i] = add(new Image(white), ROOF_SHINE);
        }
        Texture circle = shapes.circle(128, Color.WHITE);
        for (int i = 0; i < 2; i++) {
            logs[i] = add(new Image(circle), LOG_RING);
            logRings[i] = add(new Image(circle), LOG);
            logCores[i] = add(new Image(circle), LOG_RING);
        }

        signEdge = add(new Image(UiSkin.rounded(skin, SIGN_EDGE, 16)), Color.WHITE);
        sign = add(new Image(UiSkin.rounded(skin, SIGN, 12)), Color.WHITE);
        signInner = add(new Image(UiSkin.rounded(skin, SIGN_INNER, 10)), Color.WHITE);
        signFace = add(new Image(UiSkin.rounded(skin, SIGN, 9)), Color.WHITE);
        // Altın yazının arkasında koyu bir gölge kopyası: dış çizgi gibi görünür.
        Label.LabelStyle title = skin.get(UiSkin.TITLE_LIGHT, Label.LabelStyle.class);
        signShadow = new Label(InventoryStrings.SHOP.toUpperCase(), title);
        signShadow.setColor(GOLD_SHADOW);
        signShadow.setAlignment(Align.center);
        signShadow.setFontScale(SIGN_TEXT_SCALE);
        addActor(signShadow);
        signText = new Label(InventoryStrings.SHOP.toUpperCase(), title);
        signText.setColor(GOLD);
        signText.setAlignment(Align.center);
        signText.setFontScale(SIGN_TEXT_SCALE);
        addActor(signText);
        starfish = decor(pictures.item("deco.starfish"));
        shell = decor(pictures.item("deco.shell"));
        if (!withSign) {
            // Tabela ve yanındaki süsler gizlenir; çatı ve tezgâh aynı kalır.
            for (Actor part : new Actor[] {
                signEdge, sign, signInner, signFace, signShadow, signText, starfish, shell}) {
                part.setVisible(false);
            }
        }
    }

    private Image add(Image image, Color tint) {
        image.setColor(tint);
        addActor(image);
        return image;
    }

    private Image decor(Texture picture) {
        Image image = new Image(picture);
        image.setScaling(Scaling.fit);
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
        float roofBottom = h - ROOF_HEIGHT;

        // Arka duvar ve tahtaları
        float wallLeft = POST_WIDTH / 2f;
        float wallRight = w - POST_WIDTH / 2f;
        float wallTop = roofBottom + 10f;
        wall.setBounds(wallLeft, LEDGE_HEIGHT, wallRight - wallLeft, wallTop - LEDGE_HEIGHT);
        float plank = (wallRight - wallLeft) / WALL_PLANKS;
        for (int i = 0; i < WALL_PLANKS; i++) {
            planks[i].setBounds(wallLeft + i * plank, LEDGE_HEIGHT, plank, wallTop - LEDGE_HEIGHT);
            seams[i].setBounds(wallLeft + i * plank, LEDGE_HEIGHT, 2f, wallTop - LEDGE_HEIGHT);
        }

        // Direkler
        leftPost.setBounds(0f, 0f, POST_WIDTH, wallTop + 6f);
        rightPost.setBounds(w - POST_WIDTH, 0f, POST_WIDTH, wallTop + 6f);

        // Taş zemin
        ledge.setBounds(-ROOF_OVERHANG, -8f, w + ROOF_OVERHANG * 2, LEDGE_HEIGHT + 8f);
        ledgeTop.setBounds(-ROOF_OVERHANG + 3f, -5f, w + ROOF_OVERHANG * 2 - 6f, LEDGE_HEIGHT + 2f);

        // Çatı: biri yukarıda biri biraz aşağıda duran kırmızı tahtalar
        float roofLeft = -ROOF_OVERHANG;
        float roofPlank = (w + ROOF_OVERHANG * 2) / ROOF_PLANKS;
        for (int i = 0; i < ROOF_PLANKS; i++) {
            float x = roofLeft + i * roofPlank;
            float y = roofBottom + (i % 2 == 1 ? 0f : 6f);
            float ph = ROOF_HEIGHT - 6f;
            roofShadows[i].setBounds(x - 2f, y - 3f, roofPlank + 4f, ph + 4f);
            roofPlanks[i].setBounds(x, y, roofPlank, ph);
            roofShines[i].setBounds(x + 12f, y + ph - 18f, roofPlank - 24f, 3f);
        }

        // Çatının iki ucundaki kütükler
        float[] logX = {-ROOF_OVERHANG - LOG_SIZE / 3f, w + ROOF_OVERHANG - LOG_SIZE * 2f / 3f};
        for (int i = 0; i < 2; i++) {
            float y = roofBottom + (ROOF_HEIGHT - LOG_SIZE) / 2f + 6f;
            logs[i].setBounds(logX[i], y, LOG_SIZE, LOG_SIZE);
            logRings[i].setBounds(logX[i] + 4f, y + 4f, LOG_SIZE - 8f, LOG_SIZE - 8f);
            logCores[i].setBounds(logX[i] + LOG_SIZE * 0.3f, y + LOG_SIZE * 0.3f, LOG_SIZE * 0.4f, LOG_SIZE * 0.4f);
        }

        // Tabela: çatının ortasında, yukarı taşar
        float sx = (w - SIGN_WIDTH) / 2f;
        float sy = h - SIGN_HEIGHT + SIGN_RISE;
        signEdge.setBounds(sx - 5f, sy - 5f, SIGN_WIDTH + 10f, SIGN_HEIGHT + 10f);
        sign.setBounds(sx, sy, SIGN_WIDTH, SIGN_HEIGHT);
        signInner.setBounds(sx + 10f, sy + 10f, SIGN_WIDTH - 20f, SIGN_HEIGHT - 20f);
        signFace.setBounds(sx + 13f, sy + 13f, SIGN_WIDTH - 26f, SIGN_HEIGHT - 26f);
        signShadow.setBounds(sx + 3f, sy - 3f, SIGN_WIDTH, SIGN_HEIGHT);
        signText.setBounds(sx, sy, SIGN_WIDTH, SIGN_HEIGHT);
        starfish.setBounds(sx - SIGN_DECOR * 0.7f, sy + SIGN_HEIGHT - SIGN_DECOR * 0.8f, SIGN_DECOR, SIGN_DECOR);
        shell.setBounds(sx + SIGN_WIDTH - SIGN_DECOR * 0.25f, sy - 4f, SIGN_DECOR * 0.9f, SIGN_DECOR * 0.9f);
    }
}
