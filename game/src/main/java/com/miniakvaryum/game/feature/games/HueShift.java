package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import java.util.HashMap;
import java.util.Map;

/**
 * Copies of pictures with other colors, for the color differences: the hue is turned by a third
 * (orange becomes green-blue) or two thirds of the color circle; dark outlines and white stay as
 * they are. Made once per picture and kept until {@link #dispose()}.
 */
final class HueShift implements Disposable {

    private final Map<String, Texture> made = new HashMap<>();

    /**
     * @param shift 1 or 2 thirds of the color circle
     * @return the shifted picture, or {@code original} if the file is missing
     */
    Texture of(String path, int shift, Texture original) {
        return made.computeIfAbsent(path + "#" + shift, key -> {
            FileHandle file = Gdx.files.internal(path);
            if (!file.exists()) {
                return original;
            }
            Pixmap pixmap = new Pixmap(file);
            pixmap.setBlending(Pixmap.Blending.None);
            float turn = shift / 3f;
            for (int y = 0; y < pixmap.getHeight(); y++) {
                for (int x = 0; x < pixmap.getWidth(); x++) {
                    int rgba = pixmap.getPixel(x, y);
                    int a = rgba & 0xff;
                    if (a == 0) {
                        continue;
                    }
                    int r = rgba >>> 24;
                    int g = (rgba >>> 16) & 0xff;
                    int b = (rgba >>> 8) & 0xff;
                    pixmap.drawPixel(x, y, (turned(r, g, b, turn) << 8) | a);
                }
            }
            Texture texture = new Texture(pixmap, true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            pixmap.dispose();
            return texture;
        });
    }

    /** The color r, g, b (0 to 255) with its hue turned by {@code turn} of a circle, as 0xRRGGBB. */
    static int turned(int r, int g, int b, float turn) {
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max == min) {
            return (r << 16) | (g << 8) | b; // gray: nothing to turn
        }
        float d = max - min;
        float h;
        if (max == r) {
            h = ((g - b) / d) / 6f;
        } else if (max == g) {
            h = ((b - r) / d + 2f) / 6f;
        } else {
            h = ((r - g) / d + 4f) / 6f;
        }
        h = ((h + turn) % 1f + 1f) % 1f;
        float s = d / max;
        float v = max / 255f;
        float sector = h * 6f;
        int i = (int) sector;
        float f = sector - i;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));
        float[] rgb = switch (i % 6) {
            case 0 -> new float[] {v, t, p};
            case 1 -> new float[] {q, v, p};
            case 2 -> new float[] {p, v, t};
            case 3 -> new float[] {p, q, v};
            case 4 -> new float[] {t, p, v};
            default -> new float[] {v, p, q};
        };
        return (Math.round(rgb[0] * 255) << 16) | (Math.round(rgb[1] * 255) << 8) | Math.round(rgb[2] * 255);
    }

    @Override
    public void dispose() {
        made.values().forEach(Texture::dispose);
        made.clear();
    }
}
