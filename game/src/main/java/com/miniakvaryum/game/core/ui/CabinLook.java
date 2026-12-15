package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * Colours of the "captain's cabin" look of the parents' screens (D-122): wood, brass, a navy
 * porthole and white paper. The PIN gate and the parent area use them, so both look alike.
 */
public final class CabinLook {

    /** Dark lines around wood, brass and paper. */
    public static final Color INK = Color.valueOf("24293F");
    public static final Color WOOD = Color.valueOf("B97A45");
    public static final Color BRASS = Color.valueOf("E0B04A");
    public static final Color BRASS_DARK = Color.valueOf("A8792A");
    /** Brass text and the typed PIN dots on navy. */
    public static final Color BRASS_LIGHT = Color.valueOf("FFD46F");
    public static final Color NAVY = Color.valueOf("2B3F55");
    public static final Color NAVY_DARK = Color.valueOf("1B2B3D");
    /** The chosen tab: a lighter navy, so it does not look too dark on the paper. */
    public static final Color TAB = Color.valueOf("46698F");
    public static final Color PAPER = Color.valueOf("FFFDF5");
    /** Ruled lines on the paper. */
    public static final Color RULE = new Color(0.6f, 0.75f, 0.85f, 0.5f);
    /** Tabs that are not chosen. */
    public static final Color CREAM = Color.valueOf("EFE6D2");
    public static final Color CREAM_DARK = Color.valueOf("C9B99A");
    /** Small hint text on the paper. */
    public static final Color HINT = Color.valueOf("8A7A5A");
    public static final Color GREEN = Color.valueOf("68C99A");
    public static final Color GREEN_DARK = Color.valueOf("3E9A6E");
    public static final Color RED = Color.valueOf("E5503E");
    public static final Color RED_DARK = Color.valueOf("A3261C");
    public static final Color BLUE = Color.valueOf("2A9FD8");
    public static final Color BLUE_DARK = Color.valueOf("1E6FA0");
    /** Routines (D-127): purple box, buttons and text. */
    public static final Color PURPLE = Color.valueOf("A77BD8");
    public static final Color PURPLE_DARK = Color.valueOf("7651A8");
    public static final Color PURPLE_LIGHT = Color.valueOf("F1E8FA");
    /** Soft red of "Delete". */
    public static final Color ROSE = Color.valueOf("FFE3DE");
    public static final Color ROSE_DARK = Color.valueOf("E0A499");
    /** Tint of the sea backdrop behind the parents' screens: darker than the child's. */
    public static final Color BACKDROP_TINT = new Color(0.5f, 0.55f, 0.62f, 1f);
    /** Path of the sea backdrop (D-119). */
    public static final String BACKDROP = "inventory/hub-bg.jpg";
    /** Path of the small padlock picture. */
    public static final String LOCK = "icons/lock.png";

    private CabinLook() {
    }
}
