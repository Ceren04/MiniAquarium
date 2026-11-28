package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.games.maze.MazeMap;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the water paths of a "Find the way" map: from each fish up its lanes, crossing others in
 * soft S-curves, to its end. Each path is drawn with a dark edge and then its fill, path after
 * path, so at a crossing one path clearly lies over the other. One path can be lit (the one under
 * the finger, or the one a fish swims).
 */
final class MazePaths extends Actor {

    static final float WIDTH = 22f;
    private static final float EDGE = 5f;
    private static final int SAMPLES = 14;
    private static final Color EDGE_COLOR = new Color(0.12f, 0.25f, 0.45f, 1f);
    private static final Color LIT = new Color(1f, 0.93f, 0.45f, 1f);

    private final Texture white;
    private final Texture dot;
    private final List<List<Vector2>> paths = new ArrayList<>();
    private final List<Color> colors;
    private int lit = -1;
    private float time;

    /**
     * @param laneX   x of every lane
     * @param fromY   y where the paths start (above the fish)
     * @param toY     y where they end (below the ends)
     * @param colors  one color per path
     */
    MazePaths(Texture white, Texture dot, MazeMap map, float[] laneX, float fromY, float toY, List<Color> colors) {
        this.white = white;
        this.dot = dot;
        this.colors = colors;
        int steps = map.steps();
        for (int f = 0; f < map.fishCount(); f++) {
            List<Integer> lanes = map.lanes().get(f);
            List<Vector2> points = new ArrayList<>();
            for (int s = 0; s < steps - 1; s++) {
                float x0 = laneX[lanes.get(s)];
                float x1 = laneX[lanes.get(s + 1)];
                float y0 = fromY + (toY - fromY) * s / (steps - 1);
                float y1 = fromY + (toY - fromY) * (s + 1) / (steps - 1);
                for (int i = 0; i < SAMPLES; i++) {
                    float t = i / (float) SAMPLES;
                    float smooth = t * t * (3 - 2 * t);
                    points.add(new Vector2(x0 + (x1 - x0) * smooth, y0 + (y1 - y0) * t));
                }
            }
            points.add(new Vector2(laneX[lanes.get(steps - 1)], toY));
            paths.add(points);
        }
    }

    /** The points of a fish's path, from the fish to its end. */
    List<Vector2> path(int fish) {
        return paths.get(fish);
    }

    void light(int fish) {
        lit = fish;
    }

    /** The path closest to a point, or -1 if none is nearer than {@code within}. */
    int pathNear(float x, float y, float within) {
        int best = -1;
        float bestDistance = within * within;
        for (int f = 0; f < paths.size(); f++) {
            for (Vector2 p : paths.get(f)) {
                float d = p.dst2(x, y);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = f;
                }
            }
        }
        return best;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        for (int f = 0; f < paths.size(); f++) {
            if (f != lit) {
                drawPath(batch, f, parentAlpha, false);
            }
        }
        // The lit path is drawn last, over all crossings.
        if (lit >= 0) {
            drawPath(batch, lit, parentAlpha, true);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawPath(Batch batch, int f, float alpha, boolean isLit) {
        List<Vector2> points = paths.get(f);
        batch.setColor(EDGE_COLOR.r, EDGE_COLOR.g, EDGE_COLOR.b, alpha);
        stroke(batch, points, WIDTH + 2 * EDGE);
        Color fill = colors.get(f);
        if (isLit) {
            float pulse = 0.75f + 0.25f * MathUtils.sin(time * 8f);
            batch.setColor(LIT.r, LIT.g * pulse + (1 - pulse), LIT.b, alpha);
        } else {
            batch.setColor(fill.r, fill.g, fill.b, alpha);
        }
        stroke(batch, points, WIDTH);
    }

    /** A thick line through the points, with round joints. */
    private void stroke(Batch batch, List<Vector2> points, float width) {
        for (int i = 0; i < points.size() - 1; i++) {
            Vector2 a = points.get(i);
            Vector2 b = points.get(i + 1);
            float length = a.dst(b);
            float angle = MathUtils.atan2(b.y - a.y, b.x - a.x) * MathUtils.radiansToDegrees;
            batch.draw(white, getX() + a.x, getY() + a.y - width / 2f, 0, width / 2f, length, width, 1, 1, angle,
                    0, 0, 1, 1, false, false);
            batch.draw(dot, getX() + b.x - width / 2f, getY() + b.y - width / 2f, width, width);
        }
        Vector2 first = points.get(0);
        batch.draw(dot, getX() + first.x - width / 2f, getY() + first.y - width / 2f, width, width);
    }
}
