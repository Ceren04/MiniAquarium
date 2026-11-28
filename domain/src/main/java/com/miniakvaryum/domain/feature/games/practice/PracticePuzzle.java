package com.miniakvaryum.domain.feature.games.practice;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The practice game that stands in for a learning game until it is built: colored fish go into
 * the tank of the same color. Easy has 3 tanks and 6 fish, Medium 4 and 8, Hard 5 and 10; every
 * tank gets at least one fish and at most {@link #MAX_PER_TANK}, the rest is random.
 *
 * @param tanks colors of the tanks, left to right (indices into the color list of the screen)
 * @param fish  colors of the fish, in the order they are shown
 */
public record PracticePuzzle(List<Integer> tanks, List<Integer> fish) {

    /** Number of colors the screen must offer. */
    public static final int COLORS = 6;
    /** Most fish in one tank. */
    public static final int MAX_PER_TANK = 4;
    private static final int FISH_PER_TANK = 2;

    public PracticePuzzle {
        tanks = List.copyOf(tanks);
        fish = List.copyOf(fish);
    }

    public static PracticePuzzle make(Level level, RandomSource random) {
        Objects.requireNonNull(level, "level");
        int tankCount = 3 + level.ordinal();
        List<Integer> colors = new ArrayList<>();
        for (int c = 0; c < COLORS; c++) {
            colors.add(c);
        }
        shuffle(colors, random);
        List<Integer> tanks = colors.subList(0, tankCount);
        List<Integer> fish = new ArrayList<>(tanks);
        int[] count = new int[COLORS];
        tanks.forEach(t -> count[t]++);
        for (int extra = tankCount * (FISH_PER_TANK - 1); extra > 0; extra--) {
            List<Integer> room = tanks.stream().filter(t -> count[t] < MAX_PER_TANK).toList();
            int tank = room.get(random.nextInt(room.size()));
            count[tank]++;
            fish.add(tank);
        }
        shuffle(fish, random);
        return new PracticePuzzle(tanks, fish);
    }

    /** Fisher-Yates with the game's random source. */
    static <T> void shuffle(List<T> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T swap = list.get(i);
            list.set(i, list.get(j));
            list.set(j, swap);
        }
    }
}
