package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.EnumMap;
import java.util.Map;

/**
 * The shared pictures of the games ({@code assets/games/common} and {@code assets/games/tiles}).
 * Every picture has a plain stand-in, so a missing file never stops the game. Owned by
 * {@code ui.shapes()}.
 */
final class GamesPictures {

    private static final Color NAVY = new Color(0.10f, 0.22f, 0.42f, 1f);

    private final ShapeTextures shapes;
    private final Map<AgeGroup, Texture> headers = new EnumMap<>(AgeGroup.class);
    private final Map<GameId, Texture> tiles = new EnumMap<>(GameId.class);
    final Texture starFull;
    final Texture starEmpty;
    final Texture hand;
    final Texture button;
    final Texture card;
    final Texture ribbon;
    final Texture coins;
    final Texture bubble;
    final Texture seaweed;

    GamesPictures(ShapeTextures shapes, Skin skin) {
        this.shapes = shapes;
        GamesLook.installFont(skin);
        starFull = shapes.smoothFileOr("games/common/star-full.png", () -> shapes.circle(64, Color.GOLD));
        starEmpty = shapes.smoothFileOr("games/common/star-empty.png", () -> shapes.circle(64, Color.LIGHT_GRAY));
        hand = shapes.smoothFileOr("games/common/hand.png", () -> shapes.circle(64, Color.WHITE));
        button = shapes.smoothFileOr("games/common/games-button.png", () -> shapes.circle(64, Color.SKY));
        card = shapes.smoothFileOr("games/common/result-card.png", () -> shapes.rect(8, 8, Color.WHITE));
        ribbon = shapes.smoothFileOr("games/common/result-ribbon.png", () -> shapes.rect(8, 2, Color.CORAL));
        coins = shapes.smoothFileOr("trophies/coins.png", () -> shapes.circle(64, Color.GOLD));
        bubble = shapes.smoothFileOr("trophies/bubble.png", () -> shapes.circle(32, new Color(1f, 1f, 1f, 0.5f)));
        seaweed = shapes.smoothFileOr("games/difference/diff-seaweed.png", () -> shapes.rect(4, 8, Color.FOREST));
    }

    Texture header(AgeGroup group) {
        return headers.computeIfAbsent(group, g -> shapes.smoothFileOr("games/common/header-" + switch (g) {
            case LITTLE_EXPLORERS -> "little";
            case SMART_FISH -> "smart";
            case OCEAN_SCIENTISTS -> "ocean";
        } + ".jpg", () -> shapes.rect(16, 9, NAVY)));
    }

    Texture tile(GameId game) {
        return tiles.computeIfAbsent(game, g -> shapes.smoothFileOr("games/tiles/tile-" + switch (g) {
            case SPOT_THE_DIFFERENCE -> "difference";
            case PIXEL_ART -> "pixelart";
            case MATH_CROSSWORD -> "crossword";
            case COUNT_THE_FISH -> "count";
            case SEA_SUMS -> "sums";
            case FIND_THE_WAY -> "maze";
            case WHO_SAYS_THAT -> "sounds";
            case HUNGRY_SEA_MONSTERS -> "monsters";
            case FISH_HOME -> "fishhome";
        } + ".png", () -> shapes.rect(4, 3, Color.SKY)));
    }

    /** Any other picture below the assets folder, smooth, with a gray stand-in. */
    Texture file(String path) {
        return shapes.smoothFileOr(path, () -> shapes.circle(64, Color.LIGHT_GRAY));
    }
}
