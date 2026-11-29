package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.fishhome.FishHomeGenerator;
import com.miniakvaryum.domain.feature.games.fishhome.FishHomeGenerator.Fish;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A3 "Fish home": colored fish bowls on the sand of the sea and fish that swim below. Drag each fish into the
 * bowl of its color; it swims on in there and the bowl bounces. A wrong bowl sends the fish back
 * (one mistake). Easy 3 bowls and 6 fish; Medium 5 bowls and 10 fish, 4 on the screen at a time;
 * Hard 6 bowls and 18 fish, half of them spotted (the body color counts). The games come from the
 * domain ({@code FishHomeGenerator}).
 */
final class FishHomeGameScreen extends PlayScreen {

    private static final float FISH_WIDTH = 112f;
    private static final float FISH_HEIGHT = 84f;
    private static final float TANK_WIDTH = 200f;
    private static final float TANK_HEIGHT = 190f;

    private static final float IN_TANK = 0.45f;
    /** Where the bowls stand on the sand of the sea picture. */
    private static final float TABLE_TOP = 40f;

    private static final float FISH_Y = 330f;

    private final List<Fish> waiting = new ArrayList<>();
    private DragDrop drag;
    private int slots;
    private float[] slotX;
    private final Map<Actor, Integer> inTanks = new HashMap<>();
    private int placed;
    private int total;
    private Image firstFish;
    private Image firstTank;

    FishHomeGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.FISH_HOME, pictures.sea(AgeGroup.LITTLE_EXPLORERS),
                Scene.calmSea(pictures, AgeGroup.LITTLE_EXPLORERS, flow.games()::isBedtime));
    }

    private Texture fishPicture(Fish fish) {
        return pictures.file("games/fishhome/fish-" + (fish.spotted() ? "spotted-" : "") + fish.color().file() + ".png");
    }

    @Override
    protected void newGame(GameRun run) {
        FishHomeGenerator.Game game = flow.games().fishHomes().make(run.level(), flow.games().random());
        placed = 0;
        inTanks.clear();
        waiting.clear();
        waiting.addAll(game.fish());
        total = game.fish().size();
        progress(0, total);

        drag = new DragDrop(this::dropped);
        drag.onPickUp(this::hideHand);

        List<FishHomeGenerator.Color> tanks = game.tanks();
        float tankWidth = Math.min(TANK_WIDTH, (UiConfig.VIEW_WIDTH - (tanks.size() + 1) * 12f) / tanks.size());
        float tankHeight = tankWidth * TANK_HEIGHT / TANK_WIDTH;
        float tankGap = (UiConfig.VIEW_WIDTH - tanks.size() * tankWidth) / (tanks.size() + 1);
        firstTank = null;
        for (int i = 0; i < tanks.size(); i++) {
            Image tank = GamesLook.picture(pictures.file("games/fishhome/tank-" + tanks.get(i).file() + ".png"));
            tank.setBounds(tankGap + i * (tankWidth + tankGap), TABLE_TOP, tankWidth, tankHeight);
            tank.setUserObject(tanks.get(i));
            tank.setOrigin(Align.bottom);
            play.addActor(tank);
            drag.addTarget(tank);
            if (i == 0) {
                firstTank = tank;
            }
        }

        // The fish swim in a row; only a few at a time, the next one takes a free place.
        slots = game.visible();
        float fishGap = (UiConfig.VIEW_WIDTH - slots * FISH_WIDTH) / (slots + 1);
        slotX = new float[slots];
        firstFish = null;
        for (int i = 0; i < slots; i++) {
            slotX[i] = fishGap + i * (FISH_WIDTH + fishGap);
            nextFish(i);
        }
    }

    /** Puts the next waiting fish on a free place of the row. */
    private void nextFish(int slot) {
        if (waiting.isEmpty()) {
            return;
        }
        Fish fish = waiting.remove(0);
        Image one = GamesLook.picture(fishPicture(fish));
        one.setBounds(slotX[slot], FISH_Y + (slot % 2) * 30f, FISH_WIDTH, FISH_HEIGHT);
        one.setUserObject(fish);
        one.setName(String.valueOf(slot));
        one.getColor().a = 0f;
        one.addAction(Actions.fadeIn(0.3f));
        play.addActor(one);
        drag.addItem(one);
        if (firstFish == null && firstTank != null && fish.color() == firstTank.getUserObject()) {
            firstFish = one;
        }
    }

    @Override
    protected void howToPlay() {
        if (firstFish == null) {
            return;
        }
        Vector2 from = firstFish.localToStageCoordinates(new Vector2(FISH_WIDTH / 2f, FISH_HEIGHT / 2f));
        Vector2 to = firstTank.localToStageCoordinates(new Vector2(firstTank.getWidth() / 2f,
                firstTank.getHeight() / 2f));
        showHand(HowToPlayHand.drag(pictures, from, to, fishPicture((Fish) firstFish.getUserObject()), FISH_WIDTH,
                FISH_HEIGHT));
    }

    private boolean dropped(Actor fish, Actor tank) {
        if (((Fish) fish.getUserObject()).color() != tank.getUserObject()) {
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
        // The tank comes alive a little more with every fish.
        tank.addAction(Actions.sequence(Actions.scaleTo(1.06f, 0.95f, 0.1f), Actions.scaleTo(1f, 1f, 0.2f)));
        nextFish(Integer.parseInt(fish.getName()));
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
