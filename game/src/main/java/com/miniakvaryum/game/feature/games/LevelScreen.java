package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;

/** Easy, Medium, Hard: best stars, the coins it pays and the energy it costs. A tap starts it. */
final class LevelScreen extends BaseScreen {

    private static final float LEVEL_WIDTH = 600f;
    private static final float LEVEL_HEIGHT = 140f;

    private final GamesFlow flow;
    private final GamesPictures pictures;
    private final Image background = new Image();
    private final Table content = new Table();

    LevelScreen(GamesFlow flow, GamesPictures pictures) {
        super(flow.ui().skin());
        this.flow = flow;
        this.pictures = pictures;
        background.setScaling(Scaling.fill);
        background.setFillParent(true);
        background.setColor(0.6f, 0.6f, 0.7f, 1f);
        stage.addActor(background);
        Table root = newRootTable();
        root.add(content).grow();
    }

    @Override
    protected void onShow() {
        GameId game = flow.game();
        background.setDrawable(new Image(pictures.header(game.group())).getDrawable());
        content.clearChildren();

        Table left = new Table();
        left.add(GamesLook.picture(pictures.tile(game))).size(420, 320).row();
        left.add(GamesLook.title(skin, GamesStrings.game(game))).padTop(UiConfig.GAP);
        content.add(left).expand();

        Table levels = new Table();
        for (Level level : Level.values()) {
            levels.add(level(game, level)).size(LEVEL_WIDTH, LEVEL_HEIGHT).pad(UiConfig.GAP).row();
        }
        content.add(levels).expand().row();
        content.add(button(GamesStrings.BACK, flow.ui().nav()::back))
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
