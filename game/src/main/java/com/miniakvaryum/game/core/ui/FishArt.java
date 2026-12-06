package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Texture;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Where the pictures of a fish live (D-102). Every fish type, the clown fish included, has its
 * own folder below {@code assets/fish/}, named after the type in lower case, holding the four
 * {@link Part} files, for example {@code assets/fish/koi/body.png}.
 *
 * <p>Every view that draws a whole fish (aquarium, inventory, profile) loads its pictures here,
 * so the folder rule exists only once. The core must not know domain features, so a type is
 * given by its name ({@code FishType.name()}); the features translate.
 *
 * <p>A part the type has no file for is taken from the fallback type (the clown fish), so a new
 * type works before all its art is done; without any file the caller's placeholder is used.
 */
public final class FishArt {

    /** The four parts every fish type has; all of them are drawn for a fish that faces right. */
    public enum Part {
        BODY("body.png"),
        HEAD("head.png"),
        TAIL("tail.png"),
        PECTORAL_FIN("pectoral_fin.png");

        private final String fileName;

        Part(String fileName) {
            this.fileName = fileName;
        }
    }

    private FishArt() {
    }

    /**
     * Path below the assets folder of one part of one type.
     *
     * @param typeName the type's name, for example {@code "KOI"}; case does not matter
     */
    public static String path(String typeName, Part part) {
        return "fish/" + typeName.toLowerCase(Locale.ROOT) + "/" + part.fileName;
    }

    /**
     * The picture of one part: the type's own file, else the fallback type's file, else the
     * placeholder. For pictures drawn about as big as the file (the aquarium, the profile).
     */
    public static Texture load(ShapeTextures shapes, String typeName, String fallbackTypeName, Part part,
            Supplier<Texture> placeholder) {
        return shapes.fileOr(path(typeName, part),
                () -> shapes.fileOr(path(fallbackTypeName, part), placeholder));
    }

    /**
     * Like {@link #load}, for pictures drawn much smaller than the file (see
     * {@link ShapeTextures#smoothFileOr}), for example the fish cards of the inventory.
     */
    public static Texture loadSmooth(ShapeTextures shapes, String typeName, String fallbackTypeName, Part part,
            Supplier<Texture> placeholder) {
        return shapes.smoothFileOr(path(typeName, part),
                () -> shapes.smoothFileOr(path(fallbackTypeName, part), placeholder));
    }
}
