package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * The kind of a fish: decides only how it looks (D-093). All types follow the same rules (speed,
 * hunger, levels); the game draws each type with its own pictures.
 *
 * <p>The names are saved, so never rename or remove a constant; add new ones at the end.
 */
public enum FishType {
    CLOWN,
    BLUE,
    YELLOW,
    PURPLE,
    GREEN,
    PINK;

    /** The type of a fish from a save without types, or with a type this version does not know. */
    public static final FishType DEFAULT = CLOWN;

    /** The next type in the list, after the last one the first again. */
    public FishType next() {
        FishType[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    /** The type of the n-th fish of a new game (0 = first), so the fish of a new game look different. */
    public static FishType forNewFish(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0 but was " + index);
        }
        FishType[] all = values();
        return all[index % all.length];
    }
}
