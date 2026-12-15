package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.miniakvaryum.domain.feature.energy.api.EnergyService;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.EnergyBar;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/** Easy, Medium, Hard: best stars, the coins it pays and the energy it costs. A tap starts it. */
final class LevelScreen extends BaseScreen {

    private static final float LEVEL_WIDTH = 600f;
    private static final float LEVEL_HEIGHT = 140f;
    private static final float BUBBLE = 400f;
    private static final float RIBBON_WIDTH = 460f;
    /** Height of the ribbon picture for each unit of its width. */
    private static final float RIBBON_RATIO = 223f / 900f;
    private static final float BOLT_WIDTH = 20f;
    private static final float BOLT_HEIGHT = 27f;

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

        // The game in a big bubble with its name on a ribbon (D-131): no white card.
        Table left = new Table();
        left.add(GamesLook.inBubble(pictures, pictures.tile(game), BUBBLE, 0.2f)).size(BUBBLE).row();
        left.add(GamesLook.ribbon(skin, pictures, GamesStrings.game(game), RIBBON_WIDTH, GamesLook.BIG))
                .size(RIBBON_WIDTH, RIBBON_WIDTH * RIBBON_RATIO).padTop(-BUBBLE * 0.14f);
        content.add(left).width(RIBBON_WIDTH).expand();

        Table levels = new Table();
        for (Level level : Level.values()) {
            levels.add(level(game, level)).size(LEVEL_WIDTH, LEVEL_HEIGHT).pad(UiConfig.GAP).row();
        }
        content.add(levels).expand().row();
        content.add(button(GamesStrings.BACK, UiSkin.SECONDARY, flow.ui().nav()::back))
                .size(170, UiConfig.MIN_TOUCH_SIZE).left().colspan(2);
    }

    private Table level(GameId game, Level level) {
        // A long see-through bubble instead of a white card (D-131); its round ends need more room.
        Table card = new Table();
        card.setBackground(GamesLook.capsule(pictures, LEVEL_HEIGHT));
        card.pad(UiConfig.GAP, UiConfig.GAP * 4, UiConfig.GAP, UiConfig.GAP * 4);
        card.add(GamesLook.label(skin, GamesStrings.level(level), GamesLook.BIG, GamesLook.NAVY)).width(150).left();
        card.add(GamesLook.stars(pictures, flow.games().record(game, level).bestStars(), 56)).expandX();
        Table cost = new Table();
        Table coin = new Table();
        coin.add(GamesLook.picture(pictures.coins)).size(34).padRight(6);
        coin.add(GamesLook.label(skin, GamesStrings.coins(level.coins()), GamesLook.TEXT, GamesLook.NAVY));
        cost.add(coin).right().row();
        // The energy as a share, like the energy bar: the bolt and "-20%" (D-131).
        Table energy = new Table();
        energy.add(EnergyBar.bolt(flow.ui().shapes())).size(BOLT_WIDTH, BOLT_HEIGHT).padRight(6);
        energy.add(GamesLook.label(skin, String.format(GamesStrings.ENERGY_COST, energyPercent()),
                GamesLook.TEXT, GamesLook.NAVY));
        cost.add(energy).right();
        card.add(cost).width(130).right();
        return GamesLook.onTap(card, () -> guarded(() -> flow.start(game, level).ifPresentOrElse(
                text -> showMessage(text, 3f),
                () -> flow.ui().nav().show(GamesFlow.playScreen(game)))));
    }

    /** The energy one game costs, as a share of the most energy there can be. */
    private int energyPercent() {
        int max = flow.ui().session().get(EnergyService.class).max();
        return Math.round(flow.games().energyCost() * 100f / max);
    }
}
