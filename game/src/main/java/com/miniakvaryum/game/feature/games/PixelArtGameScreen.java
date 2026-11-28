package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.pixelart.PixelBoard;
import com.miniakvaryum.domain.feature.games.pixelart.PixelPattern;
import com.miniakvaryum.game.core.ui.Sounds;
import java.util.ArrayList;
import java.util.List;

/**
 * C2 "Pixel art": copy the small picture on the left into the big grid. Tap a color on the right,
 * then tap or drag over the cells. The eraser makes cells water again; "Check" lets the wrong
 * cells blink. When the grid is like the picture, the water fades and the pixel creature moves for
 * a moment. The pictures and the rules come from the domain ({@code PixelContent},
 * {@code PixelBoard}).
 */
final class PixelArtGameScreen extends PlayScreen {

    private static final float GRID = 560f;
    private static final float GRID_X = 360f;
    private static final float GRID_Y = 40f;
    private static final float FRAME = 10f;
    private static final float REFERENCE = 220f;
    private static final float SWATCH = 72f;
    private static final float TOOL = 84f;
    private static final float MOVE_SECONDS = 1.6f;

    private final Texture swatch;
    private final Texture ring;
    private final List<Image> rings = new ArrayList<>();
    private PixelBoard board;
    private PixelGrid grid;
    private Image boardCard;
    private int selected = 1;

    PixelArtGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.PIXEL_ART, pictures.sea(AgeGroup.OCEAN_SCIENTISTS),
                Scene.sea(pictures, AgeGroup.OCEAN_SCIENTISTS, flow.games()::isBedtime));
        swatch = pictures.file("games/pixelart/swatch.png");
        ring = pictures.file("games/difference/ring.png");
    }

    @Override
    protected void newGame(GameRun run) {
        PixelPattern pattern = flow.games().pixelArt().next(run.level(), flow.games().random());
        board = new PixelBoard(pattern);
        selected = 1;
        rings.clear();
        progress(0, board.paintedCellsOfPicture());

        // The picture to copy, on a white card.
        float refY = GRID_Y + GRID - REFERENCE;
        play.addActor(card(40, refY, REFERENCE, REFERENCE));
        PixelGrid reference = new PixelGrid(pictures.white, pattern);
        reference.setBounds(40, refY, REFERENCE, REFERENCE);
        reference.setTouchable(Touchable.disabled);
        play.addActor(reference);

        // The board.
        boardCard = card(GRID_X, GRID_Y, GRID, GRID);
        play.addActor(boardCard);
        grid = new PixelGrid(pictures.white, board);
        grid.setBounds(GRID_X, GRID_Y, GRID, GRID);
        grid.setOrigin(Align.center);
        grid.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                hideHand();
                guarded(() -> paintAt(x, y));
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                guarded(() -> paintAt(x, y));
            }
        });
        play.addActor(grid);

        // Colors, eraser and Check.
        float left = GRID_X + GRID + 50f;
        int colors = pattern.colors().size();
        for (int i = 0; i < colors; i++) {
            int color = i + 1;
            float x = left + (i % 2) * (SWATCH + 18f);
            float y = GRID_Y + GRID - SWATCH - (i / 2) * (SWATCH + 14f);
            Image dot = GamesLook.picture(swatch);
            Color.rgb888ToColor(dot.getColor(), pattern.rgb(color));
            addTool(dot, x, y, SWATCH, color);
        }
        float toolY = GRID_Y + 20f;
        addTool(GamesLook.picture(pictures.file("games/pixelart/icon-eraser.png")), left - 6f, toolY + TOOL + 10f,
                TOOL, PixelBoard.WATER);
        Image check = GamesLook.picture(pictures.file("games/pixelart/icon-check.png"));
        check.setBounds(left + SWATCH + 12f, toolY + TOOL + 10f, TOOL, TOOL);
        GamesLook.onTap(check, this::check);
        play.addActor(check);
        label(GamesStrings.ERASER, left - 6f, toolY);
        label(GamesStrings.CHECK, left + SWATCH + 12f, toolY);
        select(1);
    }

    @Override
    protected void howToPlay() {
        Image first = rings.get(1);
        Vector2 from = first.localToStageCoordinates(new Vector2(first.getWidth() / 2f, first.getHeight() / 2f));
        int[] cell = firstCellOf(1);
        float size = grid.cellSize();
        Vector2 to = grid.localToStageCoordinates(new Vector2((cell[1] + 0.5f) * size,
                (grid.size() - cell[0] - 0.5f) * size));
        showHand(HowToPlayHand.drag(pictures, from, to, pictures.file("games/pixelart/icon-brush.png"), 50, 64));
    }

    /** "Check": the wrong cells blink; when there are none, the child hears so. Never a mistake. */
    private void check() {
        hideHand();
        java.util.List<int[]> wrong = board.wrongCells();
        if (wrong.isEmpty()) {
            showMessage(GamesStrings.NO_WRONG_SQUARES, 2f);
        } else {
            grid.blink(wrong);
            showMessage(String.format(GamesStrings.WRONG_SQUARES, wrong.size()), 2f);
        }
    }

    private void label(String text, float x, float y) {
        com.badlogic.gdx.scenes.scene2d.ui.Label label = GamesLook.label(skin, text, 20f, Color.WHITE);
        label.setBounds(x - 10f, y - 6f, TOOL + 20f, 24f);
        label.setTouchable(Touchable.disabled);
        play.addActor(label);
    }

    private Image card(float x, float y, float w, float h) {
        Image card = new Image(GamesLook.rounded(skin, Color.WHITE));
        card.setBounds(x - FRAME, y - FRAME, w + 2 * FRAME, h + 2 * FRAME);
        card.setTouchable(Touchable.disabled);
        return card;
    }

    /** A color or the eraser; a ring shows which one is chosen. */
    private void addTool(Image picture, float x, float y, float size, int color) {
        picture.setBounds(x, y, size, size);
        play.addActor(picture);
        Image mark = GamesLook.picture(ring);
        mark.setBounds(x - 8f, y - 8f, size + 16f, size + 16f);
        mark.setTouchable(Touchable.disabled);
        mark.setVisible(false);
        play.addActor(mark);
        while (rings.size() <= color) {
            rings.add(null);
        }
        rings.set(color, mark);
        GamesLook.onTap(picture, () -> {
            hideHand();
            select(color);
        });
    }

    private void select(int color) {
        selected = color;
        for (int i = 0; i < rings.size(); i++) {
            if (rings.get(i) != null) {
                rings.get(i).setVisible(i == color);
            }
        }
    }

    private void paintAt(float x, float y) {
        if (board.finished()) {
            return;
        }
        int[] cell = grid.cellAt(x, y);
        if (cell == null) {
            return;
        }
        switch (board.paint(cell[0], cell[1], selected)) {
            case RIGHT -> sounds.play("ui/pop");
            case MISTAKE -> mistake();
            case FINISHED -> comeToLife();
            case ERASED, UNCHANGED -> {
                // nothing to show
            }
        }
        progress(board.rightCells(), board.paintedCellsOfPicture());
    }

    /** The water fades, the creature moves for a moment, then the result card. */
    private void comeToLife() {
        right();
        grid.setTouchable(Touchable.disabled);
        grid.fadeWater();
        boardCard.addAction(Actions.fadeOut(0.5f));
        float x = grid.getX();
        float y = grid.getY();
        Action move = switch (board.pattern().motion()) {
            case SWIM -> Actions.sequence(Actions.moveBy(-40, 10, 0.4f, Interpolation.sine),
                    Actions.moveBy(80, -10, 0.8f, Interpolation.sine), Actions.moveTo(x, y, 0.4f, Interpolation.sine));
            case WALK -> Actions.repeat(2, Actions.sequence(Actions.moveBy(30, 0, 0.2f), Actions.moveBy(-60, 0, 0.4f),
                    Actions.moveBy(30, 0, 0.2f)));
            case SPIN -> Actions.rotateBy(-360f, MOVE_SECONDS, Interpolation.pow2);
            case SWING, SWAY -> Actions.repeat(2, Actions.sequence(Actions.rotateBy(8, 0.2f), Actions.rotateBy(-16, 0.4f),
                    Actions.rotateBy(8, 0.2f)));
            case SHAKE -> Actions.repeat(6, Actions.sequence(Actions.moveBy(6, 0, 0.06f), Actions.moveBy(-6, 0, 0.06f)));
            default -> Actions.repeat(2, Actions.sequence(Actions.scaleTo(1.08f, 0.94f, 0.4f, Interpolation.sine),
                    Actions.scaleTo(1f, 1f, 0.4f, Interpolation.sine)));
        };
        grid.addAction(Actions.sequence(Actions.delay(0.5f), move, Actions.run(this::finish)));
    }

    private int[] firstCellOf(int color) {
        PixelPattern p = board.pattern();
        for (int row = 0; row < p.size(); row++) {
            for (int column = 0; column < p.size(); column++) {
                if (p.cell(row, column) == color) {
                    return new int[] {row, column};
                }
            }
        }
        return new int[] {0, 0};
    }
}
