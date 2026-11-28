package com.miniakvaryum.game.feature.games;

import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;

/** Every text of the games screens. All in English (decision K-3). */
final class GamesStrings {

    static final String BACK = "Back";
    static final String OTHER_GAMES = "Other games";
    static final String YOUR_GAMES = "Your games";
    static final String CHOOSE_GROUP = "Other games";
    static final String NEW_GAMES = "New games for you!";
    static final String ENERGY_TEXT = "Energy ";
    static final String STARS_OF = "%d / %d";
    static final String COIN = "1 coin";
    static final String COINS = "%d coins";
    static final String ENERGY_COST = "\u2212%d energy";
    static final String SLEEPING = "The fish are sleeping. You can play again at 7 am.";
    static final String MORE_ENERGY = "More energy in %d min";
    static final String QUIT = "Quit";
    static final String QUIT_QUESTION = "Quit? Your energy will not come back.";
    static final String KEEP_PLAYING = "Keep playing";
    static final String MISTAKES = "Mistakes: %d";
    static final String WELL_DONE = "Well done!";
    static final String GREAT = "Great!";
    static final String SUPER = "Super!";
    static final String NEW_BEST = "New best!";
    static final String PLUS_COINS = "+%d";
    static final String TIME = "Time %s";
    static final String PLAY_AGAIN = "Play again";
    static final String HINT = "Hint";
    static final String WHICH_FISH = "Which fish finds the treasure?";
    static final String ERASER = "Eraser";
    static final String CHECK = "Check";
    static final String NO_WRONG_SQUARES = "No wrong squares so far!";
    static final String WRONG_SQUARES = "%d wrong";
    static final String LOOK_CAREFULLY = "Look carefully!";
    static final String PRACTICE = "Practice game: %s is coming soon. Put each fish into its tank!";

    private GamesStrings() {
    }

    static String group(AgeGroup group) {
        return switch (group) {
            case LITTLE_EXPLORERS -> "Little Explorers";
            case SMART_FISH -> "Smart Fish";
            case OCEAN_SCIENTISTS -> "Ocean Scientists";
        };
    }

    static String game(GameId game) {
        return switch (game) {
            case SPOT_THE_DIFFERENCE -> "Spot the difference";
            case PIXEL_ART -> "Pixel art";
            case MATH_CROSSWORD -> "Math crossword";
            case COUNT_THE_FISH -> "Count the fish";
            case SEA_SUMS -> "Sea sums";
            case FIND_THE_WAY -> "Find the way";
            case WHO_SAYS_THAT -> "Who says that?";
            case HUNGRY_SEA_MONSTERS -> "Hungry sea monsters";
            case FISH_HOME -> "Fish home";
        };
    }

    static String level(Level level) {
        return switch (level) {
            case EASY -> "Easy";
            case MEDIUM -> "Medium";
            case HARD -> "Hard";
        };
    }

    static String coins(int coins) {
        return coins == 1 ? COIN : String.format(COINS, coins);
    }

    /** Title of the result card by stars. */
    static String praise(int stars) {
        return stars == 3 ? SUPER : stars == 2 ? GREAT : WELL_DONE;
    }

    /** "2:14". */
    static String clock(long millis) {
        long seconds = millis / 1000;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
