package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.count.CountGenerator;
import com.miniakvaryum.domain.feature.games.count.CountPuzzle;
import com.miniakvaryum.domain.feature.games.count.CountRound;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.ArrayList;
import java.util.List;

/**
 * B1 "Count the fish": glass jars with sea creatures; number bubbles float below. Drag a number to
 * the jar with that many creatures: it sticks to the jar's label and the creatures hop; on another
 * jar it floats back and counts as a mistake. Tapping a jar lights its creatures one by one, to
 * help counting. Two screens per game. The jars come from the domain ({@code CountGenerator}).
 */
final class CountGameScreen extends PlayScreen {

    private static final float JAR_TOP = 600f;
    private static final float MAX_JAR = 250f;
    private static final float JAR_GAP = 14f;
    private static final float JAR_RATIO = 492f / 512f;
    /** The water inside the jar picture, as parts of its width and height (from the bottom). */
    private static final float WATER_X0 = 0.11f;
    private static final float WATER_X1 = 0.89f;
    private static final float WATER_Y0 = 0.27f;
    private static final float WATER_Y1 = 0.83f;
    /** The white label on the jar: its center and size, as parts of the jar picture. */
    private static final float LABEL_X = 0.5f;
    private static final float LABEL_Y = 0.175f;
    private static final float LABEL_W = 0.30f;
    private static final float LABEL_H = 0.14f;
    /** Height of a digit of the 44 px number font, in pixels. */
    private static final float DIGIT_HEIGHT = 32f;
    private static final float BUBBLE = 92f;
    private static final float BUBBLE_Y = 100f;
    private static final Color GLOW = new Color(1f, 0.92f, 0.3f, 1f);

    private final Texture jarPicture;
    private final List<Group> jars = new ArrayList<>();
    private final List<List<Image>> creatures = new ArrayList<>();
    private final List<Group> bubbles = new ArrayList<>();
    private CountRound round;

    CountGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.COUNT_THE_FISH, pictures.sea(AgeGroup.SMART_FISH),
                Scene.sea(pictures, AgeGroup.SMART_FISH, flow.games()::isBedtime));
        jarPicture = pictures.file("games/count/jar.png");
    }

    @Override
    protected void newGame(GameRun run) {
        round = new CountRound(flow.games().counting().make(run.level(), flow.games().random()));
        progress(0, round.total());
        showScreen();
    }

    @Override
    protected void howToPlay() {
        int value = round.screen().jars().get(0).count();
        Group bubble = bubbles.stream().filter(b -> (Integer) b.getUserObject() == value).findFirst().orElseThrow();
        Group jar = jars.get(0);
        Vector2 from = bubble.localToStageCoordinates(new Vector2(BUBBLE / 2f, BUBBLE / 2f));
        Vector2 to = jar.localToStageCoordinates(new Vector2(jar.getWidth() / 2f, jar.getHeight() / 2f));
        showHand(HowToPlayHand.drag(pictures, from, to, pictures.bubble, BUBBLE * 0.8f, BUBBLE * 0.8f));
    }

    private void showScreen() {
        play.clearChildren();
        jars.clear();
        creatures.clear();
        bubbles.clear();
        CountPuzzle.Screen screen = round.screen();
        DragDrop drag = new DragDrop(this::dropped);
        drag.onPickUp(this::hideHand);

        int n = screen.jars().size();
        float width = Math.min(MAX_JAR, (UiConfig.VIEW_WIDTH - (n + 1) * JAR_GAP) / n);
        float height = width * JAR_RATIO;
        float left = (UiConfig.VIEW_WIDTH - n * width - (n - 1) * JAR_GAP) / 2f;
        for (int j = 0; j < n; j++) {
            Group jar = jar(screen.jars().get(j), width, height);
            jar.setPosition(left + j * (width + JAR_GAP), JAR_TOP - height);
            jar.setUserObject(j);
            int index = j;
            GamesLook.onTap(jar, () -> countAloud(index));
            play.addActor(jar);
            drag.addTarget(jar);
            jars.add(jar);
        }

        float gap = (UiConfig.VIEW_WIDTH - n * BUBBLE) / (n + 1);
        for (int b = 0; b < n; b++) {
            Group bubble = bubble(screen.bubbles().get(b));
            float x = gap + b * (BUBBLE + gap);
            float y = BUBBLE_Y + (b % 2) * 50f;
            bubble.setPosition(x, y);
            // The inside floats gently; the bubble itself stays free for the drag, which
            // does not pick up an item that is still moving.
            bubble.getChildren().get(0).addAction(Actions.forever(Actions.sequence(
                    Actions.moveBy(0, 8, 1.2f + b * 0.1f, Interpolation.sine),
                    Actions.moveBy(0, -8, 1.2f + b * 0.1f, Interpolation.sine))));
            play.addActor(bubble);
            drag.addItem(bubble);
            bubbles.add(bubble);
        }
    }

    private Group jar(CountPuzzle.Jar content, float width, float height) {
        Group jar = new Group();
        jar.setSize(width, height);
        Image glass = new Image(jarPicture);
        glass.setSize(width, height);
        glass.setTouchable(Touchable.disabled);
        jar.addActor(glass);
        float waterW = (WATER_X1 - WATER_X0) * width;
        float waterH = (WATER_Y1 - WATER_Y0) * height;
        float size = Math.min(waterW / CountGenerator.PER_ROW, waterH / CountGenerator.ROWS) * 1.05f;
        List<Image> inJar = new ArrayList<>();
        for (CountPuzzle.Creature c : content.creatures()) {
            Image creature = GamesLook.picture(pictures.file("games/count/count-" + c.kind() + ".png"));
            creature.setSize(size, size);
            creature.setPosition(WATER_X0 * width + c.x() * waterW, WATER_Y0 * height + c.y() * waterH, Align.center);
            creature.setOrigin(Align.center);
            creature.setTouchable(Touchable.disabled);
            jar.addActor(creature);
            inJar.add(creature);
        }
        creatures.add(inJar);
        return jar;
    }

    /** A bubble with a number; its only child is the inside (ball and number), which floats. */
    private Group bubble(int value) {
        Group bubble = new Group();
        bubble.setSize(BUBBLE, BUBBLE);
        bubble.setUserObject(value);
        Group inside = new Group();
        inside.setSize(BUBBLE, BUBBLE);
        inside.setTouchable(Touchable.disabled);
        Image ball = new Image(pictures.bubble);
        ball.setSize(BUBBLE, BUBBLE);
        inside.addActor(ball);
        Label number = GamesLook.label(skin, String.valueOf(value), 44f, GamesLook.NAVY);
        number.setBounds(0, 0, BUBBLE, BUBBLE);
        inside.addActor(number);
        bubble.addActor(inside);
        return bubble;
    }

    private boolean dropped(Actor item, Actor target) {
        int value = (Integer) item.getUserObject();
        int jar = (Integer) target.getUserObject();
        CountRound.Drop result = round.drop(value, jar);
        switch (result) {
            case WRONG -> {
                mistake();
                return false;
            }
            case IGNORED -> {
                return false;
            }
            default -> { }
        }
        right();
        progress(round.labelledTotal(), round.total());
        stick((Group) item, jars.get(jar), value);
        hop(jar);
        if (result == CountRound.Drop.GAME_DONE) {
            finish();
        } else if (result == CountRound.Drop.SCREEN_DONE) {
            play.addAction(Actions.sequence(Actions.delay(1.2f), Actions.run(this::showScreen)));
        }
        return true;
    }

    /** The number moves onto the label of the jar and stays there. */
    private void stick(Group bubble, Group jar, int value) {
        bubble.setTouchable(Touchable.disabled);
        Group inside = (Group) bubble.getChildren().get(0);
        inside.clearActions();
        inside.setPosition(0, 0);
        Vector2 label = jar.localToActorCoordinates(play, new Vector2(LABEL_X * jar.getWidth(),
                LABEL_Y * jar.getHeight()));
        // The number fits inside the label, also two digits on a small jar (D-131).
        Label number = (Label) inside.getChildren().get(1);
        float fitHeight = jar.getHeight() * LABEL_H * 0.72f / DIGIT_HEIGHT;
        float fitWidth = jar.getWidth() * LABEL_W * 0.8f / Math.max(1f, number.getPrefWidth());
        float scale = Math.min(0.8f, Math.min(fitHeight, fitWidth));
        bubble.setOrigin(Align.center);
        bubble.addAction(Actions.parallel(
                Actions.moveToAligned(label.x, label.y, Align.center, 0.25f),
                Actions.scaleTo(scale, scale, 0.25f)));
        // The bubble picture fades; the number stays on the white label.
        inside.getChildren().get(0).addAction(Actions.fadeOut(0.25f));
    }

    private void hop(int jar) {
        float delay = 0f;
        for (Image creature : creatures.get(jar)) {
            creature.addAction(Actions.sequence(Actions.delay(delay),
                    Actions.moveBy(0, 10, 0.12f, Interpolation.pow2Out),
                    Actions.moveBy(0, -10, 0.15f, Interpolation.bounceOut)));
            delay += 0.03f;
        }
    }

    /** Lights the creatures of a jar one after the other, to count along. */
    private void countAloud(int jar) {
        hideHand();
        float delay = 0f;
        for (Image creature : creatures.get(jar)) {
            creature.clearActions();
            creature.addAction(Actions.sequence(Actions.delay(delay),
                    Actions.parallel(Actions.color(GLOW, 0.1f), Actions.scaleTo(1.3f, 1.3f, 0.1f)),
                    Actions.delay(0.15f),
                    Actions.parallel(Actions.color(Color.WHITE, 0.2f), Actions.scaleTo(1f, 1f, 0.2f))));
            delay += 0.35f;
        }
    }
}
