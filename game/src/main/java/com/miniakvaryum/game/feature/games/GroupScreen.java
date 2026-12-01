package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.energy.api.EnergyService;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.EnergyBar;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * The games of one age group: the group's picture and name, three big game tiles with the best
 * stars, "Other games" and "Back".
 */
final class GroupScreen extends BaseScreen {

    private static final float TILE_WIDTH = 340f;
    private static final float TILE_HEIGHT = 360f;
    private static final float BUTTON_WIDTH = 240f;

    private final GamesFlow flow;
    private final GamesPictures pictures;
    private final EnergyService energy;
    private Scene scene;
    private final Table content = new Table();
    private final EnergyBar energyBar;

    GroupScreen(GamesFlow flow, GamesPictures pictures) {
        super(flow.ui().skin(), true);
        this.flow = flow;
        this.pictures = pictures;
        this.energy = flow.ui().session().get(EnergyService.class);
        energyBar = new EnergyBar(skin, flow.ui().shapes(), energy::energy, energy::exactValue, energy.max(),
                GamesStrings.ENERGY_TEXT);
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
        AgeGroup group = flow.shownGroup();
        setBackdrop(pictures.sea(group), Color.WHITE);
        if (scene != null) {
            scene.remove();
        }
        scene = Scene.sea(pictures, group, flow.games()::isBedtime);
        scene.setSize(stage.getWidth(), stage.getHeight());
        stage.getRoot().addActorAt(0, scene);
        content.clearChildren();
        content.top();

        Table head = new Table();
        head.setBackground(GamesLook.rounded(skin, GamesLook.HEADER));
        head.pad(UiConfig.GAP / 2f, UiConfig.GAP * 1.5f, UiConfig.GAP / 2f, UiConfig.GAP * 1.5f);
        head.add(GamesLook.label(skin, GamesStrings.group(group), GamesLook.TITLE, Color.WHITE)).left();
        content.add(head).left().top().expandX();
        Table energyBox = new Table();
        // The same glass panel as the energy in the aquarium's top bar.
        energyBox.setBackground(UiSkin.rounded(skin, UiTheme.GLASS, UiTheme.RADIUS_CARD));
        energyBox.pad(UiConfig.GAP / 2f, UiConfig.GAP * 1.5f, UiConfig.GAP / 2f, UiConfig.GAP * 1.5f);
        energyBox.add(energyBar);
        content.add(energyBox).right().top().row();

        Table tiles = new Table();
        for (GameId game : GameId.of(group)) {
            tiles.add(tile(game)).size(TILE_WIDTH, TILE_HEIGHT).pad(UiConfig.GAP);
        }
        content.add(tiles).colspan(2).expand().row();

        Table buttons = new Table();
        buttons.add(button(GamesStrings.BACK, UiSkin.SECONDARY, () -> {
            flow.forgetPickedGroup();
            flow.ui().nav().back();
        })).size(BUTTON_WIDTH * 0.7f, UiConfig.MIN_TOUCH_SIZE);
        buttons.add().expandX();
        buttons.add(button(GamesStrings.OTHER_GAMES, () -> flow.ui().nav().show(GamesFlow.OTHER)))
                .size(BUTTON_WIDTH, UiConfig.MIN_TOUCH_SIZE);
        content.add(buttons).colspan(2).growX();

        if (flow.games().isBedtime()) {
            showMessage(GamesStrings.SLEEPING, 4f);
        } else if (group == flow.ownGroup() && flow.games().movedUpTo(group)) {
            showMessage(GamesStrings.NEW_GAMES, 4f);
        }
    }

    private Table tile(GameId game) {
        Table tile = new Table();
        tile.setBackground(GamesLook.card(skin));
        tile.pad(UiConfig.GAP);
        tile.add(GamesLook.picture(pictures.tile(game))).size(TILE_WIDTH - 40, 210).row();
        Label name = GamesLook.label(skin, GamesStrings.game(game), GamesLook.TEXT, GamesLook.NAVY);
        name.setWrap(true);
        name.setAlignment(Align.center);
        tile.add(name).width(TILE_WIDTH - 30).padTop(UiConfig.GAP / 2f).row();
        Table stars = new Table();
        stars.add(GamesLook.picture(pictures.starFull)).size(40).padRight(6);
        stars.add(GamesLook.label(skin, String.format(GamesStrings.STARS_OF, flow.stars(game), 9),
                GamesLook.TEXT, GamesLook.SOFT));
        tile.add(stars).padTop(4);
        return GamesLook.onTap(tile, () -> {
            flow.pickGame(game);
            flow.ui().nav().show(GamesFlow.LEVELS);
        });
    }
}
