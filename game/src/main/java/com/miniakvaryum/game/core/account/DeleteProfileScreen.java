package com.miniakvaryum.game.core.account;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.miniakvaryum.domain.core.account.EditResult;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * "Delete profile": deletes the signed-in account after its password is typed, then signs out
 * (D-081). The save folder is kept aside by the game after the sign-out.
 */
final class DeleteProfileScreen extends AccountScreen {

    private static final Color WARNING = UiTheme.WARNING;

    private final UiContext game;
    private final TextField password;
    private final TextButton showPassword;
    private final TextButton delete;
    private final Label warning;
    private final Label status;

    DeleteProfileScreen(AccountUi accountUi, UiContext game) {
        super(accountUi);
        this.game = game;
        password = field(ui.accounts().config().passwordMaxLength(), true, this::refresh);
        showPassword = showHide(password);
        delete = button(AccountStrings.DELETE_PROFILE_YES, UiSkin.ACCENT, this::delete);
        warning = small("", WARNING);
        status = small("", HINT);

        Table root = newRootTable();
        root.top();
        root.add(title(AccountStrings.DELETE_PROFILE)).padBottom(UiConfig.GAP).row();
        root.add(warning).padBottom(UiConfig.GAP / 2f).row();
        root.add(small(AccountStrings.DELETE_PROFILE_HOW, HINT)).padBottom(UiConfig.GAP * 2).row();
        Table passwordRow = new Table();
        passwordRow.add(small(AccountStrings.CURRENT_PASSWORD, HINT)).padRight(UiConfig.GAP);
        passwordRow.add(password).size(FIELD_WIDTH, FIELD_HEIGHT);
        passwordRow.add(showPassword).size(100, FIELD_HEIGHT).padLeft(10);
        root.add(passwordRow).padBottom(UiConfig.GAP).row();
        root.add(status).height(30).row();

        Table buttons = new Table();
        buttons.add(button(AccountStrings.BACK, UiSkin.SECONDARY, game.nav()::back)).size(WIDE_BUTTON, UiConfig.MIN_TOUCH_SIZE);
        buttons.add().expandX();
        buttons.add(delete).size(WIDE_BUTTON * 1.4f, UiConfig.MIN_TOUCH_SIZE);
        root.add(buttons).growX().expandY().bottom();
    }

    @Override
    protected void onShow() {
        warning.setText(String.format(AccountStrings.DELETE_PROFILE_WARNING, game.account().username()));
        password.setText("");
        hide(showPassword, password);
        status.setText("");
        stage.setKeyboardFocus(password);
        refresh();
    }

    private void refresh() {
        setEnabled(delete, !password.getText().isEmpty());
    }

    private void delete() {
        if (ui.accounts().delete(game.account().id(), password.getText()) == EditResult.OK) {
            game.signOut();
            return;
        }
        status.setColor(ERROR);
        status.setText(AccountStrings.WRONG_PASSWORD);
        password.setText("");
        refresh();
    }
}
