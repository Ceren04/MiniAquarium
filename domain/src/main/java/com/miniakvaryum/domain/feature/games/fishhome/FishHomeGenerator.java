package com.miniakvaryum.domain.feature.games.fishhome;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Makes a "Fish home" game (plan A3): colored tanks and the fish that belong in them, in the order
 * they swim in. Easy 3 tanks and 6 fish; Medium 5 tanks and 10 fish, 4 of them on the screen at a
 * time; Hard 6 tanks and 18 fish, 6 at a time, half of them spotted (the spots have another color,
 * the body color is the one that counts). Every tank gets at least one fish.
 */
public final class FishHomeGenerator {

    /** The tank colors; pictures {@code tank-<color>.png}, {@code fish-<color>.png}, {@code fish-spotted-<color>.png}. */
    public enum Color {
        RED, BLUE, YELLOW, GREEN, PURPLE, ORANGE;

        public String file() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** A fish: its body color and whether it has spots. */
    public record Fish(Color color, boolean spotted) {
    }

    /**
     * @param tanks   left to right
     * @param fish    in the order they come
     * @param visible how many fish swim on the screen at a time
     */
    public record Game(List<Color> tanks, List<Fish> fish, int visible) {

        public Game {
            tanks = List.copyOf(tanks);
            fish = List.copyOf(fish);
        }
    }

    private record Rules(int tanks, int fish, int visible, boolean spotted) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(3, 6, 6, false),
            Level.MEDIUM, new Rules(5, 10, 4, false),
            Level.HARD, new Rules(6, 18, 6, true)));

    public Game make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        List<Color> tanks = shuffled(Arrays.asList(Color.values()), random).subList(0, rules.tanks());
        List<Color> colors = new ArrayList<>(tanks);
        while (colors.size() < rules.fish()) {
            colors.add(tanks.get(random.nextInt(tanks.size())));
        }
        colors = shuffled(colors, random);
        List<Fish> fish = new ArrayList<>();
        for (int i = 0; i < colors.size(); i++) {
            fish.add(new Fish(colors.get(i), rules.spotted() && i % 2 == 1));
        }
        return new Game(new ArrayList<>(tanks), shuffled(fish, random), rules.visible());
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
