package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * The kind of a fish (D-093). Every fish has one; today all fish are clown fish and the game draws
 * them all the same way. A fish that the child wins later (shop, trophy road) can come with
 * another type, and the game can then draw each type with its own model.
 *
 * <p>The names are saved, so never rename or remove a constant; add new ones at the end.
 */
public enum FishType {
    CLOWN;

    /** The type of a fish from a save without types, or with a type this version does not know. */
    public static final FishType DEFAULT = CLOWN;
}
