package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.Amount;
import com.miniakvaryum.game.core.ui.CabinLook;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.List;

/**
 * The four reward levels of the parent's reward guide (D-124), as four price-tag cards side by
 * side: a coloured head with the level and how long such a task takes, the coins (big) and the
 * food, a line, and a few example tasks. The values are draft prices from the price talk; the
 * parent still types any reward into the task form.
 */
final class RewardGuide {

    /** One level: its name, how long it takes, coins (as text, "30-50" is a range), food, examples. */
    private record Tier(String name, String time, String coins, int food, List<String> examples, Color color,
                        Color edge) {
    }

    private static final List<Tier> TIERS = List.of(
            new Tier(TasksStrings.TIER_SMALL, TasksStrings.TIER_SMALL_TIME, "5", 1,
                    TasksStrings.TIER_SMALL_EXAMPLES, CabinLook.GREEN, CabinLook.GREEN_DARK),
            new Tier(TasksStrings.TIER_MEDIUM, TasksStrings.TIER_MEDIUM_TIME, "10", 2,
                    TasksStrings.TIER_MEDIUM_EXAMPLES, CabinLook.BLUE, CabinLook.BLUE_DARK),
            new Tier(TasksStrings.TIER_BIG, TasksStrings.TIER_BIG_TIME, "20", 3,
                    TasksStrings.TIER_BIG_EXAMPLES, Color.valueOf("FFAA65"), Color.valueOf("D9772F")),
            new Tier(TasksStrings.TIER_SPECIAL, TasksStrings.TIER_SPECIAL_TIME, "30-50", 5,
                    TasksStrings.TIER_SPECIAL_EXAMPLES, Color.valueOf("A77BD8"), Color.valueOf("7651A8")));

    private static final float CARD_WIDTH = 246f;
    private static final float CARD_HEIGHT = 350f;
    private static final float HEAD_HEIGHT = 62f;
    private static final float COIN = 46f;
    private static final float FOOD = 28f;
    private static final float COIN_TEXT_SCALE = 1.25f;
    private static final float SMALL_TEXT_SCALE = 0.7f;
    private static final float EXAMPLE_SCALE = 0.8f;

    private RewardGuide() {
    }

    /** The four cards in one row. */
    static Table cards(Skin skin, ShapeTextures shapes) {
        Texture coin = Amount.icon(shapes, Amount.Kind.COIN);
        Texture food = Amount.icon(shapes, Amount.Kind.FOOD);
        Texture blank = shapes.rect(4, 4, Color.WHITE);
        Table row = new Table();
        for (Tier tier : TIERS) {
            row.add(card(skin, tier, coin, food, blank)).size(CARD_WIDTH, CARD_HEIGHT)
                    .pad(0f, UiConfig.GAP * 0.6f, 0f, UiConfig.GAP * 0.6f);
        }
        return row;
    }

    private static Table card(Skin skin, Tier tier, Texture coin, Texture food, Texture blank) {
        Table card = new Table();
        card.setBackground(UiSkin.outlined(skin, Color.WHITE, tier.edge(), 18, 3));
        card.top().pad(3f);

        Table head = new Table();
        head.setBackground(UiSkin.rounded(skin, tier.color(), 16));
        head.add(label(skin, tier.name(), "strong", Color.WHITE, 1f)).row();
        head.add(label(skin, tier.time(), "default", Color.WHITE, SMALL_TEXT_SCALE));
        card.add(head).growX().height(HEAD_HEIGHT).row();

        // Para resmi ve sayı birlikte ortalanır: "30-50" gibi uzun sayıda da iki yanda eşit boşluk kalır.
        Table coins = new Table();
        Image coinImage = new Image(coin);
        coinImage.setScaling(Scaling.fit);
        coins.add(coinImage).size(COIN).padRight(UiConfig.GAP / 2f);
        coins.add(label(skin, tier.coins(), UiSkin.HEADING, CabinLook.INK, COIN_TEXT_SCALE));
        card.add(coins).padTop(UiConfig.GAP * 1.2f).row();

        Table foodRow = new Table();
        Image foodImage = new Image(food);
        foodImage.setScaling(Scaling.fit);
        foodRow.add(foodImage).size(FOOD).padRight(UiConfig.GAP / 3f);
        foodRow.add(label(skin, String.format(TasksStrings.GUIDE_FOOD, tier.food()), "strong", UiTheme.TEXT_SOFT, 0.85f));
        card.add(foodRow).padTop(UiConfig.GAP / 2f).row();

        Image line = new Image(blank);
        line.setColor(CabinLook.RULE);
        card.add(line).width(CARD_WIDTH - UiConfig.GAP * 2.5f).height(2f).padTop(UiConfig.GAP).padBottom(UiConfig.GAP)
                .row();
        for (String example : tier.examples()) {
            Label text = label(skin, example, "default", CabinLook.INK, EXAMPLE_SCALE);
            text.setAlignment(Align.center);
            card.add(text).padBottom(UiConfig.GAP / 2f).row();
        }
        return card;
    }

    /** A label in its own colour; {@code scale} is on top of the font's normal size. */
    static Label label(Skin skin, String text, String font, Color color, float scale) {
        BitmapFont bitmapFont = skin.getFont(font);
        Label label = new Label(text, new Label.LabelStyle(bitmapFont, color));
        label.setFontScale(bitmapFont.getData().scaleX * scale);
        return label;
    }
}
