package com.miniakvaryum.game.feature.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.badlogic.gdx.math.Vector2;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for the middle line of the maze paths. They need no window. */
class MazePathsTest {

    private static final float[] LANE_X = {0f, 100f, 200f};
    private static final float TOLERANCE = 0.001f;
    /** Lanes 100 apart and steps 100 high: one lane per step is a slope of 1. */
    private static final float FROM_Y = 0f;

    private static List<Vector2> line(Integer... lanes) {
        return MazePaths.centerLine(List.of(lanes), LANE_X, FROM_Y, 100f * (lanes.length - 1));
    }

    /** dx/dy of the piece that starts at the point at y. */
    private static float slopeAfter(List<Vector2> points, float y) {
        for (int i = 0; i < points.size() - 1; i++) {
            if (Math.abs(points.get(i).y - y) < TOLERANCE) {
                Vector2 a = points.get(i);
                Vector2 b = points.get(i + 1);
                return (b.x - a.x) / (b.y - a.y);
            }
        }
        throw new AssertionError("no point at y " + y);
    }

    @Test
    void movingTwoLanesInARowHasNoUprightKinkBetweenTheSteps() {
        List<Vector2> points = line(0, 0, 1, 2, 2);

        // Lane 1 is passed at y 200 at the full slope, not standing upright.
        assertThat(slopeAfter(points, 200f)).isGreaterThan(0.9f);
    }

    @Test
    void turningBackStandsUprightBetweenTheSteps() {
        List<Vector2> points = line(0, 0, 1, 0, 0);

        // Upright at the step: the first short piece after it only starts to lean (a full lane
        // per step would be 1).
        assertThat(Math.abs(slopeAfter(points, 200f))).isLessThan(0.25f);
    }

    @Test
    void aPathThatStaysInItsLaneIsStraight() {
        for (Vector2 p : line(1, 1, 1, 1)) {
            assertThat(p.x).isCloseTo(100f, within(TOLERANCE));
        }
    }

    @Test
    void withinAStepAPathNeverLeavesTheLanesOfThatStep() {
        List<Integer> lanes = List.of(0, 1, 2, 1, 2, 2, 1, 0, 0);
        List<Vector2> points = MazePaths.centerLine(lanes, LANE_X, FROM_Y, 800f);

        for (Vector2 p : points) {
            int step = Math.min(lanes.size() - 2, (int) (p.y / 100f));
            float a = LANE_X[lanes.get(step)];
            float b = LANE_X[lanes.get(step + 1)];
            assertThat(p.x).isBetween(Math.min(a, b) - TOLERANCE, Math.max(a, b) + TOLERANCE);
        }
    }
}
