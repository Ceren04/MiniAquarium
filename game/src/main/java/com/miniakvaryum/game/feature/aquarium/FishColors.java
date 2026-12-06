package com.miniakvaryum.game.feature.aquarium;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;

/**
 * The pure color math of the fish types (D-093). A type without its own pictures is drawn with the
 * orange clown fish pictures turned to another hue: colored parts change their hue, while white
 * stripes, black outlines and the eye (almost no color) stay as they are. It uses no libGDX class, so
 * it can be unit tested without a window (see {@code FishColorsTest}).
 */
final class FishColors {

    /** Below this saturation a pixel counts as white, gray or black and keeps its color. */
    private static final float MIN_SATURATION = 0.12f;

    private FishColors() {
    }

    /**
     * How far the hue of the clown fish pictures (orange, about 30 degrees) is turned for a type, in
     * degrees: blue about 210, yellow about 52, purple about 275, green about 125, pink about 330.
     */
    static float hueShiftOf(FishType type) {
        return switch (type) {
            case CLOWN -> 0f;
            case BLUE -> 180f;
            case YELLOW -> 22f;
            case PURPLE -> 245f;
            case GREEN -> 95f;
            case PINK -> 300f;
        };
    }

    /**
     * Turns the hue of one pixel. Transparent pixels and pixels with almost no color are returned
     * unchanged; saturation, brightness and alpha always stay.
     *
     * @param rgba8888 the pixel, red in the highest byte and alpha in the lowest (as libGDX's Pixmap)
     * @param degrees  how far to turn the hue
     */
    static int shiftHue(int rgba8888, float degrees) {
        int alpha = rgba8888 & 0xFF;
        if (alpha == 0 || degrees % 360f == 0f) {
            return rgba8888;
        }
        float r = ((rgba8888 >>> 24) & 0xFF) / 255f;
        float g = ((rgba8888 >>> 16) & 0xFF) / 255f;
        float b = ((rgba8888 >>> 8) & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float chroma = max - min;
        if (max == 0f || chroma / max < MIN_SATURATION) {
            return rgba8888;
        }
        float hue;
        if (max == r) {
            hue = 60f * (((g - b) / chroma) % 6f);
        } else if (max == g) {
            hue = 60f * ((b - r) / chroma + 2f);
        } else {
            hue = 60f * ((r - g) / chroma + 4f);
        }
        hue = ((hue + degrees) % 360f + 360f) % 360f;

        // Back to RGB with the same brightness (max) and chroma.
        float x = chroma * (1f - Math.abs((hue / 60f) % 2f - 1f));
        float m = max - chroma;
        float[] rgb;
        switch ((int) (hue / 60f)) {
            case 0 -> rgb = new float[] {chroma, x, 0};
            case 1 -> rgb = new float[] {x, chroma, 0};
            case 2 -> rgb = new float[] {0, chroma, x};
            case 3 -> rgb = new float[] {0, x, chroma};
            case 4 -> rgb = new float[] {x, 0, chroma};
            default -> rgb = new float[] {chroma, 0, x};
        }
        return (channel(rgb[0] + m) << 24) | (channel(rgb[1] + m) << 16) | (channel(rgb[2] + m) << 8) | alpha;
    }

    private static int channel(float value) {
        return Math.round(Math.max(0f, Math.min(1f, value)) * 255f);
    }
}
