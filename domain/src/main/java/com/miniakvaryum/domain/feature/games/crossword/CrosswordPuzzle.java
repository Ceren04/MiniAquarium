package com.miniakvaryum.domain.feature.games.crossword;

import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Placement;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * One "Math crossword": the equations, the number of every number cell and the cells the child
 * fills in.
 *
 * @param rows    height of the grid in cells
 * @param columns width of the grid in cells
 * @param values  every number cell and its number
 * @param blanks  the empty number cells, in the order they can be solved
 * @param forms   cells shown in another way than their number (D-082): a given cell as "7²", "√49"
 *                or "3/4·20", an empty cell as "2x" or "x/3"
 */
public record CrosswordPuzzle(int rows, int columns, List<Equation> equations, Map<Cell, Integer> values,
        List<Cell> blanks, Map<Cell, Form> forms) {

    public CrosswordPuzzle {
        equations = List.copyOf(equations);
        values = Map.copyOf(values);
        blanks = List.copyOf(blanks);
        forms = Map.copyOf(forms);
    }

    /** Without other forms: every cell shows its number. */
    public CrosswordPuzzle(int rows, int columns, List<Equation> equations, Map<Cell, Integer> values,
            List<Cell> blanks) {
        this(rows, columns, equations, values, blanks, Map.of());
    }

    /**
     * How a cell is shown when it is not just its number.
     *
     * @param text   "7²", "√49", "3/4·20" for a given cell; "2x" or "x/3" for an empty one
     * @param letter "x" or "y" for an empty cell where the letter is asked for, else ""
     * @param answer the number the child types: the letter's value (the cell's own number for a
     *               given cell, which is never asked)
     */
    public record Form(String text, String letter, int answer) {
        public Form {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(letter, "letter");
        }
    }

    /** The number the child must type for an empty cell: its number, or its letter's value. */
    public int answerOf(Cell cell) {
        Form form = forms.get(cell);
        return form != null && !form.letter().isEmpty() ? form.answer() : values.get(cell);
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

    /**
     * A number; {@code blank} if the child fills it in.
     *
     * @param form how it is shown, or null for just the number
     */
    public record NumberCell(int value, boolean blank, Form form) implements Content {
    }

    /** An operator sign or "=". */
    public record SignCell(char sign) implements Content {
    }

    /** What is in a cell, or null for an empty place of the grid. */
    public Content at(Cell cell) {
        if (values.containsKey(cell)) {
            return new NumberCell(values.get(cell), blanks.contains(cell), forms.get(cell));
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
