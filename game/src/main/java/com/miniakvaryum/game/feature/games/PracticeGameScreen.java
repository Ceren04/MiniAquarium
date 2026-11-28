package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.practice.PracticePuzzle;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stands in for a learning game until it is built (step 1 of the games plan): each fish goes into
 * the tank of its color. It runs the whole frame for real (energy, mistakes, stars, coins, the
 * hand, drag and drop, sounds), so every game can be tried from the first day.
 */
final class PracticeGameScreen extends PlayScreen {

    private static final String[] COLORS = {"red", "blue", "yellow", "green", "purple", "orange"};
    private static final float FISH_WIDTH = 112f;
    private static final float FISH_HEIGHT = 84f;
    private static final float TANK_WIDTH = 200f;
    private static final float TANK_HEIGHT = 190f;

    private static final float IN_TANK = 0.45f;
    /** Where the bowls stand on the table of the room picture. */
    private static final float TABLE_TOP = 92f;

    private final Texture[] fishPictures = new Texture[COLORS.length];
    private final Texture[] tankPictures = new Texture[COLORS.length];
    private final Map<Actor, Integer> inTanks = new HashMap<>();
    private int placed;
    private int total;
    private Image firstFish;
    private Image firstTank;
    private int firstColor;

    PracticeGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds, GameId game) {
        super(flow, pictures, sounds, game, pictures.room, Scene.room(pictures, flow.games()::isBedtime));
        for (int c = 0; c < COLORS.length; c++) {
            fishPictures[c] = pictures.file("games/fishhome/fish-" + COLORS[c] + ".png");
            tankPictures[c] = pictures.file("games/fishhome/tank-" + COLORS[c] + ".png");
        }
    }

    @Override
    protected void newGame(GameRun run) {
        PracticePuzzle puzzle = PracticePuzzle.make(run.level(), flow.games().random());
        placed = 0;
        inTanks.clear();
        total = puzzle.fish().size();
        progress(0, total);

        Label note = GamesLook.label(skin, String.format(GamesStrings.PRACTICE, GamesStrings.game(game)),
                GamesLook.TEXT, GamesLook.NAVY);
        note.setBounds(0, PLAY_HEIGHT - 70, UiConfig.VIEW_WIDTH, 50);
        play.addActor(note);

        DragDrop drag = new DragDrop(this::dropped);
        drag.onPickUp(this::hideHand);

        List<Integer> tanks = puzzle.tanks();
        float tankGap = (UiConfig.VIEW_WIDTH - tanks.size() * TANK_WIDTH) / (tanks.size() + 1);
        for (int i = 0; i < tanks.size(); i++) {
            Image tank = GamesLook.picture(tankPictures[tanks.get(i)]);
            tank.setBounds(tankGap + i * (TANK_WIDTH + tankGap), TABLE_TOP, TANK_WIDTH, TANK_HEIGHT);
            tank.setUserObject(tanks.get(i));
            play.addActor(tank);
            drag.addTarget(tank);
            if (i == 0) {
                firstTank = tank;
            }
        }

        List<Integer> fish = puzzle.fish();
        float fishGap = (UiConfig.VIEW_WIDTH - fish.size() * FISH_WIDTH) / (fish.size() + 1);
        firstFish = null;
        for (int i = 0; i < fish.size(); i++) {
            Image one = GamesLook.picture(fishPictures[fish.get(i)]);
            one.setBounds(fishGap + i * (FISH_WIDTH + fishGap), 360, FISH_WIDTH, FISH_HEIGHT);
            one.setUserObject(fish.get(i));
            play.addActor(one);
            drag.addItem(one);
            if (firstFish == null && fish.get(i).equals(tanks.get(0))) {
                firstFish = one;
                firstColor = fish.get(i);
            }
        }
    }

    @Override
    protected void howToPlay() {
        Vector2 from = firstFish.localToStageCoordinates(new Vector2(FISH_WIDTH / 2f, FISH_HEIGHT / 2f));
        Vector2 to = firstTank.localToStageCoordinates(new Vector2(TANK_WIDTH / 2f, TANK_HEIGHT / 2f));
        showHand(HowToPlayHand.drag(pictures, from, to, fishPictures[firstColor], FISH_WIDTH, FISH_HEIGHT));
    }

    private boolean dropped(Actor fish, Actor tank) {
        if (!fish.getUserObject().equals(tank.getUserObject())) {
            mistake();
            return false;
        }
        right();
        fish.setTouchable(Touchable.disabled);
        int inTank = inTanks.merge(tank, 1, Integer::sum);
        fish.setOrigin(Align.center);
        // Into the water of the tank, then swim there.
        float waterY = tank.getY() + tank.getHeight() * (0.26f + ((inTank - 1) % 3) * 0.1f);
        float middleX = tank.getX() + tank.getWidth() / 2f;
        fish.addAction(Actions.sequence(
                Actions.parallel(
                        Actions.moveToAligned(middleX, waterY, Align.center, 0.25f),
                        Actions.scaleTo(IN_TANK, IN_TANK, 0.25f)),
                Actions.run(() -> fish.addAction(new SwimInTank(tank, waterY, inTank, this::sleeping)))));
        placed++;
        progress(placed, total);
        if (placed == total) {
            finish();
        }
        return true;
    }

    /**
     * Swims a fish from side to side in the water of its tank, turning at the glass and gently
     * going up and down. A new instance per fish (not from the action pool), so it can run forever.
     */
    private static final class SwimInTank extends Action {

        private static final float SPEED = 28f;
        private final float left;
        private final float right;
        private final float baseY;
        private final float speed;
        private float time;
        private int direction;

        private final java.util.function.BooleanSupplier sleeping;

        SwimInTank(Actor tank, float waterY, int number, java.util.function.BooleanSupplier sleeping) {
            this.sleeping = sleeping;
            left = tank.getX() + tank.getWidth() * 0.32f;
            right = tank.getX() + tank.getWidth() * 0.68f;
            baseY = waterY;
            speed = SPEED + number * 6f;
            direction = number % 2 == 0 ? -1 : 1;
            time = number * 0.7f;
        }

        @Override
        public boolean act(float delta) {
            if (sleeping.getAsBoolean()) {
                return false; // the fish sleeps
            }
            Actor fish = getActor();
            time += delta;
            float x = fish.getX(Align.center) + direction * speed * delta;
            if (x > right) {
                x = right;
                direction = -1;
            } else if (x < left) {
                x = left;
                direction = 1;
            }
            fish.setPosition(x, baseY + MathUtils.sin(time * 2f) * 4f, Align.center);
            fish.setScale(direction * IN_TANK, IN_TANK);
            return false;
        }
    }
}
