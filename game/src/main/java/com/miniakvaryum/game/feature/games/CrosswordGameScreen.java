package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordPuzzle;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordRound;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.Sounds;
import java.util.HashMap;
import java.util.Map;

/**
 * C3 "Math crossword": crossing equations on a sand board; some numbers are missing. Tap an empty
 * box (it lights up), type the number on the keypad (or the keyboard) and press OK. A right
 * number turns the box green and locks it; a wrong one shakes the box, empties it and counts as a
 * mistake. The puzzles come from the domain ({@code CrosswordGenerator}): every empty box has
 * exactly one answer. Medium and Hard show some given numbers as "7²", "√49" or "3/4·20"; on Hard
 * two empty boxes say "2x" or "x/3" and want the letter's value, shown as "x=6" (D-082).
 */
final class CrosswordGameScreen extends PlayScreen {

    private static final float BOARD = 600f;
    private static final float BOARD_X = 110f;
    private static final float BOARD_Y = 20f;
    /** The writable inside of the board picture, as a part of its size. */
    private static final float INSIDE = 0.80f;
    private static final float MAX_CELL = 96f;
    private static final float KEY_W = 110f;
    private static final float KEY_H = 90f;
    private static final float KEYS_X = 790f;
    private static final int MAX_DIGITS = 3;

    private static final Color GIVEN = Color.WHITE;
    private static final Color OPEN = new Color(1f, 0.97f, 0.85f, 1f);
    private static final Color SELECTED = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color SOLVED = new Color(0.35f, 0.78f, 0.45f, 1f);
    private static final Color KEY = new Color(0.12f, 0.36f, 0.58f, 1f);
    private static final Color OK_KEY = new Color(0.20f, 0.62f, 0.35f, 1f);
    private static final Color LETTER = new Color(0.55f, 0.25f, 0.55f, 1f);

    private final Map<Cell, Table> boxes = new HashMap<>();
    private final Map<Cell, Label> numbers = new HashMap<>();
    private final Map<String, Table> keyButtons = new HashMap<>();
    /** "x=" for a box that asks for a letter. */
    private final Map<Cell, String> prefixes = new HashMap<>();
    private CrosswordRound round;
    private Cell selected;
    private String typed = "";
    private boolean keysAdded;

    CrosswordGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.MATH_CROSSWORD, pictures.sea(AgeGroup.OCEAN_SCIENTISTS),
                Scene.sea(pictures, AgeGroup.OCEAN_SCIENTISTS, flow.games()::isBedtime));
    }

    @Override
    protected void newGame(GameRun run) {
        round = new CrosswordRound(flow.games().crosswords().make(run.level(), flow.games().random()));
        CrosswordPuzzle puzzle = round.puzzle();
        boxes.clear();
        numbers.clear();
        keyButtons.clear();
        prefixes.clear();
        selected = null;
        typed = "";
        progress(0, round.total());

        Image board = GamesLook.picture(pictures.file("games/crossword/crossword-board.png"));
        board.setBounds(BOARD_X, BOARD_Y, BOARD, BOARD);
        board.setTouchable(Touchable.disabled);
        play.addActor(board);

        int cells = Math.max(puzzle.rows(), puzzle.columns());
        float size = Math.min(MAX_CELL, BOARD * INSIDE / cells);
        float left = BOARD_X + (BOARD - size * puzzle.columns()) / 2f;
        float top = BOARD_Y + (BOARD + size * puzzle.rows()) / 2f;
        for (int row = 0; row < puzzle.rows(); row++) {
            for (int column = 0; column < puzzle.columns(); column++) {
                Cell cell = new Cell(row, column);
                CrosswordPuzzle.Content content = puzzle.at(cell);
                if (content == null) {
                    continue;
                }
                float x = left + column * size;
                float y = top - (row + 1) * size;
                if (content instanceof CrosswordPuzzle.SignCell sign) {
                    Label label = GamesLook.label(skin, String.valueOf(sign.sign()), size * 0.6f, GamesLook.NAVY);
                    label.setBounds(x, y, size, size);
                    label.setTouchable(Touchable.disabled);
                    play.addActor(label);
                } else if (content instanceof CrosswordPuzzle.NumberCell number) {
                    addBox(cell, number, x, y, size);
                }
            }
        }
        addKeypad();
        selectNext();
    }

    @Override
    protected void howToPlay() {
        // Tap the first empty box, its right answer digit by digit, then OK (D-082: the hand never
        // shows a wrong answer). Only a show: nothing is typed.
        Cell first = round.puzzle().blanks().get(0);
        java.util.List<Vector2> taps = new java.util.ArrayList<>();
        taps.add(middle(boxes.get(first)));
        for (char digit : String.valueOf(round.puzzle().answerOf(first)).toCharArray()) {
            taps.add(middle(keyButtons.get(String.valueOf(digit))));
        }
        taps.add(middle(keyButtons.get("OK")));
        showHand(HowToPlayHand.taps(pictures, taps));
    }

    private static Vector2 middle(Table actor) {
        return actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2f, actor.getHeight() / 2f));
    }

    private void addBox(Cell cell, CrosswordPuzzle.NumberCell number, float x, float y, float size) {
        Table box = new Table();
        float gap = size * 0.06f;
        box.setBounds(x + gap, y + gap, size - 2 * gap, size - 2 * gap);
        box.setBackground(GamesLook.rounded(skin, number.blank() ? OPEN : GIVEN));
        CrosswordPuzzle.Form form = number.form();
        float inner = box.getWidth() * 0.9f;
        Label label;
        if (number.blank() && form != null) {
            // "2x" small on top, the typed value of the letter below ("x=6").
            prefixes.put(cell, form.letter() + "=");
            box.add(SharpFont.fitting(skin, form.text(), size * 0.3f, LETTER, inner)).padTop(1f).row();
            label = SharpFont.fitting(skin, "", size * 0.3f, GamesLook.NAVY, inner);
            box.add(label).expand().fill();
        } else if (form != null && form.text().matches("\\d+/\\d+·\\d+")) {
            label = fraction(box, form.text(), size, inner);
        } else if (form != null) {
            label = SharpFont.fitting(skin, form.text(), size * 0.42f, GamesLook.NAVY, inner);
            box.add(label).grow();
        } else {
            label = GamesLook.label(skin, number.blank() ? "" : String.valueOf(number.value()),
                    size * (number.value() >= 100 ? 0.42f : 0.5f), GamesLook.NAVY);
            box.add(label).grow();
        }
        label.setAlignment(com.badlogic.gdx.utils.Align.center);
        play.addActor(box);
        boxes.put(cell, box);
        numbers.put(cell, label);
        if (number.blank()) {
            GamesLook.onTap(box, () -> {
                hideHand();
                select(cell);
            });
        } else {
            box.setTouchable(Touchable.disabled);
        }
    }

    private void addKeypad() {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Del", "0", "OK"};
        Table pad = new Table();
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            Table button = new Table();
            button.setBackground(GamesLook.rounded(skin, key.equals("OK") ? OK_KEY : KEY));
            button.add(GamesLook.label(skin, key, key.length() > 1 ? 32f : 40f, Color.WHITE)).grow();
            GamesLook.onTap(button, () -> press(key));
            keyButtons.put(key, button);
            pad.add(button).size(KEY_W, KEY_H).pad(8f);
            if (i % 3 == 2) {
                pad.row();
            }
        }
        pad.pack();
        pad.setPosition(KEYS_X, BOARD_Y + (BOARD - pad.getHeight()) / 2f);
        play.addActor(pad);
        if (!keysAdded) {
            keysAdded = true;
            stage.addListener(new InputListener() {
                @Override
                public boolean keyDown(InputEvent event, int keycode) {
                    if (keycode >= Input.Keys.NUM_0 && keycode <= Input.Keys.NUM_9) {
                        press(String.valueOf(keycode - Input.Keys.NUM_0));
                    } else if (keycode >= Input.Keys.NUMPAD_0 && keycode <= Input.Keys.NUMPAD_9) {
                        press(String.valueOf(keycode - Input.Keys.NUMPAD_0));
                    } else if (keycode == Input.Keys.BACKSPACE || keycode == Input.Keys.DEL) {
                        press("Del");
                    } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                        press("OK");
                    } else {
                        return false;
                    }
                    return true;
                }
            });
        }
    }

    private void press(String key) {
        if (round == null || round.done() || selected == null) {
            return;
        }
        hideHand();
        switch (key) {
            case "OK" -> check();
            case "Del" -> typed = typed.isEmpty() ? "" : typed.substring(0, typed.length() - 1);
            default -> typed = typed.length() < MAX_DIGITS ? typed + key : typed;
        }
        if (!key.equals("OK")) {
            show(selected, typed.isEmpty() ? "" : prefixes.getOrDefault(selected, "") + typed);
        }
    }

    private void check() {
        if (typed.isEmpty()) {
            return;
        }
        Cell cell = selected;
        Table box = boxes.get(cell);
        switch (round.answer(cell, Integer.parseInt(typed))) {
            case RIGHT -> {
                right();
                box.setBackground(GamesLook.rounded(skin, SOLVED));
                numbers.get(cell).setColor(Color.WHITE);
                box.setTouchable(Touchable.disabled);
                box.setTransform(true);
                box.setOrigin(box.getWidth() / 2f, box.getHeight() / 2f);
                box.addAction(Actions.sequence(Actions.scaleTo(1.15f, 1.15f, 0.1f), Actions.scaleTo(1f, 1f, 0.15f)));
                typed = "";
                progress(round.solvedCount(), round.total());
                if (round.done()) {
                    selected = null;
                    finish();
                } else {
                    selectNext();
                }
            }
            case WRONG -> {
                mistake();
                float x = box.getX();
                box.addAction(Actions.sequence(Actions.moveBy(10, 0, 0.05f), Actions.moveBy(-20, 0, 0.08f),
                        Actions.moveBy(20, 0, 0.08f), Actions.moveBy(-10, 0, 0.05f), Actions.moveTo(x, box.getY())));
                typed = "";
                numbers.get(cell).setText("");
            }
            case IGNORED -> {
                // nothing
            }
        }
    }

    /** "3/4·20" with the fraction drawn as a small 3 over 4; returns the label of "·20". */
    private Label fraction(Table box, String text, float size, float inner) {
        String[] parts = text.split("[/·]");
        Table stacked = new Table();
        stacked.add(SharpFont.label(skin, parts[0], size * 0.27f, GamesLook.NAVY)).row();
        Image bar = new Image(pictures.white);
        bar.setColor(GamesLook.NAVY);
        stacked.add(bar).size(size * 0.22f, 2f).row();
        stacked.add(SharpFont.label(skin, parts[1], size * 0.27f, GamesLook.NAVY));
        Label whole = SharpFont.label(skin, "·" + parts[2], size * 0.36f, GamesLook.NAVY);
        float room = inner - stacked.getPrefWidth();
        if (whole.getPrefWidth() > room) {
            whole.setFontScale(whole.getFontScaleX() * room / whole.getPrefWidth());
        }
        box.add(stacked).padLeft(2f);
        box.add(whole);
        return whole;
    }

    /** Puts a text in a box and makes it smaller if "x=123" would not fit. */
    private void show(Cell cell, String text) {
        Label label = numbers.get(cell);
        label.setText(text);
        if (!prefixes.containsKey(cell)) {
            return;
        }
        float base = SharpFont.scaleFor(skin, boxes.get(cell).getHeight() * 0.34f);
        label.setFontScale(base);
        float room = boxes.get(cell).getWidth() * 0.9f;
        if (label.getPrefWidth() > room) {
            label.setFontScale(base * room / label.getPrefWidth());
        }
    }

    /** The next empty box in solving order. */
    private void selectNext() {
        for (Cell cell : round.puzzle().blanks()) {
            if (round.isOpen(cell)) {
                select(cell);
                return;
            }
        }
    }

    private void select(Cell cell) {
        if (!round.isOpen(cell)) {
            return;
        }
        if (selected != null && round.isOpen(selected)) {
            boxes.get(selected).setBackground(GamesLook.rounded(skin, OPEN));
            numbers.get(selected).setText("");
        }
        selected = cell;
        typed = "";
        boxes.get(cell).setBackground(GamesLook.rounded(skin, SELECTED));
        numbers.get(cell).setText("");
    }
}
