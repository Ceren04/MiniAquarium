package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;

/**
 * Builds the look of all widgets in code from the design tokens in {@link UiTheme}, so the game
 * needs no skin files and every screen looks like part of the same game.
 *
 * <p>Label styles: {@code "default"} (body text, navy), {@link #TITLE}, {@link #HEADING},
 * {@link #SOFT} (hints), {@link #LIGHT} and {@link #TITLE_LIGHT} (white: on dark ground, or as
 * the base of a label tinted with {@code setColor}) and {@link #MESSAGE} (the toast).
 *
 * <p>Button styles: {@code "default"} is the primary button (ocean blue), {@link #SECONDARY}
 * (white with a blue border: Back, Cancel, Show), {@link #REWARD} (yellow: collect, claim),
 * {@link #ACCENT} (coral: the one action that should stand out) and {@link #TOGGLE} (secondary
 * look, coral while switched on). Every style has hover, pressed, disabled and keyboard-focus
 * looks.
 *
 * <p>Drawables for screens: {@link #rounded}, {@link #card}, {@link #panel}.
 * The 1 x 1 white image {@link #WHITE} can still be tinted into a plain rectangle.
 */
public final class UiSkin {

    /** Name of the 1 x 1 white image in the skin. */
    public static final String WHITE = "white";

    /** Style name for screen titles. */
    public static final String TITLE = "title";

    /** Style name for headings inside a screen. */
    public static final String HEADING = "heading";

    /** Style name for hints and captions (soft navy). */
    public static final String SOFT = "soft";

    /**
     * Style name for white body text: on dark ground, and for labels that get their own color
     * with {@code setColor} (libGDX multiplies the label color with the style color, so a
     * tinted label must start from white).
     */
    public static final String LIGHT = "light";

    /** Like {@link #LIGHT} with the title font. */
    public static final String TITLE_LIGHT = "title-light";

    /** Style name for the short message label: white text on a rounded navy box. */
    public static final String MESSAGE = "message";

    /** Style name for buttons that show an "on" state. */
    public static final String TOGGLE = "toggle";

    /** Style name for the quieter button next to a primary one (Back, Cancel, Show). */
    public static final String SECONDARY = "secondary";

    /** Style name for buttons that hand out a reward. */
    public static final String REWARD = "reward";

    /** Style name for the coral button. */
    public static final String ACCENT = "accent";

    private static final String BODY_SIZE = "body-baked-size";
    private static final int BORDER = 2;
    private static final int FOCUS_RING = 3;
    private static final int CARD_SHADOW = 10;
    private static final float PRESS_OFFSET = -2f;
    private static final float FIELD_PAD = 14f;
    private static final float TOAST_PAD_X = 28f;
    private static final float TOAST_PAD_Y = 12f;
    private static final float CURSOR_WIDTH = 2f;

    private UiSkin() {
    }

    /** Creates the skin. The caller owns it and must dispose it when the game ends. */
    public static Skin create() {
        Skin skin = new Skin();

        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        skin.add(WHITE, new Texture(pixel));
        pixel.dispose();

        UiFonts.Face regular = UiFonts.regular();
        UiFonts.Face bold = UiFonts.bold();
        skin.add(BODY_SIZE, regular.bakedSize(), Float.class);
        BitmapFont body = regular.create(skin, UiTheme.TEXT_BODY);
        BitmapFont strong = bold.create(skin, UiTheme.TEXT_BODY);
        BitmapFont heading = bold.create(skin, UiTheme.TEXT_HEADING);
        BitmapFont title = bold.create(skin, UiTheme.TEXT_TITLE);
        skin.add("default", body);
        skin.add("strong", strong);
        skin.add(HEADING, heading);
        skin.add(TITLE, title);
        SharpFont.install(skin);

        addLabels(skin, body, heading, title);
        addButtons(skin, strong);
        addTextField(skin, body);
        return skin;
    }

    // ------------------------------------------------------------ drawables for screens

    /** A rounded box (button radius) in any color. */
    public static Drawable rounded(Skin skin, Color color) {
        return rounded(skin, color, UiTheme.RADIUS);
    }

    /** A rounded box with the given corner radius in any color. */
    public static Drawable rounded(Skin skin, Color color, int radius) {
        return new NinePatchDrawable(new NinePatch(RoundedShapes.filled(skin, radius), color));
    }

    /** A rounded box in {@code fill} with a {@code border} pixels wide line of {@code line} along its edge. */
    public static Drawable outlined(Skin skin, Color fill, Color line, int radius, int border) {
        return new NinePatchDrawable(RoundedShapes.outlined(skin, radius, border, fill, line));
    }

    /**
     * A white card with rounded corners, a soft shadow and the card padding inside. Use it as the
     * background of a table: {@code table.setBackground(UiSkin.card(skin))}.
     */
    public static Drawable card(Skin skin) {
        NinePatchDrawable card = new NinePatchDrawable(
                RoundedShapes.shadowed(skin, UiTheme.RADIUS_CARD, CARD_SHADOW, UiTheme.CARD));
        float pad = UiTheme.CARD_PAD + RoundedShapes.shadowMargin(CARD_SHADOW);
        card.setLeftWidth(pad);
        card.setRightWidth(pad);
        card.setTopHeight(pad);
        card.setBottomHeight(pad);
        return card;
    }

    /** A flat rounded panel in a light tint, for tiles inside a card (stats, slots). */
    public static Drawable panel(Skin skin) {
        return rounded(skin, UiTheme.SURFACE);
    }

    /** The font scale for {@code Label.setFontScale} that draws a body-text label {@code size} pixels high. */
    public static float bodyScale(Skin skin, float size) {
        return size / skin.get(BODY_SIZE, Float.class);
    }

    // ------------------------------------------------------------ styles

    private static void addLabels(Skin skin, BitmapFont body, BitmapFont heading, BitmapFont title) {
        skin.add("default", new Label.LabelStyle(body, UiTheme.TEXT));
        skin.add(SOFT, new Label.LabelStyle(body, UiTheme.TEXT_SOFT));
        skin.add(LIGHT, new Label.LabelStyle(body, UiTheme.TEXT_ON_DARK));
        skin.add(HEADING, new Label.LabelStyle(heading, UiTheme.TEXT));
        skin.add(TITLE, new Label.LabelStyle(title, UiTheme.TEXT));
        skin.add(TITLE_LIGHT, new Label.LabelStyle(title, UiTheme.TEXT_ON_DARK));

        Label.LabelStyle message = new Label.LabelStyle(body, UiTheme.TEXT_ON_DARK);
        Drawable toast = rounded(skin, UiTheme.TOAST, UiTheme.RADIUS_CARD);
        toast.setLeftWidth(TOAST_PAD_X);
        toast.setRightWidth(TOAST_PAD_X);
        toast.setTopHeight(TOAST_PAD_Y);
        toast.setBottomHeight(TOAST_PAD_Y);
        message.background = toast;
        skin.add(MESSAGE, message);
    }

    private static void addButtons(Skin skin, BitmapFont font) {
        Drawable focus = new NinePatchDrawable(
                RoundedShapes.outlined(skin, UiTheme.RADIUS, FOCUS_RING, UiTheme.PRIMARY, UiTheme.TEXT));

        TextButton.TextButtonStyle primary = button(skin, font, UiTheme.TEXT_ON_DARK,
                rounded(skin, UiTheme.PRIMARY), rounded(skin, UiTheme.PRIMARY_HOVER),
                rounded(skin, UiTheme.PRIMARY_DARK), focus);
        skin.add("default", primary);
        // Buttons without text (pictures) share the look.
        skin.add("default", new Button.ButtonStyle(primary), Button.ButtonStyle.class);

        TextButton.TextButtonStyle secondary = button(skin, font, UiTheme.PRIMARY_DARK,
                outlined(skin, UiTheme.CARD), outlined(skin, UiTheme.SECONDARY_HOVER),
                outlined(skin, UiTheme.SECONDARY_DOWN),
                new NinePatchDrawable(RoundedShapes.outlined(skin, UiTheme.RADIUS, FOCUS_RING, UiTheme.CARD,
                        UiTheme.PRIMARY)));
        skin.add(SECONDARY, secondary);
        skin.add(SECONDARY, new Button.ButtonStyle(secondary), Button.ButtonStyle.class);

        skin.add(REWARD, button(skin, font, UiTheme.TEXT,
                rounded(skin, UiTheme.REWARD), rounded(skin, UiTheme.REWARD_HOVER),
                rounded(skin, UiTheme.REWARD_DOWN), focus));

        skin.add(ACCENT, button(skin, font, UiTheme.TEXT,
                rounded(skin, UiTheme.ACCENT), rounded(skin, UiTheme.ACCENT_HOVER),
                rounded(skin, UiTheme.ACCENT_DOWN), focus));

        TextButton.TextButtonStyle toggle = new TextButton.TextButtonStyle(secondary);
        toggle.checked = rounded(skin, UiTheme.ACCENT);
        toggle.checkedOver = rounded(skin, UiTheme.ACCENT_HOVER);
        toggle.checkedDown = rounded(skin, UiTheme.ACCENT_DOWN);
        toggle.checkedFontColor = UiTheme.TEXT;
        skin.add(TOGGLE, toggle);
    }

    private static TextButton.TextButtonStyle button(Skin skin, BitmapFont font, Color text, Drawable up,
            Drawable over, Drawable down, Drawable focused) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.fontColor = text;
        style.downFontColor = text;
        style.overFontColor = text;
        style.disabledFontColor = UiTheme.DISABLED_TEXT;
        style.up = up;
        style.over = over;
        style.down = down;
        style.focused = focused;
        style.disabled = rounded(skin, UiTheme.DISABLED);
        style.pressedOffsetY = PRESS_OFFSET;
        style.checkedOffsetY = 0f;
        return style;
    }

    private static Drawable outlined(Skin skin, Color fill) {
        return new NinePatchDrawable(RoundedShapes.outlined(skin, UiTheme.RADIUS, BORDER, fill, UiTheme.BORDER));
    }

    private static void addTextField(Skin skin, BitmapFont font) {
        TextField.TextFieldStyle field = new TextField.TextFieldStyle();
        field.font = font;
        field.fontColor = UiTheme.TEXT;
        field.disabledFontColor = UiTheme.DISABLED_TEXT;
        field.messageFont = font;
        field.messageFontColor = UiTheme.TEXT_SOFT;
        field.background = padded(new NinePatchDrawable(
                RoundedShapes.outlined(skin, UiTheme.RADIUS, BORDER, UiTheme.CARD, UiTheme.BORDER)));
        field.focusedBackground = padded(new NinePatchDrawable(
                RoundedShapes.outlined(skin, UiTheme.RADIUS, FOCUS_RING, UiTheme.CARD, UiTheme.PRIMARY)));
        Drawable cursor = skin.newDrawable(WHITE, UiTheme.PRIMARY_DARK);
        cursor.setMinWidth(CURSOR_WIDTH);
        field.cursor = cursor;
        field.selection = skin.newDrawable(WHITE, UiTheme.SELECTION);
        skin.add("default", field);
    }

    private static Drawable padded(Drawable drawable) {
        drawable.setLeftWidth(FIELD_PAD);
        drawable.setRightWidth(FIELD_PAD);
        return drawable;
    }
}
