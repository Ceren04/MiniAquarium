package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Scaling;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * An amount of coins or food shown as a picture and a number ("[coin] 25") instead of the words
 * "Coins: 25" (D-111). The number is read every frame from a supplier, so it always shows the
 * current value; a fixed amount uses {@link #of}.
 */
public final class Amount extends Table {

    /** What is counted, with its picture (the same pictures as on the trophy road). */
    public enum Kind {
        COIN("trophies/coins.png", Color.GOLD),
        FOOD("trophies/food.png", Color.ORANGE);

        private final String picture;
        private final Color placeholder;

        Kind(String picture, Color placeholder) {
            this.picture = picture;
            this.placeholder = placeholder;
        }
    }

    private static final int PLACEHOLDER_SIZE = 32;
    private static final float ICON_GAP = 6f;

    private final Supplier<String> text;
    private final Label number;

    /**
     * @param text     the number to show, read every frame
     * @param iconSize height (and width) of the picture
     */
    public Amount(Skin skin, ShapeTextures shapes, Kind kind, Supplier<String> text, float iconSize) {
        this.text = Objects.requireNonNull(text, "text");
        Image icon = new Image(icon(shapes, kind));
        icon.setScaling(Scaling.fit);
        add(icon).size(iconSize).padRight(ICON_GAP);
        number = new Label(text.get(), skin);
        add(number);
    }

    /** A fixed amount, such as a task's reward. */
    public static Amount of(Skin skin, ShapeTextures shapes, Kind kind, long amount, float iconSize) {
        String fixed = String.valueOf(amount);
        return new Amount(skin, shapes, kind, () -> fixed, iconSize);
    }

    /** "[coin] 10  [food] 2": the reward of a task. */
    public static Table coinsAndFood(Skin skin, ShapeTextures shapes, long coins, long food, float iconSize) {
        Table both = new Table();
        both.left();
        both.add(of(skin, shapes, Kind.COIN, coins, iconSize)).padRight(iconSize / 2f);
        both.add(of(skin, shapes, Kind.FOOD, food, iconSize));
        return both;
    }

    /** The picture of coins or food; a colored circle if the file is missing. */
    public static Texture icon(ShapeTextures shapes, Kind kind) {
        return shapes.smoothFileOr(kind.picture, () -> shapes.circle(PLACEHOLDER_SIZE, kind.placeholder));
    }

    /** The number label, to change its color or size. */
    public Label number() {
        return number;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        String now = text.get();
        if (!now.contentEquals(number.getText())) {
            number.setText(now);
        }
    }
}
