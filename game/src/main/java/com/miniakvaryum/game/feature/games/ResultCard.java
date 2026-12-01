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
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * The end of a game: a sea card with a ribbon ("Super!"), the stars filling one by one, "New
 * best!" when it is a record, the coins, and the buttons "Back" and "Play again" under the card.
 */
final class ResultCard extends Group {

    private static final float CARD_WIDTH = 440f;
    private static final float CARD_HEIGHT = 420f;
    private static final float CARD_BOTTOM = 175f;
    private static final float RIBBON_WIDTH = 520f;
    private static final float RIBBON_HEIGHT = 120f;
    private static final float STAR = 104f;
    private static final float BUTTON_WIDTH = 220f;
    /** "New best!": the warm coral of the tokens, dark enough to read on the card. */
    private static final Color ORANGE = UiTheme.WARNING;

    private final Image dim;
    private final Group panel = new Group();
    private final Table buttons = new Table();

    ResultCard(float width, float height, Skin skin, GamesPictures pictures, Sounds sounds, FinishResult result,
            String time, TextButton playAgain, TextButton back) {
        dim = new Image(GamesLook.fill(skin, GamesLook.DIM));
        addActor(dim);

        panel.setSize(RIBBON_WIDTH, CARD_HEIGHT + RIBBON_HEIGHT / 2f);
        panel.setOrigin(Align.center);
        addActor(panel);
        float cardX = (RIBBON_WIDTH - CARD_WIDTH) / 2f;
        Image card = new Image(pictures.card);
        card.setBounds(cardX, 0, CARD_WIDTH, CARD_HEIGHT);
        panel.addActor(card);
        Image ribbon = new Image(pictures.ribbon);
        float ribbonY = CARD_HEIGHT - RIBBON_HEIGHT / 2f - 10f;
        ribbon.setBounds(0, ribbonY, RIBBON_WIDTH, RIBBON_HEIGHT);
        panel.addActor(ribbon);
        // The text sits on the raised middle part of the ribbon, with a soft shadow.
        float textY = ribbonY + RIBBON_HEIGHT * 0.22f;
        float textHeight = RIBBON_HEIGHT * 0.78f;
        Label shadow = GamesLook.label(skin, GamesStrings.praise(result.stars()), 46f, GamesLook.SHADOW);
        shadow.setBounds(2, textY - 3, RIBBON_WIDTH, textHeight);
        panel.addActor(shadow);
        Label praise = GamesLook.label(skin, GamesStrings.praise(result.stars()), 46f, Color.WHITE);
        praise.setBounds(0, textY, RIBBON_WIDTH, textHeight);
        panel.addActor(praise);

        Table content = new Table();
        content.setBounds(cardX + 30, 80, CARD_WIDTH - 60, ribbonY - 80);
        content.top();
        Table stars = new Table();
        Image[] images = new Image[3];
        for (int i = 0; i < 3; i++) {
            images[i] = GamesLook.picture(pictures.starEmpty);
            stars.add(images[i]).size(STAR).pad(3);
        }
        content.add(stars).padTop(UiConfig.GAP).row();
        Label best = GamesLook.label(skin, result.newBest() ? GamesStrings.NEW_BEST : "", 30f, ORANGE);
        best.getColor().a = 0f;
        content.add(best).height(44).padTop(UiConfig.GAP / 2f).row();
        Table coins = new Table();
        coins.add(GamesLook.picture(pictures.coins)).size(60).padRight(UiConfig.GAP);
        coins.add(GamesLook.label(skin, String.format(GamesStrings.PLUS_COINS, result.coins()), 40f, GamesLook.NAVY));
        content.add(coins).row();
        if (time != null) {
            content.add(GamesLook.label(skin, String.format(GamesStrings.TIME, time), GamesLook.TEXT, GamesLook.SOFT))
                    .padTop(UiConfig.GAP / 2f);
        }
        panel.addActor(content);

        buttons.setHeight(UiConfig.MIN_TOUCH_SIZE);
        buttons.add(back).size(BUTTON_WIDTH * 0.75f, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP * 2);
        buttons.add(playAgain).size(BUTTON_WIDTH, UiConfig.MIN_TOUCH_SIZE);
        addActor(buttons);
        setSize(width, height);

        // Appear, then fill the stars one by one.
        getColor().a = 0f;
        addAction(Actions.fadeIn(0.25f));
        panel.setScale(0.85f);
        panel.addAction(Actions.scaleTo(1f, 1f, 0.35f, Interpolation.swingOut));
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

    /** Keeps the card in the middle of the screen, also after the window changed its size. */
    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        dim.setSize(getWidth(), getHeight());
        float bottom = CARD_BOTTOM + Math.max(0f, (getHeight() - UiConfig.VIEW_HEIGHT) / 2f);
        panel.setPosition((getWidth() - RIBBON_WIDTH) / 2f, bottom);
        buttons.setBounds(0, bottom - UiConfig.MIN_TOUCH_SIZE - UiConfig.GAP * 3, getWidth(), UiConfig.MIN_TOUCH_SIZE);
    }
}
