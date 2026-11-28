package com.miniakvaryum.domain.feature.games.count;

import java.util.List;

/**
 * One "Count the fish" game (plan B1): two screens of jars; the child drags each number bubble to
 * the jar with that many creatures.
 */
public record CountPuzzle(List<Screen> screens) {

    public CountPuzzle {
        screens = List.copyOf(screens);
    }

    /** All jars of all screens. */
    public int jarCount() {
        return screens.stream().mapToInt(s -> s.jars().size()).sum();
    }

    /**
     * One screen.
     *
     * @param jars    left to right
     * @param bubbles the numbers to drag, in the order they float; one per jar
     */
    public record Screen(List<Jar> jars, List<Integer> bubbles) {

        public Screen {
            jars = List.copyOf(jars);
            bubbles = List.copyOf(bubbles);
        }
    }

    /** A jar and the creatures in it; its number is how many there are. */
    public record Jar(List<Creature> creatures) {

        public Jar {
            creatures = List.copyOf(creatures);
        }

        public int count() {
            return creatures.size();
        }
    }

    /**
     * One creature in a jar.
     *
     * @param kind picture {@code assets/games/count/count-<kind>.png}
     * @param x    middle, from 0 (left of the water) to 1 (right)
     * @param y    middle, from 0 (bottom of the water) to 1 (top)
     */
    public record Creature(String kind, float x, float y) {
    }
}
