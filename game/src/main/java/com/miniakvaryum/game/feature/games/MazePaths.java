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
 * path, so at a crossing one path clearly lies over the other. The path a fish swims is lit: it
 * comes to the top in another color, with a soft glow under it.
 *
 * <p>Every path is one continuous strip ({@link StrokeStrip}) with round ends, built once per
 * map. The strips take their soft edges from a cross-section texture ({@code profile}) and the
 * glow from a wider, softer one ({@code glow}).
 */
final class MazePaths extends Actor {

    static final float WIDTH = 22f;
    private static final float EDGE = 5f;
    private static final float GLOW_WIDTH = WIDTH * 3.5f;
    private static final int SAMPLES = 14;
    private static final Color EDGE_COLOR = new Color(0.12f, 0.25f, 0.45f, 1f);
    private static final Color LIT = new Color(1f, 0.93f, 0.45f, 1f);

    private final StripRenderer strips;
    private final Texture profile;
    private final Texture glow;
    private final List<List<Vector2>> paths = new ArrayList<>();
    private final List<float[]> edgeStrips = new ArrayList<>();
    private final List<float[]> fillStrips = new ArrayList<>();
    private final List<float[]> glowStrips = new ArrayList<>();
    private final List<Color> colors;
    private final Color litFill = new Color(LIT);
    private int lit = -1;
    private float time;

    /**
     * @param strips  draws the strips; owned by the screen
     * @param profile cross-section of a path, from edge to edge
     * @param glow    cross-section of the glow under the lit path
     * @param laneX   x of every lane
     * @param fromY   y where the paths start (above the fish)
     * @param toY     y where they end (below the ends)
     * @param colors  one color per path
     */
    MazePaths(StripRenderer strips, Texture profile, Texture glow, MazeMap map, float[] laneX, float fromY,
            float toY, List<Color> colors) {
        this.strips = strips;
        this.profile = profile;
        this.glow = glow;
        this.colors = colors;
        for (int f = 0; f < map.fishCount(); f++) {
            List<Vector2> points = centerLine(map.lanes().get(f), laneX, fromY, toY);
            paths.add(points);
            edgeStrips.add(StrokeStrip.build(points, WIDTH + 2 * EDGE));
            fillStrips.add(StrokeStrip.build(points, WIDTH));
            glowStrips.add(StrokeStrip.build(points, GLOW_WIDTH));
        }
    }

    /**
     * The middle of a fish's path through its lanes, {@link #SAMPLES} points per step. Between two
     * steps the path leaves at the slope it arrives with when it keeps going the same way (so a
     * path that moves two lanes in a row is one smooth diagonal, without a vertical kink at the
     * step), and stands upright where it stays in its lane or turns back. Within a step it never
     * goes beyond the two lanes of that step, so it crosses no other path than the planned ones
     * (monotone cubic Hermite curve, Fritsch-Carlson: the slope at a step is the harmonic mean of
     * the slopes of the steps around it, or 0 when they differ in sign or one is 0).
     */
    static List<Vector2> centerLine(List<Integer> lanes, float[] laneX, float fromY, float toY) {
        int steps = lanes.size();
        float height = (toY - fromY) / (steps - 1);
        float[] x = new float[steps];
        for (int s = 0; s < steps; s++) {
            x[s] = laneX[lanes.get(s)];
        }
        // dx/dy where the path passes each step; 0 at the fish and at the end.
        float[] slope = new float[steps];
        for (int s = 1; s < steps - 1; s++) {
            float before = (x[s] - x[s - 1]) / height;
            float after = (x[s + 1] - x[s]) / height;
            if (before * after > 0f) {
                slope[s] = 2f / (1f / before + 1f / after);
            }
        }
        List<Vector2> points = new ArrayList<>();
        for (int s = 0; s < steps - 1; s++) {
            float y0 = fromY + height * s;
            for (int i = 0; i < SAMPLES; i++) {
                float t = i / (float) SAMPLES;
                float t2 = t * t;
                float t3 = t2 * t;
                float px = (2 * t3 - 3 * t2 + 1) * x[s] + (t3 - 2 * t2 + t) * height * slope[s]
                        + (-2 * t3 + 3 * t2) * x[s + 1] + (t3 - t2) * height * slope[s + 1];
                points.add(new Vector2(px, y0 + height * t));
            }
        }
        points.add(new Vector2(x[steps - 1], toY));
        return points;
    }

    /** The points of a fish's path, from the fish to its end. */
    List<Vector2> path(int fish) {
        return paths.get(fish);
    }

    void light(int fish) {
        lit = fish;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float alpha = parentAlpha * getColor().a;
        strips.begin(batch, getX(), getY());
        for (int f = 0; f < paths.size(); f++) {
            if (f != lit) {
                drawPath(f, alpha, colors.get(f));
            }
        }
        // The lit path is drawn last, over all crossings.
        if (lit >= 0) {
            float pulse = 0.75f + 0.25f * MathUtils.sin(time * 8f);
            strips.draw(glowStrips.get(lit), glow, LIT.r, LIT.g, LIT.b, alpha * (0.35f + 0.4f * pulse));
            litFill.g = LIT.g * pulse + (1 - pulse);
            drawPath(lit, alpha, litFill);
        }
        strips.end();
    }

    private void drawPath(int f, float alpha, Color fill) {
        strips.draw(edgeStrips.get(f), profile, EDGE_COLOR.r, EDGE_COLOR.g, EDGE_COLOR.b, alpha);
        strips.draw(fillStrips.get(f), profile, fill.r, fill.g, fill.b, alpha);
    }
}
