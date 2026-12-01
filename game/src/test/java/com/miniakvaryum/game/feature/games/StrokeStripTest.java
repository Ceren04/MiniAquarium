package com.miniakvaryum.game.feature.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.badlogic.gdx.math.Vector2;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for the stroke geometry of the maze paths. They need no window. */
class StrokeStripTest {

    private static final float TOLERANCE = 0.001f;
    private static final int F = StrokeStrip.FLOATS_PER_VERTEX;
    /** Index of the first body vertex: the start cap comes first. */
    private static final int BODY = 2 * (StrokeStrip.CAP_SEGMENTS + 1);

    @Test
    void aStraightLineHasItsEdgesHalfAWidthAwayLeftAtZeroAndRightAtOne() {
        float[] strip = StrokeStrip.build(List.of(new Vector2(0, 0), new Vector2(10, 0), new Vector2(20, 0)), 10f);

        for (int point = 0; point < 3; point++) {
            int left = (BODY + 2 * point) * F;
            int right = left + F;
            assertThat(strip[left]).isCloseTo(10f * point, within(TOLERANCE));
            assertThat(strip[left + 1]).isCloseTo(5f, within(TOLERANCE));
            assertThat(strip[left + 2]).isEqualTo(0f);
            assertThat(strip[right + 1]).isCloseTo(-5f, within(TOLERANCE));
            assertThat(strip[right + 2]).isEqualTo(1f);
        }
    }

    @Test
    void aSharpBendKeepsTheInnerCornerAndRoundsTheOuterEdge() {
        // A left turn of 90 degrees at (10, 0).
        float[] strip = StrokeStrip.build(List.of(new Vector2(0, 0), new Vector2(10, 0), new Vector2(10, 10)), 10f);

        int pairs = (int) Math.ceil(90f / 15f) + 1;
        for (int k = 0; k < pairs; k++) {
            int inner = (BODY + 2 + 2 * k) * F;
            int outer = inner + F;
            assertThat(strip[inner]).isCloseTo(5f, within(TOLERANCE));
            assertThat(strip[inner + 1]).isCloseTo(5f, within(TOLERANCE));
            assertThat(new Vector2(strip[outer] - 10f, strip[outer + 1]).len()).isCloseTo(5f, within(TOLERANCE));
        }
    }

    @Test
    void anAlmostReversedLineNeverReachesFurtherThanTheMiterLimit() {
        float[] strip = StrokeStrip.build(List.of(new Vector2(0, 0), new Vector2(10, 0), new Vector2(0, 0.5f)), 10f);

        float limit = StrokeStrip.MITER_LIMIT * 5f + TOLERANCE;
        for (int v = 0; v < strip.length / F; v++) {
            float x = strip[v * F];
            float y = strip[v * F + 1];
            float nearest = Math.min(new Vector2(x, y).len(), new Vector2(x - 10f, y).len());
            assertThat(nearest).isLessThanOrEqualTo(limit);
        }
    }

    @Test
    void bothCapsAreHalfCirclesAroundTheEnds() {
        List<Vector2> line = List.of(new Vector2(0, 0), new Vector2(0, 30));
        float[] strip = StrokeStrip.build(line, 10f);
        int vertices = strip.length / F;

        for (int v = 0; v < vertices; v++) {
            boolean startCap = v < BODY;
            boolean endCap = v >= vertices - BODY;
            if (!startCap && !endCap) {
                continue;
            }
            Vector2 end = startCap ? line.get(0) : line.get(1);
            float distance = new Vector2(strip[v * F], strip[v * F + 1]).sub(end).len();
            float u = strip[v * F + 2];
            if (u == 0.5f) {
                assertThat(distance).isCloseTo(0f, within(TOLERANCE)); // the center of the fan
            } else {
                assertThat(distance).isCloseTo(5f, within(TOLERANCE)); // the rim, a soft edge
                assertThat(u).isEqualTo(0f);
            }
        }
        // The caps point away from the line: below the start and above the end.
        assertThat(strip[(BODY / 2 - 1) * F + 1]).isCloseTo(-5f, within(TOLERANCE));
        assertThat(strip[(vertices - 1 - StrokeStrip.CAP_SEGMENTS) * F + 1]).isCloseTo(35f, within(TOLERANCE));
    }

    @Test
    void aStrokeNeedsTwoPoints() {
        assertThatThrownBy(() -> StrokeStrip.build(List.of(new Vector2(1, 1)), 10f))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
