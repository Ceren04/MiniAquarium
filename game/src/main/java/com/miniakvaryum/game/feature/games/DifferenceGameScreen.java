package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.difference.DifferenceContent;
import com.miniakvaryum.domain.feature.games.difference.DifferenceGenerator;
import com.miniakvaryum.domain.feature.games.difference.DifferencePuzzle;
import com.miniakvaryum.domain.feature.games.difference.DifferenceRound;
import com.miniakvaryum.domain.feature.games.difference.SceneItem;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;

/**
 * C1 "Spot the difference": two sea pictures side by side. A tap on a difference (in either
 * picture) circles it in both; a tap next to everything shows a small cross for a moment and
 * counts as a mistake. Three quick misses pause the taps for two seconds ("Look carefully!").
 * "Hint" (one mistake; Easy and Medium once, Hard twice): a dashed ring pulses around a difference. The rounds come from the domain
 * ({@link DifferenceGenerator}); this screen only draws them and passes the taps on.
 */
final class DifferenceGameScreen extends PlayScreen {

    private static final float PICTURE_WIDTH = DifferenceContent.WIDTH;
    private static final float PICTURE_HEIGHT = DifferenceContent.HEIGHT;
    private static final float PICTURE_Y = 130f;
    private static final float GAP = 30f;
    private static final float FRAME = 8f;
    private static final float CROSS = 46f;
    private static final float MISS_SECONDS = 0.6f;
    private static final float HINT_SECONDS = 3f;

    private final HueShift hues = new HueShift();
    private final Texture ring;
    private final Texture cross;
    private final Texture hintRing;
    private final Table[] sides = {new Table(), new Table()};
    private DifferenceRound round;
    private TextButton hint;

    DifferenceGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.SPOT_THE_DIFFERENCE, pictures.sea(AgeGroup.OCEAN_SCIENTISTS),
                Scene.sea(pictures, AgeGroup.OCEAN_SCIENTISTS, flow.games()::isBedtime));
        ring = pictures.file("games/difference/ring.png");
        cross = pictures.file("games/difference/cross.png");
        hintRing = pictures.file("games/difference/hint-ring.png");
    }

    @Override
    protected void newGame(GameRun run) {
        DifferencePuzzle puzzle = flow.games().differences().make(run.level(), flow.games().random());
        round = new DifferenceRound(puzzle, DifferenceRound.hintsOf(run.level())); // D-082
        progress(0, round.total());

        float left = (UiConfig.VIEW_WIDTH - 2 * PICTURE_WIDTH - GAP) / 2f;
        Texture background = pictures.file("games/difference/diff-bg-" + puzzle.background() + ".jpg");
        for (int side = 0; side < 2; side++) {
            float x = left + side * (PICTURE_WIDTH + GAP);
            Image frame = new Image(GamesLook.rounded(skin, Color.WHITE));
            frame.setBounds(x - FRAME, PICTURE_Y - FRAME, PICTURE_WIDTH + 2 * FRAME, PICTURE_HEIGHT + 2 * FRAME);
            frame.setTouchable(Touchable.disabled);
            play.addActor(frame);

            Table picture = sides[side];
            picture.clearChildren();
            picture.setBounds(x, PICTURE_Y, PICTURE_WIDTH, PICTURE_HEIGHT);
            // Items that grow for a difference are cut off at the edge of the picture.
            picture.setClip(true);
            picture.setTouchable(Touchable.enabled);
            Image back = new Image(background);
            back.setSize(PICTURE_WIDTH, PICTURE_HEIGHT);
            back.setTouchable(Touchable.disabled);
            picture.addActor(back);
            for (SceneItem item : side == 0 ? puzzle.left() : puzzle.right()) {
                picture.addActor(item(item));
            }
            picture.clearListeners();
            int tappedSide = side;
            picture.addListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float px, float py, int pointer, int button) {
                    guarded(() -> tapped(tappedSide, px, py));
                    return true;
                }
            });
            play.addActor(picture);
        }

        hint = null;
        if (round.hasHints()) {
            hint = button(hintText(), this::showHint);
            Table under = new Table();
            under.setBounds(0, 30, UiConfig.VIEW_WIDTH, UiConfig.MIN_TOUCH_SIZE);
            under.add(hint).size(180, UiConfig.MIN_TOUCH_SIZE);
            play.addActor(under);
        }
    }

    @Override
    protected void howToPlay() {
        SceneItem.Area first = round.puzzle().differences().get(0).area();
        Vector2 at = sides[1].localToStageCoordinates(new Vector2(first.centerX(), first.centerY()));
        showHand(HowToPlayHand.tap(pictures, at));
    }

    private Image item(SceneItem item) {
        String path = "games/difference/diff-" + item.item().name() + ".png";
        Texture texture = pictures.file(path);
        if (item.hue() != 0) {
            texture = hues.of(path, item.hue(), texture);
        }
        Image image = GamesLook.picture(texture);
        SceneItem.Area area = item.area();
        image.setBounds(area.x0(), area.y0(), area.x1() - area.x0(), area.y1() - area.y0());
        image.setOrigin(Align.center);
        if (item.turned()) {
            image.setScaleX(-1f);
        }
        image.setTouchable(Touchable.disabled);
        return image;
    }

    private void tapped(int side, float x, float y) {
        hideHand();
        if (round == null || round.done()) {
            return;
        }
        DifferenceRound.Tap tap = round.tap(x, y, elapsedSeconds());
        switch (tap.outcome()) {
            case FOUND -> {
                right();
                circle(tap.difference());
                progress(round.foundCount(), round.total());
                if (round.done()) {
                    finish();
                }
            }
            case MISS -> missAt(side, x, y);
            case MISS_AND_PAUSE -> {
                missAt(side, x, y);
                showMessage(GamesStrings.LOOK_CAREFULLY, 2f);
            }
            case ALREADY_FOUND, PAUSED -> {
                // Nothing happens (plan rule).
            }
        }
    }

    /** A ring around a found difference, in both pictures. */
    private void circle(int difference) {
        SceneItem.Area area = round.puzzle().differences().get(difference).area().grow(
                -DifferenceGenerator.TOUCH_MARGIN / 2f);
        float size = Math.max(area.x1() - area.x0(), area.y1() - area.y0()) + 10f;
        for (Table picture : sides) {
            Image mark = GamesLook.picture(ring);
            mark.setBounds(area.centerX() - size / 2f, area.centerY() - size / 2f, size, size);
            mark.setOrigin(Align.center);
            mark.setTouchable(Touchable.disabled);
            mark.setScale(0.3f);
            mark.addAction(Actions.scaleTo(1f, 1f, 0.25f, Interpolation.swingOut));
            picture.addActor(mark);
        }
    }

    /** A small cross where the finger was, for a moment; one mistake. */
    private void missAt(int side, float x, float y) {
        mistake();
        Image mark = GamesLook.picture(cross);
        mark.setBounds(x - CROSS / 2f, y - CROSS / 2f, CROSS, CROSS);
        mark.setTouchable(Touchable.disabled);
        mark.addAction(Actions.sequence(Actions.delay(MISS_SECONDS - 0.2f), Actions.fadeOut(0.2f),
                Actions.removeActor()));
        sides[side].addActor(mark);
    }

    /** A soft glow around a difference that was not found yet, for two seconds; one mistake. */
    private void showHint() {
        if (round == null || round.done()) {
            return;
        }
        round.hint().ifPresent(index -> {
            mistake();
            hint.setText(hintText());
            if (round.hintsLeft() == 0) {
                hint.setDisabled(true);
                hint.setTouchable(Touchable.disabled);
                hint.getColor().a = 0.45f;
            }
            SceneItem.Area area = round.puzzle().differences().get(index).area()
                    .grow(-DifferenceGenerator.TOUCH_MARGIN / 2f);
            float size = Math.max(area.x1() - area.x0(), area.y1() - area.y0()) + 16f;
            for (Table picture : sides) {
                Image mark = GamesLook.picture(hintRing);
                mark.setBounds(area.centerX() - size / 2f, area.centerY() - size / 2f, size, size);
                mark.setOrigin(Align.center);
                mark.setTouchable(Touchable.disabled);
                mark.getColor().a = 0f;
                mark.addAction(Actions.sequence(
                        Actions.fadeIn(0.2f),
                        Actions.repeat(3, Actions.sequence(
                                Actions.scaleTo(1.12f, 1.12f, HINT_SECONDS / 6f, Interpolation.sine),
                                Actions.scaleTo(1f, 1f, HINT_SECONDS / 6f, Interpolation.sine))),
                        Actions.fadeOut(0.3f), Actions.removeActor()));
                picture.addActor(mark);
            }
        });
    }

    /** "Hint (1)": how many are left. */
    private String hintText() {
        return GamesStrings.HINT + " (" + round.hintsLeft() + ")";
    }

    @Override
    public void dispose() {
        super.dispose();
        hues.dispose();
    }
}
