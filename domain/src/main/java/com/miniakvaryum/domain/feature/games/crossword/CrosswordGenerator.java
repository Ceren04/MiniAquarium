package com.miniakvaryum.domain.feature.games.crossword;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Placement;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordPuzzle.Equation;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordPuzzle.Form;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Makes a new "Math crossword" (plan C3, changed by D-072): takes one of the level's shapes, finds numbers for which
 * every equation is true, and empties as many number cells as the level wants, but only so many
 * that the puzzle can always be solved step by step. Each empty cell is then the only unknown of an
 * equation when it is its turn, so its answer is unique.
 */
public final class CrosswordGenerator {

    /**
     * @param plusMax   largest number in + and − equations
     * @param timesMax  largest factor in × and ÷ (smallest is 2)
     * Every empty cell needs its own equation to be sure of its answer, so a puzzle has at most as
     * many empty cells as equations (D-072).
     *
     * @param blanksMin fewest empty cells
     * @param blanksMax most empty cells
     * @param powers    given numbers shown as "7²" or "√49" (about every third one)
     * @param fractions given numbers shown as a fraction of a number, "3/4·20"
     * @param letters   empty cells that ask for a letter, "2x" or "x/3"
     */
    private record Rules(List<Operation> operations, int plusMax, int timesMax, int blanksMin, int blanksMax,
            boolean powers, int fractions, int letters) {
    }

    /**
     * Made harder after the try-out (D-082): Easy is the former Hard; Medium adds squares and
     * roots; Hard adds fractions and letters (algebra) and bigger factors.
     */
    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(List.of(Operation.values()), 100, 12, 7, 8, false, 0, 0),
            Level.MEDIUM, new Rules(List.of(Operation.values()), 100, 12, 7, 8, true, 0, 0),
            Level.HARD, new Rules(List.of(Operation.values()), 150, 15, 8, 8, true, 2, 2)));

    private static final int POWER_MAX = 15;
    private static final int[] DENOMINATORS = {2, 3, 4, 5, 6, 8, 10};
    private static final int FRACTION_OF_MAX = 200;
    private static final int FACTOR_MAX = 5;
    private static final int ANSWER_MAX = 999;
    private static final String[] LETTERS = {"x", "y"};

    /** Numbers tried per open cell before going back. */
    private static final int TRIES_PER_EQUATION = 12;
    private static final int STEPS_PER_ATTEMPT = 20000;

    private final Map<Level, List<List<Placement>>> layouts;
    private int steps;

    public CrosswordGenerator(Map<Level, List<List<Placement>>> layouts) {
        this.layouts = Objects.requireNonNull(layouts, "layouts");
    }

    /** Fewest and most empty cells of a level, for tests and texts. */
    public static int[] blanksOf(Level level) {
        return new int[] {RULES.get(level).blanksMin(), RULES.get(level).blanksMax()};
    }

    public CrosswordPuzzle make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        List<List<Placement>> shapes = layouts.get(level);
        while (true) {
            List<Placement> shape = shapes.get(random.nextInt(shapes.size()));
            List<Equation> equations = new ArrayList<>();
            for (Placement placement : shape) {
                equations.add(new Equation(placement,
                        rules.operations().get(random.nextInt(rules.operations().size()))));
            }
            Map<Cell, Integer> values = new HashMap<>();
            steps = 0;
            if (!fill(equations, values, rules, random)) {
                continue; // other operations next time
            }
            List<Cell> blanks = blanks(equations, values, rules, random);
            if (blanks == null) {
                continue;
            }
            int rows = 0;
            int columns = 0;
            for (Placement p : shape) {
                rows = Math.max(rows, p.cell(4).row() + 1);
                columns = Math.max(columns, p.cell(4).column() + 1);
            }
            return new CrosswordPuzzle(rows, columns, equations, values, blanks, forms(values, blanks, rules, random));
        }
    }

    // ------------------------------------------------------------ numbers

    /**
     * Finds numbers for all cells: picks a number for one open cell, works out every number that
     * follows from equations with two known numbers, and goes back when an equation cannot be true.
     */
    private boolean fill(List<Equation> equations, Map<Cell, Integer> values, Rules rules, RandomSource random) {
        if (++steps > STEPS_PER_ATTEMPT || !settle(equations, values, rules)) {
            return false;
        }
        Cell open = mostKnownOpenCell(equations, values);
        if (open == null) {
            return true;
        }
        int[] range = range(open, equations, rules);
        if (range[0] > range[1]) {
            return false;
        }
        for (int t = 0; t < TRIES_PER_EQUATION; t++) {
            Map<Cell, Integer> before = new HashMap<>(values);
            values.put(open, range[0] + random.nextInt(range[1] - range[0] + 1));
            if (fill(equations, values, rules, random)) {
                return true;
            }
            values.clear();
            values.putAll(before);
            if (steps > STEPS_PER_ATTEMPT) {
                return false;
            }
        }
        return false;
    }

    /** Works out the third number of every equation with two known ones; false on a contradiction. */
    private static boolean settle(List<Equation> equations, Map<Cell, Integer> values, Rules rules) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Equation e : equations) {
                Integer a = values.get(e.a());
                Integer b = values.get(e.b());
                Integer c = values.get(e.result());
                int known = (a == null ? 0 : 1) + (b == null ? 0 : 1) + (c == null ? 0 : 1);
                if (known == 3) {
                    if (!valid(e.operation(), a, b, c, rules)) {
                        return false;
                    }
                } else if (known == 2) {
                    int[] abc = complete(e.operation(), a, b, c);
                    if (abc == null || !valid(e.operation(), abc[0], abc[1], abc[2], rules)) {
                        return false;
                    }
                    values.put(e.a(), abc[0]);
                    values.put(e.b(), abc[1]);
                    values.put(e.result(), abc[2]);
                    changed = true;
                }
            }
        }
        return true;
    }

    /** The missing one of a, b, c (exactly one is null), or null if no whole number fits. */
    private static int[] complete(Operation op, Integer a, Integer b, Integer c) {
        if (c == null) {
            int r = op.apply(a, b);
            return r < 0 ? null : new int[] {a, b, r};
        }
        if (a == null) {
            Integer r = switch (op) {
                case PLUS -> c - b;
                case MINUS -> c + b;
                case TIMES -> b != 0 && c % b == 0 ? c / b : null;
                case DIVIDE -> b * c;
            };
            return r == null ? null : new int[] {r, b, c};
        }
        Integer r = switch (op) {
            case PLUS -> c - a;
            case MINUS -> a - c;
            case TIMES -> a != 0 && c % a == 0 ? c / a : null;
            case DIVIDE -> c != 0 && a % c == 0 ? a / c : null;
        };
        return r == null ? null : new int[] {a, r, c};
    }

    /** True if a op b = c and every number is within the level. */
    private static boolean valid(Operation op, int a, int b, int c, Rules rules) {
        if (op.apply(a, b) != c) {
            return false;
        }
        return switch (op) {
            case PLUS, MINUS -> within(a, 1, rules.plusMax()) && within(b, 1, rules.plusMax())
                    && within(c, 1, rules.plusMax());
            case TIMES -> within(a, 2, rules.timesMax()) && within(b, 2, rules.timesMax());
            case DIVIDE -> within(b, 2, rules.timesMax()) && within(c, 2, rules.timesMax());
        };
    }

    private static boolean within(int v, int low, int high) {
        return v >= low && v <= high;
    }

    /** The open cell in the equation with the most known numbers (so it settles soonest). */
    private static Cell mostKnownOpenCell(List<Equation> equations, Map<Cell, Integer> values) {
        Cell best = null;
        int bestKnown = -1;
        for (Equation e : equations) {
            List<Cell> cells = List.of(e.a(), e.b(), e.result());
            int known = (int) cells.stream().filter(values::containsKey).count();
            for (Cell cell : cells) {
                if (!values.containsKey(cell) && known > bestKnown) {
                    best = cell;
                    bestKnown = known;
                }
            }
        }
        return best;
    }

    /** Numbers a cell may have: the narrowest range of all its equations. */
    private static int[] range(Cell cell, List<Equation> equations, Rules rules) {
        int low = 1;
        int high = Integer.MAX_VALUE;
        for (Equation e : equations) {
            int role = cell.equals(e.a()) ? 0 : cell.equals(e.b()) ? 1 : cell.equals(e.result()) ? 2 : -1;
            if (role < 0) {
                continue;
            }
            int t = rules.timesMax();
            int[] r = switch (e.operation()) {
                case PLUS, MINUS -> new int[] {1, rules.plusMax()};
                case TIMES -> role < 2 ? new int[] {2, t} : new int[] {4, t * t};
                case DIVIDE -> role == 0 ? new int[] {4, t * t} : new int[] {2, t};
            };
            low = Math.max(low, r[0]);
            high = Math.min(high, r[1]);
        }
        return new int[] {low, high};
    }

    // ------------------------------------------------------------ empty cells

    /** Empties number cells one by one, keeping the puzzle solvable step by step. */
    private static List<Cell> blanks(List<Equation> equations, Map<Cell, Integer> values, Rules rules,
            RandomSource random) {
        int target = rules.blanksMin() + random.nextInt(rules.blanksMax() - rules.blanksMin() + 1);
        for (int attempt = 0; attempt < 30; attempt++) {
            Set<Cell> chosen = new LinkedHashSet<>();
            for (Cell cell : shuffled(new ArrayList<>(values.keySet()), random)) {
                if (chosen.size() == target) {
                    break;
                }
                chosen.add(cell);
                if (!CrosswordPuzzle.solvable(equations, chosen)) {
                    chosen.remove(cell);
                }
            }
            if (chosen.size() == target) {
                return solvingOrder(equations, chosen);
            }
        }
        return null;
    }

    // ------------------------------------------------------------ forms (D-082)

    /** Shows some given numbers as squares, roots or fractions and asks some empty cells for a letter. */
    private static Map<Cell, Form> forms(Map<Cell, Integer> values, List<Cell> blanks, Rules rules,
            RandomSource random) {
        Map<Cell, Form> forms = new HashMap<>();
        List<Cell> given = shuffled(values.keySet().stream().filter(c -> !blanks.contains(c))
                .sorted(java.util.Comparator.comparingInt(Cell::row).thenComparingInt(Cell::column)).toList(), random);
        int fractions = 0;
        for (Cell cell : given) {
            if (fractions == rules.fractions()) {
                break;
            }
            Form form = fraction(values.get(cell), random);
            if (form != null) {
                forms.put(cell, form);
                fractions++;
            }
        }
        if (rules.powers()) {
            int powers = 0;
            int wanted = Math.max(1, given.size() / 3);
            for (Cell cell : given) {
                if (powers == wanted) {
                    break;
                }
                Form form = forms.containsKey(cell) ? null : power(values.get(cell), random);
                if (form != null) {
                    forms.put(cell, form);
                    powers++;
                }
            }
        }
        List<Cell> asked = shuffled(blanks, random);
        for (int i = 0; i < rules.letters() && i < asked.size(); i++) {
            forms.put(asked.get(i), letter(values.get(asked.get(i)), LETTERS[i], random));
        }
        return forms;
    }

    /** "7²" for 49 or "√49" for 7, or null if the number has neither. */
    private static Form power(int value, RandomSource random) {
        int root = (int) Math.round(Math.sqrt(value));
        boolean square = root * root == value && root >= 2 && root <= POWER_MAX;
        boolean rootable = value >= 3 && value <= POWER_MAX; // "√4" would be too easy
        if (square && (!rootable || random.nextInt(2) == 0)) {
            return new Form(root + "²", "", value);
        }
        return rootable ? new Form("√" + value * value, "", value) : null;
    }

    /** "3/4·20" for 15: a fraction of a whole number, or null if none fits. */
    private static Form fraction(int value, RandomSource random) {
        for (int i : shuffledIndexes(DENOMINATORS.length, random)) {
            int q = DENOMINATORS[i];
            for (int p = q - 1; p >= 1; p--) {
                int whole = value / p * q;
                if (gcd(p, q) == 1 && value % p == 0 && whole <= FRACTION_OF_MAX && whole >= 2 * q) {
                    return new Form(p + "/" + q + "·" + whole, "", value);
                }
            }
        }
        return null;
    }

    /** "2x" (the child types the cell's number / 2) or "x/3" (number × 3). */
    private static Form letter(int value, String letter, RandomSource random) {
        List<Integer> factors = new ArrayList<>();
        for (int k = 2; k <= FACTOR_MAX; k++) {
            if (value % k == 0) {
                factors.add(k);
            }
        }
        boolean times = !factors.isEmpty() && (value * 2 > ANSWER_MAX || random.nextInt(2) == 0);
        if (times) {
            int k = factors.get(random.nextInt(factors.size()));
            return new Form(k + letter, letter, value / k);
        }
        int k = 2 + random.nextInt(Math.max(1, Math.min(FACTOR_MAX, ANSWER_MAX / value) - 1));
        return new Form(letter + "/" + k, letter, value * k);
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    private static List<Integer> shuffledIndexes(int n, RandomSource random) {
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            indexes.add(i);
        }
        return shuffled(indexes, random);
    }

    private static List<Cell> solvingOrder(List<Equation> equations, Set<Cell> blanks) {
        Set<Cell> unknown = new LinkedHashSet<>(blanks);
        List<Cell> order = new ArrayList<>();
        while (!unknown.isEmpty()) {
            for (Equation e : equations) {
                List<Cell> open = java.util.stream.Stream.of(e.a(), e.b(), e.result()).filter(unknown::contains)
                        .toList();
                if (open.size() == 1) {
                    unknown.remove(open.get(0));
                    order.add(open.get(0));
                }
            }
        }
        return order;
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
