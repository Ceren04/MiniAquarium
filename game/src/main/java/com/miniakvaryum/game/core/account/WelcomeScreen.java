package com.miniakvaryum.game.core.account;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.CoreStrings;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/** First screen without a remembered account: "Sign up" and "Sign in". */
final class WelcomeScreen extends FlowScreen {

    /** The avatar shown on the card; the same picture children can pick for themselves. */
    private static final String MASCOT = "fish/clown";
    private static final float MASCOT_SIZE = 128f;
    private static final float CARD_WIDTH = 520f;

    private final TextButton signIn;

    WelcomeScreen(AccountFlow flow) {
        super(flow);
        Table root = newRootTable();
        // One white card in the middle: the clownfish of the game, the name, and the two choices.
        Table card = new Table();
        card.setBackground(UiSkin.card(skin));
        Image fish = new Image(flow.pictures().avatar(MASCOT));
        fish.setScaling(Scaling.fit);
        card.add(fish).size(MASCOT_SIZE).padBottom(UiConfig.GAP).row();
        card.add(title(CoreStrings.APP_TITLE)).padBottom(UiConfig.GAP / 2f).row();
        card.add(new Label(AccountStrings.WELCOME_SUBTITLE, skin, UiSkin.SOFT)).padBottom(UiConfig.GAP * 3).row();
        card.add(button(AccountStrings.SIGN_UP, flow::startSignUp))
                .size(WIDE_BUTTON * 1.5f, UiConfig.MIN_TOUCH_SIZE).padBottom(UiConfig.GAP).row();
        signIn = button(AccountStrings.SIGN_IN, UiSkin.SECONDARY, () -> flow.show(AccountFlow.SIGN_IN));
        card.add(signIn).size(WIDE_BUTTON * 1.5f, UiConfig.MIN_TOUCH_SIZE);
        root.add(card).width(CARD_WIDTH);
    }

    @Override
    protected void onShow() {
        setEnabled(signIn, !flow.accounts().all().isEmpty());
    }
}
