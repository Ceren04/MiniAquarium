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
 *        +-----------------+        +-----------------+
 *        |  /=== SHOP ===\ |        |    Inventory (!)|
 *        |  |[] [] [] []|  |        |                 |
 *        |  |[] [] [] []|  |        |   (backpack)    |
 *        +-----------------+        +-----------------+
 *          see-through red            see-through blue
 * </pre>
 * The shop door shows a small copy of the shop's market stall (D-117). A pulsing "!" sits on "Inventory"
 * while a part set waits to be put together.
 */
final class InventoryHubScreen extends BaseScreen {

    // Açıklamalar kalkınca kapılar küçüldü (D-119).
    private static final float DOOR_WIDTH = 330f;
    private static final float DOOR_HEIGHT = 330f;
    /** The little stall on the shop door is built {@link #MINI_SPACE} wide, then made small. */
    private static final float MINI_SPACE = 1000f;
    private static final float MINI_MARGIN = 60f;
    // Tabelasız küçük tezgâhın üstünde sadece kütük uçlarına biraz yer kalır.
    private static final float MINI_SIGN_ROOM = 12f;
    private static final float MINI_GAP = 22f;
    private static final float MINI_ROOF_GAP = 40f;
    private static final int MINI_COLUMNS = 4;
    private static final int MINI_ROWS = 2;
    /** Width : height of the little stall on the shop door: wide, like a market stall. */
    private static final float MINI_ASPECT = 1.49f;
    private static final Color MINI_CARD = Color.valueOf("FBF1E2");
    private static final Color MINI_BOX = Color.valueOf("FFA53A");
    private static final Color MINI_BUY = Color.valueOf("D63C1E");
    private static final float HEADER_ICON = 40f;
    private static final float BADGE_SIZE = 40f;
    private static final float PRESSED_SCALE = 0.96f;
    private static final int DOOR_RADIUS = 28;
    /** The red of the shop roof and the blue of the backpack, see-through (D-119). */
    private static final Color SHOP_DOOR = new Color(0.70f, 0.20f, 0.16f, 0.70f);
    private static final Color INVENTORY_DOOR = new Color(0.17f, 0.55f, 0.78f, 0.70f);
    private static final float HOVER_SCALE = 1.03f;

    private final UiContext ui;
    private final InventoryPictures pictures;
    private final InventoryService inventory;
    private final Table doors = new Table();
    private HubSea sea;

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
        header.add(new Label(InventoryStrings.HUB_TITLE, skin, UiSkin.TITLE)).expandX();
        Amount coins = new Amount(skin, ui.shapes(), Amount.Kind.COIN,
                () -> String.valueOf(wallet.balance(Currency.COIN)), HEADER_ICON);
        coins.number().setStyle(skin.get(UiSkin.HEADING, Label.LabelStyle.class));
        header.add(coins).right();
        root.add(header).growX().row();

        root.add(doors).expand();

        // Kapıların arkasında yüzen balıklar ve yükselen kabarcıklar (D-119).
        sea = new HubSea(ui.shapes(), ui.decorationRandom());
        stage.getRoot().addActorAt(0, sea);
        sea.setSize(stage.getWidth(), stage.getHeight());
    }

    @Override
    protected void onResize(float width, float height) {
        if (sea != null) {
            sea.setSize(width, height);
        }
    }

    @Override
    protected void onShow() {
        // Arkada Smart Fish oyunlarının denizine benzeyen bir sahne (D-119).
        setBackdrop(pictures.hubBackground(), Color.WHITE);
        // "!" her açılışta yeniden hesaplanır; set birleştirilince kaybolur.
        doors.clearChildren();
        doors.add(door(InventoryStrings.SHOP, pictures.coins(), true, false,
                InventoryGameFeature.SHOP_SCREEN)).size(DOOR_WIDTH, DOOR_HEIGHT).padRight(UiConfig.GAP * 6);
        doors.add(door(InventoryStrings.MY_THINGS, pictures.backpack(), false,
                !inventory.setsReadyToCombine().isEmpty(), InventoryGameFeature.MY_THINGS_SCREEN))
                .size(DOOR_WIDTH, DOOR_HEIGHT);
    }

    /** One big door: a white card that opens {@code screen} when touched anywhere. */
    private Actor door(String title, Texture picture, boolean awning, boolean badge, String screen) {
        Table card = new Table();
        // Beyaz kart yerine yarı saydam renkli bir düğme: dükkân çatının kırmızısı, envanter
        // çantanın mavisi; arkadaki deniz görünür ama düğme olduğu belli olur (D-119).
        card.setBackground(UiSkin.rounded(skin, awning ? SHOP_DOOR : INVENTORY_DOOR, DOOR_RADIUS));
        card.center();
        // İki kapı aynı düzende: başlık en üstte, altında aynı büyüklükte bir resim; açıklama yok.
        card.add(new Label(title, skin, UiSkin.TITLE_LIGHT)).row();
        if (awning) {
            // Dükkân kapısında, içeride girilen tezgâhın küçük, geniş bir kopyası (D-117), tabelasız.
            float stallWidth = DOOR_WIDTH - UiConfig.GAP;
            float stallHeight = stallWidth / MINI_ASPECT;
            card.add(miniStall(stallWidth, stallHeight)).size(stallWidth, stallHeight).padTop(UiConfig.GAP / 2f);
        } else {
            // Çanta, dükkândaki tezgâhla aynı yükseklikte ve aynı boşlukla durur: başlıklar ve
            // resimler iki kapıda aynı hizada olur.
            float stallHeight = (DOOR_WIDTH - UiConfig.GAP) / MINI_ASPECT;
            Image image = new Image(picture);
            image.setScaling(Scaling.fit);
            card.add(image).size(DOOR_WIDTH - UiConfig.GAP, stallHeight).padTop(UiConfig.GAP / 2f);
        }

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
    private Actor miniStall(float width, float height) {
        float scale = width / MINI_SPACE;
        // Tezgâh büyük boyutta kurulur, sonra bütünüyle küçültülür; tabelası da üstte taşar.
        float stallHeight = height / scale - MINI_SIGN_ROOM;
        Group inside = new Group();
        ShopStall stall = new ShopStall(skin, ui.shapes(), pictures, false);
        stall.setBounds(MINI_MARGIN, 0f, MINI_SPACE - MINI_MARGIN * 2, stallHeight);
        inside.addActor(stall);
        // Tezgâhın içinde, dükkândaki kartlar gibi ama içi boş kutucuklar: 4 sütun, 2 sıra.
        float left = MINI_MARGIN + ShopStall.CONTENT_SIDE;
        float right = MINI_SPACE - MINI_MARGIN - ShopStall.CONTENT_SIDE;
        float bottom = ShopStall.CONTENT_BOTTOM + MINI_GAP;
        // Üst sıra çatıya değmesin diye çatının altında biraz boşluk bırakılır.
        float top = stallHeight - ShopStall.CONTENT_TOP - MINI_ROOF_GAP;
        // Kutucuklar tezgâhın içini doldurur: 4 sütun, 2 sıra.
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
        holder.setSize(width, height);
        holder.addActor(inside);
        return holder;
    }
}
