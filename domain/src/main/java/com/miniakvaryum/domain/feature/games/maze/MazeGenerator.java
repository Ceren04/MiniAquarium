package com.miniakvaryum.domain.feature.games.maze;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.maze.MazeMap.End;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Makes the 5 maps of a "Find the way" game (plan B3). Every fish has a lane; at each step some
 * pairs of neighbouring lanes swap, so their two paths cross like an X. A path therefore always
 * leads to exactly one end, and the number of crossings is exactly as the level wants: Easy 3
 * fish and 2-3 crossings, Medium 4 fish and 5-7, Hard 5 fish and 9-12. The treasure is never
 * straight above the fish that finds it, so following the path matters.
 */
public final class MazeGenerator {

    public static final int MAPS = 5;

    private record Rules(int fish, int crossingsFrom, int crossingsTo) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(3, 2, 3),
            Level.MEDIUM, new Rules(4, 5, 7),
            Level.HARD, new Rules(5, 9, 12)));

    /** Fish, fewest and most crossings of a level, for tests. */
    public static int[] rulesOf(Level level) {
        Rules r = RULES.get(level);
        return new int[] {r.fish(), r.crossingsFrom(), r.crossingsTo()};
    }

    public List<MazeMap> make(Level level, RandomSource random) {
        List<MazeMap> maps = new ArrayList<>();
        while (maps.size() < MAPS) {
            MazeMap map = map(RULES.get(level), random);
            if (!maps.contains(map)) {
                maps.add(map);
            }
        }
        return maps;
    }

    private static MazeMap map(Rules rules, RandomSource random) {
        while (true) {
            int n = rules.fish();
            int crossings = rules.crossingsFrom() + random.nextInt(rules.crossingsTo() - rules.crossingsFrom() + 1);
            // position[f] = lane of fish f now
            int[] position = new int[n];
            for (int f = 0; f < n; f++) {
                position[f] = f;
            }
            List<List<Integer>> lanes = new ArrayList<>();
            for (int f = 0; f < n; f++) {
                lanes.add(new ArrayList<>(List.of(f)));
            }
            int left = crossings;
            List<Integer> lastPairs = List.of();
            while (left > 0) {
                // One step: one or two swaps of neighbouring lanes that do not touch each other.
                boolean[] busy = new boolean[n];
                int swaps = Math.min(left, 1 + (n >= 4 ? random.nextInt(2) : 0));
                List<Integer> done = new ArrayList<>();
                for (int tries = 0; tries < 20 && done.size() < swaps; tries++) {
                    int lane = random.nextInt(n - 1);
                    // No pair crosses again right after it crossed: that would only zigzag back.
                    if (busy[lane] || busy[lane + 1] || lastPairs.contains(lane)) {
                        continue;
                    }
                    busy[lane] = true;
                    busy[lane + 1] = true;
                    done.add(lane);
                }
                for (int lane : done) {
                    int a = fishIn(position, lane);
                    int b = fishIn(position, lane + 1);
                    position[a] = lane + 1;
                    position[b] = lane;
                }
                if (done.isEmpty()) {
                    lastPairs = List.of();
                    continue;
                }
                lastPairs = done;
                left -= done.size();
                for (int f = 0; f < n; f++) {
                    lanes.get(f).add(position[f]);
                }
            }
            // A straight first and last step so the fish and the ends stand clear of crossings.
            for (int f = 0; f < n; f++) {
                lanes.get(f).add(0, f);
                lanes.get(f).add(position[f]);
            }
            int treasureFish = random.nextInt(n);
            if (position[treasureFish] == treasureFish) {
                continue;
            }
            List<End> ends = new ArrayList<>();
            List<End> dead = List.of(End.CAVE, End.ROCK, End.SEAWEED);
            for (int lane = 0; lane < n; lane++) {
                ends.add(lane == position[treasureFish] ? End.TREASURE : dead.get(random.nextInt(dead.size())));
            }
            return new MazeMap(lanes, ends);
        }
    }

    private static int fishIn(int[] position, int lane) {
        for (int f = 0; f < position.length; f++) {
            if (position[f] == lane) {
                return f;
            }
        }
        throw new IllegalStateException();
    }
}
