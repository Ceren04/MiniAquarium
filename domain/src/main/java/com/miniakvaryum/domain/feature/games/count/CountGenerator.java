package com.miniakvaryum.domain.feature.games.count;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.count.CountPuzzle.Creature;
import com.miniakvaryum.domain.feature.games.count.CountPuzzle.Jar;
import com.miniakvaryum.domain.feature.games.count.CountPuzzle.Screen;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Makes "Count the fish" games (plan B1). Creatures stand in rows of five, so 13 is two full rows
 * and three; Medium shakes the rows a little; Hard mixes two kinds in a jar and puts two numbers
 * that differ by one on the same screen. The numbers of one screen are all different.
 */
public final class CountGenerator {

    /** Kinds of creatures; the picture files are {@code count-<kind>.png}. */
    public static final List<String> KINDS = List.of("clownfish", "crab", "starfish", "jellyfish", "turtle",
            "seahorse", "octopus", "shell");
    public static final int SCREENS = 2;
    public static final int PER_ROW = 5;
    /** Rows a jar has room for (20 creatures); rows are filled from the bottom. */
    public static final int ROWS = 4;

    private record Rules(int from, int to, int jars, float jitter, boolean mixed) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(1, 10, 4, 0f, false),
            Level.MEDIUM, new Rules(10, 17, 5, 0.25f, false),
            Level.HARD, new Rules(10, 20, 6, 0.2f, true)));

    /** Smallest and largest number and jars per screen of a level, for tests. */
    public static int[] rulesOf(Level level) {
        Rules r = RULES.get(level);
        return new int[] {r.from(), r.to(), r.jars()};
    }

    public CountPuzzle make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        List<Screen> screens = new ArrayList<>();
        for (int s = 0; s < SCREENS; s++) {
            List<Integer> numbers = numbers(rules, random);
            List<Jar> jars = new ArrayList<>();
            List<String> kinds = shuffled(KINDS, random);
            for (int j = 0; j < numbers.size(); j++) {
                List<String> inJar = rules.mixed()
                        ? List.of(kinds.get(j % kinds.size()), kinds.get((j + 3) % kinds.size()))
                        : List.of(kinds.get(j % kinds.size()));
                jars.add(new Jar(creatures(numbers.get(j), inJar, rules, random)));
            }
            screens.add(new Screen(jars, shuffled(numbers, random)));
        }
        return new CountPuzzle(screens);
    }

    /** Different numbers for the jars of one screen; in Hard two of them differ by one. */
    private static List<Integer> numbers(Rules rules, RandomSource random) {
        List<Integer> all = new ArrayList<>();
        for (int n = rules.from(); n <= rules.to(); n++) {
            all.add(n);
        }
        List<Integer> picked = new ArrayList<>();
        if (rules.mixed()) {
            int first = rules.from() + random.nextInt(rules.to() - rules.from());
            picked.add(first);
            picked.add(first + 1);
            all.remove(Integer.valueOf(first));
            all.remove(Integer.valueOf(first + 1));
        }
        for (Integer n : shuffled(all, random)) {
            if (picked.size() == rules.jars()) {
                break;
            }
            picked.add(n);
        }
        return shuffled(picked, random);
    }

    /** {@code count} creatures in rows of five from the bottom; two kinds are mixed in random order. */
    private static List<Creature> creatures(int count, List<String> kinds, Rules rules, RandomSource random) {
        List<String> order = new ArrayList<>();
        if (kinds.size() == 1) {
            for (int i = 0; i < count; i++) {
                order.add(kinds.get(0));
            }
        } else {
            int first = Math.max(1, Math.min(count - 1, count / 2 + random.nextInt(3) - 1));
            for (int i = 0; i < count; i++) {
                order.add(i < first ? kinds.get(0) : kinds.get(1));
            }
            order = shuffled(order, random);
        }
        List<Creature> creatures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int row = i / PER_ROW;
            int column = i % PER_ROW;
            float x = (column + 0.5f) / PER_ROW;
            float y = (row + 0.5f) / ROWS;
            if (rules.jitter() > 0) {
                x += (float) ((random.nextDouble() - 0.5) * rules.jitter() / PER_ROW);
                y += (float) ((random.nextDouble() - 0.5) * rules.jitter() / ROWS);
            }
            creatures.add(new Creature(order.get(i), x, y));
        }
        return creatures;
    }

    private static <T> List<T> shuffled(List<T> list, RandomSource random) {
        List<T> copy = new ArrayList<>(list);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T swap = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swap);
        }
        return copy;
    }
}
