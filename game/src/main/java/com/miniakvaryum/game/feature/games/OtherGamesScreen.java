package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/** "Other games": the three groups; the child's own is marked "Your games". */
final class OtherGamesScreen extends BaseScreen {

    private static final float CARD_WIDTH = 380f;
    private static final float CARD_HEIGHT = 380f;
    private static final float BUBBLE = 260f;
    /** Height of the ribbon picture for each unit of its width. */
    private static final float RIBBON_RATIO = 223f / 900f;

    private final GamesFlow flow;
    private final GamesPictures pictures;
    private final Table content = new Table();
    private Scene scene;

    OtherGamesScreen(GamesFlow flow, GamesPictures pictures) {
        super(flow.ui().skin(), true);
        this.flow = flow;
        this.pictures = pictures;
        Table root = newRootTable();
        root.add(content).grow();
    }

    @Override
    protected void onResize(float width, float height) {
        if (scene != null) {
            scene.setSize(width, height);
        }
    }

    @Override
    protected void onShow() {
        setBackdrop(pictures.sea(flow.ownGroup()), Color.WHITE);
        if (scene != null) {
            scene.remove();
        }
        scene = Scene.sea(pictures, flow.ownGroup(), flow.games()::isBedtime);
        scene.setSize(stage.getWidth(), stage.getHeight());
        stage.getRoot().addActorAt(0, scene);
        content.clearChildren();
        Table head = new Table();
        head.setBackground(GamesLook.rounded(skin, GamesLook.HEADER));
        head.pad(UiConfig.GAP / 2f, UiConfig.GAP * 1.5f, UiConfig.GAP / 2f, UiConfig.GAP * 1.5f);
        head.add(GamesLook.label(skin, GamesStrings.CHOOSE_GROUP, GamesLook.TITLE, Color.WHITE));
        content.add(head).left().row();
        Table cards = new Table();
        AgeGroup own = flow.ownGroup();
        for (AgeGroup group : AgeGroup.values()) {
            cards.add(card(group, group == own)).size(CARD_WIDTH, CARD_HEIGHT).pad(UiConfig.GAP);
        }
        content.add(cards).expand().row();
        content.add(button(GamesStrings.BACK, UiSkin.SECONDARY, flow.ui().nav()::back))
                .size(170, UiConfig.MIN_TOUCH_SIZE).left();
    }

    private Table card(AgeGroup group, boolean own) {
        // The group's first game in a bubble, the group's name on a ribbon (D-131): no white card.
        Table card = new Table();
        Texture first = pictures.tile(GameId.of(group).get(0));
        card.add(GamesLook.inBubble(pictures, first, BUBBLE, 0.2f)).size(BUBBLE).row();
        card.add(GamesLook.ribbon(skin, pictures, GamesStrings.group(group), CARD_WIDTH, GamesLook.BIG))
                .size(CARD_WIDTH, CARD_WIDTH * RIBBON_RATIO).padTop(-BUBBLE * 0.14f).row();
        if (own) {
            Table mark = new Table();
            mark.setBackground(GamesLook.pill(skin));
            mark.pad(2, 16, 2, 16);
            mark.add(GamesLook.label(skin, GamesStrings.YOUR_GAMES, GamesLook.TEXT, UiTheme.REWARD));
            card.add(mark).padTop(2);
        } else {
            card.add().height(GamesLook.TEXT + 8);
        }
        return GamesLook.onTap(card, () -> {
            flow.pickGroup(group);
            flow.ui().nav().back();
        });
    }
}
