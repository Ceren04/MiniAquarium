package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/** "Other games": the three groups; the child's own is marked "Your games". */
final class OtherGamesScreen extends BaseScreen {

    private static final float CARD_WIDTH = 380f;
    private static final float CARD_HEIGHT = 340f;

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
        Table card = new Table();
        card.setBackground(GamesLook.card(skin));
        card.pad(UiConfig.GAP);
        card.add(GamesLook.picture(pictures.header(group))).size(CARD_WIDTH - 30, 160).row();
        card.add(GamesLook.label(skin, GamesStrings.group(group), GamesLook.BIG, GamesLook.NAVY)).padTop(UiConfig.GAP).row();
        Label mark = GamesLook.label(skin, own ? GamesStrings.YOUR_GAMES : "", GamesLook.TEXT, UiTheme.WARNING);
        card.add(mark).padTop(4);
        return GamesLook.onTap(card, () -> {
            flow.pickGroup(group);
            flow.ui().nav().back();
        });
    }
}
