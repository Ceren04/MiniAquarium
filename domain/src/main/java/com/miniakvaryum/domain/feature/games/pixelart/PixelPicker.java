package com.miniakvaryum.domain.feature.games.pixelart;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Picks the picture of a new "Pixel art" game (D-080): the five pictures of a level come in a
 * random order, each once, then a new random round starts; the first of a new round is never the
 * last of the one before. So every picture comes as often as the others and never twice in a row.
 * Remembered while the app is open.
 */
public final class PixelPicker {

    private final List<PixelPattern> patterns;
    private final Map<Level, List<PixelPattern>> left = new EnumMap<>(Level.class);
    private final Map<Level, PixelPattern> last = new EnumMap<>(Level.class);

    public PixelPicker(List<PixelPattern> patterns) {
        this.patterns = List.copyOf(Objects.requireNonNull(patterns, "patterns"));
    }

    public PixelPattern next(Level level, RandomSource random) {
        List<PixelPattern> round = left.computeIfAbsent(level, l -> new ArrayList<>());
        if (round.isEmpty()) {
            patterns.stream().filter(p -> p.level() == level).forEach(round::add);
            for (int i = round.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                PixelPattern swap = round.get(i);
                round.set(i, round.get(j));
                round.set(j, swap);
            }
            if (round.size() > 1 && round.get(0).equals(last.get(level))) {
                round.add(round.remove(0));
            }
        }
        PixelPattern picked = round.remove(0);
        last.put(level, picked);
        return picked;
    }
}
