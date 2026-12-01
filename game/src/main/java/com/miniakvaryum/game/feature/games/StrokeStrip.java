package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.FloatArray;
import java.util.List;

/**
 * Turns a line through points into one triangle strip of a given width, so a thick path is one
 * continuous shape: neighbouring pieces share their corner vertices, so a bend has no gap and
 * nothing is drawn twice. A gentle bend gets a miter (the corner where the two edges meet); a
 * sharper bend gets a round outer corner, so the stroke looks drawn with a round pen; both ends get
 * a round cap.
 *
 * <p>Every vertex is {@code x, y, u, v}. {@code u} runs from 0 on the left edge to 1 on the right
 * edge and is 0.5 on the line itself; the rim of a cap is 0 like an edge. {@code v} is always 0.5.
 * So a texture that holds the cross-section of the line from edge to edge (transparent, opaque,
 * transparent) gives the whole stroke, caps included, soft edges. Pure math, no GL.
 */
final class StrokeStrip {

    static final int FLOATS_PER_VERTEX = 4;
    /** The inner corner of a bend is at most this many half widths from the line. */
    static final float MITER_LIMIT = 2f;
    /** A bend sharper than this gets a round outer corner, in pieces of at most this angle. */
    static final float ROUND_STEP = 15f * MathUtils.degreesToRadians;
    /** Pieces of the half circle of a cap. */
    static final int CAP_SEGMENTS = 8;

    private static final float LEFT_EDGE = 0f;
    private static final float RIGHT_EDGE = 1f;
    private static final float MIDDLE = 0.5f;
    private static final float TINY = 1e-4f;

    private StrokeStrip() {
    }

    /**
     * The strip of a line through the points (at least two, not all on one spot), {@code width}
     * wide, for {@code GL_TRIANGLE_STRIP}: {@link #FLOATS_PER_VERTEX} floats per vertex.
     */
    static float[] build(List<Vector2> points, float width) {
        int n = points.size();
        if (n < 2) {
            throw new IllegalArgumentException("A stroke needs at least two points, got " + n);
        }
        float half = width / 2f;
        FloatArray strip = new FloatArray((2 * n + 4 * (CAP_SEGMENTS + 1)) * FLOATS_PER_VERTEX);
        Vector2 before = new Vector2();
        Vector2 after = new Vector2();

        // Start cap: from the right edge around the back to the left edge, each rim point
        // followed by the center, so the strip draws a fan. The last rim point is the first left
        // corner of the body, so the step into the body is a flat (invisible) triangle.
        Vector2 first = points.get(0);
        direction(points, 0, after);
        for (int k = 0; k <= CAP_SEGMENTS; k++) {
            float angle = MathUtils.PI * k / CAP_SEGMENTS;
            float across = -MathUtils.cos(angle);
            float back = -MathUtils.sin(angle);
            put(strip, first.x + half * (-after.y * across + after.x * back),
                    first.y + half * (after.x * across + after.y * back), LEFT_EDGE);
            put(strip, first.x, first.y, MIDDLE);
        }

        // Body: a left and a right vertex per point, more around a sharp bend.
        for (int i = 0; i < n; i++) {
            if (!(i > 0 && direction(points, i - 1, before))) {
                direction(points, i, before);
            }
            if (!(i < n - 1 && direction(points, i, after))) {
                after.set(before);
            }
            join(strip, points.get(i), before, after, half);
        }

        // End cap: the center, then from the right edge around the front to the left edge.
        Vector2 last = points.get(n - 1);
        for (int k = 0; k <= CAP_SEGMENTS; k++) {
            float angle = MathUtils.PI * k / CAP_SEGMENTS;
            float across = -MathUtils.cos(angle);
            float ahead = MathUtils.sin(angle);
            put(strip, last.x, last.y, MIDDLE);
            put(strip, last.x + half * (-before.y * across + before.x * ahead),
                    last.y + half * (before.x * across + before.y * ahead), LEFT_EDGE);
        }
        return strip.toArray();
    }

    /** The vertices where the piece {@code before} turns into the piece {@code after}. */
    private static void join(FloatArray strip, Vector2 p, Vector2 before, Vector2 after, float half) {
        // The miter: the mean of both left normals, as far out as keeps both edges half away.
        float mx = -before.y - after.y;
        float my = before.x + after.x;
        float length = (float) Math.sqrt(mx * mx + my * my);
        float reach = half;
        if (length < TINY) {
            mx = -before.y; // the line turns right back: keep the normal of the piece before
            my = before.x;
        } else {
            mx /= length;
            my /= length;
            float cos = mx * -before.y + my * before.x;
            reach = half * Math.min(MITER_LIMIT, 1f / Math.max(cos, 1f / MITER_LIMIT));
        }
        float turn = MathUtils.atan2(before.crs(after), before.dot(after));
        if (Math.abs(turn) <= ROUND_STEP) {
            put(strip, p.x + mx * reach, p.y + my * reach, LEFT_EDGE);
            put(strip, p.x - mx * reach, p.y - my * reach, RIGHT_EDGE);
            return;
        }
        // Sharp bend: the inner corner stays at the miter, the outer edge goes round the point
        // from the normal of the piece before to the normal of the piece after.
        int parts = MathUtils.ceil(Math.abs(turn) / ROUND_STEP);
        boolean turnsLeft = turn > 0;
        for (int k = 0; k <= parts; k++) {
            float angle = turn * k / parts;
            float cos = MathUtils.cos(angle);
            float sin = MathUtils.sin(angle);
            float nx = -before.y * cos - before.x * sin; // left normal of before, turned by angle
            float ny = before.x * cos - before.y * sin;
            if (turnsLeft) {
                put(strip, p.x + mx * reach, p.y + my * reach, LEFT_EDGE);
                put(strip, p.x - nx * half, p.y - ny * half, RIGHT_EDGE);
            } else {
                put(strip, p.x + nx * half, p.y + ny * half, LEFT_EDGE);
                put(strip, p.x - mx * reach, p.y - my * reach, RIGHT_EDGE);
            }
        }
    }

    /**
     * Sets {@code out} to the unit direction from point i to the next point that is not on the
     * same spot (or, at the end, from the nearest earlier one). False if all points are one spot.
     */
    private static boolean direction(List<Vector2> points, int i, Vector2 out) {
        Vector2 from = points.get(i);
        for (int j = i + 1; j < points.size(); j++) {
            out.set(points.get(j)).sub(from);
            if (out.len2() > TINY) {
                out.nor();
                return true;
            }
        }
        for (int j = i - 1; j >= 0; j--) {
            out.set(from).sub(points.get(j));
            if (out.len2() > TINY) {
                out.nor();
                return true;
            }
        }
        out.set(0f, 1f);
        return false;
    }

    private static void put(FloatArray strip, float x, float y, float u) {
        strip.add(x, y, u, MIDDLE);
    }
}
