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
    private final Map<String, Texture> files = new java.util.HashMap<>();
    private final Map<AgeGroup, Texture> seas = new EnumMap<>(AgeGroup.class);
    private final Map<GameId, Texture> tiles = new EnumMap<>(GameId.class);
    final Texture starFull;
    final Texture starEmpty;
    final Texture hand;
    final Texture button;
    final Texture card;
    final Texture ribbon;
    final Texture coins;
    final Texture bubble;
    final Texture glow;
    final Texture ray;
    final Texture beam;
    final Texture room;
    /** A white pixel, tinted to fill areas. */
    final Texture white;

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
        glow = shapes.smoothFileOr("games/scenes/glow.png", () -> shapes.circle(32, new Color(1f, 1f, 1f, 0.3f)));
        ray = shapes.smoothFileOr("games/scenes/ray.png", () -> shapes.rect(4, 16, new Color(1f, 1f, 1f, 0.1f)));
        beam = shapes.smoothFileOr("games/scenes/beam.png", () -> shapes.rect(16, 8, new Color(1f, 1f, 1f, 0.1f)));
        white = shapes.rect(1, 1, Color.WHITE);
        room = shapes.smoothFileOr("games/fishhome/room.jpg", () -> shapes.rect(16, 9, Color.SKY));
    }

    Texture header(AgeGroup group) {
        return headers.computeIfAbsent(group, g -> shapes.smoothFileOr("games/common/header-" + switch (g) {
            case LITTLE_EXPLORERS -> "little";
            case SMART_FISH -> "smart";
            case OCEAN_SCIENTISTS -> "ocean";
        } + ".jpg", () -> shapes.rect(16, 9, NAVY)));
    }

    /** The background of the sea scene of a group: water and ground only. */
    Texture sea(AgeGroup group) {
        return seas.computeIfAbsent(group, g -> shapes.smoothFileOr("games/scenes/" + switch (g) {
            case LITTLE_EXPLORERS -> "little";
            case SMART_FISH -> "smart";
            case OCEAN_SCIENTISTS -> "ocean";
        } + "/bg.jpg", () -> header(g)));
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
        return files.computeIfAbsent(path, p -> shapes.smoothFileOr(p, () -> shapes.circle(64, Color.LIGHT_GRAY)));
    }
}
