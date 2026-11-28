package com.miniakvaryum.domain.feature.games.pixelart;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Picks the picture of a new "Pixel art" game: one of the five of the level, never the one
 * played last on that level (while the game is open).
 */
public final class PixelPicker {

    private final List<PixelPattern> patterns;
    private final Map<Level, PixelPattern> last = new EnumMap<>(Level.class);

    public PixelPicker(List<PixelPattern> patterns) {
        this.patterns = List.copyOf(Objects.requireNonNull(patterns, "patterns"));
    }

    public PixelPattern next(Level level, RandomSource random) {
        PixelPattern before = last.get(level);
        List<PixelPattern> choices = patterns.stream()
                .filter(p -> p.level() == level && !p.equals(before)).toList();
        if (choices.isEmpty()) {
            choices = patterns.stream().filter(p -> p.level() == level).toList();
        }
        PixelPattern picked = choices.get(random.nextInt(choices.size()));
        last.put(level, picked);
        return picked;
    }
}
