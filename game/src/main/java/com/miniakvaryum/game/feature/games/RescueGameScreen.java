package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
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
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.maze.Cell;
import com.miniakvaryum.domain.feature.games.maze.Maze;
import com.miniakvaryum.domain.feature.games.maze.RescueMap;
import com.miniakvaryum.domain.feature.games.maze.RescueRound;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import java.util.ArrayList;
import java.util.List;

/**
 * "Fish rescue" (D-139, in place of "Find the way"): a new maze of shell walls every game, fish
 * waiting in it with "Save me!" in a bubble, and a fish net the child holds and drags. The net
 * cannot pass through walls; touching a fish catches it (it wriggles inside the net, behind the
 * mesh); through the gap in the right wall the net reaches the bowl, every fish in it jumps into the
 * bowl and swims there; after the last fish the net shrinks away. Pushing the net into a wall is a mistake (at most one per push). The maze and the fish
 * places come from the domain ({@code MazeGenerator}), so there is always a way.
 */
final class RescueGameScreen extends PlayScreen {

    private static final String NET = "games/rescue/net.png";
    /** The net's mesh and the front of its rim: drawn over a caught fish, so the fish is inside. */
    private static final String NET_FRONT = "games/rescue/net-front.png";
    private static final String SAND = "games/rescue/sand.jpg";
    private static final String WALL = "games/rescue/wall.png";
    private static final String BUBBLE = "games/rescue/save-bubble.png";
    private static final String BOWL = "profile/fish-bowl.png";
    private static final String[] FISH = {
        "games/fishhome/fish-orange.png", "games/fishhome/fish-spotted-blue.png", "games/fishhome/fish-purple.png",
        "games/fishhome/fish-yellow.png", "games/fishhome/fish-red.png", "games/fishhome/fish-spotted-green.png",
    };

    // The maze area (left) and the room for the bowl (right), inside the 1280 x 640 play area.
    private static final float MAZE_MAX_WIDTH = 960f;
    private static final float MAZE_MAX_HEIGHT = 500f;
    /** The maze sits in the middle between this bottom margin and the line under the hint. */
    private static final float MAZE_BOTTOM = 12f;
    private static final float MAZE_TOP = PlayScreen.PLAY_HEIGHT - 58f;
    private static final float BOWL_GAP = 26f;
    private static final float BOWL_SIZE = 210f;
    /** Wall thickness, as a share of a square. */
    private static final float WALL_SHARE = 0.3f;
    /** The net's touch circle, as a share of a square. */
    private static final float NET_RADIUS = 0.22f;
    /** The net picture's width, as a share of a square; where its touch point is in the picture. */
    private static final float NET_WIDTH = 1.25f;
    private static final float NET_POINT_X = 0.33f;
    private static final float NET_POINT_Y = 0.47f;
    /** Where a caught fish sits in the net picture (the basket). */
    private static final float BASKET_X = 0.33f;
    private static final float BASKET_Y = 0.3f;
    /** How far the finger may pull ahead of a stuck net before it counts as pushing into a wall. */
    private static final float PUSH_SHARE = 1.3f;
    private static final float PUSH_RESET_SHARE = 0.4f;
    private static final float BUMP_PAUSE = 1.5f;
    /** The water of the bowl picture, as shares of its size (bottom-up). */
    private static final float BOWL_WATER_LEFT = 0.2f;
    private static final float BOWL_WATER_RIGHT = 0.8f;
    private static final float BOWL_WATER_BOTTOM = 0.3f;
    private static final float BOWL_WATER_TOP = 0.6f;

    private RescueRound round;
    private float cell;
    private float mazeX;
    private float mazeY;
    private float mazeRight;
    private final List<Rectangle> walls = new ArrayList<>();
    private final List<Group> waiting = new ArrayList<>();
    private final List<Image> inNet = new ArrayList<>();
    private Group net;
    /** The caught fish, between the net picture and its mesh. */
    private Group netFish;
    /** True once the net shrinks away after the last fish. */
    private boolean netAway;
    private final Vector2 point = new Vector2();
    private final Vector2 target = new Vector2();
    private final Vector2 grab = new Vector2();
    private boolean held;
    private boolean pushing;
    private float bumpPause;
    private Image bowl;
    /** The rescued fish, drawn over the bowl picture. */
    private Group swimmers;
    private final List<Texture> fishPictures = new ArrayList<>();

    RescueGameScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds) {
        super(flow, pictures, sounds, GameId.FIND_THE_WAY, pictures.file(SAND),
                Scene.plain(pictures, flow.games()::isBedtime));
        Texture wall = pictures.file(WALL);
        // The wall strip repeats along every wall (its size is a power of two, so this works on phones).
        wall.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
    }

    @Override
    protected void newGame(GameRun run) {
        play.clearChildren();
        walls.clear();
        waiting.clear();
        inNet.clear();
        fishPictures.clear();
        held = false;
        pushing = false;
        netAway = false;
        round = new RescueRound(flow.games().mazes().make(run.level(), flow.games().random()));
        RescueMap map = round.map();
        Maze maze = map.maze();
        progress(0, round.total());

        cell = Math.min(MAZE_MAX_WIDTH / maze.cols(), MAZE_MAX_HEIGHT / maze.rows());
        float mazeWidth = cell * maze.cols();
        float mazeHeight = cell * maze.rows();
        float bowlSize = Math.min(BOWL_SIZE, UiConfig.VIEW_WIDTH - 40f - mazeWidth - BOWL_GAP);
        mazeX = (UiConfig.VIEW_WIDTH - mazeWidth - BOWL_GAP - bowlSize) / 2f;
        mazeY = MAZE_BOTTOM + (MAZE_TOP - MAZE_BOTTOM - mazeHeight) / 2f;
        mazeRight = mazeX + mazeWidth;

        Label hint = GamesLook.label(skin, GamesStrings.RESCUE_HINT, 26f, GamesLook.NAVY);
        hint.pack();
        hint.setPosition(UiConfig.VIEW_WIDTH / 2f, PlayScreen.PLAY_HEIGHT - 30f, Align.center);
        hint.setTouchable(Touchable.disabled);
        play.addActor(hint);

        buildWalls(maze);

        float exitY = mazeY + (maze.exitRow() + 0.5f) * cell;
        bowl = GamesLook.picture(pictures.file(BOWL));
        float bowlY = MathUtils.clamp(exitY - bowlSize * 0.45f, 8f, PlayScreen.PLAY_HEIGHT - bowlSize - 60f);
        bowl.setBounds(mazeRight + BOWL_GAP, bowlY, bowlSize, bowlSize * 1.02f);
        bowl.setTouchable(Touchable.disabled);
        play.addActor(bowl);
        swimmers = new Group();
        swimmers.setTouchable(Touchable.disabled);
        play.addActor(swimmers);

        for (int f = 0; f < map.fish().size(); f++) {
            Texture picture = pictures.file(FISH[flow.games().random().nextInt(FISH.length)]);
            fishPictures.add(picture);
            Group one = waitingFish(picture, map.fish().get(f), f);
            play.addActor(one);
            waiting.add(one);
        }

        net = new Group();
        Texture netPicture = pictures.file(NET);
        float netWidth = cell * NET_WIDTH;
        float netHeight = netWidth * netPicture.getHeight() / netPicture.getWidth();
        net.setSize(netWidth, netHeight);
        Image netImage = new Image(netPicture);
        netImage.setSize(netWidth, netHeight);
        net.addActor(netImage);
        netFish = new Group();
        net.addActor(netFish);
        Image netFront = new Image(pictures.file(NET_FRONT));
        netFront.setSize(netWidth, netHeight);
        // A little see-through, so the fish behind the mesh is easy to see.
        netFront.setColor(1f, 1f, 1f, 0.7f);
        net.addActor(netFront);
        net.setOrigin(netWidth * NET_POINT_X, netHeight * NET_POINT_Y);
        net.setTouchable(Touchable.disabled);
        play.addActor(net);
        point.set(center(map.start()));
        target.set(point);
        placeNet();

        Actor touch = new Actor();
        touch.setBounds(0, 0, UiConfig.VIEW_WIDTH, PlayScreen.PLAY_HEIGHT);
        touch.addListener(new NetDrag());
        play.addActor(touch);
        net.toFront();
    }

    @Override
    protected void howToPlay() {
        // The hand drags the net one or two squares along the way to the first fish (D-082).
        RescueMap map = round.map();
        List<Cell> way = map.maze().way(map.start(), map.fish().get(0));
        Cell to = way.get(Math.min(2, way.size() - 1));
        Texture netPicture = pictures.file(NET);
        float w = cell * NET_WIDTH;
        showHand(HowToPlayHand.drag(pictures, play.localToStageCoordinates(center(map.start())),
                play.localToStageCoordinates(center(to)), netPicture, w, w * netPicture.getHeight() / netPicture.getWidth()));
    }

    // ------------------------------------------------------------ maze

    private Vector2 center(Cell c) {
        return new Vector2(mazeX + (c.col() + 0.5f) * cell, mazeY + (c.row() + 0.5f) * cell);
    }

    /** Joins neighbouring wall pieces into long runs and lays the coral strip along each. */
    private void buildWalls(Maze maze) {
        float thick = cell * WALL_SHARE;
        // Horizontal lines: line j lies under row j (j = rows: the top edge).
        for (int j = 0; j <= maze.rows(); j++) {
            int from = -1;
            for (int c = 0; c <= maze.cols(); c++) {
                boolean wall = c < maze.cols() && (j == maze.rows() ? maze.wallUp(c, j - 1) : maze.wallDown(c, j));
                if (wall && from < 0) {
                    from = c;
                } else if (!wall && from >= 0) {
                    addWall(mazeX + from * cell, mazeY + j * cell, (c - from) * cell, thick, false);
                    from = -1;
                }
            }
        }
        // Vertical lines: line i lies left of column i (i = cols: the right edge, with the gap).
        for (int i = 0; i <= maze.cols(); i++) {
            int from = -1;
            for (int r = 0; r <= maze.rows(); r++) {
                boolean wall = r < maze.rows() && (i == maze.cols() ? maze.wallRight(i - 1, r) : maze.wallLeft(i, r));
                if (wall && from < 0) {
                    from = r;
                } else if (!wall && from >= 0) {
                    addWall(mazeX + i * cell, mazeY + from * cell, (r - from) * cell, thick, true);
                    from = -1;
                }
            }
        }
    }

    /** One run of wall from (x, y) along its length; it reaches half a thickness past both ends. */
    private void addWall(float x, float y, float length, float thick, boolean vertical) {
        float full = length + thick;
        Rectangle box = vertical
                ? new Rectangle(x - thick / 2f, y - thick / 2f, thick, full)
                : new Rectangle(x - thick / 2f, y - thick / 2f, full, thick);
        walls.add(box);
        Texture strip = pictures.file(WALL);
        TextureRegion region = new TextureRegion(strip);
        // As many copies of the strip as fit its length at this thickness.
        float repeats = full / thick * strip.getHeight() / strip.getWidth();
        region.setU2(region.getU() + repeats);
        Image wall = new Image(new TextureRegionDrawable(region));
        wall.setSize(full, thick);
        wall.setTouchable(Touchable.disabled);
        if (vertical) {
            wall.setOrigin(0, 0);
            wall.setRotation(90f);
            wall.setPosition(x + thick / 2f, y - thick / 2f);
        } else {
            wall.setPosition(x - thick / 2f, y - thick / 2f);
        }
        play.addActor(wall);
    }

    // ------------------------------------------------------------ fish

    /** A fish waiting in its square: it bobs, and "Save me!" floats above it in a bubble. */
    private Group waitingFish(Texture picture, Cell where, int index) {
        Vector2 c = center(where);
        float w = cell * 0.72f;
        float h = w * picture.getHeight() / picture.getWidth();
        Group one = new Group();
        one.setSize(cell, cell * 1.9f);
        one.setPosition(c.x - cell / 2f, c.y - h / 2f - cell * 0.05f);
        one.setTouchable(Touchable.disabled);

        Image fish = new Image(picture);
        fish.setBounds((cell - w) / 2f, 0, w, h);
        fish.setOrigin(Align.center);
        if (index % 2 == 1) {
            fish.setScaleX(-1f);
        }
        fish.addAction(Actions.forever(Actions.sequence(
                Actions.moveBy(0, cell * 0.05f, 0.7f + index * 0.1f, Interpolation.sine),
                Actions.moveBy(0, -cell * 0.05f, 0.7f + index * 0.1f, Interpolation.sine))));
        one.addActor(fish);

        Group say = new Group();
        Texture bubblePicture = pictures.file(BUBBLE);
        float bw = cell * 1.05f;
        float bh = bw * bubblePicture.getHeight() / bubblePicture.getWidth();
        say.setSize(bw, bh);
        say.setPosition((cell - bw) / 2f, h * 0.85f);
        Image bubble = new Image(bubblePicture);
        bubble.setSize(bw, bh);
        say.addActor(bubble);
        Label words = GamesLook.label(skin, GamesStrings.SAVE_ME, Math.max(13f, cell * 0.2f), GamesLook.NAVY);
        words.setAlignment(Align.center);
        words.setBounds(bw * 0.1f, bh * 0.3f, bw * 0.8f, bh * 0.55f);
        float fit = bw * 0.78f / Math.max(1f, words.getPrefWidth());
        if (fit < 1f) {
            words.setFontScale(words.getFontScaleX() * fit);
        }
        say.addActor(words);
        say.setOrigin(bw / 2f, 0);
        say.addAction(Actions.forever(Actions.sequence(
                Actions.scaleTo(1.06f, 1.06f, 0.6f, Interpolation.sine),
                Actions.scaleTo(1f, 1f, 0.6f, Interpolation.sine))));
        one.addActor(say);
        return one;
    }

    /** The net touched a waiting fish: it leaves its square and wriggles in the net's basket. */
    private void caught(int index) {
        sounds.play("ui/correct");
        Group old = waiting.get(index);
        old.clearActions();
        old.addAction(Actions.sequence(Actions.fadeOut(0.15f), Actions.removeActor()));
        Texture picture = fishPictures.get(index);
        float w = net.getWidth() * 0.38f;
        float h = w * picture.getHeight() / picture.getWidth();
        Image fish = new Image(picture);
        int slot = inNet.size();
        // The first fish in the middle of the basket, the next ones to the right and left of it.
        float side = (slot % 2 == 1 ? 1f : -1f) * ((slot + 1) / 2) * w * 0.22f;
        fish.setBounds(net.getWidth() * BASKET_X - w / 2f + side,
                net.getHeight() * BASKET_Y - h / 2f + (slot % 2) * h * 0.25f, w, h);
        fish.setOrigin(Align.center);
        // Wriggling: quick little turns, a flip now and then, a small hop.
        fish.addAction(Actions.forever(Actions.sequence(
                Actions.rotateTo(14f, 0.09f), Actions.rotateTo(-14f, 0.12f), Actions.rotateTo(10f, 0.1f),
                Actions.rotateTo(-8f, 0.1f), Actions.rotateTo(0f, 0.08f),
                Actions.moveBy(0, h * 0.18f, 0.12f, Interpolation.sineOut),
                Actions.moveBy(0, -h * 0.18f, 0.12f, Interpolation.sineIn),
                Actions.run(() -> fish.setScaleX(-fish.getScaleX())),
                Actions.delay(0.25f + slot * 0.07f))));
        netFish.addActor(fish);
        inNet.add(fish);
    }

    /** The net is at the bowl: every fish in it jumps into the bowl and swims there. */
    private void delivered(List<Integer> fishNumbers) {
        if (fishNumbers.isEmpty()) {
            return;
        }
        right();
        progress(round.rescued(), round.total());
        int k = 0;
        for (Image fish : new ArrayList<>(inNet)) {
            Vector2 from = fish.localToActorCoordinates(play, new Vector2(0, 0));
            fish.clearActions();
            fish.remove();
            fish.setRotation(0);
            fish.setScaleX(1f);
            swimmers.addActor(fish);
            fish.setPosition(from.x, from.y);
            float wantW = bowl.getWidth() * 0.26f;
            float scale = wantW / fish.getWidth();
            Vector2 land = bowlSpot(k);
            fish.addAction(Actions.sequence(
                    Actions.delay(k * 0.15f),
                    Actions.parallel(
                            Actions.moveTo(land.x, land.y, 0.55f, Interpolation.pow2Out),
                            Actions.sizeTo(fish.getWidth() * scale, fish.getHeight() * scale, 0.55f)),
                    new SwimInBowl(k)));
            k++;
        }
        inNet.clear();
        if (!round.done()) {
            // More fish to rescue: the net stays in the child's hand and goes on.
            return;
        }
        // The last fish is home: the net shrinks away for good.
        held = false;
        pushing = false;
        netAway = true;
        net.addAction(Actions.sequence(
                Actions.delay(0.35f),
                Actions.parallel(Actions.scaleTo(0f, 0f, 0.4f, Interpolation.pow2In), Actions.fadeOut(0.4f)),
                Actions.run(this::finish)));
    }

    private Vector2 bowlSpot(int k) {
        float x = bowl.getX() + bowl.getWidth() * (BOWL_WATER_LEFT + 0.12f + (k % 3) * 0.14f);
        float y = bowl.getY() + bowl.getHeight() * (BOWL_WATER_BOTTOM + 0.05f + (k % 2) * 0.12f);
        return new Vector2(x, y);
    }

    /** Swims a fish slowly from side to side inside the bowl's water, turning at the glass. */
    private final class SwimInBowl extends Action {

        private float direction;
        private float time;

        SwimInBowl(int k) {
            direction = k % 2 == 0 ? 1f : -1f;
            time = k * 1.3f;
        }

        @Override
        public boolean act(float delta) {
            Actor fish = getActor();
            time += delta;
            float left = bowl.getX() + bowl.getWidth() * BOWL_WATER_LEFT;
            float right = bowl.getX() + bowl.getWidth() * BOWL_WATER_RIGHT - fish.getWidth();
            float x = fish.getX() + direction * 22f * delta;
            if (x > right) {
                x = right;
                direction = -1f;
            } else if (x < left) {
                x = left;
                direction = 1f;
            }
            float bottom = bowl.getY() + bowl.getHeight() * BOWL_WATER_BOTTOM;
            float top = bowl.getY() + bowl.getHeight() * BOWL_WATER_TOP - fish.getHeight();
            float y = MathUtils.clamp(fish.getY() + MathUtils.sin(time * 1.8f) * 6f * delta, bottom, Math.max(bottom, top));
            fish.setPosition(x, y);
            fish.setOrigin(Align.center);
            fish.setScaleX(direction);
            return false;
        }
    }

    // ------------------------------------------------------------ net

    private void placeNet() {
        net.setPosition(point.x - net.getWidth() * NET_POINT_X, point.y - net.getHeight() * NET_POINT_Y);
    }

    private boolean hitsWall(float x, float y) {
        float r = cell * NET_RADIUS;
        for (Rectangle box : walls) {
            float nx = MathUtils.clamp(x, box.x, box.x + box.width);
            float ny = MathUtils.clamp(y, box.y, box.y + box.height);
            float dx = x - nx;
            float dy = y - ny;
            if (dx * dx + dy * dy < r * r) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void update(float delta) {
        super.update(delta);
        if (round == null || net == null || round.done()) {
            return;
        }
        bumpPause = Math.max(0f, bumpPause - delta);
        if (!held || netAway) {
            return;
        }
        // Move toward the finger in small steps; a wall stops the move, the net slides along it.
        float step = cell * NET_RADIUS * 0.4f;
        for (int i = 0; i < 40 && point.dst2(target) > 0.25f; i++) {
            float dx = target.x - point.x;
            float dy = target.y - point.y;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len > step) {
                dx = dx / len * step;
                dy = dy / len * step;
            }
            float nx = Math.min(point.x + dx, mazeRight + cell * 0.2f);
            float ny = point.y + dy;
            if (!hitsWall(nx, ny)) {
                point.set(nx, ny);
            } else if (!hitsWall(nx, point.y)) {
                point.x = nx;
            } else if (!hitsWall(point.x, ny)) {
                point.y = ny;
            } else {
                break;
            }
        }
        placeNet();
        float behind = point.dst(target);
        if (behind > cell * PUSH_SHARE) {
            if (!pushing && bumpPause <= 0f) {
                mistake();
                bumpPause = BUMP_PAUSE;
            }
            pushing = true;
        } else if (behind < cell * PUSH_RESET_SHARE) {
            pushing = false;
        }
        RescueMap map = round.map();
        for (int f = 0; f < map.fish().size(); f++) {
            if (round.place(f) == RescueRound.Place.WAITING && point.dst(center(map.fish().get(f))) < cell * 0.5f) {
                round.catchFish(f);
                caught(f);
            }
        }
        if (point.x > mazeRight - cell * 0.15f) {
            delivered(round.deliver());
        }
    }

    /** Holding the net: the finger must start on (or near) the net; then the net follows it. */
    private final class NetDrag extends InputListener {

        @Override
        public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if (pointer != 0 || round == null || round.done() || netAway) {
                return false;
            }
            Vector2 at = event.getListenerActor().localToActorCoordinates(play, new Vector2(x, y));
            Vector2 picture = new Vector2(net.getX() + net.getWidth() * 0.5f, net.getY() + net.getHeight() * 0.5f);
            if (at.dst(point) > cell * 0.9f && at.dst(picture) > net.getWidth() * 0.55f) {
                return false;
            }
            hideHand();
            held = true;
            grab.set(point).sub(at);
            target.set(point);
            return true;
        }

        @Override
        public void touchDragged(InputEvent event, float x, float y, int pointer) {
            Vector2 at = event.getListenerActor().localToActorCoordinates(play, new Vector2(x, y));
            target.set(at).add(grab);
        }

        @Override
        public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
            held = false;
            pushing = false;
            target.set(point);
        }
    }
}
