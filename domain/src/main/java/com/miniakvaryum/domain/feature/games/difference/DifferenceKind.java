package com.miniakvaryum.domain.feature.games.difference;

/** The kinds of differences between the two pictures (plan table of C1). */
public enum DifferenceKind {
    /** An item is missing on the right. */
    MISSING,
    /** An item has another color on the right. */
    COLOR,
    /** There is one item more on the right. */
    EXTRA,
    /** An item looks the other way. Medium and Hard. */
    TURNED,
    /** An item is another item on the right. Medium and Hard. */
    SWAPPED,
    /** An item is clearly bigger or smaller. Hard. */
    SIZE,
    /** An item moved a little. Hard. */
    MOVED,
    /** A small part (bubble, shell, starfish) is missing. Hard. */
    SMALL
}
