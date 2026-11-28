package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.FinishResult;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;

/**
 * The end of a game, on the shell card of the trophy road: the stars fill one by one, "New
 * best!" when it is a record, the coins, and the buttons "Play again" and "Back" under the card.
 */
final class ResultCard extends Group {

    private static final float CARD_WIDTH = 380f;
    private static final float CARD_HEIGHT = 540f;
    private static final float CARD_BOTTOM = 150f;
    private static final float STAR = 92f;
    private static final float BUTTON_WIDTH = 220f;

    ResultCard(Skin skin, GamesPictures pictures, Sounds sounds, FinishResult result, String time,
            TextButton playAgain, TextButton back) {
        setSize(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        Image dim = new Image(GamesLook.fill(skin, GamesLook.DIM));
        dim.setFillParent(true);
        addActor(dim);

        float x = (UiConfig.VIEW_WIDTH - CARD_WIDTH) / 2f;
        Image card = new Image(pictures.card);
        card.setBounds(x, CARD_BOTTOM, CARD_WIDTH, CARD_HEIGHT);
        addActor(card);

        Table content = new Table();
        content.setBounds(x + 40, CARD_BOTTOM + 60, CARD_WIDTH - 80, CARD_HEIGHT - 130);
        content.top();
        Label praise = GamesLook.label(skin, GamesStrings.praise(result.stars()), 2.6f, GamesLook.NAVY);
        content.add(praise).padTop(UiConfig.GAP).row();

        Table stars = new Table();
        Image[] images = new Image[3];
        for (int i = 0; i < 3; i++) {
            images[i] = GamesLook.picture(pictures.starEmpty);
            stars.add(images[i]).size(STAR).pad(2);
        }
        content.add(stars).padTop(UiConfig.GAP * 2).row();

        Label best = GamesLook.label(skin, result.newBest() ? GamesStrings.NEW_BEST : "", 2f,
                new Color(0.90f, 0.45f, 0.05f, 1f));
        best.getColor().a = 0f;
        content.add(best).padTop(UiConfig.GAP).row();

        Table coins = new Table();
        coins.add(GamesLook.picture(pictures.coins)).size(64).padRight(UiConfig.GAP);
        coins.add(GamesLook.label(skin, String.format(GamesStrings.PLUS_COINS, result.coins()), 2.4f, GamesLook.NAVY));
        content.add(coins).padTop(UiConfig.GAP).row();
        if (time != null) {
            content.add(GamesLook.label(skin, String.format(GamesStrings.TIME, time), GamesLook.TEXT, GamesLook.SOFT))
                    .padTop(UiConfig.GAP / 2f);
        }
        addActor(content);

        Table buttons = new Table();
        buttons.setBounds(0, CARD_BOTTOM - UiConfig.MIN_TOUCH_SIZE - UiConfig.GAP * 3,
                UiConfig.VIEW_WIDTH, UiConfig.MIN_TOUCH_SIZE);
        buttons.add(back).size(BUTTON_WIDTH * 0.75f, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP * 2);
        buttons.add(playAgain).size(BUTTON_WIDTH, UiConfig.MIN_TOUCH_SIZE);
        addActor(buttons);

        // Appear, then fill the stars one by one.
        getColor().a = 0f;
        addAction(Actions.fadeIn(0.25f));
        card.setOrigin(Align.center);
        card.setScale(0.9f);
        card.addAction(Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut));
        float at = 0.5f;
        for (int i = 0; i < result.stars(); i++) {
            Image star = images[i];
            star.setOrigin(Align.center);
            star.addAction(Actions.sequence(Actions.delay(at + i * 0.45f),
                    Actions.run(() -> {
                        star.setDrawable(new TextureRegionDrawable(pictures.starFull));
                        sounds.play("ui/star");
                    }),
                    Actions.scaleTo(1.35f, 1.35f, 0.12f), Actions.scaleTo(1f, 1f, 0.2f, Interpolation.swingOut)));
        }
        best.addAction(Actions.sequence(Actions.delay(at + result.stars() * 0.45f + 0.1f), Actions.fadeIn(0.3f)));
    }
}
