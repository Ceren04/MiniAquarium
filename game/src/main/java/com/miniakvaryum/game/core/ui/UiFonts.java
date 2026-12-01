package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads the one typeface of the game (UI design guidelines: Nunito Sans everywhere) as baked
 * bitmap fonts. Big texts stay sharp because a font is always drawn smaller than it was baked.
 *
 * <p>Files are looked up in this order; the first that exists is used:
 * <ol>
 *   <li>{@code assets/fonts/nunito-sans-regular.fnt} (body) and {@code nunito-sans-bold.fnt}
 *       (headings, buttons) - bake them with {@code tools/bake_font.py} (see docs/DESIGN.md);</li>
 *   <li>{@code assets/games/common/poppins-bold.fnt}, the font the games used so far;</li>
 *   <li>the small font inside libGDX, so the game still starts without any file.</li>
 * </ol>
 * Every font object is new, so its scale can be set without changing other texts.
 */
final class UiFonts {

    static final String REGULAR_FILE = "fonts/nunito-sans-regular.fnt";
    static final String BOLD_FILE = "fonts/nunito-sans-bold.fnt";
    static final String FALLBACK_FILE = "games/common/poppins-bold.fnt";
    /** Size of the libGDX font, used when no file exists. */
    private static final float BUILT_IN_SIZE = 15f;
    private static final Pattern SIZE = Pattern.compile("\\bsize=(\\d+)");

    /** One weight of the typeface: its file (or none) and the pixel size it was baked at. */
    record Face(FileHandle file, float bakedSize) {

        /** A new font of this face drawn {@code size} pixels high. */
        BitmapFont create(Skin skin, float size) {
            BitmapFont font;
            if (file == null) {
                font = new BitmapFont();
                font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            } else {
                font = new BitmapFont(file, new TextureRegion(page(skin, file)), false);
            }
            font.setUseIntegerPositions(false);
            font.getData().setScale(size / bakedSize);
            return font;
        }
    }

    private UiFonts() {
    }

    /** The regular weight for body text; the bold one when no regular file exists. */
    static Face regular() {
        FileHandle file = Gdx.files.internal(REGULAR_FILE);
        return file.exists() ? face(file) : bold();
    }

    /** The bold weight for headings and buttons. */
    static Face bold() {
        FileHandle file = Gdx.files.internal(BOLD_FILE);
        if (file.exists()) {
            return face(file);
        }
        FileHandle fallback = Gdx.files.internal(FALLBACK_FILE);
        return fallback.exists() ? face(fallback) : new Face(null, BUILT_IN_SIZE);
    }

    private static Face face(FileHandle file) {
        Matcher matcher = SIZE.matcher(file.readString("UTF-8"));
        float size = matcher.find() ? Float.parseFloat(matcher.group(1)) : 64f;
        return new Face(file, size);
    }

    /** The picture of a font file, loaded once per skin with mipmaps (the skin disposes it). */
    private static Texture page(Skin skin, FileHandle file) {
        String name = "font-page:" + file.path();
        if (!skin.has(name, Texture.class)) {
            Texture page = new Texture(file.sibling(file.nameWithoutExtension() + ".png"), true);
            page.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            skin.add(name, page);
        }
        return skin.get(name, Texture.class);
    }
}
