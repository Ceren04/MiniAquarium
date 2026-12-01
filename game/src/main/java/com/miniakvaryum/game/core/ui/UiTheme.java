package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * The design tokens of the whole game: every color, text size, corner radius and animation time
 * that the screens use comes from here (UI design guidelines, D-083). A screen never writes its
 * own hex value for something the guidelines name; it asks for the token, so changing the look
 * means changing this class only.
 *
 * <p>Colors are shared {@link Color} objects: <b>never modify them</b>. Use {@link Color#cpy()}
 * or {@link #withAlpha} when a variant is needed.
 *
 * <p>Not covered on purpose: the aquarium (water, fish, food, bubbles, dirt) and the art of the
 * games' sea scenes keep their own colors, because they are artwork, not interface.
 */
public final class UiTheme {

    // ------------------------------------------------------------ palette of the guidelines

    /** Ocean blue: primary buttons, links, selected things. */
    public static final Color PRIMARY = Color.valueOf("299FD8");
    /** Dark blue: pressed primary buttons, headings on light ground, the top bars. */
    public static final Color PRIMARY_DARK = Color.valueOf("176B9C");
    /** Light blue: the ground of every screen outside the aquarium. */
    public static final Color BACKGROUND = Color.valueOf("EAF7FC");
    /** Coral orange: highlights, "on" state of toggles, energy. */
    public static final Color ACCENT = Color.valueOf("FFAA65");
    /** Yellow: rewards, presents, stars, coins. */
    public static final Color REWARD = Color.valueOf("FFD46F");
    /** Green: success, right answers, done tasks. */
    public static final Color SUCCESS = Color.valueOf("68C99A");
    /** Navy: all text on light ground. */
    public static final Color TEXT = Color.valueOf("24465D");

    // ------------------------------------------------------------ derived colors

    /** Secondary text: hints, captions, units. Navy at 70 %, still readable on white. */
    public static final Color TEXT_SOFT = Color.valueOf("5A7385");
    /** Text on primary, dark or photo ground. */
    public static final Color TEXT_ON_DARK = Color.WHITE;
    /** Cards, text fields, panels. */
    public static final Color CARD = Color.WHITE;
    /** Thin borders of secondary buttons and text fields. */
    public static final Color BORDER = Color.valueOf("C7E3F1");
    /** Tinted panels inside a card (stat tiles, empty slots). */
    public static final Color SURFACE = Color.valueOf("F3FAFD");
    /** Hover of a primary button: a bit lighter. */
    public static final Color PRIMARY_HOVER = Color.valueOf("45B0E3");
    /** Hover of a secondary button. */
    public static final Color SECONDARY_HOVER = Color.valueOf("F1F9FD");
    /** Pressed secondary button. */
    public static final Color SECONDARY_DOWN = Color.valueOf("DCEFF8");
    /** Hover / pressed reward button. */
    public static final Color REWARD_HOVER = Color.valueOf("FFDC88");
    public static final Color REWARD_DOWN = Color.valueOf("F2C04F");
    /** Hover / pressed accent button. */
    public static final Color ACCENT_HOVER = Color.valueOf("FFB97F");
    public static final Color ACCENT_DOWN = Color.valueOf("F2944A");
    /** Disabled buttons: a pale blue-grey that reads as "not now", text in {@link #DISABLED_TEXT}. */
    public static final Color DISABLED = Color.valueOf("D5E3EA");
    public static final Color DISABLED_TEXT = Color.valueOf("8CA3B2");
    /** {@link #SUCCESS} dark enough for text on white ("Collected", "Approved"). */
    public static final Color SUCCESS_TEXT = Color.valueOf("23825A");
    /** {@link #REWARD} dark enough for text on white ("Tap to open"). */
    public static final Color REWARD_TEXT = Color.valueOf("A85C0A");
    /** Errors and warnings stay friendly: a warm, dark coral that is readable on white. */
    public static final Color WARNING = Color.valueOf("AD5119");
    /** Soft drop shadow under cards and buttons. */
    public static final Color SHADOW = new Color(0.14f, 0.27f, 0.36f, 0.18f);
    /** Dims the screen behind a modal. */
    public static final Color SCRIM = new Color(0.14f, 0.27f, 0.36f, 0.55f);
    /** The short message box ("toast"). */
    public static final Color TOAST = new Color(0.14f, 0.27f, 0.36f, 0.94f);
    /** Panels that float over the aquarium or a picture (top bar). */
    public static final Color GLASS = new Color(1f, 1f, 1f, 0.88f);
    /** Text selection in text fields. */
    public static final Color SELECTION = Color.valueOf("BFE6F7");

    // ------------------------------------------------------------ type (pixels, virtual units)

    /** Small captions. The guidelines forbid tiny text, so nothing is smaller than this. */
    public static final float TEXT_SMALL = 19f;
    /** Normal text and button labels. */
    public static final float TEXT_BODY = 24f;
    /** Headings inside a screen. */
    public static final float TEXT_HEADING = 30f;
    /** Screen titles. */
    public static final float TEXT_TITLE = 42f;

    // ------------------------------------------------------------ shapes

    /** Corner radius of buttons and text fields. */
    public static final int RADIUS = 16;
    /** Corner radius of cards and modals. */
    public static final int RADIUS_CARD = 24;
    /** Height of a normal button (above the 44-48 px minimum of the guidelines). */
    public static final float BUTTON_HEIGHT = 64f;
    /** Inner side padding of a button. */
    public static final float BUTTON_PAD = 28f;
    /** Inner padding of a card. */
    public static final float CARD_PAD = 24f;

    // ------------------------------------------------------------ motion (seconds)

    /** Press feedback and hover. */
    public static final float QUICK = 0.08f;
    /** Fades and slides of toasts and panels. */
    public static final float GENTLE = 0.2f;

    private UiTheme() {
    }

    /** A new color: {@code color} with another alpha. */
    public static Color withAlpha(Color color, float alpha) {
        return new Color(color.r, color.g, color.b, alpha);
    }
}
