package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/** Easy, Medium, Hard: best stars, the coins it pays and the energy it costs. A tap starts it. */
final class LevelScreen extends BaseScreen {

    private static final float LEVEL_WIDTH = 600f;
    private static final float LEVEL_HEIGHT = 140f;

    private final GamesFlow flow;
    private final GamesPictures pictures;
    private Scene scene;
    private final Table content = new Table();

    LevelScreen(GamesFlow flow, GamesPictures pictures) {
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
        GameId game = flow.game();
        setBackdrop(pictures.sea(game.group()), Color.WHITE);
        if (scene != null) {
            scene.remove();
        }
        scene = Scene.sea(pictures, game.group(), flow.games()::isBedtime);
        scene.setSize(stage.getWidth(), stage.getHeight());
        stage.getRoot().addActorAt(0, scene);
        content.clearChildren();

        Table left = new Table();
        left.setBackground(GamesLook.card(skin));
        left.pad(UiConfig.GAP * 2);
        left.add(GamesLook.picture(pictures.tile(game))).size(400, 300).row();
        left.add(SharpFont.fitting(skin, GamesStrings.game(game), GamesLook.TITLE, GamesLook.NAVY, 410f))
                .padTop(UiConfig.GAP);
        content.add(left).width(460).expand();

        Table levels = new Table();
        for (Level level : Level.values()) {
            levels.add(level(game, level)).size(LEVEL_WIDTH, LEVEL_HEIGHT).pad(UiConfig.GAP).row();
        }
        content.add(levels).expand().row();
        content.add(button(GamesStrings.BACK, UiSkin.SECONDARY, flow.ui().nav()::back))
                .size(170, UiConfig.MIN_TOUCH_SIZE).left().colspan(2);
    }

    private Table level(GameId game, Level level) {
        Table card = new Table();
        card.setBackground(GamesLook.card(skin));
        card.pad(UiConfig.GAP, UiConfig.GAP * 2, UiConfig.GAP, UiConfig.GAP * 2);
        card.add(GamesLook.label(skin, GamesStrings.level(level), GamesLook.BIG, GamesLook.NAVY)).width(150).left();
        card.add(GamesLook.stars(pictures, flow.games().record(game, level).bestStars(), 56)).expandX();
        Table cost = new Table();
        Table coin = new Table();
        coin.add(GamesLook.picture(pictures.coins)).size(34).padRight(6);
        coin.add(GamesLook.label(skin, GamesStrings.coins(level.coins()), GamesLook.TEXT, GamesLook.NAVY));
        cost.add(coin).right().row();
        cost.add(GamesLook.label(skin, String.format(GamesStrings.ENERGY_COST, flow.games().energyCost()),
                GamesLook.TEXT, GamesLook.SOFT)).right();
        card.add(cost).width(150).right();
        return GamesLook.onTap(card, () -> guarded(() -> flow.start(game, level).ifPresentOrElse(
                text -> showMessage(text, 3f),
                () -> flow.ui().nav().show(GamesFlow.playScreen(game)))));
    }
}
