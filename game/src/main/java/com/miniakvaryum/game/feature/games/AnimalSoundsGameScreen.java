package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.animals.Animal;
import com.miniakvaryum.domain.feature.games.animals.AnimalQuestion;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiTheme;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A1 "Who says that?": a seashell megaphone plays an animal sound and shows it in a speech bubble
 * ("Moo!"). The sound plays again one second after it ended, over and over until the right
 * animal is found (D-080); a tap on the megaphone plays it at once. Animals float below, each in a bubble. Drag
 * (or tap) the right animal into the big glowing stage bubble: it hops there and its name
 * appears ("Cow!"); a wrong one floats back, counts as a mistake and the sound plays again.
 * Eight sounds per game. Without a sound file (or sound output) the speech bubble alone is the
 * question (decision K-9).
 */
final class AnimalSoundsGameScreen extends PlayScreen {

    private static final float MEGAPHONE = 170f;
    private static final float STAGE = 250f;
    private static final float STAGE_X = 1000f;
    private static final float STAGE_Y = 450f;
    private static final float ANIMAL = 170f;
    private static final float ANIMAL_Y = 50f;
    private static final Color STAGE_GLOW = new Color(1f, 0.95f, 0.55f, 0.7f);

    /** Length of each sound file in seconds (measured from assets/sounds/animals). */
    private static final Map<Animal, Float> LENGTH = new EnumMap<>(Map.ofEntries(
            Map.entry(Animal.BEE, 1.9f), Map.entry(Animal.BIRD, 1.8f), Map.entry(Animal.CAT, 2.25f),
            Map.entry(Animal.COW, 2.0f), Map.entry(Animal.DOG, 1.45f), Map.entry(Animal.DUCK, 0.62f),
            Map.entry(Animal.GOAT, 0.75f), Map.entry(Animal.HORSE, 2.25f), Map.entry(Animal.LION, 1.5f),
            Map.entry(Animal.ROOSTER, 2.0f), Map.entry(Animal.SHEEP, 0.75f), Map.entry(Animal.SNAKE, 1.18f),
            Map.entry(Animal.WOLF, 2.62f)));
    private static final float PAUSE_SECONDS = 1f;

    private List<AnimalQuestion> questions;
    /** When the sound plays next (in seconds of the round), or -1 when it waits for nothing. */
    private float nextPlay = -1f;
    private int index;
    private boolean answered;
    private Group stage;
    private Image megaphone;
    private Label says;

    AnimalSoundsGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.WHO_SAYS_THAT, pictures.sea(AgeGroup.LITTLE_EXPLORERS),
                Scene.sea(pictures, AgeGroup.LITTLE_EXPLORERS, flow.games()::isBedtime));
    }

    @Override
    protected void newGame(GameRun run) {
        questions = flow.games().animals().make(run.level(), flow.games().random());
        index = 0;
        showQuestion();
    }

    @Override
    protected void howToPlay() {
        Animal answer = questions.get(0).answer();
        for (Actor a : play.getChildren()) {
            if (a.getUserObject() == answer) {
                Vector2 from = a.localToStageCoordinates(new Vector2(ANIMAL / 2f, ANIMAL / 2f));
                Vector2 to = stage.localToStageCoordinates(new Vector2(STAGE / 2f, STAGE / 2f));
                showHand(HowToPlayHand.drag(pictures, from, to, animalPicture(answer), ANIMAL * 0.6f, ANIMAL * 0.6f));
            }
        }
    }

    private com.badlogic.gdx.graphics.Texture animalPicture(Animal animal) {
        return pictures.file("games/sounds/animal-" + animal.file() + ".png");
    }

    private void showQuestion() {
        play.clearChildren();
        answered = false;
        progress(index, questions.size());
        AnimalQuestion q = questions.get(index);

        // The megaphone and its speech bubble.
        megaphone = GamesLook.picture(pictures.file("games/sounds/megaphone.png"));
        megaphone.setBounds(50f, 410f, MEGAPHONE, MEGAPHONE);
        megaphone.setOrigin(Align.center);
        GamesLook.onTap(megaphone, () -> {
            hideHand();
            playSound();
        });
        play.addActor(megaphone);
        Table bubble = new Table();
        bubble.setBackground(GamesLook.card(skin));
        bubble.pad(14, 28, 14, 28);
        says = GamesLook.label(skin, q.answer().says(), 44f, GamesLook.NAVY);
        bubble.add(says);
        bubble.pack();
        bubble.setPosition(240f, 495f - bubble.getHeight() / 2f);
        bubble.setTouchable(Touchable.disabled);
        play.addActor(bubble);

        // The stage: a big glowing bubble.
        stage = new Group();
        stage.setBounds(STAGE_X - STAGE / 2f, STAGE_Y - STAGE / 2f, STAGE, STAGE);
        stage.setOrigin(Align.center);
        Image glow = new Image(pictures.glow);
        glow.setBounds(-STAGE * 0.3f, -STAGE * 0.3f, STAGE * 1.6f, STAGE * 1.6f);
        glow.setColor(STAGE_GLOW);
        glow.setOrigin(Align.center);
        glow.addAction(Actions.forever(Actions.sequence(Actions.scaleTo(1.08f, 1.08f, 1f, Interpolation.sine),
                Actions.scaleTo(1f, 1f, 1f, Interpolation.sine))));
        stage.addActor(glow);
        Image ball = new Image(pictures.bubble);
        ball.setSize(STAGE, STAGE);
        stage.addActor(ball);
        stage.setTouchable(Touchable.disabled);
        play.addActor(stage);

        DragDrop drag = new DragDrop((item, target) -> answer(item));
        drag.addTarget(stage);
        drag.onPickUp(this::hideHand);
        drag.onTap(item -> {
            hideHand();
            if (!answer(item)) {
                shake(item);
            }
        });
        int n = q.options().size();
        float size = Math.min(ANIMAL, (UiConfig.VIEW_WIDTH - (n + 1) * 16f) / n);
        float gap = (UiConfig.VIEW_WIDTH - n * size) / (n + 1);
        for (int i = 0; i < n; i++) {
            Animal animal = q.options().get(i);
            Group one = animalBubble(animal, size);
            one.setPosition(gap + i * (size + gap), ANIMAL_Y + (i % 2) * 40f);
            one.getChildren().get(0).addAction(Actions.forever(Actions.sequence(
                    Actions.moveBy(0, 10, 1.3f + i * 0.12f, Interpolation.sine),
                    Actions.moveBy(0, -10, 1.3f + i * 0.12f, Interpolation.sine))));
            play.addActor(one);
            drag.addItem(one);
        }
        playSound();
    }

    /** An animal in its own bubble; the inside floats (the drag needs the outside still). */
    private Group animalBubble(Animal animal, float size) {
        Group one = new Group();
        one.setSize(size, size);
        one.setUserObject(animal);
        Group inside = new Group();
        inside.setSize(size, size);
        inside.setTouchable(Touchable.disabled);
        Image ball = new Image(pictures.bubble);
        ball.setSize(size, size);
        inside.addActor(ball);
        Image picture = GamesLook.picture(animalPicture(animal));
        picture.setBounds(size * 0.14f, size * 0.14f, size * 0.72f, size * 0.72f);
        inside.addActor(picture);
        one.addActor(inside);
        return one;
    }

    @Override
    protected void update(float delta) {
        super.update(delta);
        if (nextPlay >= 0f && !answered && elapsedSeconds() >= nextPlay) {
            playSound();
        }
    }

    /** Plays the sound of the current animal and plans the next time; the megaphone wiggles. */
    private void playSound() {
        if (index >= questions.size()) {
            nextPlay = -1f;
            return;
        }
        Animal animal = questions.get(index).answer();
        nextPlay = elapsedSeconds() + LENGTH.getOrDefault(animal, 2f) + PAUSE_SECONDS;
        sounds.stop("animals/" + animal.file());
        sounds.play("animals/" + animal.file());
        megaphone.clearActions();
        megaphone.setRotation(0);
        megaphone.addAction(Actions.repeat(3, Actions.sequence(Actions.rotateBy(8, 0.08f), Actions.rotateBy(-16, 0.16f),
                Actions.rotateBy(8, 0.08f))));
    }

    private boolean answer(Actor item) {
        if (answered) {
            return false;
        }
        AnimalQuestion q = questions.get(index);
        if (item.getUserObject() != q.answer()) {
            mistake();
            playSound();
            return false;
        }
        answered = true;
        nextPlay = -1f;
        sounds.stop("animals/" + q.answer().file());
        right();
        item.setTouchable(Touchable.disabled);
        Group inside = (Group) ((Group) item).getChildren().get(0);
        inside.clearActions();
        inside.setPosition(0, 0);
        item.setOrigin(Align.center);
        float scale = STAGE / item.getWidth();
        item.addAction(Actions.sequence(
                Actions.parallel(Actions.moveToAligned(STAGE_X, STAGE_Y, Align.center, 0.3f),
                        Actions.scaleTo(scale, scale, 0.3f)),
                Actions.moveBy(0, 30, 0.15f, Interpolation.pow2Out), Actions.moveBy(0, -30, 0.25f, Interpolation.bounceOut),
                Actions.moveBy(0, 18, 0.12f, Interpolation.pow2Out), Actions.moveBy(0, -18, 0.2f, Interpolation.bounceOut)));
        says.setText(q.answer().word());
        says.setColor(UiTheme.WARNING);
        index++;
        progress(index, questions.size());
        if (index == questions.size()) {
            finish();
        } else {
            play.addAction(Actions.sequence(Actions.delay(2f), Actions.run(this::showQuestion)));
        }
        return true;
    }

    private void shake(Actor item) {
        float x = item.getX();
        item.addAction(Actions.sequence(Actions.moveBy(10, 0, 0.05f), Actions.moveBy(-20, 0, 0.08f),
                Actions.moveBy(20, 0, 0.08f), Actions.moveBy(-10, 0, 0.05f), Actions.moveTo(x, item.getY())));
    }
}
