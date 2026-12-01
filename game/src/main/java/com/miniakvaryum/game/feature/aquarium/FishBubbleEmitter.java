package com.miniakvaryum.game.feature.aquarium;

import com.miniakvaryum.domain.core.util.RandomSource;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Makes every fish blow a few small bubbles from its mouth now and then. It keeps one countdown per fish and uses
 * no libGDX class (see {@code FishBubbleEmitterTest}).
 *
 * <p>The fish are given as plain {@link Source} values, so this class does not depend on the domain objects.
 */
final class FishBubbleEmitter {

    /** A fish as the emitter sees it. {@code facing} is +1 (right) or -1 (left). */
    record Source(String id, double x, double y, int facing) {
    }

    /** The mouth is at the front tip of the head: 70 units ahead of the body center, a little below the middle. */
    static final double MOUTH_OFFSET_X = 70;
    static final double MOUTH_OFFSET_Y = -2;

    static final double MIN_INTERVAL_SECONDS = 5;
    static final double MAX_INTERVAL_SECONDS = 11;
    static final double MIN_FIRST_DELAY_SECONDS = 1;
    static final int MIN_PER_PUFF = 1;
    static final int MAX_PER_PUFF = 3;

    /** Fish only blow the small bubbles: the smallest pictures. */
    private static final int SMALL_VARIANTS = 4;

    private final RandomSource random;
    private final Map<String, Double> secondsUntilNextPuff = new HashMap<>();

    FishBubbleEmitter(RandomSource random) {
        this.random = random;
    }

    /** Counts every fish's countdown down and lets the ones that reached zero blow their bubbles. */
    void update(double deltaSeconds, Collection<Source> fish, BubbleField field) {
        Set<String> present = new HashSet<>();
        for (Source source : fish) {
            present.add(source.id());
            double remaining = secondsUntilNextPuff.computeIfAbsent(source.id(),
                    id -> field.between(MIN_FIRST_DELAY_SECONDS, MAX_INTERVAL_SECONDS)) - deltaSeconds;
            if (remaining <= 0) {
                puff(source, field);
                remaining = field.between(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS);
            }
            secondsUntilNextPuff.put(source.id(), remaining);
        }
        secondsUntilNextPuff.keySet().retainAll(present); // a fish that is gone does not keep a countdown
    }

    private void puff(Source fish, BubbleField field) {
        int count = MIN_PER_PUFF + random.nextInt(MAX_PER_PUFF - MIN_PER_PUFF + 1);
        int firstSmall = Math.max(0, field.variantCount() - SMALL_VARIANTS);
        for (int i = 0; i < count; i++) {
            // Later bubbles of the same puff start a bit further ahead and higher, so they do not overlap.
            double x = fish.x() + fish.facing() * (MOUTH_OFFSET_X + i * 7);
            double y = fish.y() + MOUTH_OFFSET_Y + i * 9 + field.between(-3, 3);
            int variant = firstSmall + random.nextInt(field.variantCount() - firstSmall);
            field.spawn(x, y, variant);
        }
    }
}
