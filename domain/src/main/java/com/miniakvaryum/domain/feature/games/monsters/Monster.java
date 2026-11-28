package com.miniakvaryum.domain.feature.games.monsters;

/**
 * A hungry sea monster of plan A2 and the food it eats: the shape of its mouth and its color.
 * A food piece is a {@code Monster} too (same shape and color = it belongs there).
 */
public record Monster(Shape shape, Paint color) {

    /** Mouth shapes; the picture is {@code monster-<shape>.png}, the food {@code food-<shape>.png}. */
    public enum Shape {
        CIRCLE, TRIANGLE, SQUARE, RECTANGLE, OVAL;

        public String file() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** The five colors, 0xRRGGBB. */
    public enum Paint {
        RED(0xF0504A), BLUE(0x4A86E8), YELLOW(0xFFD43B), GREEN(0x4CBB5A), PURPLE(0xA568E0);

        private final int rgb;

        Paint(int rgb) {
            this.rgb = rgb;
        }

        public int rgb() {
            return rgb;
        }
    }
}
