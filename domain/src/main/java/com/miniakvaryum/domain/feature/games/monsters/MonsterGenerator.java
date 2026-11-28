package com.miniakvaryum.domain.feature.games.monsters;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.monsters.Monster.Paint;
import com.miniakvaryum.domain.feature.games.monsters.Monster.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Makes a "Hungry sea monsters" game (plan A2): the monsters on the screen and the food pieces in
 * the order they come; every monster eats two pieces.
 * <ul>
 *   <li>Easy: 4 monsters with 4 different shapes and 4 different colors (the shape is enough);</li>
 *   <li>Medium: 7 monsters, all 5 shapes, two of them in two colors (there the color matters);</li>
 *   <li>Hard: 10 monsters, every shape in two colors (shape and color together).</li>
 * </ul>
 */
public final class MonsterGenerator {

    public static final int PIECES_PER_MONSTER = 2;

    /** One game: the monsters, left to right and top to bottom, and the food in order. */
    public record Game(List<Monster> monsters, List<Monster> food) {

        public Game {
            monsters = List.copyOf(monsters);
            food = List.copyOf(food);
        }
    }

    public Game make(Level level, RandomSource random) {
        List<Shape> shapes = shuffled(Arrays.asList(Shape.values()), random);
        List<Paint> paints = shuffled(Arrays.asList(Paint.values()), random);
        List<Monster> monsters = new ArrayList<>();
        switch (level) {
            case EASY -> {
                for (int i = 0; i < 4; i++) {
                    monsters.add(new Monster(shapes.get(i), paints.get(i)));
                }
            }
            case MEDIUM -> {
                for (int i = 0; i < 5; i++) {
                    monsters.add(new Monster(shapes.get(i), paints.get(i)));
                }
                for (int i = 0; i < 2; i++) {
                    monsters.add(new Monster(shapes.get(i), otherPaint(paints.get(i), random)));
                }
            }
            case HARD -> {
                for (int i = 0; i < 5; i++) {
                    monsters.add(new Monster(shapes.get(i), paints.get(i)));
                    monsters.add(new Monster(shapes.get(i), otherPaint(paints.get(i), random)));
                }
            }
        }
        List<Monster> food = new ArrayList<>();
        for (Monster m : monsters) {
            for (int i = 0; i < PIECES_PER_MONSTER; i++) {
                food.add(m);
            }
        }
        return new Game(shuffled(monsters, random), shuffled(food, random));
    }

    private static Paint otherPaint(Paint not, RandomSource random) {
        List<Paint> others = Arrays.stream(Paint.values()).filter(p -> p != not).toList();
        return others.get(random.nextInt(others.size()));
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
