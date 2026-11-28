package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.monsters.Monster;
import com.miniakvaryum.domain.feature.games.monsters.MonsterGenerator;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A2 "Hungry sea monsters": monsters whose open mouth is a shape, each in a color, and below one
 * food piece at a time (a colored shape with a little face). Drag the piece into the mouth of the
 * monster with that shape and that color: it gulps and chews; on another monster the piece goes
 * back (one mistake). Every monster eats two pieces. The monsters are white pictures colored in
 * code; the games come from the domain ({@code MonsterGenerator}).
 */
final class MonsterGameScreen extends PlayScreen {

    private static final float MAX_MONSTER = 210f;
    private static final float TOP = 620f;
    private static final float FOOD = 112f;
    private static final float FOOD_X = (UiConfig.VIEW_WIDTH - FOOD) / 2f;
    private static final float FOOD_Y = 40f;
    /** The middle of the mouth in each picture, as parts of its width and height (from the bottom). */
    private static final Map<Monster.Shape, Vector2> MOUTH = new EnumMap<>(Map.of(
            Monster.Shape.CIRCLE, new Vector2(0.591f, 0.484f),
            Monster.Shape.TRIANGLE, new Vector2(0.569f, 0.331f),
            Monster.Shape.SQUARE, new Vector2(0.644f, 0.365f),
            Monster.Shape.RECTANGLE, new Vector2(0.669f, 0.325f),
            Monster.Shape.OVAL, new Vector2(0.663f, 0.445f)));

    private final List<Image> monsters = new ArrayList<>();
    private MonsterGenerator.Game game;
    private int eaten;
    private DragDrop drag;

    MonsterGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.HUNGRY_SEA_MONSTERS, pictures.sea(AgeGroup.LITTLE_EXPLORERS),
                Scene.sea(pictures, AgeGroup.LITTLE_EXPLORERS, flow.games()::isBedtime));
    }

    @Override
    protected void newGame(GameRun run) {
        game = flow.games().monsters().make(run.level(), flow.games().random());
        eaten = 0;
        monsters.clear();
        progress(0, game.food().size());
        drag = new DragDrop(this::dropped);
        drag.onPickUp(this::hideHand);

        int n = game.monsters().size();
        int perRow = n <= 5 ? n : (n + 1) / 2;
        int rows = (n + perRow - 1) / perRow;
        float size = Math.min(MAX_MONSTER, (UiConfig.VIEW_WIDTH - (perRow + 1) * 20f) / perRow);
        float height = size * 0.88f;
        for (int i = 0; i < n; i++) {
            int row = i / perRow;
            int inRow = Math.min(perRow, n - row * perRow);
            int column = i % perRow;
            float gap = (UiConfig.VIEW_WIDTH - inRow * size) / (inRow + 1);
            Monster m = game.monsters().get(i);
            Image monster = GamesLook.picture(pictures.file("games/monsters/monster-" + m.shape().file() + ".png"));
            Color.rgb888ToColor(monster.getColor(), m.color().rgb());
            float y = TOP - (row + 1) * (height + 14f) + (rows == 1 ? -60f : 0f);
            monster.setBounds(gap + column * (size + gap), y, size, height);
            monster.setOrigin(Align.bottom);
            monster.setUserObject(m);
            play.addActor(monster);
            drag.addTarget(monster);
            monsters.add(monster);
        }
        nextFood();
    }

    @Override
    protected void howToPlay() {
        Monster first = game.food().get(0);
        for (Image monster : monsters) {
            if (monster.getUserObject().equals(first)) {
                Vector2 to = mouth(monster);
                Vector2 from = play.localToStageCoordinates(new Vector2(FOOD_X + FOOD / 2f, FOOD_Y + FOOD / 2f));
                showHand(HowToPlayHand.drag(pictures, from, play.localToStageCoordinates(to),
                        foodPicture(first), FOOD * 0.7f, FOOD * 0.7f));
                return;
            }
        }
    }

    private Texture foodPicture(Monster m) {
        return pictures.file("games/monsters/food-" + m.shape().file() + ".png");
    }

    /** The middle of a monster's mouth, in play coordinates. */
    private static Vector2 mouth(Image monster) {
        Vector2 at = MOUTH.get(((Monster) monster.getUserObject()).shape());
        return new Vector2(monster.getX() + at.x * monster.getWidth(), monster.getY() + at.y * monster.getHeight());
    }

    private void nextFood() {
        if (eaten >= game.food().size()) {
            return;
        }
        Monster m = game.food().get(eaten);
        Image food = GamesLook.picture(foodPicture(m));
        Color.rgb888ToColor(food.getColor(), m.color().rgb());
        food.setBounds(FOOD_X, FOOD_Y, FOOD, FOOD);
        food.setUserObject(m);
        food.setOrigin(Align.center);
        food.setScale(0.2f);
        // Pops up; the drag can only take it once it stands still.
        food.addAction(Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut));
        play.addActor(food);
        drag.addItem(food);
    }

    private boolean dropped(Actor food, Actor target) {
        if (!food.getUserObject().equals(target.getUserObject())) {
            mistake();
            return false;
        }
        right();
        food.setTouchable(Touchable.disabled);
        Vector2 mouth = mouth((Image) target);
        food.addAction(Actions.sequence(
                Actions.parallel(Actions.moveToAligned(mouth.x, mouth.y, Align.center, 0.25f),
                        Actions.scaleTo(0.35f, 0.35f, 0.25f)),
                Actions.fadeOut(0.1f), Actions.removeActor()));
        // Gulp and chew.
        target.addAction(Actions.sequence(Actions.delay(0.3f), Actions.repeat(3, Actions.sequence(
                Actions.scaleTo(1.06f, 0.9f, 0.1f), Actions.scaleTo(0.97f, 1.05f, 0.1f))),
                Actions.scaleTo(1f, 1f, 0.1f), Actions.moveBy(0, 16, 0.12f, Interpolation.pow2Out),
                Actions.moveBy(0, -16, 0.2f, Interpolation.bounceOut)));
        eaten++;
        progress(eaten, game.food().size());
        if (eaten == game.food().size()) {
            finish();
        } else {
            play.addAction(Actions.sequence(Actions.delay(0.6f), Actions.run(this::nextFood)));
        }
        return true;
    }
}
