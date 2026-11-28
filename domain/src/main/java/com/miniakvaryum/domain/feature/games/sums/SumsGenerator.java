package com.miniakvaryum.domain.feature.games.sums;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.count.CountGenerator;
import com.miniakvaryum.domain.feature.games.sums.SumQuestion.Asked;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Makes the 8 questions of a "Sea sums" game (plan B2, changed by D-075). Everything is shown as
 * pictures:
 * <ul>
 *   <li>Easy: sums from 2 to 10, 3 answers;</li>
 *   <li>Medium: sums from 11 to 20, groups of at most 10, 4 answers;</li>
 *   <li>Hard: 4 sums from 16 to 25 with groups of up to 15, and 4 questions with a hidden group
 *       ("picture + ? = picture" twice, "? + picture = picture" twice) whose result is 11 to 20;
 *       4 answers.</li>
 * </ul>
 * The wrong answers are close to the right one (1 or 2 away, 3 or 4 only for a very small
 * answer), all different and never below 1. No question comes twice in a game.
 */
public final class SumsGenerator {

    public static final int QUESTIONS = 8;
    /** Creatures per row in a picture. */
    public static final int PER_ROW = 5;

    /**
     * @param sumFrom   smallest sum of a "find the sum" question
     * @param sumTo     largest sum
     * @param maxGroup  largest group in a "find the sum" question
     * @param hiddenTo  largest result of a "hidden group" question (it is shown as a picture)
     */
    private record Rules(int sumFrom, int sumTo, int maxGroup, int options, int hidden, int hiddenFrom,
            int hiddenTo) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(2, 10, 9, 3, 0, 0, 0),
            Level.MEDIUM, new Rules(11, 20, 10, 4, 0, 0, 0),
            Level.HARD, new Rules(16, 25, 15, 4, 4, 11, 20)));

    /** Smallest and largest sum, answers and hidden-group questions of a level, for tests. */
    public static int[] rulesOf(Level level) {
        Rules r = RULES.get(level);
        return new int[] {r.sumFrom(), r.sumTo(), r.options(), r.hidden(), r.maxGroup(), r.hiddenTo()};
    }

    public List<SumQuestion> make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        List<SumQuestion> questions = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < QUESTIONS; i++) {
            Asked asked = i >= rules.hidden() ? Asked.SUM : i % 2 == 0 ? Asked.SECOND : Asked.FIRST;
            int a;
            int b;
            do {
                if (asked == Asked.SUM) {
                    int sum = rules.sumFrom() + random.nextInt(rules.sumTo() - rules.sumFrom() + 1);
                    int low = Math.max(1, sum - rules.maxGroup());
                    int high = Math.min(rules.maxGroup(), sum - 1);
                    a = low + random.nextInt(high - low + 1);
                    b = sum - a;
                } else {
                    int sum = rules.hiddenFrom() + random.nextInt(rules.hiddenTo() - rules.hiddenFrom() + 1);
                    a = 1 + random.nextInt(sum - 1);
                    b = sum - a;
                }
            } while (!used.add(a + "+" + b + asked));
            String kind = CountGenerator.KINDS.get(random.nextInt(CountGenerator.KINDS.size()));
            SumQuestion draft = new SumQuestion(a, b, kind, asked, List.of());
            questions.add(new SumQuestion(a, b, kind, asked, options(draft.answer(), rules, random)));
        }
        return shuffled(questions, random);
    }

    private static List<Integer> options(int answer, Rules rules, RandomSource random) {
        List<Integer> near = new ArrayList<>();
        for (int d : new int[] {-2, -1, 1, 2}) {
            if (answer + d >= 1) {
                near.add(answer + d);
            }
        }
        List<Integer> options = new ArrayList<>();
        options.add(answer);
        for (Integer n : shuffled(near, random)) {
            if (options.size() < rules.options()) {
                options.add(n);
            }
        }
        // A small answer (1 or 2) has too few neighbours above 0: then also 3 and 4 away.
        for (int d = 3; options.size() < rules.options(); d++) {
            options.add(answer + d);
        }
        return shuffled(options, random);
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
