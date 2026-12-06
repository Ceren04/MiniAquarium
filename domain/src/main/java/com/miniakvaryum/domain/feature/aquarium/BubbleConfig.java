package com.miniakvaryum.domain.feature.aquarium;

/**
 * Numbers of the bubbles a tap into the water makes (backlog E2.F3, D-089).
 *
 * @param bubblesPerTap how many bubbles one tap makes
 * @param spacing       horizontal distance between the bubbles of one tap, in world units
 * @param riseSpeed     how fast a bubble rises, in world units per second
 * @param lifetimeS     a bubble pops after this many seconds (or earlier at the surface)
 * @param maxBubbles    most bubbles in the water at the same time; the oldest go first
 * @param attractRange  a fish swims to a bubble at most this far away (food uses {@code detectRange})
 */
public record BubbleConfig(int bubblesPerTap, double spacing, double riseSpeed, double lifetimeS, int maxBubbles,
        double attractRange) {

    public BubbleConfig {
        if (bubblesPerTap < 1 || maxBubbles < bubblesPerTap) {
            throw new IllegalArgumentException("need 1 <= bubblesPerTap <= maxBubbles");
        }
        if (spacing < 0 || riseSpeed <= 0 || lifetimeS <= 0 || attractRange <= 0) {
            throw new IllegalArgumentException("spacing must be >= 0, riseSpeed, lifetimeS and attractRange > 0");
        }
    }

    /**
     * Three bubbles 30 units apart, rising 45 units per second for at most 6 s; at most 12; fish
     * up to 450 units away come (after the try-out: smaller and faster bubbles were hardly seen).
     */
    public static BubbleConfig defaults() {
        return new BubbleConfig(3, 30, 45, 6.0, 12, 450);
    }
}
