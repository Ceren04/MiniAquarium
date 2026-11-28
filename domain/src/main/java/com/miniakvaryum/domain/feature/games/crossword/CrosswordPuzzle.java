package com.miniakvaryum.domain.feature.games.crossword;

import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Placement;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One "Math crossword": the equations, the number of every number cell and the cells the child
 * fills in.
 *
 * @param rows    height of the grid in cells
 * @param columns width of the grid in cells
 * @param values  every number cell and its number
 * @param blanks  the empty number cells, in the order they can be solved
 */
public record CrosswordPuzzle(int rows, int columns, List<Equation> equations, Map<Cell, Integer> values,
        List<Cell> blanks) {

    public CrosswordPuzzle {
        equations = List.copyOf(equations);
        values = Map.copyOf(values);
        blanks = List.copyOf(blanks);
    }

    /** One equation "a op b = c". */
    public record Equation(Placement placement, Operation operation) {

        public Cell a() {
            return placement.cell(0);
        }

        public Cell b() {
            return placement.cell(2);
        }

        public Cell result() {
            return placement.cell(4);
        }
    }

    /** What is in a cell of the grid, for drawing. */
    public sealed interface Content permits NumberCell, SignCell {
    }

    /** A number; {@code blank} if the child fills it in. */
    public record NumberCell(int value, boolean blank) implements Content {
    }

    /** An operator sign or "=". */
    public record SignCell(char sign) implements Content {
    }

    /** What is in a cell, or null for an empty place of the grid. */
    public Content at(Cell cell) {
        if (values.containsKey(cell)) {
            return new NumberCell(values.get(cell), blanks.contains(cell));
        }
        for (Equation e : equations) {
            if (e.placement().cell(1).equals(cell)) {
                return new SignCell(e.operation().symbol());
            }
            if (e.placement().cell(3).equals(cell)) {
                return new SignCell('=');
            }
        }
        return null;
    }

    /** True if the blank cells can be filled one after the other, each from an equation with only it unknown. */
    public static boolean solvable(List<Equation> equations, Set<Cell> blanks) {
        java.util.Set<Cell> unknown = new java.util.HashSet<>(blanks);
        boolean progress = true;
        while (!unknown.isEmpty() && progress) {
            progress = false;
            for (Equation e : equations) {
                List<Cell> open = java.util.stream.Stream.of(e.a(), e.b(), e.result()).filter(unknown::contains).toList();
                if (open.size() == 1) {
                    unknown.remove(open.get(0));
                    progress = true;
                }
            }
        }
        return unknown.isEmpty();
    }
}
