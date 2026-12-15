package com.miniakvaryum.game.core.account;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.CoreStrings;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/** First screen without a remembered account: "Sign up" and "Sign in". */
final class WelcomeScreen extends FlowScreen {

    /** The avatar shown on the card; the same picture children can pick for themselves. */
    private static final String MASCOT = "fish/clown";
    private static final float MASCOT_SIZE = 128f;
    private static final float CARD_WIDTH = 600f;
    // Nine-patch edges of assets/account/glass-panel.png (720 px wide), in its own pixels.
    private static final int PANEL_LEFT = 180;
    private static final int PANEL_RIGHT = 300;
    private static final int PANEL_TOP = 150;
    private static final int PANEL_BOTTOM = 300;
    private static final float PANEL_PAD = 64f;

    private final TextButton signIn;

    WelcomeScreen(AccountFlow flow) {
        super(flow);
        Table root = newRootTable();
        // One glass panel in the middle (D-132): the clownfish of the game, the name, and the two
        // choices. Without the picture the white card of before.
        Table card = new Table();
        card.setBackground(panel(flow.pictures().glassPanel()));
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

    /**
     * The glass panel as a nine-patch: the corners with the shells, the starfish and the coral keep
     * their shape, only the plain glass between them stretches.
     */
    private Drawable panel(Texture glass) {
        if (glass == null) {
            return UiSkin.card(skin);
        }
        NinePatch patch = new NinePatch(glass, PANEL_LEFT, PANEL_RIGHT, PANEL_TOP, PANEL_BOTTOM);
        float scale = CARD_WIDTH / glass.getWidth();
        patch.scale(scale, scale);
        NinePatchDrawable drawable = new NinePatchDrawable(patch);
        drawable.setLeftWidth(PANEL_PAD);
        drawable.setRightWidth(PANEL_PAD);
        drawable.setTopHeight(PANEL_PAD * 1.2f);
        drawable.setBottomHeight(PANEL_PAD * 1.2f);
        return drawable;
    }

    @Override
    protected void onShow() {
        setEnabled(signIn, !flow.accounts().all().isEmpty());
    }
}
