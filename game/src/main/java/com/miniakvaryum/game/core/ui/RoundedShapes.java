package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

/**
 * Rounded rectangles drawn in code as nine-patches, so buttons, cards and fields of any size keep
 * crisp, anti-aliased corners of one fixed radius. Every shape is made once per skin and kept in
 * it (the skin disposes the textures).
 *
 * <p>The edges are computed with a signed distance to the rounded rectangle, which gives smooth
 * corners without any image file.
 */
final class RoundedShapes {

    /** The stretchable middle of every nine-patch, in pixels. */
    private static final int MIDDLE = 2;

    private RoundedShapes() {
    }

    /** A filled white rounded rectangle; tint it with {@code new NinePatch(patch, color)}. */
    static NinePatch filled(Skin skin, int radius) {
        String name = "rounded-" + radius;
        if (!skin.has(name, NinePatch.class)) {
            int size = radius * 2 + MIDDLE;
            Pixmap pixmap = newPixmap(size, size);
            paintShape(pixmap, 0, 0, size, size, radius, Color.WHITE);
            add(skin, name, pixmap, radius, radius, radius, radius);
        }
        return skin.get(name, NinePatch.class);
    }

    /** A rounded rectangle filled with {@code fill} and a line of {@code border} pixels inside its edge. */
    static NinePatch outlined(Skin skin, int radius, int border, Color fill, Color line) {
        String name = "outlined-" + radius + "-" + border + "-" + fill + "-" + line;
        if (!skin.has(name, NinePatch.class)) {
            int size = radius * 2 + MIDDLE;
            Pixmap pixmap = newPixmap(size, size);
            paintShape(pixmap, 0, 0, size, size, radius, line);
            paintShape(pixmap, border, border, size - border * 2, size - border * 2,
                    Math.max(1, radius - border), fill);
            add(skin, name, pixmap, radius, radius, radius, radius);
        }
        return skin.get(name, NinePatch.class);
    }

    /**
     * A white rounded card with a soft shadow below it. The shadow lies inside the patch, so the
     * card itself is {@code shadow} pixels smaller than the drawn area on every side; use
     * {@link #shadowMargin(int)} as extra padding.
     */
    static NinePatch shadowed(Skin skin, int radius, int shadow, Color fill) {
        String name = "shadowed-" + radius + "-" + shadow + "-" + fill;
        if (!skin.has(name, NinePatch.class)) {
            int corner = radius + shadow;
            int size = corner * 2 + MIDDLE;
            Pixmap pixmap = newPixmap(size, size);
            int offset = Math.max(1, shadow / 3);
            // Shadow first: the same shape, a little lower, with a long soft edge.
            paintShadow(pixmap, shadow, shadow + offset, size - shadow * 2, size - shadow * 2, radius, shadow);
            // Card on top, blended over the shadow.
            paintShape(pixmap, shadow, shadow, size - shadow * 2, size - shadow * 2, radius, fill);
            add(skin, name, pixmap, corner, corner, corner, corner);
        }
        return skin.get(name, NinePatch.class);
    }

    /** Extra padding to add to a {@link #shadowed} drawable so content sits on the card, not on its shadow. */
    static float shadowMargin(int shadow) {
        return shadow;
    }

    private static void add(Skin skin, String name, Pixmap pixmap, int left, int right, int top, int bottom) {
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        skin.add(name + "-texture", texture);
        skin.add(name, new NinePatch(texture, left, right, top, bottom), NinePatch.class);
    }

    private static Pixmap newPixmap(int width, int height) {
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(0, 0, 0, 0);
        pixmap.fill();
        return pixmap;
    }

    /** Paints a rounded rectangle with anti-aliased edges over what is already there ("source over"). */
    private static void paintShape(Pixmap pixmap, int left, int top, int width, int height, int radius, Color color) {
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                float distance = distance(x + 0.5f - left, y + 0.5f - top, width, height, radius);
                float coverage = MathUtils.clamp(0.5f - distance, 0f, 1f);
                if (coverage > 0f) {
                    blend(pixmap, x, y, color, color.a * coverage);
                }
            }
        }
    }

    /** Paints a blurred shape: fully dark inside, fading out over {@code blur} pixels outside. */
    private static void paintShadow(Pixmap pixmap, int left, int top, int width, int height, int radius, int blur) {
        Color shadow = UiTheme.SHADOW;
        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                float distance = distance(x + 0.5f - left, y + 0.5f - top, width, height, radius);
                float t = MathUtils.clamp((distance + blur * 0.3f) / blur, 0f, 1f);
                float strength = 1f - t * t * (3f - 2f * t); // smoothstep fall-off
                if (strength > 0f) {
                    blend(pixmap, x, y, shadow, shadow.a * strength);
                }
            }
        }
    }

    /** Signed distance from a point to a rounded rectangle at (0, 0, width, height): negative inside. */
    private static float distance(float px, float py, int width, int height, int radius) {
        float halfW = width / 2f;
        float halfH = height / 2f;
        float qx = Math.abs(px - halfW) - (halfW - radius);
        float qy = Math.abs(py - halfH) - (halfH - radius);
        float outside = (float) Math.sqrt(Math.max(qx, 0f) * Math.max(qx, 0f) + Math.max(qy, 0f) * Math.max(qy, 0f));
        float inside = Math.min(Math.max(qx, qy), 0f);
        return outside + inside - radius;
    }

    /** "Source over" blending of one pixel, done by hand because blending is off for exact edges. */
    private static void blend(Pixmap pixmap, int x, int y, Color color, float alpha) {
        int old = pixmap.getPixel(x, y);
        float oldA = (old & 0xff) / 255f;
        float outA = alpha + oldA * (1f - alpha);
        if (outA <= 0f) {
            return;
        }
        float oldR = ((old >>> 24) & 0xff) / 255f;
        float oldG = ((old >>> 16) & 0xff) / 255f;
        float oldB = ((old >>> 8) & 0xff) / 255f;
        float r = (color.r * alpha + oldR * oldA * (1f - alpha)) / outA;
        float g = (color.g * alpha + oldG * oldA * (1f - alpha)) / outA;
        float b = (color.b * alpha + oldB * oldA * (1f - alpha)) / outA;
        pixmap.drawPixel(x, y, Color.rgba8888(r, g, b, outA));
    }
}
