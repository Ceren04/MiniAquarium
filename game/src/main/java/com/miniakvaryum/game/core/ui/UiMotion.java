package com.miniakvaryum.game.core.ui;

/**
 * The "reduce motion" switch of the UI design guidelines. When it is on, interface animations
 * that only decorate (toast fade, glow pulse, press bounce) are skipped and things simply appear.
 * Game animations that carry meaning (a fish swimming, a present opening) are not affected.
 *
 * <p>Turned on with the start option {@code -Dakvaryum.reducedMotion=true}; a setting in the
 * profile can call {@link #setReduced} later.
 */
public final class UiMotion {

    private static boolean reduced = Boolean.getBoolean("akvaryum.reducedMotion");

    private UiMotion() {
    }

    /** True when decorative animations should be skipped. */
    public static boolean reduced() {
        return reduced;
    }

    /** Turns decorative animations off (true) or on (false). */
    public static void setReduced(boolean value) {
        reduced = value;
    }
}
