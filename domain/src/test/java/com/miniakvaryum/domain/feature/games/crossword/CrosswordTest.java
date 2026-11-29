package com.miniakvaryum.domain.feature.games.crossword;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Placement;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordPuzzle.Equation;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plan C3: 1000 puzzles per level are true, within the level and have exactly one solution. */
class CrosswordTest {

    private static final int PUZZLES = 1000;
    private static final int LARGEST = 225;
    private final CrosswordGenerator generator = new CrosswordGenerator(CrosswordLayouts.defaults());

    private static RandomSource seeded(long seed) {
        Random random = new Random(seed);
        return new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return random.nextInt(bound);
            }

            @Override
            public double nextDouble() {
                return random.nextDouble();
            }
        };
    }

    @Test
    void shapesCrossOnlyInNumbersAndNumbersNeverTouch() {
        for (Level level : Level.values()) {
            List<List<Placement>> shapes = CrosswordLayouts.defaults().get(level);
            assertThat(shapes).hasSize(6);
            for (List<Placement> shape : shapes) {
                assertThat(shape).hasSize(8);
                Map<Cell, Integer> part = new HashMap<>();
                Set<Cell> signs = new HashSet<>();
                Set<Cell> numbers = new HashSet<>();
                for (Placement p : shape) {
                    for (int k = 0; k < 5; k++) {
                        (k % 2 == 0 ? numbers : signs).add(p.cell(k));
                    }
                }
                for (Cell n : numbers) {
                    if (numbers.contains(new Cell(n.row(), n.column() + 2))) {
                        assertThat(signs).as("%s: sign right of %s", shape, n).contains(new Cell(n.row(), n.column() + 1));
                    }
                    if (numbers.contains(new Cell(n.row() + 2, n.column()))) {
                        assertThat(signs).as("%s: sign below %s", shape, n).contains(new Cell(n.row() + 1, n.column()));
                    }
                }
                for (Placement p : shape) {
                    for (int k = 0; k < 5; k++) {
                        Integer before = part.put(p.cell(k), k);
                        if (before != null) {
                            assertThat(k % 2).as("%s crosses at a sign", shape).isZero();
                            assertThat(before % 2).isZero();
                        }
                    }
                }
            }
        }
    }

    @Test
    void everyPuzzleIsTrueWithinTheLevelAndHasExactlyOneSolution() {
        for (Level level : Level.values()) {
            int[] blanks = CrosswordGenerator.blanksOf(level);
            for (long seed = 0; seed < PUZZLES; seed++) {
                CrosswordPuzzle puzzle = generator.make(level, seeded(seed));
                for (Equation e : puzzle.equations()) {
                    int a = puzzle.values().get(e.a());
                    int b = puzzle.values().get(e.b());
                    int c = puzzle.values().get(e.result());
                    assertThat(e.operation().apply(a, b)).as("%s %s", level, e).isEqualTo(c);
                    assertThat(c).isGreaterThanOrEqualTo(0);
                    if (e.operation() == Operation.TIMES) {
                        assertThat(a).isLessThanOrEqualTo(level == Level.HARD ? 15 : 12);
                        assertThat(b).isLessThanOrEqualTo(level == Level.HARD ? 15 : 12);
                    } else if (e.operation() != Operation.DIVIDE) {
                        assertThat(List.of(a, b, c)).allMatch(v -> v <= (level == Level.HARD ? 150 : 100));
                    }
                }
                assertThat(puzzle.blanks().size()).isBetween(blanks[0], blanks[1]);
                assertThat(solutions(puzzle)).as("%s seed %d", level, seed).isEqualTo(1);
            }
        }
    }

    /** D-082: Easy plain, Medium squares and roots, Hard also fractions and letters; every form is true. */
    @Test
    void formsShowTheSameNumberAndAskForTheRightLetter() {
        for (Level level : Level.values()) {
            Set<String> kinds = new HashSet<>();
            for (long seed = 0; seed < PUZZLES; seed++) {
                CrosswordPuzzle puzzle = generator.make(level, seeded(seed));
                puzzle.forms().forEach((cell, form) -> {
                    int value = puzzle.values().get(cell);
                    String t = form.text();
                    if (puzzle.blanks().contains(cell)) {
                        kinds.add("letter");
                        assertThat(form.letter()).isIn("x", "y");
                        int k = Integer.parseInt(t.replace(form.letter(), "").replace("/", ""));
                        assertThat(t.startsWith(form.letter()) ? form.answer() / k : form.answer() * k).isEqualTo(value);
                        assertThat(t.startsWith(form.letter()) ? form.answer() % k : 0).isZero();
                        assertThat(form.answer()).isBetween(1, 999);
                        assertThat(puzzle.answerOf(cell)).isEqualTo(form.answer());
                    } else if (t.endsWith("²")) {
                        kinds.add("square");
                        int n = Integer.parseInt(t.substring(0, t.length() - 1));
                        assertThat(n * n).isEqualTo(value);
                    } else if (t.startsWith("√")) {
                        kinds.add("root");
                        assertThat(Integer.parseInt(t.substring(1))).isEqualTo(value * value);
                    } else {
                        kinds.add("fraction");
                        String[] parts = t.split("[/·]");
                        int p = Integer.parseInt(parts[0]);
                        int q = Integer.parseInt(parts[1]);
                        int n = Integer.parseInt(parts[2]);
                        assertThat(p).isLessThan(q);
                        assertThat(p * n).isEqualTo(value * q);
                    }
                });
            }
            switch (level) {
                case EASY -> assertThat(kinds).isEmpty();
                case MEDIUM -> assertThat(kinds).containsExactlyInAnyOrder("square", "root");
                case HARD -> assertThat(kinds).containsExactlyInAnyOrder("square", "root", "fraction", "letter");
            }
        }
    }

    @Test
    void aLetterCellWantsTheLetter() {
        CrosswordPuzzle puzzle = generator.make(Level.HARD, seeded(3));
        Cell cell = puzzle.blanks().stream().filter(c -> puzzle.forms().containsKey(c)).findFirst().orElseThrow();
        CrosswordRound round = new CrosswordRound(puzzle);
        int answer = puzzle.forms().get(cell).answer();
        if (answer != puzzle.values().get(cell)) {
            assertThat(round.answer(cell, puzzle.values().get(cell))).isEqualTo(CrosswordRound.Answer.WRONG);
        }
        assertThat(round.answer(cell, answer)).isEqualTo(CrosswordRound.Answer.RIGHT);
    }

    @Test
    void rightAnswersLockWrongOnesCount() {
        CrosswordPuzzle puzzle = generator.make(Level.EASY, seeded(1));
        CrosswordRound round = new CrosswordRound(puzzle);
        Cell first = puzzle.blanks().get(0);
        int right = puzzle.values().get(first);
        assertThat(round.answer(first, right + 1)).isEqualTo(CrosswordRound.Answer.WRONG);
        assertThat(round.isOpen(first)).isTrue();
        assertThat(round.answer(first, right)).isEqualTo(CrosswordRound.Answer.RIGHT);
        assertThat(round.answer(first, right)).isEqualTo(CrosswordRound.Answer.IGNORED);
        Cell given = puzzle.values().keySet().stream().filter(c -> !puzzle.blanks().contains(c)).findFirst()
                .orElseThrow();
        assertThat(round.answer(given, 0)).isEqualTo(CrosswordRound.Answer.IGNORED);
        for (Cell cell : puzzle.blanks()) {
            round.answer(cell, puzzle.values().get(cell));
        }
        assertThat(round.done()).isTrue();
        assertThat(round.mistakes()).isEqualTo(1);
    }

    /** Counts the fillings of the blanks (0 to LARGEST each) that make every equation true, up to 2. */
    private static int solutions(CrosswordPuzzle puzzle) {
        Map<Cell, Integer> known = new HashMap<>(puzzle.values());
        puzzle.blanks().forEach(known::remove);
        return count(puzzle, puzzle.blanks(), 0, known);
    }

    private static int count(CrosswordPuzzle puzzle, List<Cell> blanks, int index, Map<Cell, Integer> known) {
        if (index == blanks.size()) {
            return 1;
        }
        int found = 0;
        Cell cell = blanks.get(index);
        for (int v = 0; v <= LARGEST && found < 2; v++) {
            known.put(cell, v);
            if (consistent(puzzle, known)) {
                found += count(puzzle, blanks, index + 1, known);
            }
            known.remove(cell);
        }
        return found;
    }

    private static boolean consistent(CrosswordPuzzle puzzle, Map<Cell, Integer> known) {
        for (Equation e : puzzle.equations()) {
            Integer a = known.get(e.a());
            Integer b = known.get(e.b());
            Integer c = known.get(e.result());
            if (a != null && b != null && c != null && e.operation().apply(a, b) != c) {
                return false;
            }
        }
        return true;
    }

    @Test
    void theSolvableCheckNeedsOneUnknownPerStep() {
        Placement row = new Placement(true, 0, 0);
        Equation e = new Equation(row, Operation.PLUS);
        assertThat(CrosswordPuzzle.solvable(List.of(e), Set.of(row.cell(0)))).isTrue();
        assertThat(CrosswordPuzzle.solvable(List.of(e), new HashSet<>(List.of(row.cell(0), row.cell(4))))).isFalse();
    }
}
