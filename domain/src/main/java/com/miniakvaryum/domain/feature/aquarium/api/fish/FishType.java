package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * The kind of a fish (D-100). Every fish has one; today all fish are clown fish and the game draws
 * them all the same way. A fish that the child wins later (shop, trophy road) can come with
 * another type, and the game can then draw each type with its own model.
 *
 * <p>The names are saved, so never rename or remove a constant; add new ones at the end.
 */
public enum FishType {
    CLOWN,
    /** Blue tang; pictures in assets/fish/blue/. */
    BLUE,
    /** Pufferfish; pictures in assets/fish/puffer/. */
    PUFFER,
    /** Koi; pictures in assets/fish/koi/. */
    KOI,
    /** Salmon; pictures in assets/fish/salmon/. */
    SALMON,
    /** Goldfish; pictures in assets/fish/gold/. */
    GOLD,
    /** Crystal fish; pictures in assets/fish/crystal/. */
    CRYSTAL,
    /** Spotted trout; pictures in assets/fish/dot/. */
    DOT,
    /** Mackerel; pictures in assets/fish/mackerel/. */
    MACKEREL,
    /** Halibut; pictures in assets/fish/halibut/. */
    HALIBUT,
    /** Yellow grouper; pictures in assets/fish/yellow/. */
    YELLOW,
    /** Catfish; pictures in assets/fish/cat/. */
    CAT,
    /** Brown fish; pictures in assets/fish/brown/. */
    BROWN,
    /** White fish; pictures in assets/fish/white/. */
    WHITE,
    /** Beige fish; pictures in assets/fish/beige/. */
    BEIGE,
    /** Anchovy; pictures in assets/fish/anchovy/. */
    ANCHOVY,
    /** Rainbow fish; pictures in assets/fish/rainbow/. */
    RAINBOW,
    /** Legendary fish; pictures in assets/fish/legendary/. */
    LEGENDARY,
    /** Jet (black) fish; pictures in assets/fish/jet/. */
    JET,
    /** Jade fish; pictures in assets/fish/jade/. */
    JADE;

    /** The type of a fish from a save without types, or with a type this version does not know. */
    public static final FishType DEFAULT = CLOWN;
}
