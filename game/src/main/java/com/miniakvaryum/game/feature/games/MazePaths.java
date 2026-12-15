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
     * @param wind    how far the paths wind sideways, as a part of the lane distance (0: straight)
     * @param loops   curls in every path (0, 1 or 2)
     */
    MazePaths(StripRenderer strips, Texture profile, Texture glow, MazeMap map, float[] laneX, float fromY,
            float toY, List<Color> colors, float wind, int loops) {
        this.strips = strips;
        this.profile = profile;
        this.glow = glow;
        this.colors = colors;
        for (int f = 0; f < map.fishCount(); f++) {
            List<Vector2> points = centerLine(map.lanes().get(f), laneX, fromY, toY);
            // The same map always looks the same: the curves come from the map and the fish.
            points = winding(points, laneX, wind, loops, new Shapes(31L * map.lanes().hashCode() + f));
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

    /**
     * Makes a planned path wind like a drawn maze (D-131): it waves across its own direction in two
     * mixed waves that are 0 at the fish and at the end, so every path still starts and ends where
     * it should, and it may curl once or twice. A path only bends and crosses others more often; it never
     * jumps, so the way from a fish to its end stays the one of the map.
     */
    static List<Vector2> winding(List<Vector2> line, float[] laneX, float wind, int loops, Shapes random) {
        if (wind <= 0f && loops <= 0) {
            return line;
        }
        float spacing = laneX.length > 1 ? laneX[1] - laneX[0] : 200f;
        float minX = laneX[0] - spacing * 0.55f;
        float maxX = laneX[laneX.length - 1] + spacing * 0.55f;
        // Three times as many points, so the waves stay round.
        List<Vector2> dense = new ArrayList<>();
        for (int i = 0; i < line.size() - 1; i++) {
            for (int k = 0; k < 3; k++) {
                dense.add(new Vector2(line.get(i)).lerp(line.get(i + 1), k / 3f));
            }
        }
        dense.add(new Vector2(line.get(line.size() - 1)));
        // Waves across the path (along its normal), about one every 300 px of path, so long
        // flat stretches wave up and down and two paths never run on top of each other.
        float[] along = new float[dense.size()];
        for (int i = 1; i < dense.size(); i++) {
            along[i] = along[i - 1] + dense.get(i).dst(dense.get(i - 1));
        }
        float length = Math.max(1f, along[dense.size() - 1]);
        float minY = Math.min(line.get(0).y, line.get(line.size() - 1).y);
        float maxY = Math.max(line.get(0).y, line.get(line.size() - 1).y);
        float amplitude = wind * spacing * 0.35f;
        float wave1 = (260f + random.nextFloat() * 80f);
        float wave2 = wave1 * (0.45f + random.nextFloat() * 0.1f);
        float p1 = random.nextFloat() * MathUtils.PI2;
        float p2 = random.nextFloat() * MathUtils.PI2;
        List<Vector2> waved = new ArrayList<>();
        int last = dense.size() - 1;
        for (int i = 0; i <= last; i++) {
            Vector2 before = dense.get(Math.max(0, i - 3));
            Vector2 after = dense.get(Math.min(last, i + 3));
            Vector2 normal = new Vector2(after).sub(before).nor().rotate90(1);
            float t = along[i] / length;
            float envelope = (float) Math.pow(MathUtils.sin(MathUtils.PI * t), 0.6);
            float offset = amplitude * envelope * (0.7f * MathUtils.sin(MathUtils.PI2 * along[i] / wave1 + p1)
                    + 0.3f * MathUtils.sin(MathUtils.PI2 * along[i] / wave2 + p2));
            Vector2 point = new Vector2(dense.get(i)).mulAdd(normal, offset);
            point.x = MathUtils.clamp(point.x, minX, maxX);
            point.y = MathUtils.clamp(point.y, minY, maxY);
            waved.add(point);
        }
        // Round off any small corner the waves made where the plan turns (ends stay fixed).
        for (int pass = 0; pass < 3; pass++) {
            List<Vector2> smooth = new ArrayList<>(waved.size());
            smooth.add(waved.get(0));
            for (int i = 1; i < waved.size() - 1; i++) {
                smooth.add(new Vector2(waved.get(i - 1)).add(waved.get(i)).add(waved.get(i)).add(waved.get(i + 1)).scl(0.25f));
            }
            smooth.add(waved.get(waved.size() - 1));
            waved = smooth;
        }
        List<Vector2> result = waved;
        for (int c = 0; c < loops; c++) {
            float at = loops == 1 ? 0.35f + random.nextFloat() * 0.3f : (c == 0 ? 0.25f : 0.6f) + random.nextFloat() * 0.15f;
            result = curl(result, Math.round(at * (result.size() - 1)), spacing * 0.17f, random.nextBoolean());
        }
        return result;
    }

    /** Puts a round loop into a path at point {@code index}, leaving and coming back the same way. */
    private static List<Vector2> curl(List<Vector2> path, int index, float radius, boolean left) {
        int i = MathUtils.clamp(index, 1, path.size() - 2);
        Vector2 at = path.get(i);
        Vector2 direction = new Vector2(path.get(i + 1)).sub(path.get(i - 1)).nor();
        Vector2 normal = left ? new Vector2(-direction.y, direction.x) : new Vector2(direction.y, -direction.x);
        Vector2 center = new Vector2(at).mulAdd(normal, radius);
        float start = MathUtils.atan2(at.y - center.y, at.x - center.x);
        // Turn so that the loop starts in the direction the path goes.
        float turn = left ? MathUtils.PI2 : -MathUtils.PI2;
        List<Vector2> result = new ArrayList<>(path.subList(0, i + 1));
        int samples = 28;
        for (int k = 1; k < samples; k++) {
            float angle = start + turn * k / samples;
            result.add(new Vector2(center.x + radius * MathUtils.cos(angle), center.y + radius * MathUtils.sin(angle)));
        }
        result.addAll(path.subList(i, path.size()));
        return result;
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

    /**
     * Numbers that only shape the drawing of a path, made from a seed (splitmix64). Not game
     * randomness: the same map gives the same curves, and nothing about the answer depends on it.
     */
    static final class Shapes {
        private long state;

        Shapes(long seed) {
            state = seed;
        }

        float nextFloat() {
            state += 0x9E3779B97F4A7C15L;
            long z = state;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            z = z ^ (z >>> 31);
            return (z >>> 40) / (float) (1L << 24);
        }

        boolean nextBoolean() {
            return nextFloat() < 0.5f;
        }
    }
}
