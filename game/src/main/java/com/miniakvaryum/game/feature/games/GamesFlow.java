package com.miniakvaryum.game.feature.games;

import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.api.GamesService;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.api.StartResult;
import com.miniakvaryum.game.core.UiContext;
import java.util.Optional;

/**
 * What the games screens share: which group is shown, which game was picked and the game that
 * is running. Screens are opened by id and reused, so they read this when they are shown.
 */
final class GamesFlow {

    /** Screen ids. "games" is also opened by the profile tile. */
    static final String GROUP = "games";
    static final String OTHER = "games.other";
    static final String LEVELS = "games.levels";

    private final UiContext ui;
    private final GamesService games;
    private AgeGroup picked;
    private GameId game;
    private GameRun run;

    GamesFlow(UiContext ui) {
        this.ui = ui;
        this.games = ui.session().get(GamesService.class);
    }

    static String playScreen(GameId game) {
        return "games.play." + game.name();
    }

    GamesService games() {
        return games;
    }

    UiContext ui() {
        return ui;
    }

    /** The child's own group, from the birthday (the developer Date button changes "today"). */
    AgeGroup ownGroup() {
        return AgeGroup.of(ui.account().birthday(), ui.accounts().today());
    }

    /** The group on the group screen: one picked in "Other games", else the child's own. */
    AgeGroup shownGroup() {
        return picked != null ? picked : ownGroup();
    }

    void pickGroup(AgeGroup group) {
        picked = group == ownGroup() ? null : group;
    }

    void forgetPickedGroup() {
        picked = null;
    }

    GameId game() {
        return game;
    }

    void pickGame(GameId game) {
        this.game = game;
    }

    GameRun run() {
        return run;
    }

    /**
     * Starts the picked game on a level and pays its energy.
     *
     * @return the text to show when it did not start
     */
    Optional<String> start(GameId id, Level level) {
        StartResult result = games.start(id, level);
        return switch (result.status()) {
            case OK -> {
                run = result.run().orElseThrow();
                game = id;
                yield Optional.empty();
            }
            case BEDTIME -> Optional.of(GamesStrings.SLEEPING);
            case NOT_ENOUGH_ENERGY -> Optional.of(String.format(GamesStrings.MORE_ENERGY,
                    Math.max(1, result.minutesToWait())));
        };
    }

    /** Sum of the best stars of a game over its three levels (at most 9). */
    int stars(GameId id) {
        int sum = 0;
        for (Level level : Level.values()) {
            sum += games.record(id, level).bestStars();
        }
        return sum;
    }
}
