package com.miniakvaryum.game.feature.aquarium;

/**
 * Decides which of the pellet pictures a pellet wears.
 *
 * <p>The choice is made from the pellet's id, not from a random number. Two reasons: the same pellet must keep
 * its picture in every frame (a new random draw per frame would flicker), and the game's random source is
 * scripted in the domain tests, so drawing from it for a purely visual detail would break those tests. A UUID is
 * random already, so the pellets still look random to the child.
 */
final class PelletVariants {

    private PelletVariants() {
    }

    /** Returns an index in [0, count) that is always the same for the same id. */
    static int indexFor(String pelletId, int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive: " + count);
        }
        // Fibonacci hashing: spreads similar ids ("p1", "p2") over all variants.
        int scrambled = pelletId.hashCode() * 0x9E3779B9;
        return Math.floorMod(scrambled >>> 8, count);
    }
}
