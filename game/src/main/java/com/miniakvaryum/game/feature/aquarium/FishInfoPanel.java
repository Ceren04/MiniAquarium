package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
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
 * The info card of one fish (D-097, D-098): shown only after a tap on that fish, it floats next to it
 * and follows it. It is small and shows everything as bars, so a child who cannot read numbers yet
 * still sees it: the mood (the score that combines the fish's own hunger and the dirt of the
 * aquarium), how full this fish is (D-101: full when just fed, empty after 24 h without food), and how good
 * the water is. Each bar is green, yellow or red,
 * and its percentage stands next to it.
 *
 * <p>It is a world layer in front of the dirt and is not touchable: a tap on it falls through to the
 * aquarium, which closes it.
 */
final class FishInfoPanel extends Table {

    private static final float BAR_WIDTH = 104f;
    private static final float BAR_HEIGHT = 12f;
    private static final float TEXT_SCALE = 0.68f;
    private static final float ROW_GAP = 5f;
    /** Space under the top bar, which floats over the water. */
    private static final float TOP_BAR_SPACE = 92f;

    private static final Color GOOD = UiTheme.SUCCESS;
    private static final Color OK = UiTheme.REWARD;
    private static final Color BAD = Color.valueOf("F07C6C");

    private final MoodService moods;
    private final WorldConfig world;
    private final ToIntFunction<FishEntity> levels;
    private final Function<FishEntity, String> names;

    private final Label title;
    private final Label moodNumber;
    private final Label fullnessNumber;
    private final Label waterNumber;

    private FishEntity fish;

    // What the card shows now, so that it only changes text and size when a value changed
    // (-1: nothing shown yet).
    private int shownLevel = -1;
    private int shownMood = -1;
    private int shownFullness = -1;
    private int shownWater = -1;

    /**
     * @param levels level of a fish
     * @param names  the name shown for a fish ("Fish 1" without a name)
     */
    FishInfoPanel(Skin skin, MoodService moods, WorldConfig world, ToIntFunction<FishEntity> levels,
            Function<FishEntity, String> names) {
        this.moods = moods;
        this.world = world;
        this.levels = levels;
        this.names = names;

        setBackground(UiSkin.rounded(skin, UiTheme.GLASS, UiTheme.RADIUS));
        pad(8f, 12f, 10f, 12f);
        setTouchable(Touchable.disabled);
        setVisible(false);

        title = label(skin, "", "default");
        moodNumber = label(skin, "", UiSkin.SOFT);
        fullnessNumber = label(skin, "", UiSkin.SOFT);
        waterNumber = label(skin, "", UiSkin.SOFT);

        defaults().left();
        add(title).colspan(3).padBottom(2).row();
        addRow(skin, AquariumStrings.MOOD, this::moodRatio, this::moodColor, moodNumber);
        addRow(skin, AquariumStrings.FULLNESS, this::fullnessRatio, this::fullnessColor, fullnessNumber);
        addRow(skin, AquariumStrings.WATER, this::waterRatio, this::waterColor, waterNumber);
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
        shownFullness = -1;
        shownWater = -1;
        refresh();
        setVisible(true);
        follow();
    }

    void hide() {
        fish = null;
        setVisible(false);
    }

    /** The fish whose card is open, or null. */
    FishEntity shownFish() {
        return fish;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (fish != null) {
            refresh();
            follow();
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
        int fullness = FishInfoMath.percent(fullnessRatio());
        if (fullness != shownFullness) {
            shownFullness = fullness;
            fullnessNumber.setText(fullness + "%");
            changed = true;
        }
        int water = FishInfoMath.percent(waterRatio());
        if (water != shownWater) {
            shownWater = water;
            waterNumber.setText(water + "%");
            changed = true;
        }
        if (changed) {
            pack();
        }
    }

    private void follow() {
        Vec2 at = fish.state().position();
        float size = FishAnimationMath.levelScale(levels.applyAsInt(fish));
        FishInfoMath.Spot spot = FishInfoMath.place(at.x(), at.y(), size, getWidth(), getHeight(),
                world.worldWidth(), world.worldHeight() - TOP_BAR_SPACE, FishInfoMath.GAP);
        setPosition(spot.x(), spot.y());
    }

    private double moodRatio() {
        return fish == null ? 0 : moods.moodScore(fish.id()) / 100.0;
    }

    /** How full the fish is: 1 just fed, 0 after a full day without food (1 minus the hunger). */
    private double fullnessRatio() {
        return fish == null ? 0 : 1 - moods.hunger(fish.id());
    }

    /**
     * How good the water is for the fish: full when clean, empty from the dirt level at which the dirt
     * alone makes the mood worst (75 % by default). It is the same scale the mood uses, so the mood bar
     * is the water bar times the not-hungry part (D-099).
     */
    private double waterRatio() {
        return 1 - moods.dirtShare();
    }

    private Color moodColor() {
        return fish == null ? OK : colorOf(FishInfoMath.moodTone(moods.moodOf(fish.id())));
    }

    /** Colored by the hunger behind it: green while the hunger alone still leaves the fish happy. */
    private Color fullnessColor() {
        return fish == null ? OK : causeColor(moods.hunger(fish.id()));
    }

    private Color waterColor() {
        return causeColor(moods.dirtShare());
    }

    /** A cause is colored like the mood a fish would have with only this cause (D-099). */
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
