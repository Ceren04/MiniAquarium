package com.miniakvaryum.domain.feature.games.crossword;

import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The shapes of crossing equations per level of "Math crossword" (plan C3). An equation
 * "a + b = c" takes five cells in a row ({@code H}) or a column ({@code V}) from its first cell
 * {@code row,column}; equations cross only in number cells, and two numbers next to each other
 * always have a sign between them (D-072). Easy has 4 equations (4 shapes, all there are), Medium 6
 * and Hard 8 (6 shapes each).
 */
public final class CrosswordLayouts {

    private CrosswordLayouts() {
    }

    /** One equation of a shape. */
    public record Placement(boolean horizontal, int row, int column) {

        /** The cell of the k-th of the five parts (0 a, 1 operator, 2 b, 3 "=", 4 c). */
        public Cell cell(int k) {
            return horizontal ? new Cell(row, column + k) : new Cell(row + k, column);
        }
    }

    /** A cell of the grid; row 0 is the top. */
    public record Cell(int row, int column) {
    }

    public static Map<Level, List<List<Placement>>> defaults() {
        Map<Level, List<String>> layouts = new EnumMap<>(Level.class);
        layouts.put(Level.EASY, List.of(
                "V0,4 V2,2 H2,0 H4,2",
                "V0,2 V2,4 H2,2 H4,0",
                "V0,0 V0,4 H0,0 H4,0",
                "V0,2 V2,4 H2,0 H4,2"));
        layouts.put(Level.MEDIUM, List.of(
                "V0,0 V0,2 V0,4 H0,0 H2,0 H4,0",
                "V0,2 V0,4 V2,6 H0,0 H2,2 H4,2",
                "V0,0 V2,2 V2,4 H2,0 H4,0 H6,2",
                "V0,2 V0,4 V4,0 H0,0 H2,2 H4,0",
                "V0,0 V0,4 V2,2 H0,4 H2,0 H4,0",
                "V0,0 V0,4 V4,2 H0,0 H2,4 H4,0"));
        layouts.put(Level.HARD, List.of(
                "V0,0 V0,4 V0,8 V4,2 H0,0 H2,4 H4,0 H8,2",
                "V0,0 V0,4 V2,8 V4,2 H0,0 H2,4 H4,0 H8,0",
                "V0,6 V4,2 V4,4 V6,0 H0,6 H4,2 H6,0 H8,0",
                "V0,6 V0,8 V2,4 V6,0 H0,6 H2,4 H4,4 H6,0",
                "V0,2 V4,0 V4,4 V4,8 H0,0 H4,0 H6,4 H8,0",
                "V0,0 V0,4 V0,8 V4,6 H0,4 H2,0 H4,4 H8,4"));
        Map<Level, List<List<Placement>>> result = new EnumMap<>(Level.class);
        layouts.forEach((level, shapes) -> result.put(level, shapes.stream().map(CrosswordLayouts::parse).toList()));
        return result;
    }

    /** "H4,2 V2,4" to placements. */
    static List<Placement> parse(String shape) {
        List<Placement> placements = new ArrayList<>();
        for (String part : shape.trim().split("\\s+")) {
            String[] rc = part.substring(1).split(",");
            placements.add(new Placement(part.charAt(0) == 'H', Integer.parseInt(rc[0]), Integer.parseInt(rc[1])));
        }
        return List.copyOf(placements);
    }
}
