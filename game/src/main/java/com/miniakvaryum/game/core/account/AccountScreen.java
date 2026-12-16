package com.miniakvaryum.game.core.account;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.core.account.Account;
import com.miniakvaryum.domain.core.account.Picture;
import com.miniakvaryum.domain.core.account.SafetyColor;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.function.Consumer;

/** Base of all account screens: shared widgets (fields, pictures, color circles). */
abstract class AccountScreen extends BaseScreen {

    static final Color ERROR = UiTheme.WARNING;
    static final Color HINT = UiTheme.TEXT_SOFT;
    static final float FIELD_WIDTH = 380f;
    static final float FIELD_HEIGHT = 52f;
    static final float WIDE_BUTTON = 200f;

    /** Exact colors of the safety colors, in {@link SafetyColor} order. */
    private static final Color[] SAFETY = {
        Color.valueOf("E53935"), Color.valueOf("FF9F2E"), Color.valueOf("FDD835"), Color.valueOf("43A047"),
        Color.valueOf("1DB9B0"), Color.valueOf("1E88E5"), Color.valueOf("8E24AA"), Color.valueOf("F06292"),
        Color.valueOf("8D6E63"), Color.valueOf("9E9E9E"),
    };

    /** Size of the eye on the show-password button. */
    private static final float EYE_SIZE = 30f;
    private static final float EYE_MARGIN = 8f;
    /** Room for the words "Show" / "Hide" when the eye pictures are missing. */
    private static final float EYE_WORDS = 90f;
    private static final float FIELD_EYE_HEIGHT = 36f;

    protected final AccountUi ui;

    AccountScreen(AccountUi ui) {
        this(ui, true);
    }

    /** @param fillWindow see {@link BaseScreen#BaseScreen(com.badlogic.gdx.scenes.scene2d.ui.Skin, boolean)} */
    AccountScreen(AccountUi ui, boolean fillWindow) {
        super(ui.skin(), fillWindow);
        this.ui = ui;
        setBackdrop(ui.pictures().backdrop(), Color.WHITE);
    }

    @Override
    protected Color background() {
        return ui.background();
    }

    /** The skin's text field look (rounded, with space inside); used by every account screen. */
    static TextField.TextFieldStyle paddedFieldStyle(Skin skin) {
        return new TextField.TextFieldStyle(skin.get(TextField.TextFieldStyle.class));
    }

    // ---------------------------------------------------------------- texts

    Label title(String text) {
        return new Label(text, skin, UiSkin.TITLE);
    }

    Label text(String text) {
        Label label = new Label(text, skin);
        label.setAlignment(Align.center);
        return label;
    }

    Label small(String text, Color color) {
        Label label = new Label(text, skin, UiSkin.LIGHT);
        label.setFontScale(UiSkin.bodyScale(skin, UiTheme.TEXT_SMALL));
        label.setColor(color);
        return label;
    }

    // ---------------------------------------------------------------- inputs

    TextField field(int maxLength, boolean password, Runnable onChange) {
        TextField field = new TextField("", ui.fieldStyle());
        field.setMaxLength(maxLength);
        if (password) {
            field.setPasswordCharacter('*');
            field.setPasswordMode(true);
        }
        field.setTextFieldListener((f, c) -> {
            // Enter and Tab are handled by the screens; they do not change the text.
            if (c != '\r' && c != '\n' && c != '\t') {
                onChange.run();
            }
        });
        return field;
    }

    /**
     * The eye that toggles the password mode of the given fields (D-136): a closed eye while the
     * password is hidden, an open eye while it is shown. It has no button frame; put it into
     * the first field with {@link #withEye}. Without the eye pictures the words "Show" / "Hide".
     */
    Button showHide(TextField... fields) {
        Texture open = ui.pictures().eye(true);
        Texture closed = ui.pictures().eye(false);
        Button toggle;
        if (open == null || closed == null) {
            toggle = new TextButton(AccountStrings.SHOW, skin, UiSkin.SECONDARY);
            toggle.pad(0, UiConfig.GAP, 0, UiConfig.GAP);
        } else {
            ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle();
            style.imageUp = new TextureRegionDrawable(closed);
            ImageButton eye = new ImageButton(style);
            eye.getImageCell().size(EYE_SIZE);
            eye.setUserObject(new Texture[] {open, closed});
            toggle = eye;
        }
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                // Nothing typed yet: there is nothing to show, the eye stays closed (D-136).
                if (allEmpty(fields)) {
                    return;
                }
                boolean hidden = fields[0].isPasswordMode();
                for (TextField field : fields) {
                    field.setPasswordMode(!hidden);
                }
                showAsHidden(toggle, !hidden);
            }
        });
        // Emptied again: hide again, so the next password starts hidden.
        for (TextField field : fields) {
            field.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (allEmpty(fields) && !fields[0].isPasswordMode()) {
                        hide(toggle, fields);
                    }
                }
            });
        }
        return toggle;
    }

    /**
     * A password field with its eye at the right end, inside the field (D-136); the typed text
     * stops before the eye.
     */
    Actor withEye(TextField field, Button eye) {
        float room = eye instanceof ImageButton ? EYE_SIZE + EYE_MARGIN * 2 : EYE_WORDS;
        TextField.TextFieldStyle style = new TextField.TextFieldStyle(field.getStyle());
        style.background = RoomForEye.of(style.background, room);
        style.focusedBackground = RoomForEye.of(style.focusedBackground, room);
        style.disabledBackground = RoomForEye.of(style.disabledBackground, room);
        field.setStyle(style);
        Table end = new Table();
        end.add(eye).size(room - EYE_MARGIN, eye instanceof ImageButton ? EYE_SIZE + EYE_MARGIN : FIELD_EYE_HEIGHT)
                .expand().right().padRight(EYE_MARGIN);
        Stack stack = new Stack();
        stack.add(field);
        stack.add(end);
        return stack;
    }

    private static boolean allEmpty(TextField... fields) {
        for (TextField field : fields) {
            if (!field.getText().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Resets a show-password button and its fields to hidden. */
    static void hide(Button toggle, TextField... fields) {
        for (TextField field : fields) {
            field.setPasswordMode(true);
        }
        showAsHidden(toggle, true);
    }

    /** The closed eye (or "Show") while hidden, the open eye (or "Hide") while shown. */
    private static void showAsHidden(Button toggle, boolean hidden) {
        if (toggle instanceof TextButton text) {
            text.setText(hidden ? AccountStrings.SHOW : AccountStrings.HIDE);
        } else if (toggle instanceof ImageButton eye && eye.getUserObject() instanceof Texture[] eyes) {
            eye.getStyle().imageUp = new TextureRegionDrawable(hidden ? eyes[1] : eyes[0]);
        }
    }

    /** Enables or disables a button; the skin draws the disabled look. */
    static void setEnabled(TextButton button, boolean enabled) {
        button.setDisabled(!enabled);
        button.setTouchable(enabled ? Touchable.enabled : Touchable.disabled);
    }

    /** Toggle button for "Remember me"; the state is the checked flag of the button. */
    TextButton rememberToggle() {
        TextButton toggle = new TextButton(AccountStrings.REMEMBER_ME_OFF, skin, UiSkin.TOGGLE);
        toggle.pad(0, UiConfig.GAP * 2, 0, UiConfig.GAP * 2);
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggle.setText(toggle.isChecked() ? AccountStrings.REMEMBER_ME_ON : AccountStrings.REMEMBER_ME_OFF);
            }
        });
        return toggle;
    }

    static void setRemember(TextButton toggle, boolean on) {
        toggle.setChecked(on);
        toggle.setText(on ? AccountStrings.REMEMBER_ME_ON : AccountStrings.REMEMBER_ME_OFF);
    }

    // ---------------------------------------------------------------- pictures

    /** A picture before the account exists (sign-up): avatar or first letter. */
    Actor picture(Picture picture, String firstName, float size) {
        return ui.pictures().of(picture, firstName, null, size);
    }

    /** The picture of an existing account, its photo included. */
    Actor picture(Account account, float size) {
        return ui.pictures().of(account, ui.accounts().folderOf(account), size);
    }

    /** A clickable avatar or color circle with a selection ring. */
    static final class Choice extends Stack {
        private final Image ring;

        Choice(Image ring, Actor content, Runnable onClick) {
            this.ring = ring;
            ring.setVisible(false);
            add(ring);
            Table inner = new Table();
            inner.add(content).grow().pad(6);
            add(inner);
            setTouchable(Touchable.enabled);
            addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    onClick.run();
                }
            });
        }

        void setSelected(boolean selected) {
            ring.setVisible(selected);
        }
    }

    Image ring(int size) {
        Image ring = new Image(ui.pictures().circle(size, UiTheme.PRIMARY));
        ring.setScaling(Scaling.fit);
        return ring;
    }

    /** Ten color circles in two rows of five, with their names. Calls back with the picked color. */
    Table colorGrid(Choice[] choices, Consumer<SafetyColor> onPick) {
        Table grid = new Table();
        SafetyColor[] colors = SafetyColor.values();
        for (int i = 0; i < colors.length; i++) {
            SafetyColor color = colors[i];
            Image circle = new Image(ui.pictures().circle(96, SAFETY[i]));
            circle.setScaling(Scaling.fit);
            choices[i] = new Choice(ring(108), circle, () -> onPick.accept(color));
            Table cell = new Table();
            cell.add(choices[i]).size(108).row();
            cell.add(small(AccountStrings.COLOR_NAMES[i], UiTheme.TEXT)).padTop(4);
            grid.add(cell).pad(UiConfig.GAP);
            if (i == colors.length / 2 - 1) {
                grid.row();
            }
        }
        return grid;
    }

    static void select(Choice[] choices, int index) {
        for (int i = 0; i < choices.length; i++) {
            choices[i].setSelected(i == index);
        }
    }

    /** Wait text for a lock: seconds below two minutes, otherwise minutes. */
    static String lockText(long remainingMillis) {
        long seconds = (remainingMillis + 999) / 1_000;
        if (seconds < 120) {
            return String.format(AccountStrings.LOCKED_SECONDS, seconds);
        }
        return String.format(AccountStrings.LOCKED_MINUTES, (seconds + 59) / 60);
    }
}
