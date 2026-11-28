package com.miniakvaryum.domain.feature.games.sums;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.count.CountGenerator;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Makes the 8 questions of a "Sea sums" game (plan B2): Easy sums up to 10 with pictures and 3
 * answers; Medium up to 20 with pictures and 4 answers; Hard up to 20, half pictures and half
 * digits, two of the digit questions "a + ? = c". The wrong answers are close to the right one
 * (1 or 2 away, 3 or 4 only for a very small answer), all different and never below 1. No question comes twice in a game.
 */
public final class SumsGenerator {

    public static final int QUESTIONS = 8;
    /** Largest group of creatures in a picture question (two rows of five). */
    public static final int MAX_GROUP = 10;

    private record Rules(int maxSum, int options, int digitQuestions, int missingQuestions) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(10, 3, 0, 0),
            Level.MEDIUM, new Rules(20, 4, 0, 0),
            Level.HARD, new Rules(20, 4, 4, 2)));

    /** Largest sum and number of answers of a level, for tests. */
    public static int[] rulesOf(Level level) {
        return new int[] {RULES.get(level).maxSum(), RULES.get(level).options()};
    }

    public List<SumQuestion> make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        List<SumQuestion> questions = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < QUESTIONS; i++) {
            boolean pictures = i >= rules.digitQuestions();
            boolean missing = !pictures && i < rules.missingQuestions();
            int a;
            int b;
            do {
                int most = pictures ? Math.min(MAX_GROUP, rules.maxSum() - 1) : rules.maxSum() - 1;
                a = 1 + random.nextInt(most);
                int bMost = Math.min(rules.maxSum() - a, pictures ? MAX_GROUP : rules.maxSum());
                b = 1 + random.nextInt(bMost);
            } while (!used.add(a + "+" + b + (missing ? "?" : "")));
            String kind = CountGenerator.KINDS.get(random.nextInt(CountGenerator.KINDS.size()));
            int answer = missing ? b : a + b;
            questions.add(new SumQuestion(a, b, kind, pictures, missing, options(answer, rules, random)));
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
