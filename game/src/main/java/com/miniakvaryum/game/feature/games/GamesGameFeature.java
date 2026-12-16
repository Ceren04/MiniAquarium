package com.miniakvaryum.game.feature.games;

import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.Sounds;

/**
 * UI of the learning games: the games fish in the top bar, the group screen ("games"), "Other
 * games", the level choice and one play screen per game. 
 */
public final class GamesGameFeature implements GameFeature {

    private static final float BUTTON_PICTURE_HEIGHT = 56f;

    @Override
    public String id() {
        return "games";
    }

    @Override
    public void install(UiContext ui) {
        GamesFlow flow = new GamesFlow(ui);
        GamesPictures pictures = new GamesPictures(ui.shapes(), ui.skin());
        Sounds sounds = new Sounds();
        sounds.preload(
                "ui/correct", "ui/wrong", "ui/pop", "ui/star", "ui/win",
                "animals/cat", "animals/cow", "animals/dog", "animals/goat",
                "animals/bird", "animals/sheep", "animals/horse", "animals/bee",
                "animals/rooster", "animals/duck", "animals/lion", "animals/snake",
                "animals/wolf");
        ui.nav().register(GamesFlow.GROUP, () -> new GroupScreen(flow, pictures));
        ui.nav().register(GamesFlow.OTHER, () -> new OtherGamesScreen(flow, pictures));
        ui.nav().register(GamesFlow.LEVELS, () -> new LevelScreen(flow, pictures));
        for (GameId game : GameId.values()) {
            ui.nav().register(GamesFlow.playScreen(game), () -> switch (game) {
                case SPOT_THE_DIFFERENCE -> new DifferenceGameScreen(flow, pictures, sounds);
                case PIXEL_ART -> new PixelArtGameScreen(flow, pictures, sounds);
                case MATH_CROSSWORD -> new CrosswordGameScreen(flow, pictures, sounds);
                case COUNT_THE_FISH -> new CountGameScreen(flow, pictures, sounds);
                case SEA_SUMS -> new SumsGameScreen(flow, pictures, sounds);
                case FIND_THE_WAY -> new RescueGameScreen(flow, pictures, sounds);
                case WHO_SAYS_THAT -> new AnimalSoundsGameScreen(flow, pictures, sounds);
                case FISH_HOME -> new FishHomeGameScreen(flow, pictures, sounds);
                case HUNGRY_SEA_MONSTERS -> new MonsterGameScreen(flow, pictures, sounds);
            });
        }
        ui.main().addPictureButton(pictures.button, BUTTON_PICTURE_HEIGHT, () -> {
            flow.forgetPickedGroup();
            ui.nav().show(GamesFlow.GROUP);
        });
    }
}
