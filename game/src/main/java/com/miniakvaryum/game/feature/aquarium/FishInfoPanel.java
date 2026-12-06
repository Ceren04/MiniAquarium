package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.mood.api.MoodService;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * The info card of one fish (D-090, D-091): shown only after a tap on that fish, it floats next to it
 * (it stays there while it is open, D-093). It is small and shows everything as bars, so a child who cannot read numbers yet
 * still sees it: the mood (the score that combines the fish's own hunger and the dirt of the
 * aquarium), the hunger of this fish, and how good the water is. Each bar is green, yellow or red,
 * and its percentage stands next to it.
 *
 * <p>Below the bars, the skin row shows the fish's model (D-093) between two arrows; the arrows
 * switch to the previous or next model, and "3/12" tells which one it is.
 *
 * <p>It is a world layer in front of the dirt. The world does not get scene2d touches, so the aquarium's
 * tap handler asks {@link #arrowAt} and {@link #covers}: an arrow changes the model, a tap elsewhere on
 * the card does nothing, and a tap outside it closes it.
 */
final class FishInfoPanel extends Table {

    private static final float BAR_WIDTH = 104f;
    private static final float BAR_HEIGHT = 12f;
    private static final float TEXT_SCALE = 0.68f;
    private static final float ROW_GAP = 5f;
    /** Space under the top bar, which floats over the water. */
    private static final float TOP_BAR_SPACE = 92f;

    /** The fish picture in the skin row, and how far around an arrow a tap still counts. */
    private static final float SKIN_WIDTH = 60f;
    private static final float SKIN_HEIGHT = 38f;
    private static final float ARROW_GAP = 8f;
    private static final float ARROW_SLOP = 10f;

    private static final Color GOOD = UiTheme.SUCCESS;
    private static final Color OK = UiTheme.REWARD;
    private static final Color BAD = Color.valueOf("F07C6C");

    private final MoodService moods;
    private final WorldConfig world;
    private final ToIntFunction<FishEntity> levels;
    private final Function<FishEntity, String> names;

    private final Label title;
    private final Label moodNumber;
    private final Label hungerNumber;
    private final Label waterNumber;
    private final AquariumTextures textures;
    private final Image arrowLeft;
    private final Image arrowRight;
    private final Image skinPicture;
    private final Label skinNumber;
    private final Vector2 scratch = new Vector2();

    private FishEntity fish;

    // What the card shows now, so that it only changes text and size when a value changed
    // (-1: nothing shown yet).
    private int shownLevel = -1;
    private int shownMood = -1;
    private int shownHunger = -1;
    private int shownWater = -1;
    private int shownSkin = -1;

    /**
     * @param levels level of a fish
     * @param names  the name shown for a fish ("Fish 1" without a name)
     */
    FishInfoPanel(Skin skin, MoodService moods, WorldConfig world, ToIntFunction<FishEntity> levels,
            Function<FishEntity, String> names, AquariumTextures textures) {
        this.moods = moods;
        this.textures = textures;
        this.world = world;
        this.levels = levels;
        this.names = names;

        setBackground(UiSkin.rounded(skin, UiTheme.GLASS, UiTheme.RADIUS));
        pad(8f, 12f, 10f, 12f);
        setTouchable(Touchable.disabled);
        setVisible(false);

        title = label(skin, "", "default");
        moodNumber = label(skin, "", UiSkin.SOFT);
        hungerNumber = label(skin, "", UiSkin.SOFT);
        waterNumber = label(skin, "", UiSkin.SOFT);

        defaults().left();
        add(title).colspan(3).padBottom(2).row();
        addRow(skin, AquariumStrings.MOOD, this::moodRatio, this::moodColor, moodNumber);
        addRow(skin, AquariumStrings.HUNGER, this::hungerRatio, this::hungerColor, hungerNumber);
        addRow(skin, AquariumStrings.WATER, this::waterRatio, this::waterColor, waterNumber);

        // The skin row: arrows left and right of the fish's picture change its model (D-093).
        arrowLeft = new Image(textures.arrowLeft);
        arrowRight = new Image(textures.arrowRight);
        skinPicture = new Image();
        skinPicture.setScaling(Scaling.fit);
        skinNumber = label(skin, "", UiSkin.SOFT);
        Table picker = new Table();
        picker.add(arrowLeft).size(AquariumTextures.ARROW_WIDTH, AquariumTextures.ARROW_HEIGHT).padRight(ARROW_GAP);
        picker.add(skinPicture).size(SKIN_WIDTH, SKIN_HEIGHT);
        picker.add(arrowRight).size(AquariumTextures.ARROW_WIDTH, AquariumTextures.ARROW_HEIGHT).padLeft(ARROW_GAP);
        add(label(skin, AquariumStrings.SKIN, UiSkin.SOFT)).padTop(ROW_GAP).padRight(8);
        add(picker).padTop(ROW_GAP).padRight(6);
        add(skinNumber).right().minWidth(40).padTop(ROW_GAP).row();
    }

    private void addRow(Skin skin, String name, DoubleSupplier ratio, Supplier<Color> color, Label number) {
        add(label(skin, name, UiSkin.SOFT)).padTop(ROW_GAP).padRight(8);
        add(new Bar(skin, ratio, color)).size(BAR_WIDTH, BAR_HEIGHT).padTop(ROW_GAP).padRight(6);
        add(number).right().minWidth(40).padTop(ROW_GAP).row();
    }

    /** Shows the card for this fish. */
    void show(FishEntity fish) {
        this.fish = fish;
        shownLevel = -1;
        shownMood = -1;
        shownHunger = -1;
        shownWater = -1;
        shownSkin = -1;
        refresh();
        setVisible(true);
        placeNextToFish();
    }

    void hide() {
        fish = null;
        setVisible(false);
    }

    /**
     * Which skin arrow a tap at (x, y) hits, in the coordinates of the world: -1 the left one, +1 the
     * right one, 0 none (also when the card is closed). A tap a little next to an arrow still counts.
     */
    int arrowAt(float x, float y) {
        if (!isVisible() || fish == null) {
            return 0;
        }
        if (near(arrowLeft, x, y)) {
            return -1;
        }
        return near(arrowRight, x, y) ? 1 : 0;
    }

    /** Is (x, y), in world coordinates, on the open card? */
    boolean covers(float x, float y) {
        return isVisible() && x >= getX() && x <= getX() + getWidth() && y >= getY() && y <= getY() + getHeight();
    }

    private boolean near(Image arrow, float x, float y) {
        Vector2 corner = arrow.localToAscendantCoordinates(getParent(), scratch.set(0, 0));
        return x >= corner.x - ARROW_SLOP && x <= corner.x + arrow.getWidth() + ARROW_SLOP
                && y >= corner.y - ARROW_SLOP && y <= corner.y + arrow.getHeight() + ARROW_SLOP;
    }

    /** The fish whose card is open, or null. */
    FishEntity shownFish() {
        return fish;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (fish != null) {
            // The card stays where it opened, so a child can hit the skin arrows while the fish
            // swims on (D-093); the picture in the skin row shows which fish it belongs to.
            refresh();
        }
    }

    /** Updates the texts that changed; the bars read their values themselves when drawn. */
    private void refresh() {
        boolean changed = false;
        int level = levels.applyAsInt(fish);
        if (level != shownLevel) {
            shownLevel = level;
            title.setText(String.format(AquariumStrings.CARD_TITLE, names.apply(fish), level));
            changed = true;
        }
        int mood = FishInfoMath.percent(moodRatio());
        if (mood != shownMood) {
            shownMood = mood;
            moodNumber.setText(mood + "%");
            changed = true;
        }
        int hunger = FishInfoMath.percent(hungerRatio());
        if (hunger != shownHunger) {
            shownHunger = hunger;
            hungerNumber.setText(hunger + "%");
            changed = true;
        }
        int water = FishInfoMath.percent(waterRatio());
        if (water != shownWater) {
            shownWater = water;
            waterNumber.setText(water + "%");
            changed = true;
        }
        int type = FishModels.shownType(fish.fishType());
        if (type != shownSkin) {
            shownSkin = type;
            skinPicture.setDrawable(new TextureRegionDrawable(textures.model(type)));
            skinNumber.setText(type + "/" + FishModels.count());
            changed = true;
        }
        if (changed) {
            pack();
        }
    }

    /** Puts the card next to the fish, where it is when the card opens. */
    private void placeNextToFish() {
        Vec2 at = fish.state().position();
        float size = FishAnimationMath.levelScale(levels.applyAsInt(fish));
        FishInfoMath.Spot spot = FishInfoMath.place(at.x(), at.y(), size, getWidth(), getHeight(),
                world.worldWidth(), world.worldHeight() - TOP_BAR_SPACE, FishInfoMath.GAP);
        setPosition(spot.x(), spot.y());
    }

    private double moodRatio() {
        return fish == null ? 0 : moods.moodScore(fish.id()) / 100.0;
    }

    private double hungerRatio() {
        return fish == null ? 0 : moods.hunger(fish.id());
    }

    /**
     * How good the water is for the fish: full when clean, empty from the dirt level at which the dirt
     * alone makes the mood worst (75 % by default). It is the same scale the mood uses, so the mood bar
     * is the water bar times the not-hungry part (D-092).
     */
    private double waterRatio() {
        return 1 - moods.dirtShare();
    }

    private Color moodColor() {
        return fish == null ? OK : colorOf(FishInfoMath.moodTone(moods.moodOf(fish.id())));
    }

    private Color hungerColor() {
        return causeColor(hungerRatio());
    }

    private Color waterColor() {
        return causeColor(moods.dirtShare());
    }

    /** A cause is colored like the mood a fish would have with only this cause (D-092). */
    private Color causeColor(double part) {
        return colorOf(FishInfoMath.moodTone(moods.moodForScore(FishInfoMath.aloneScore(part))));
    }

    private static Color colorOf(FishInfoMath.Tone tone) {
        return switch (tone) {
            case GOOD -> GOOD;
            case OK -> OK;
            case BAD -> BAD;
        };
    }

    private static Label label(Skin skin, String text, String style) {
        Label label = new Label(text, skin, skin.has(style, Label.LabelStyle.class) ? style : "default");
        // setFontScale is absolute, and the skin's fonts already carry the scale of their size
        // (body 24, heading 30), so the card's smaller text scales from that.
        label.setFontScale(label.getStyle().font.getScaleX() * TEXT_SCALE);
        return label;
    }

    /** A rounded bar filled from the left; ratio and color are read every frame. */
    private static final class Bar extends Widget {
        private static final Color TRACK = UiTheme.withAlpha(UiTheme.PRIMARY_DARK, 0.18f);
        private static final int INSET = 2;

        private final Drawable track;
        private final Drawable fill;
        private final DoubleSupplier ratio;
        private final Supplier<Color> color;

        Bar(Skin skin, DoubleSupplier ratio, Supplier<Color> color) {
            int radius = (int) (BAR_HEIGHT / 2);
            this.track = UiSkin.rounded(skin, Color.WHITE, radius);
            this.fill = UiSkin.rounded(skin, Color.WHITE, radius - INSET);
            this.ratio = ratio;
            this.color = color;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            Color old = batch.getColor().cpy();
            float x = getX();
            float y = getY();
            float w = getWidth();
            float h = getHeight();
            batch.setColor(TRACK.r, TRACK.g, TRACK.b, TRACK.a * parentAlpha);
            track.draw(batch, x, y, w, h);

            float innerW = w - INSET * 2;
            float innerH = h - INSET * 2;
            float shown = innerW * MathUtils.clamp((float) ratio.getAsDouble(), 0f, 1f);
            if (shown > 0f) {
                Color c = color.get();
                batch.setColor(c.r, c.g, c.b, parentAlpha);
                batch.flush();
                if (clipBegin(x + INSET, y + INSET, shown, innerH)) {
                    fill.draw(batch, x + INSET, y + INSET, Math.max(shown, innerH), innerH);
                    batch.flush();
                    clipEnd();
                }
            }
            batch.setColor(old);
        }

        @Override
        public float getPrefWidth() {
            return BAR_WIDTH;
        }

        @Override
        public float getPrefHeight() {
            return BAR_HEIGHT;
        }
    }
}
