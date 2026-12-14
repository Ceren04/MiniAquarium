package com.miniakvaryum.game.core.account;

import com.miniakvaryum.game.core.ui.UiSkin;
import com.badlogic.gdx.scenes.scene2d.utils.ActorGestureListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.miniakvaryum.domain.core.account.Account;
import com.miniakvaryum.domain.core.account.SignInResult;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * Sign in: the accounts of this device as pictures (a tap fills in the username), username,
 * password, "Remember me", and "Forgot password?". A right click or a long press on a picture
 * offers to take that profile off this list (D-081, D-115).
 */
final class SignInScreen extends FlowScreen {

    private static final float PICTURE = 84f;
    /** How long a finger rests on a profile picture to open "Remove from list" on a tablet (D-115). */
    static final float LONG_PRESS_SECONDS = 0.6f;

    private final Table accountRow = new Table();
    private final TextField username;
    private final TextField password;
    private final TextButton showPassword;
    private final TextButton remember;
    private final Label status;
    /** Remaining lock time counted down with the frame time; 0 when not locked. */
    private float lockSecondsLeft;

    SignInScreen(AccountFlow flow) {
        super(flow);
        username = field(flow.accounts().config().usernameMaxLength(), false, this::clearStatus);
        password = field(flow.accounts().config().passwordMaxLength(), true, this::clearStatus);
        showPassword = showHide(password);
        remember = rememberToggle();
        status = small("", ERROR);

        Table root = newRootTable();
        root.top();
        root.add(title(AccountStrings.SIGN_IN)).padBottom(UiConfig.GAP).row();
        root.add(small(AccountStrings.SIGN_IN_ACCOUNTS, HINT)).padBottom(UiConfig.GAP / 2f).row();
        ScrollPane scroll = new ScrollPane(accountRow);
        scroll.setScrollingDisabled(false, true);
        root.add(scroll).height(PICTURE + 40).maxWidth(UiConfig.VIEW_WIDTH - 80).padBottom(UiConfig.GAP * 2).row();

        Table form = new Table();
        form.add(small(AccountStrings.USERNAME, HINT)).left().row();
        form.add(username).size(FIELD_WIDTH, FIELD_HEIGHT).left().padBottom(UiConfig.GAP).row();
        form.add(small(AccountStrings.PASSWORD, HINT)).left().row();
        Table passwordRow = new Table();
        passwordRow.add(password).size(FIELD_WIDTH, FIELD_HEIGHT);
        passwordRow.add(showPassword).size(100, FIELD_HEIGHT).padLeft(10);
        form.add(passwordRow).left().row();
        form.add(status).left().height(30).row();
        form.add(remember).size(WIDE_BUTTON * 1.5f, UiConfig.MIN_TOUCH_SIZE).left().padBottom(UiConfig.GAP).row();
        root.add(form).row();

        Table buttons = new Table();
        buttons.add(button(AccountStrings.BACK, UiSkin.SECONDARY, () -> flow.show(AccountFlow.WELCOME)))
                .size(WIDE_BUTTON, UiConfig.MIN_TOUCH_SIZE);
        buttons.add(button(AccountStrings.FORGOT_PASSWORD, UiSkin.SECONDARY, () -> {
            flow.setTypedUsername(username.getText());
            flow.show(AccountFlow.FORGOT_PASSWORD);
        })).size(WIDE_BUTTON * 1.4f, UiConfig.MIN_TOUCH_SIZE).expandX();
        buttons.add(button(AccountStrings.SIGN_IN, this::signIn)).size(WIDE_BUTTON, UiConfig.MIN_TOUCH_SIZE);
        root.add(buttons).growX().expandY().bottom();

        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                    signIn();
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    protected void onShow() {
        accountRow.clearChildren();
        for (Account account : flow.accounts().shown()) {
            Table cell = new Table();
            Choice choice = new Choice(ring((int) PICTURE + 8), picture(account, PICTURE),
                    () -> {
                        username.setText(account.username());
                        password.setText("");
                        stage.setKeyboardFocus(password);
                        clearStatus();
                    });
            cell.add(choice).size(PICTURE + 8).row();
            // A right click takes the profile off this list; the account itself stays (D-081).
            cell.addListener(new ClickListener(Input.Buttons.RIGHT) {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    askRemoveFromList(account);
                }
            });
            // A tablet has no right click: a long press does the same (D-115). It cancels the touch,
            // so lifting the finger does not also pick the profile behind the question.
            ActorGestureListener longPress = new ActorGestureListener() {
                @Override
                public boolean longPress(Actor actor, float x, float y) {
                    stage.cancelTouchFocus();
                    askRemoveFromList(account);
                    return true;
                }
            };
            longPress.getGestureDetector().setLongPressSeconds(LONG_PRESS_SECONDS);
            cell.addListener(longPress);
            cell.add(small(account.username(), HINT));
            accountRow.add(cell).padRight(UiConfig.GAP);
        }
        if (flow.accounts().shown().isEmpty()) {
            accountRow.add(small(flow.accounts().all().isEmpty() ? AccountStrings.NO_ACCOUNTS
                    : AccountStrings.NO_SHOWN_ACCOUNTS, HINT));
        }
        username.setText(flow.accounts().shown().size() == 1 ? flow.accounts().shown().get(0).username() : "");
        password.setText("");
        hide(showPassword, password);
        setRemember(remember, false);
        lockSecondsLeft = 0;
        clearStatus();
        stage.setKeyboardFocus(username.getText().isEmpty() ? username : password);
    }

    @Override
    protected void update(float delta) {
        if (lockSecondsLeft > 0) {
            lockSecondsLeft -= delta;
            status.setText(lockSecondsLeft > 0 ? lockText((long) (lockSecondsLeft * 1000)) : "");
        }
    }

    /** "Remove elif_7 from this list?" with No and Remove; the account is only hidden. */
    private void askRemoveFromList(Account account) {
        Table shade = new Table();
        shade.setFillParent(true);
        shade.setBackground(skin.newDrawable(UiSkin.WHITE, UiTheme.SCRIM));
        shade.setTouchable(Touchable.enabled);
        Table card = new Table();
        card.setBackground(UiSkin.card(skin));
        card.add(text(String.format(AccountStrings.REMOVE_FROM_LIST, account.username()))).colspan(2)
                .padBottom(UiConfig.GAP / 2f).row();
        card.add(small(AccountStrings.REMOVE_FROM_LIST_NOTE, HINT)).colspan(2).padBottom(UiConfig.GAP * 2).row();
        card.add(button(AccountStrings.NO, UiSkin.SECONDARY, shade::remove)).size(160, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP);
        card.add(button(AccountStrings.YES_REMOVE, UiSkin.ACCENT, () -> {
            flow.accounts().hide(account.id());
            shade.remove();
            onShow();
        })).size(200, UiConfig.MIN_TOUCH_SIZE);
        shade.add(card);
        stage.addActor(shade);
    }

    private void clearStatus() {
        if (lockSecondsLeft <= 0) {
            status.setText("");
        }
    }

    private void signIn() {
        SignInResult result = flow.accounts().signIn(username.getText().trim(), password.getText());
        switch (result.status()) {
            case OK -> flow.finish(result.account().orElseThrow(), remember.isChecked());
            case WRONG -> {
                status.setText(AccountStrings.WRONG_SIGN_IN);
                password.setText("");
                stage.setKeyboardFocus(password);
            }
            case LOCKED -> {
                lockSecondsLeft = result.lockedRemainingMillis() / 1000f;
                status.setText(lockText(result.lockedRemainingMillis()));
                password.setText("");
            }
        }
    }
}
