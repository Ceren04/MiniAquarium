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
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.sums.SumQuestion;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.ArrayList;
import java.util.List;

/**
 * B2 "Sea sums": "3 clownfish + 2 clownfish = ?" on a card in the middle, answer bubbles below.
 * Drag the right bubble into the question box, or tap it. Right: the creatures swim together and
 * the number appears, then the next question; wrong: the bubble floats back, one mistake. Eight
 * questions; in Hard half of them are digits and two ask for the missing number ("7 + ? = 12").
 * The questions come from the domain ({@code SumsGenerator}).
 */
final class SumsGameScreen extends PlayScreen {

    private static final float CARD_W = 1140f;
    private static final float CARD_H = 300f;
    private static final float CARD_Y = 250f;
    private static final float GROUP_W = 330f;
    private static final float CREATURE = 64f;
    private static final float BOX = 140f;
    private static final float BUBBLE = 100f;
    private static final float BUBBLE_Y = 70f;
    private static final Color BOX_COLOR = new Color(1f, 0.95f, 0.78f, 1f);
    private static final Color RIGHT_COLOR = new Color(0.35f, 0.78f, 0.45f, 1f);

    private final List<Image> creatures = new ArrayList<>();
    private List<SumQuestion> questions;
    private int index;
    private boolean answered;
    private Table box;
    private Label boxText;

    SumsGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.SEA_SUMS, pictures.sea(AgeGroup.SMART_FISH),
                Scene.sea(pictures, AgeGroup.SMART_FISH, flow.games()::isBedtime));
    }

    @Override
    protected void newGame(GameRun run) {
        questions = flow.games().sums().make(run.level(), flow.games().random());
        index = 0;
        showQuestion();
    }

    @Override
    protected void howToPlay() {
        Group right = null;
        for (Actor a : play.getChildren()) {
            if (a.getUserObject() instanceof Integer v && v == questions.get(0).answer()) {
                right = (Group) a;
            }
        }
        if (right == null) {
            return;
        }
        Vector2 from = right.localToStageCoordinates(new Vector2(BUBBLE / 2f, BUBBLE / 2f));
        Vector2 to = box.localToStageCoordinates(new Vector2(BOX / 2f, BOX / 2f));
        showHand(HowToPlayHand.drag(pictures, from, to, pictures.bubble, BUBBLE * 0.8f, BUBBLE * 0.8f));
    }

    private void showQuestion() {
        play.clearChildren();
        creatures.clear();
        answered = false;
        progress(index, questions.size());
        SumQuestion q = questions.get(index);

        Image card = new Image(GamesLook.card(skin));
        card.setBounds((UiConfig.VIEW_WIDTH - CARD_W) / 2f, CARD_Y, CARD_W, CARD_H);
        card.setTouchable(Touchable.disabled);
        play.addActor(card);

        float middle = CARD_Y + CARD_H / 2f;
        float x = (UiConfig.VIEW_WIDTH - CARD_W) / 2f + 30f;
        box = new Table();
        box.setBackground(GamesLook.rounded(skin, BOX_COLOR));
        boxText = GamesLook.label(skin, "?", 80f, GamesLook.NAVY);
        box.add(boxText).grow();
        box.setSize(BOX, BOX);
        box.setTransform(true);
        box.setOrigin(Align.center);
        if (q.pictures()) {
            x = group(q.a(), q.kind(), x, middle);
            x = sign("+", x, middle);
            x = group(q.b(), q.kind(), x, middle);
            x = sign("=", x, middle);
            box.setPosition(x + 10f, middle - BOX / 2f);
            play.addActor(box);
        } else {
            // Digits, centered: "8 + 7 = ?" or "7 + ? = 12".
            float[] widths = {BOX, 70, BOX, 70, BOX};
            float total = 0;
            for (float w : widths) {
                total += w;
            }
            x = (UiConfig.VIEW_WIDTH - total) / 2f;
            x = number(q.a(), x, middle);
            x = sign("+", x, middle);
            if (q.missing()) {
                box.setPosition(x, middle - BOX / 2f);
                play.addActor(box);
                x += BOX;
                x = sign("=", x, middle);
                number(q.sum(), x, middle);
            } else {
                x = number(q.b(), x, middle);
                x = sign("=", x, middle);
                box.setPosition(x, middle - BOX / 2f);
                play.addActor(box);
            }
        }

        DragDrop drag = new DragDrop((item, target) -> answer((Group) item));
        drag.onPickUp(this::hideHand);
        drag.onTap(item -> {
            hideHand();
            if (!answer((Group) item)) {
                shake(item);
            }
        });
        drag.addTarget(box);
        List<Integer> options = q.options();
        float gap = (UiConfig.VIEW_WIDTH - options.size() * BUBBLE) / (options.size() + 1);
        for (int i = 0; i < options.size(); i++) {
            Group bubble = bubble(options.get(i));
            bubble.setPosition(gap + i * (BUBBLE + gap), BUBBLE_Y);
            bubble.getChildren().get(0).addAction(Actions.forever(Actions.sequence(
                    Actions.moveBy(0, 8, 1.1f + i * 0.15f, Interpolation.sine),
                    Actions.moveBy(0, -8, 1.1f + i * 0.15f, Interpolation.sine))));
            play.addActor(bubble);
            drag.addItem(bubble);
        }
    }

    /** A group of creatures in rows of five, centered in its space; returns the next x. */
    private float group(int count, String kind, float x, float middle) {
        Texture texture = pictures.file("games/count/count-" + kind + ".png");
        int rows = (count + 4) / 5;
        float top = middle + rows * CREATURE / 2f;
        for (int i = 0; i < count; i++) {
            int row = i / 5;
            int inRow = Math.min(5, count - row * 5);
            float rowLeft = x + (GROUP_W - inRow * CREATURE) / 2f;
            Image creature = GamesLook.picture(texture);
            creature.setBounds(rowLeft + (i % 5) * CREATURE + 2, top - (row + 1) * CREATURE + 2, CREATURE - 4,
                    CREATURE - 4);
            creature.setTouchable(Touchable.disabled);
            play.addActor(creature);
            creatures.add(creature);
        }
        return x + GROUP_W;
    }

    private float sign(String text, float x, float middle) {
        Label label = GamesLook.label(skin, text, 72f, GamesLook.NAVY);
        label.setBounds(x, middle - 50f, 70f, 100f);
        label.setTouchable(Touchable.disabled);
        play.addActor(label);
        return x + 70f;
    }

    private float number(int value, float x, float middle) {
        Label label = GamesLook.label(skin, String.valueOf(value), 90f, GamesLook.NAVY);
        label.setBounds(x, middle - BOX / 2f, BOX, BOX);
        label.setTouchable(Touchable.disabled);
        play.addActor(label);
        return x + BOX;
    }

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
        Label number = GamesLook.label(skin, String.valueOf(value), 48f, GamesLook.NAVY);
        number.setBounds(0, 0, BUBBLE, BUBBLE);
        inside.addActor(number);
        bubble.addActor(inside);
        return bubble;
    }

    /** Checks a bubble; true if it was right (it then stays hidden). */
    private boolean answer(Group bubble) {
        if (answered) {
            return false;
        }
        SumQuestion q = questions.get(index);
        if ((Integer) bubble.getUserObject() != q.answer()) {
            mistake();
            return false;
        }
        answered = true;
        right();
        bubble.setVisible(false);
        boxText.setText(String.valueOf(q.answer()));
        box.setBackground(GamesLook.rounded(skin, RIGHT_COLOR));
        boxText.setColor(Color.WHITE);
        box.addAction(Actions.sequence(Actions.scaleTo(1.15f, 1.15f, 0.12f), Actions.scaleTo(1f, 1f, 0.2f)));
        // The creatures swim together towards the answer.
        float toX = box.getX() + BOX / 2f;
        float toY = box.getY() + BOX / 2f;
        for (Image creature : creatures) {
            creature.addAction(Actions.sequence(Actions.delay(0.2f),
                    Actions.parallel(Actions.moveToAligned(toX, toY, Align.center, 0.6f, Interpolation.pow2In),
                            Actions.fadeOut(0.6f))));
        }
        index++;
        progress(index, questions.size());
        if (index == questions.size()) {
            finish();
        } else {
            play.addAction(Actions.sequence(Actions.delay(1.3f), Actions.run(this::showQuestion)));
        }
        return true;
    }

    private void shake(Actor item) {
        float x = item.getX();
        item.addAction(Actions.sequence(Actions.moveBy(10, 0, 0.05f), Actions.moveBy(-20, 0, 0.08f),
                Actions.moveBy(20, 0, 0.08f), Actions.moveBy(-10, 0, 0.05f), Actions.moveTo(x, item.getY())));
    }
}
