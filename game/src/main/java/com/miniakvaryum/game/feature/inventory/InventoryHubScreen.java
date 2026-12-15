package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.Amount;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * The way in from the treasure chest (D-116): two big doors, "Shop" and "Inventory", each
 * opening its own screen.
 *
 * <pre>
 *  [Back]              My aquarium                 Coins: 120
 *
 *        +~~~~~~~~~~~~~~~~~+        +-----------------+
 *        | /=== SHOP ===\ |        |              (!)|
 *        |     (coins)     |        |   (backpack)    |
 *        |      Shop       |        |    Inventory    |
 *        | Buy fish, ...   |        | Your fish, ...  |
 *        +-----------------+        +-----------------+
 * </pre>
 * The shop door shows a small copy of the shop's market stall (D-117). A pulsing "!" sits on "Inventory"
 * while a part set waits to be put together.
 */
final class InventoryHubScreen extends BaseScreen {

    private static final float DOOR_WIDTH = 400f;
    private static final float DOOR_HEIGHT = 420f;
    private static final float DOOR_PICTURE = 170f;
    private static final float AWNING_HEIGHT = 56f;
    /** The little stall on the shop door: built at {@link #MINI_SPACE} wide, then made {@link #MINI_WIDTH} wide. */
    private static final float MINI_WIDTH = 360f;
    private static final float MINI_SPACE = 1000f;
    private static final float MINI_MARGIN = 60f;
    private static final float MINI_SIGN_ROOM = 70f;
    private static final float MINI_GAP = 22f;
    private static final float MINI_ROOF_GAP = 40f;
    /** Height of the big title, given to the little stall on the shop door instead. */
    private static final float MINI_TITLE_ROOM = 54f;
    private static final int MINI_COLUMNS = 4;
    private static final int MINI_ROWS = 2;
    private static final Color MINI_CARD = Color.valueOf("FBF1E2");
    private static final Color MINI_BOX = Color.valueOf("FFA53A");
    private static final Color MINI_BUY = Color.valueOf("D63C1E");
    private static final float HEADER_ICON = 40f;
    private static final float BADGE_SIZE = 40f;
    private static final float PRESSED_SCALE = 0.96f;
    private static final float HOVER_SCALE = 1.03f;

    private final UiContext ui;
    private final InventoryPictures pictures;
    private final InventoryService inventory;
    private final Table doors = new Table();

    InventoryHubScreen(UiContext ui, InventoryPictures pictures) {
        super(ui.skin());
        this.ui = ui;
        this.pictures = pictures;
        this.inventory = ui.session().get(InventoryService.class);
        Wallet wallet = ui.session().get(Wallet.class);

        Table root = newRootTable();
        root.top().pad(UiConfig.GAP * 2);

        Table header = new Table();
        header.add(button(InventoryStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).left();
        header.add(new Label(InventoryStrings.TITLE, skin, UiSkin.TITLE)).expandX();
        Amount coins = new Amount(skin, ui.shapes(), Amount.Kind.COIN,
                () -> String.valueOf(wallet.balance(Currency.COIN)), HEADER_ICON);
        coins.number().setStyle(skin.get(UiSkin.HEADING, Label.LabelStyle.class));
        header.add(coins).right();
        root.add(header).growX().row();

        root.add(doors).expand();
    }

    @Override
    protected void onShow() {
        // "!" her açılışta yeniden hesaplanır; set birleştirilince kaybolur.
        doors.clearChildren();
        doors.add(door(InventoryStrings.SHOP, InventoryStrings.SHOP_HINT, pictures.coins(), true, false,
                InventoryGameFeature.SHOP_SCREEN)).size(DOOR_WIDTH, DOOR_HEIGHT).padRight(UiConfig.GAP * 6);
        doors.add(door(InventoryStrings.MY_THINGS, InventoryStrings.MY_THINGS_HINT, pictures.backpack(), false,
                !inventory.setsReadyToCombine().isEmpty(), InventoryGameFeature.MY_THINGS_SCREEN))
                .size(DOOR_WIDTH, DOOR_HEIGHT);
    }

    /** One big door: a white card that opens {@code screen} when touched anywhere. */
    private Actor door(String title, String hint, Texture picture, boolean awning, boolean badge, String screen) {
        Table card = new Table();
        card.setBackground(UiSkin.card(skin));
        card.top();
        float pictureHeight = AWNING_HEIGHT + UiConfig.GAP + DOOR_PICTURE;
        if (awning) {
            // Tezgâhın "SHOP" tabelası yeterli: büyük başlık yazılmaz, yeri tezgâha kalır.
            pictureHeight += MINI_TITLE_ROOM;
            // Dükkân kapısında, içeride girilen tezgâhın küçük bir kopyası durur (D-117).
            card.add(miniStall(pictureHeight)).size(MINI_WIDTH, pictureHeight).padBottom(UiConfig.GAP).row();
        } else {
            // Resim, üstteki boşluğu da kullanarak büyük durur.
            Image image = new Image(picture);
            image.setScaling(Scaling.fit);
            card.add(image).size(pictureHeight).padTop(UiConfig.GAP).padBottom(UiConfig.GAP / 2f).row();
        }
        if (!awning) {
            card.add(new Label(title, skin, UiSkin.TITLE)).padBottom(UiConfig.GAP / 2).row();
        }
        Label line = new Label(hint, skin, UiSkin.SOFT);
        line.setAlignment(Align.center);
        line.setWrap(true);
        card.add(line).width(DOOR_WIDTH - UiConfig.GAP * 4);

        // Kartın tamamı tek bir düğme gibi davranır: üstüne gelince büyür, basınca küçülür.
        Group door = new Group();
        door.setSize(DOOR_WIDTH, DOOR_HEIGHT);
        door.setOrigin(Align.center);
        door.setTransform(true);
        card.setSize(DOOR_WIDTH, DOOR_HEIGHT);
        door.addActor(card);
        if (badge) {
            NewBadge mark = new NewBadge(skin, ui.shapes(), BADGE_SIZE);
            mark.setPosition(DOOR_WIDTH - BADGE_SIZE * 0.7f, DOOR_HEIGHT - BADGE_SIZE * 0.7f);
            door.addActor(mark);
        }
        door.setTouchable(Touchable.enabled);
        card.setTouchable(Touchable.disabled);
        door.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                guarded(() -> ui.nav().show(screen));
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                scale(door, isPressed() ? PRESSED_SCALE : HOVER_SCALE);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                scale(door, 1f);
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                scale(door, PRESSED_SCALE);
                return super.touchDown(event, x, y, pointer, button);
            }
        });
        return door;
    }

    private static void scale(Actor actor, float to) {
        actor.clearActions();
        if (UiMotion.reduced()) {
            actor.setScale(to);
        } else {
            actor.addAction(Actions.scaleTo(to, to, 0.12f, Interpolation.sine));
        }
    }

    /**
     * The shop stall of the shop screen ({@link ShopStall}), made small, with empty cards like the
     * shop's on its back wall: the door shows the shop the child is about to enter.
     */
    private Actor miniStall(float height) {
        float scale = MINI_WIDTH / MINI_SPACE;
        // Tezgâh büyük boyutta kurulur, sonra bütünüyle küçültülür; tabelası da üstte taşar.
        float stallHeight = height / scale - MINI_SIGN_ROOM;
        Group inside = new Group();
        ShopStall stall = new ShopStall(skin, ui.shapes(), pictures);
        stall.setBounds(MINI_MARGIN, 0f, MINI_SPACE - MINI_MARGIN * 2, stallHeight);
        inside.addActor(stall);
        // Tezgâhın içinde, dükkândaki kartlar gibi ama içi boş kutucuklar: 4 sütun, 2 sıra.
        float left = MINI_MARGIN + ShopStall.CONTENT_SIDE;
        float right = MINI_SPACE - MINI_MARGIN - ShopStall.CONTENT_SIDE;
        float bottom = ShopStall.CONTENT_BOTTOM + MINI_GAP;
        // Üst sıra çatıya değmesin diye çatının altında biraz boşluk bırakılır.
        float top = stallHeight - ShopStall.CONTENT_TOP - MINI_ROOF_GAP;
        float cellWidth = (right - left - MINI_GAP * (MINI_COLUMNS - 1)) / MINI_COLUMNS;
        float cellHeight = (top - bottom - MINI_GAP * (MINI_ROWS - 1)) / MINI_ROWS;
        for (int row = 0; row < MINI_ROWS; row++) {
            for (int column = 0; column < MINI_COLUMNS; column++) {
                float x = left + column * (cellWidth + MINI_GAP);
                float y = top - (row + 1) * cellHeight - row * MINI_GAP;
                Image card = new Image(UiSkin.rounded(skin, MINI_CARD, 18));
                card.setBounds(x, y, cellWidth, cellHeight);
                inside.addActor(card);
                // Kartın üst kısmında boş turuncu resim kutusu, altında boş kırmızı "Buy" şeridi.
                float pad = cellWidth * 0.08f;
                Image box = new Image(UiSkin.rounded(skin, MINI_BOX, 14));
                box.setBounds(x + pad, y + cellHeight * 0.36f, cellWidth - pad * 2, cellHeight * 0.64f - pad);
                inside.addActor(box);
                Image buy = new Image(UiSkin.rounded(skin, MINI_BUY, 10));
                buy.setBounds(x + cellWidth * 0.2f, y + pad, cellWidth * 0.6f, cellHeight * 0.16f);
                inside.addActor(buy);
            }
        }
        inside.setScale(scale);
        inside.setTouchable(Touchable.disabled);
        Group holder = new Group();
        holder.setSize(MINI_WIDTH, height);
        holder.addActor(inside);
        return holder;
    }
}
