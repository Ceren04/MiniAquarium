package com.miniakvaryum.domain.feature.games.animals;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Makes the 8 sounds of a "Who says that?" game (plan A1): 8 different animals; Easy offers 3
 * animals of different families, Medium 4, Hard 6 and always the sound-alike of the answer when
 * it has one (lion and wolf, cat and dog, bird and duck). Sheep and goat are never offered
 * together.
 */
public final class AnimalGenerator {

    public static final int QUESTIONS = 8;

    private static final Map<Level, Integer> OPTIONS = new EnumMap<>(Map.of(
            Level.EASY, 3, Level.MEDIUM, 4, Level.HARD, 6));

    public static int optionsOf(Level level) {
        return OPTIONS.get(level);
    }

    public List<AnimalQuestion> make(Level level, RandomSource random) {
        List<Animal> answers = shuffled(Arrays.asList(Animal.values()), random).subList(0, QUESTIONS);
        List<AnimalQuestion> questions = new ArrayList<>();
        for (Animal answer : answers) {
            questions.add(new AnimalQuestion(answer, options(answer, level, random)));
        }
        return questions;
    }

    private static List<Animal> options(Animal answer, Level level, RandomSource random) {
        int count = OPTIONS.get(level);
        List<Animal> options = new ArrayList<>();
        options.add(answer);
        if (level == Level.HARD && answer.soundAlike() != null) {
            options.add(answer.soundAlike());
        }
        for (Animal a : shuffled(Arrays.asList(Animal.values()), random)) {
            if (options.size() == count) {
                break;
            }
            if (options.contains(a) || options.stream().anyMatch(o -> o.neverWith(a))) {
                continue;
            }
            if (level == Level.EASY && options.stream().anyMatch(o -> o.family() == a.family())) {
                continue;
            }
            options.add(a);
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
