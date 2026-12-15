package com.miniakvaryum.game.feature.profile;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.core.account.Account;
import com.miniakvaryum.domain.core.account.AccountService;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.games.api.GamesService;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.profile.api.ProfileService;
import com.miniakvaryum.domain.feature.stats.api.Stats;
import com.miniakvaryum.domain.feature.stats.api.StatsService;
import com.miniakvaryum.domain.feature.trophies.api.TrophyService;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.account.AccountScreens;
import com.miniakvaryum.game.core.ui.Backdrops;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.List;
import java.util.Optional;

/**
 * The profile: picture, name and @username (on the birthday with a frame around the picture and
 * "Happy birthday!"), the favorite fish swimming in its box with the other fish below to pick
 * from, "My stats" (the trophy tile opens the trophy road), and the buttons "Edit profile" and
 * "Sign out". It is a child area: no PIN.
 */
final class ProfileScreen extends BaseScreen {

    /** Screen id. */
    static final String ID = "profile";

    /** Screen id of the trophy road (feature "trophies"); UI features open each other's screens by id. */
    private static final String TROPHY_ROAD = "trophies";
    /** Screen id of the games (feature "games"); screens are opened by id. */
    private static final String GAMES = "games";
    private static final float PICTURE = 150f;
    // The tank picture is 4.34 times as wide as high.
    private static final float FISH_BOX_WIDTH = 640f;
    private static final float FISH_BOX_HEIGHT = 148f;
    private static final float FISH_SCALE = 0.7f;
    /** The choice strip: at most 10 fish in a row, two rows shown, the rest scrolls (D-111). */
    private static final int FISH_PER_ROW = 10;
    private static final int ROWS_SHOWN = 2;
    private static final float SMALL_FISH = 54f;
    private static final float SMALL_FISH_HEIGHT = 40f;
    private static final float SMALL_GAP = 6f;
    private static final float SCROLL_BAR = 10f;
    private static final float TILE_WIDTH = 136f;
    private static final float TILE_HEIGHT = 128f;
    /** Room for the shell on the top edge of the stat tile picture. */
    private static final float TILE_TOP = 18f;
    private static final String STAT_TILE = "profile/stat-tile.png";
    private static final float BUTTON_WIDTH = 220f;
    /** The water of the little aquarium: the same color as the big one. */
    /** Absolute font scale of small texts (the normal text is 1.6). */

    private final UiContext ui;
    private final ProfileService profile;
    private final StatsService stats;
    private final FishTank.Pictures tankPictures;
    /** The glass tile with a shell behind each number (D-132), or null: the white tile of before. */
    private final Texture statTile;
    private final AquariumWorld world;
    private final TrophyService trophies;
    private final GamesService games;
    private final Table content = new Table();
    /** The birthday frame, or null when the image file is missing. Owned by {@code ui.shapes()}. */
    private final Texture birthdayFrame;

    ProfileScreen(UiContext ui) {
        super(ui.skin());
        this.ui = ui;
        this.profile = ui.session().get(ProfileService.class);
        this.stats = ui.session().get(StatsService.class);
        this.world = ui.session().get(AquariumWorld.class);
        this.trophies = ui.session().get(TrophyService.class);
        this.games = ui.session().get(GamesService.class);
        this.birthdayFrame = ui.shapes().fileOr(BirthdayFrame.FILE, () -> null);
        this.tankPictures = new FishTank.Pictures(ui.shapes());
        this.statTile = ui.shapes().smoothFileOr(STAT_TILE, () -> null);
        // The calm sea of the account screens behind the profile (D-131); plain color if missing.
        Texture sea = ui.shapes().smoothFileOr(Backdrops.CALM_SEA, () -> null);
        if (sea != null) {
            setBackdrop(sea, Color.WHITE);
        }
        Table root = newRootTable();
        root.add(content).grow();
    }

    @Override
    protected void onShow() {
        rebuild();
    }

    private void rebuild() {
        content.clearChildren();
        content.top();
        content.add(person()).top().left().expandX();
        content.add(favoriteFish()).top().right().row();
        content.add(statsTiles()).colspan(2).padTop(UiConfig.GAP * 2).row();
        Table buttons = new Table();
        buttons.add(button(ProfileStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain)).size(BUTTON_WIDTH * 0.8f, UiConfig.MIN_TOUCH_SIZE);
        buttons.add().expandX();
        buttons.add(button(ProfileStrings.EDIT_PROFILE, () -> ui.nav().show(AccountScreens.EDIT_PROFILE)))
                .size(BUTTON_WIDTH, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP);
        buttons.add(button(ProfileStrings.SIGN_OUT, UiSkin.SECONDARY, () -> ui.nav().show(AccountScreens.SIGN_OUT)))
                .size(BUTTON_WIDTH * 0.8f, UiConfig.MIN_TOUCH_SIZE);
        content.add(buttons).colspan(2).growX().expandY().bottom();
    }

    /** Picture (tap: change it), birthday greeting, name and @username. */
    private Table person() {
        Account account = ui.account();
        Table person = new Table();
        boolean birthday = AccountService.isBirthday(account.birthday(), ui.accounts().today());
        Actor picture = ui.pictures().of(account, ui.saveFolder(), PICTURE);
        Actor pictureBox = birthday && birthdayFrame != null
                ? new BirthdayFrame(picture, PICTURE, birthdayFrame)
                : picture;
        pictureBox.setTouchable(Touchable.enabled);
        pictureBox.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ui.nav().show(AccountScreens.PICTURE);
            }
        });
        if (pictureBox instanceof BirthdayFrame) {
            person.add(pictureBox).padRight(UiConfig.GAP);
        } else {
            person.add(pictureBox).size(PICTURE).padRight(UiConfig.GAP * 2);
        }

        Table names = new Table();
        if (birthday) {
            Label greeting = new Label(String.format(ProfileStrings.HAPPY_BIRTHDAY, account.firstName()), skin,
                    UiSkin.HEADING);
            greeting.setColor(UiTheme.WARNING);
            names.add(greeting).left().row();
        }
        Label name = new Label(account.firstName() + " " + account.lastName(), skin, UiSkin.TITLE);
        names.add(name).left().row();
        Label username = new Label("@" + account.username(), skin, UiSkin.SOFT);
        names.add(username).left();
        person.add(names).left();
        return person;
    }

    /** The favorite fish swimming in a small aquarium, and the other fish to pick from. */
    private Table favoriteFish() {
        // No white card any more (D-132): the heading and the glass tank sit on the sea.
        Table box = new Table();
        box.add(new Label(ProfileStrings.MY_FAVORITE_FISH, skin, UiSkin.HEADING)).left().padBottom(UiConfig.GAP / 2f).row();
        Optional<FishData> favorite = profile.favorite();
        FishPortrait swimmer = favorite.map(f -> new FishPortrait(ui.shapes(), f.fishType(), accessoryOf(f),
                FISH_BOX_WIDTH, FISH_BOX_HEIGHT, FISH_SCALE, true)).orElse(null);
        box.add(new FishTank(tankPictures, ui.shapes(), FISH_BOX_WIDTH, FISH_BOX_HEIGHT, swimmer))
                .size(FISH_BOX_WIDTH, FISH_BOX_HEIGHT).row();
        List<FishData> all = world.allFish().stream().map(FishEntity::toData).toList();
        Label line = new Label(favorite.map(f -> String.format(ProfileStrings.FISH_LINE, nameOf(f, all),
                        profile.levelOf(f)))
                .orElse(ProfileStrings.NO_FISH), skin);
        box.add(line).left().padTop(4).row();

        if (all.size() > 1) {
            Table strip = new Table();
            strip.top().left();
            int n = 0;
            for (FishData fish : all) {
                boolean chosen = favorite.isPresent() && favorite.get().id().equals(fish.id());
                Stack cell = new Stack();
                cell.add(new Image(UiSkin.rounded(skin, chosen ? UiTheme.REWARD : UiTheme.SURFACE)));
                cell.add(new FishPortrait(ui.shapes(), fish.fishType(), accessoryOf(fish), SMALL_FISH,
                        SMALL_FISH_HEIGHT, 0.32f, false));
                cell.setTouchable(Touchable.enabled);
                cell.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        profile.choose(fish.id());
                        rebuild();
                    }
                });
                strip.add(cell).size(SMALL_FISH, SMALL_FISH_HEIGHT).padRight(SMALL_GAP).padBottom(SMALL_GAP);
                if (++n % FISH_PER_ROW == 0) {
                    strip.row();
                }
            }
            Label hint = new Label(ProfileStrings.TAP_TO_CHOOSE, skin, UiSkin.SOFT);
            hint.setFontScale(UiSkin.bodyScale(skin, UiTheme.TEXT_SMALL));
            box.add(hint).left().padTop(6).row();
            int rows = (all.size() + FISH_PER_ROW - 1) / FISH_PER_ROW;
            if (rows <= ROWS_SHOWN) {
                box.add(strip).left();
            } else {
                // More than two rows: they scroll up and down, with the finger, the mouse wheel or
                // the bar on the right.
                ScrollPane scroll = new ScrollPane(strip, scrollStyle());
                scroll.setScrollingDisabled(true, false);
                scroll.setFadeScrollBars(false);
                scroll.setScrollbarsOnTop(false);
                scroll.setOverscroll(false, false);
                box.add(scroll).left().width(FISH_PER_ROW * (SMALL_FISH + SMALL_GAP) + SCROLL_BAR + SMALL_GAP)
                        .height(ROWS_SHOWN * (SMALL_FISH_HEIGHT + SMALL_GAP));
                scrollOnHover(scroll);
            }
        }
        return box;
    }

    /** The accessory a fish wears, or null (also when the inventory feature is not installed). */
    private String accessoryOf(FishData fish) {
        return ui.session().find(InventoryService.class).flatMap(inv -> inv.accessoryOf(fish.id())).orElse(null);
    }

    /** A thin rounded bar on the right of the fish strip. */
    private ScrollPane.ScrollPaneStyle scrollStyle() {
        ScrollPane.ScrollPaneStyle style = new ScrollPane.ScrollPaneStyle();
        NinePatchDrawable track = (NinePatchDrawable) UiSkin.rounded(skin, UiTheme.SURFACE, 4);
        track.setMinWidth(SCROLL_BAR);
        NinePatchDrawable knob = (NinePatchDrawable) UiSkin.rounded(skin, UiTheme.PRIMARY, 4);
        knob.setMinWidth(SCROLL_BAR);
        knob.setMinHeight(SMALL_FISH_HEIGHT);
        style.vScroll = track;
        style.vScrollKnob = knob;
        return style;
    }

    /** The mouse wheel scrolls the strip when the pointer is over it. */
    private void scrollOnHover(ScrollPane scroll) {
        scroll.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                stage.setScrollFocus(scroll);
            }
        });
    }

    /** The fish's name, or "Fish 1", "Fish 2" ... until fish can be named (V10). */
    private static String nameOf(FishData fish, List<FishData> all) {
        if (fish.name() != null && !fish.name().isBlank()) {
            return fish.name();
        }
        return String.format(ProfileStrings.FISH_NUMBER, all.indexOf(fish) + 1);
    }

    /** "My stats": one tile per number. */
    private Table statsTiles() {
        Stats now = stats.snapshot();
        Table tiles = new Table();
        tiles.add(new Label(ProfileStrings.MY_STATS, skin, UiSkin.HEADING)).colspan(8).left().padBottom(6).row();
        tile(tiles, now.tasksDone(), ProfileStrings.TASKS_DONE);
        tile(tiles, now.foodGiven(), ProfileStrings.FOOD_GIVEN);
        tile(tiles, now.coinsEarned(), ProfileStrings.COINS_EARNED);
        tile(tiles, now.cleanings(), ProfileStrings.CLEANINGS);
        tile(tiles, now.fishCount(), ProfileStrings.FISH);
        tile(tiles, now.daysPlayed(), ProfileStrings.DAYS_PLAYED);
        Table trophyTile = tile(tiles, String.format(ProfileStrings.TROPHY_COUNT, trophies.claimedCount(),
                trophies.milestones().size()), ProfileStrings.TROPHIES);
        trophyTile.setTouchable(Touchable.enabled);
        trophyTile.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ui.nav().show(TROPHY_ROAD);
            }
        });
        Table gamesTile = tile(tiles, games.totalStars(), ProfileStrings.GAME_STARS);
        gamesTile.setTouchable(Touchable.enabled);
        gamesTile.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ui.nav().show(GAMES);
            }
        });
        return tiles;
    }

    private Table tile(Table tiles, long value, String label) {
        return tile(tiles, String.valueOf(value), label);
    }

    private Table tile(Table tiles, String value, String label) {
        Table tile = new Table();
        if (statTile == null) {
            tile.setBackground(UiSkin.rounded(skin, UiTheme.CARD, UiTheme.RADIUS_CARD));
        } else {
            TextureRegionDrawable glass = new TextureRegionDrawable(statTile);
            glass.setMinWidth(0);
            glass.setMinHeight(0);
            tile.setBackground(glass);
            tile.padTop(TILE_TOP);
        }
        Label number = SharpFont.label(skin, value, UiTheme.TEXT_TITLE * 0.85f, UiTheme.PRIMARY_DARK);
        tile.add(number).row();
        Label text = new Label(label, skin, UiSkin.SOFT);
        text.setFontScale(UiSkin.bodyScale(skin, UiTheme.TEXT_SMALL));
        text.setAlignment(Align.center);
        text.setWrap(true);
        tile.add(text).width(TILE_WIDTH - UiConfig.GAP * 2.5f);
        tiles.add(tile).size(TILE_WIDTH, TILE_HEIGHT).pad(UiConfig.GAP / 2f);
        return tile;
    }
}
