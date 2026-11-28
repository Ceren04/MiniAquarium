package com.miniakvaryum.domain.feature.games.maze;

import java.util.List;

/**
 * One map of "Find the way" (plan B3): numbered fish at the bottom, ends at the top (one
 * treasure, the others dead ends), and a water path from every fish to one end. Paths only meet
 * where two of them cross.
 *
 * @param lanes for every fish (index = fish, its number is index + 1) the lane it swims in at
 *              each step from the bottom (step 0, the fish) to the top (the last step, its end);
 *              lane 0 is the left
 * @param ends  what is at the top of every lane
 */
public record MazeMap(List<List<Integer>> lanes, List<End> ends) {

    /** What waits at the top of a path. */
    public enum End { TREASURE, CAVE, ROCK, SEAWEED }

    public MazeMap {
        lanes = lanes.stream().map(List::copyOf).toList();
        ends = List.copyOf(ends);
    }

    public int fishCount() {
        return lanes.size();
    }

    /** Steps from the bottom to the top, both included. */
    public int steps() {
        return lanes.get(0).size();
    }

    /** The lane where a fish arrives. */
    public int arrival(int fish) {
        return lanes.get(fish).get(steps() - 1);
    }

    /** The fish whose path leads to the treasure. */
    public int treasureFish() {
        for (int f = 0; f < fishCount(); f++) {
            if (ends.get(arrival(f)) == End.TREASURE) {
                return f;
            }
        }
        throw new IllegalStateException("no treasure");
    }

    /** How many times two paths cross. */
    public int crossings() {
        int count = 0;
        for (int s = 1; s < steps(); s++) {
            for (int f = 0; f < fishCount(); f++) {
                if (!lanes.get(f).get(s).equals(lanes.get(f).get(s - 1))) {
                    count++;
                }
            }
        }
        return count / 2;
    }
}
