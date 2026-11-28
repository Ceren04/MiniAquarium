package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.maze.MazeMap;
import com.miniakvaryum.domain.feature.games.maze.MazeRound;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import java.util.ArrayList;
import java.util.List;

/**
 * B3 "Find the way": numbered fish at the bottom, a treasure and dead ends at the top, tangled
 * water paths between them. "Which fish finds the treasure?" The child may follow any path with
 * a finger (the path lights up), then taps a fish: it swims its path; at the treasure the chest
 * opens, at a dead end it is one mistake and the fish comes back. Five maps per game. The maps
 * come from the domain ({@code MazeGenerator}), so every path is exact.
 */
final class MazeGameScreen extends PlayScreen {

    private static final float FISH_H = 104f;
    private static final float FISH_Y = 16f;
    private static final float PATH_FROM = 128f;
    private static final float PATH_TO = 468f;
    private static final float END_H = 84f;
    private static final float END_Y = 474f;
    private static final float SWIM_SPEED = 260f;
    private static final float TRACE_DISTANCE = 34f;
    private static final Color[] FISH_COLORS = {
        Color.valueOf("FF8A3D"), Color.valueOf("B07CFF"), Color.valueOf("4CC56A"), Color.valueOf("FF6FA8"),
        Color.valueOf("FFD23F")};
    private static final Color SAME_PATH = Color.valueOf("7EC8F2");

    private final Texture fishPicture;
    private final List<Group> fish = new ArrayList<>();
    private MazeRound round;
    private MazePaths paths;
    private Image treasure;
    private boolean swimming;
    private Level level;

    MazeGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.FIND_THE_WAY, pictures.file("games/maze/maze-background.jpg"),
                Scene.sand(pictures, flow.games()::isBedtime));
        fishPicture = pictures.file("games/maze/maze-fish.png");
    }

    @Override
    protected void newGame(GameRun run) {
        level = run.level();
        round = new MazeRound(flow.games().mazes().make(run.level(), flow.games().random()));
        showMap();
    }

    @Override
    protected void howToPlay() {
        // The hand follows the first part of a path with a finger.
        List<Vector2> path = paths.path(0);
        Vector2 from = paths.localToStageCoordinates(new Vector2(path.get(0)));
        Vector2 to = paths.localToStageCoordinates(new Vector2(path.get(path.size() / 2)));
        showHand(HowToPlayHand.drag(pictures, from, to, pictures.glow, 40, 40));
    }

    private void showMap() {
        play.clearChildren();
        fish.clear();
        swimming = false;
        progress(round.mapIndex(), round.total());
        MazeMap map = round.map();
        int n = map.fishCount();
        float[] laneX = new float[n];
        float spacing = Math.min(300f, 1060f / (n - 1));
        float left = (UiConfig.VIEW_WIDTH - spacing * (n - 1)) / 2f;
        for (int l = 0; l < n; l++) {
            laneX[l] = left + l * spacing;
        }

        Table question = new Table();
        question.setBackground(GamesLook.card(skin));
        question.pad(6, 24, 6, 24);
        question.add(GamesLook.label(skin, GamesStrings.WHICH_FISH, 30f, GamesLook.NAVY));
        question.pack();
        question.setPosition(UiConfig.VIEW_WIDTH / 2f, 600f, Align.center);
        question.setTouchable(Touchable.disabled);
        play.addActor(question);

        List<Color> colors = new ArrayList<>();
        for (int f = 0; f < n; f++) {
            colors.add(level == Level.EASY ? FISH_COLORS[f % FISH_COLORS.length] : SAME_PATH);
        }
        paths = new MazePaths(pictures.white, pictures.file("games/maze/dot.png"), map, laneX, PATH_FROM, PATH_TO,
                colors);
        paths.setSize(UiConfig.VIEW_WIDTH, PlayScreen.PLAY_HEIGHT);
        paths.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                hideHand();
                trace(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                trace(x, y);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (!swimming) {
                    paths.light(-1);
                }
            }
        });
        play.addActor(paths);

        for (int lane = 0; lane < n; lane++) {
            Image end = GamesLook.picture(endPicture(map.ends().get(lane)));
            float w = END_H * 1.4f;
            end.setBounds(laneX[lane] - w / 2f, END_Y, w, END_H);
            end.setTouchable(Touchable.disabled);
            play.addActor(end);
            if (map.ends().get(lane) == MazeMap.End.TREASURE) {
                treasure = end;
            }
        }

        for (int f = 0; f < n; f++) {
            Group one = fish(f + 1, FISH_COLORS[f % FISH_COLORS.length]);
            one.setPosition(laneX[f] - one.getWidth() / 2f, FISH_Y);
            int index = f;
            GamesLook.onTap(one, () -> picked(index));
            play.addActor(one);
            fish.add(one);
        }
    }

    private Texture endPicture(MazeMap.End end) {
        return switch (end) {
            case TREASURE -> pictures.file("trophies/items/deco.chest-closed.png");
            case CAVE -> pictures.file("games/maze/maze-cave.png");
            case ROCK -> pictures.file("games/maze/maze-rock.png");
            case SEAWEED -> pictures.file("games/scenes/smart/weed-green.png");
        };
    }

    /** A white fish picture tinted in its color, with its number on the belly. */
    private Group fish(int number, Color color) {
        float w = FISH_H * fishPicture.getWidth() / fishPicture.getHeight();
        Group group = new Group();
        group.setSize(w, FISH_H);
        group.setOrigin(Align.center);
        Image body = new Image(fishPicture);
        body.setSize(w, FISH_H);
        body.setColor(color);
        group.addActor(body);
        Label label = GamesLook.label(skin, String.valueOf(number), 30f, GamesLook.NAVY);
        label.setBounds(0, FISH_H * 0.36f, w, FISH_H * 0.3f);
        label.setTouchable(Touchable.disabled);
        group.addActor(label);
        return group;
    }

    private void trace(float x, float y) {
        if (!swimming) {
            paths.light(paths.pathNear(x, y, TRACE_DISTANCE));
        }
    }

    private void picked(int index) {
        hideHand();
        if (swimming || round.done()) {
            return;
        }
        swimming = true;
        paths.light(index);
        MazeRound.Pick pick = round.pick(index);
        Group one = fish.get(index);
        float homeX = one.getX();
        float homeY = one.getY();
        one.toFront();
        boolean found = pick == MazeRound.Pick.TREASURE || pick == MazeRound.Pick.LAST_TREASURE;
        one.addAction(Actions.sequence(new SwimAlong(paths.path(index)), Actions.run(() -> {
            if (found) {
                right();
                treasure.setDrawable(new TextureRegionDrawable(pictures.file("trophies/items/deco.chest.png")));
                treasure.setOrigin(Align.center);
                treasure.addAction(Actions.sequence(Actions.scaleTo(1.2f, 1.2f, 0.15f), Actions.scaleTo(1f, 1f, 0.2f)));
                progress(round.mapIndex(), round.total());
                if (round.done()) {
                    finish();
                } else {
                    play.addAction(Actions.sequence(Actions.delay(1.4f), Actions.run(this::showMap)));
                }
            } else {
                mistake();
                one.addAction(Actions.sequence(Actions.delay(0.5f), Actions.fadeOut(0.25f),
                        Actions.run(() -> {
                            one.setRotation(0);
                            one.setPosition(homeX, homeY);
                            paths.light(-1);
                        }),
                        Actions.fadeIn(0.25f),
                        Actions.run(() -> swimming = false)));
            }
        })));
    }

    /** Moves a fish along a path; it turns to the way it swims (the picture looks up). */
    private static final class SwimAlong extends Action {

        private final List<Vector2> points;
        private float travelled;
        private float length;

        SwimAlong(List<Vector2> points) {
            this.points = points;
            for (int i = 1; i < points.size(); i++) {
                length += points.get(i).dst(points.get(i - 1));
            }
        }

        @Override
        public boolean act(float delta) {
            Actor fish = getActor();
            travelled = Math.min(length, travelled + SWIM_SPEED * delta);
            float left = travelled;
            for (int i = 1; i < points.size(); i++) {
                Vector2 a = points.get(i - 1);
                Vector2 b = points.get(i);
                float d = a.dst(b);
                if (left <= d || i == points.size() - 1) {
                    float t = d == 0 ? 1 : Math.min(1f, left / d);
                    fish.setPosition(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, Align.center);
                    float angle = MathUtils.atan2(b.y - a.y, b.x - a.x) * MathUtils.radiansToDegrees - 90f;
                    fish.setRotation(angle);
                    break;
                }
                left -= d;
            }
            return travelled >= length;
        }
    }
}
