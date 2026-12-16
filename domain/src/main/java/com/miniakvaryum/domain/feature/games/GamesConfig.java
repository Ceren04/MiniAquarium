package com.miniakvaryum.domain.feature.games;

import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.api.StarRule;
import com.miniakvaryum.domain.feature.games.api.StarRules;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Star rules of the games plan ("V12 - Spiele: Plan"), per game and level. */
public final class GamesConfig implements StarRules {

    private final Map<GameId, Map<Level, StarRule>> rules;

    private GamesConfig(Map<GameId, Map<Level, StarRule>> rules) {
        for (GameId game : GameId.values()) {
            for (Level level : Level.values()) {
                Objects.requireNonNull(rules.getOrDefault(game, Map.of()).get(level), game + " " + level);
            }
        }
        this.rules = rules;
    }

    /** The tables of the plan: [3-star max mistakes, 2-star max mistakes] for Easy, Medium, Hard. */
    public static GamesConfig defaults() {
        Map<GameId, Map<Level, StarRule>> rules = new EnumMap<>(GameId.class);
        put(rules, GameId.SPOT_THE_DIFFERENCE, 1, 4, 2, 6, 3, 8);
        put(rules, GameId.PIXEL_ART, 3, 10, 5, 15, 8, 25);
        put(rules, GameId.MATH_CROSSWORD, 1, 3, 1, 4, 2, 6);
        put(rules, GameId.COUNT_THE_FISH, 1, 3, 1, 4, 2, 5);
        put(rules, GameId.SEA_SUMS, 1, 3, 1, 3, 2, 4);
        // Fish rescue (D-139): a mistake is pushing the net into a wall.
        put(rules, GameId.FIND_THE_WAY, 2, 5, 3, 7, 4, 9);
        put(rules, GameId.WHO_SAYS_THAT, 1, 3, 1, 4, 2, 5);
        put(rules, GameId.HUNGRY_SEA_MONSTERS, 1, 3, 2, 6, 4, 9);
        put(rules, GameId.FISH_HOME, 1, 3, 2, 5, 3, 7);
        return new GamesConfig(rules);
    }

    private static void put(Map<GameId, Map<Level, StarRule>> rules, GameId game, int e3, int e2, int m3, int m2,
            int h3, int h2) {
        Map<Level, StarRule> levels = new EnumMap<>(Level.class);
        levels.put(Level.EASY, new StarRule(e3, e2));
        levels.put(Level.MEDIUM, new StarRule(m3, m2));
        levels.put(Level.HARD, new StarRule(h3, h2));
        rules.put(game, levels);
    }

    @Override
    public StarRule of(GameId game, Level level) {
        return rules.get(game).get(level);
    }
}
