package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.games.pixelart.PixelBoard;
import com.miniakvaryum.domain.feature.games.pixelart.PixelPattern;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws a pixel picture: either the board the child paints (with grid lines) or, without a
 * board, the picture to copy. Water cells are drawn in the water color; when the picture is
 * finished the water and the lines fade away, so only the creature is left to move.
 */
final class PixelGrid extends Actor {

    static final Color WATER = new Color();

    static {
        Color.rgb888ToColor(WATER, PixelPattern.WATER_RGB);
    }
    private static final Color LINE = new Color(0.45f, 0.62f, 0.78f, 1f);
    private static final Color BLINK = new Color(1f, 0.25f, 0.25f, 1f);
    private static final float BLINK_SECONDS = 2f;

    private final Texture white;
    private final PixelPattern pattern;
    private final PixelBoard board;
    private final Color cell = new Color();
    private final List<int[]> blinking = new ArrayList<>();
    private float blinkLeft;
    private float time;
    private float waterAlpha = 1f;
    private float fadeSpeed;

    /** The board to paint on. */
    PixelGrid(Texture white, PixelBoard board) {
        this.white = white;
        this.board = board;
        this.pattern = board.pattern();
    }

    /** The picture to copy. */
    PixelGrid(Texture white, PixelPattern pattern) {
        this.white = white;
        this.board = null;
        this.pattern = pattern;
    }

    int size() {
        return pattern.size();
    }

    float cellSize() {
        return getWidth() / pattern.size();
    }

    /** The cell under a point of this actor, as {row, column}, or null outside. */
    int[] cellAt(float x, float y) {
        int column = (int) (x / cellSize());
        int row = pattern.size() - 1 - (int) (y / cellSize());
        if (x < 0 || y < 0 || column >= pattern.size() || row < 0) {
            return null;
        }
        return new int[] {row, column};
    }

    /** Lets these cells blink red for two seconds ("Check"). */
    void blink(List<int[]> cells) {
        blinking.clear();
        blinking.addAll(cells);
        blinkLeft = BLINK_SECONDS;
    }

    /** Fades the water and the lines away in about half a second. */
    void fadeWater() {
        fadeSpeed = 2f;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
        if (blinkLeft > 0) {
            blinkLeft -= delta;
            if (blinkLeft <= 0) {
                blinking.clear();
            }
        }
        waterAlpha = Math.max(0f, waterAlpha - fadeSpeed * delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float size = cellSize();
        int n = pattern.size();
        Color tint = getColor();
        for (int row = 0; row < n; row++) {
            for (int column = 0; column < n; column++) {
                int color = board == null ? pattern.cell(row, column) : board.cell(row, column);
                float alpha = tint.a * parentAlpha;
                if (color == PixelBoard.WATER) {
                    cell.set(WATER);
                    alpha *= waterAlpha;
                } else {
                    Color.rgb888ToColor(cell, pattern.rgb(color));
                }
                if (alpha <= 0f) {
                    continue;
                }
                batch.setColor(cell.r, cell.g, cell.b, alpha);
                batch.draw(white, getX() + column * size, getY() + (n - 1 - row) * size, size, size);
            }
        }
        if (!blinking.isEmpty() && MathUtils.sin(time * 14f) > 0) {
            batch.setColor(BLINK.r, BLINK.g, BLINK.b, 0.75f * parentAlpha);
            for (int[] c : blinking) {
                batch.draw(white, getX() + c[1] * size, getY() + (n - 1 - c[0]) * size, size, size);
            }
        }
        if (board != null && waterAlpha > 0f) {
            batch.setColor(LINE.r, LINE.g, LINE.b, 0.6f * waterAlpha * parentAlpha);
            for (int i = 0; i <= n; i++) {
                batch.draw(white, getX() + i * size - 0.5f, getY(), 1f, getHeight());
                batch.draw(white, getX(), getY() + i * size - 0.5f, getWidth(), 1f);
            }
        }
        batch.setColor(Color.WHITE);
    }
}
