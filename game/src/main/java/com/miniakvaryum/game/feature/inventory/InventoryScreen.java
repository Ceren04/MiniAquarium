package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.domain.feature.inventory.api.MoveResult;
import com.miniakvaryum.domain.feature.inventory.api.PurchaseResult;
import com.miniakvaryum.domain.feature.inventory.api.SetFish;
import com.miniakvaryum.domain.feature.inventory.api.SurpriseChance;
import com.miniakvaryum.domain.feature.inventory.api.SurpriseResult;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.Amount;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.GiftPicture;
import com.miniakvaryum.game.core.ui.PressButton;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalLong;

/**
 * The shop or "Inventory" (plan V11, UC-5); since D-116 each is its own screen, opened from the
 * two doors of {@link InventoryHubScreen}. The shop has a warm background, "Inventory" the usual blue.
 *
 * <pre>
 *  [Back]          Shop / Inventory                  Coins: 120
 *    [ Fish ] [ Accessories ] [ Decorations ] [ Collection (Inventory only) ]
 *    (question bar: "Buy Hat for 40 coins?  Yes  No" / "Who gets the Hat?  Fish 1 ...")
 *    +--------+ +--------+ +--------+ +--------+
 *    | picture| |        | |        | |        |   cards, four per row, scrolling
 *    | name   | |        | |        | |        |
 *    | info   | |        | |        | |        |
 *    | button | |        | |        | |        |
 *    +--------+ +--------+ +--------+ +--------+
 * </pre>
 * The selected tab is a primary button, the others are secondary. A purchase is asked once more
 * before the coins are taken (UC-5, steps 3 and 4); "No" changes nothing (4a).
 */
final class InventoryScreen extends BaseScreen {

    /** Which of the two screens this is. */
    enum Mode { MY_THINGS, SHOP }

    private static final int COLUMNS = 4;
    private static final float PICTURE_SIZE = 96f;
    /** The round "?" on a surprise box card and the pictures in its list of chances (D-145). */
    private static final float SURPRISE_HELP = 40f;
    private static final float CHANCE_PICTURE = 40f;
    private static final float HEADER_ICON = 40f;
    private static final float PRICE_ICON = 26f;
    /** No price line on a card. */
    private static final long NO_PRICE = -1;
    // Bütün balık (kuyruk + gövde + kafa) yatay olarak uzun, bu yüzden kutusu daha geniş.
    private static final float FISH_PICTURE_WIDTH = 170f;
    // Dükkân tezgâhı (D-117): kartlar biraz daha dar, tezgâhın içine dört tane sığsın.
    private static final float SHOP_CARD_WIDTH = 220f;
    /** Room left and right of the text inside a card button. */
    private static final float BUTTON_TEXT_MARGIN = 24f;
    // Sırt çantası (D-118): kartlar çantanın içinde kutucuk gibi durur.
    private static final float BAG_CARD_WIDTH = 230f;
    private static final Color BAG_BOX = Color.valueOf("DDF0FA");
    private static final Color BAG_TAB = Color.valueOf("5DB8E2");
    private static final Color BAG_TAB_DOWN = Color.valueOf("3F9CC8");
    private static final Color BAG_TAB_OVER = Color.valueOf("70C4EA");
    private static final float SHOP_BOX_HEIGHT = 118f;
    private static final Color SHOP_BACKDROP_TINT = new Color(0.32f, 0.48f, 0.58f, 1f);
    private static final Color SHOP_CARD = Color.valueOf("FBF1E2");
    private static final Color SHOP_BOX = Color.valueOf("FFA53A");
    private static final Color SHOP_BOX_EDGE = Color.valueOf("FFF6E6");
    private static final Color WOOD_TAB = Color.valueOf("A86E3C");
    private static final Color WOOD_TAB_DOWN = Color.valueOf("8A5730");
    private static final Color WOOD_TAB_OVER = Color.valueOf("BA7E48");
    private static final Color WOOD_TAB_TEXT = Color.valueOf("FFECD2");
    private static final Color GOLD_TAB = Color.valueOf("F0B43C");
    private static final Color GOLD_TAB_TEXT = Color.valueOf("50280A");
    private static final Color BUY_RED = Color.valueOf("D63C1E");
    private static final Color BUY_RED_DOWN = Color.valueOf("A82A12");
    private static final Color BUY_RED_OVER = Color.valueOf("E8553A");
    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float DIMMED = 0.3f;
    private static final float BADGE_SIZE = 26f;
    /** Background of a set in the collection's top row, and the green of "Fish made!". */
    private static final Color SET_CHIP = new Color(1f, 1f, 1f, 0.75f);
    private static final Color SET_DONE = Color.valueOf("2E8B57");
    /** The picture of a locked trophy on the trophy road, for collection things not given yet. */
    private static final String LOCKED_TROPHY = "trophies/trophy-locked.png";
    /** Background of the shop: a warm sand color, so it never looks like "Inventory" (D-116). */
    private static final Color SHOP_BACKGROUND = Color.valueOf("FFF3E2");
    /** Stands for "one more place" in the confirm question. */
    private static final String CAPACITY = InventoryService.CAPACITY_ID;

    private final UiContext ui;
    private final Sounds sounds = new Sounds();
    /** Shop only: wooden tab, golden selected tab and the red "Buy" button (D-117). */
    private TextButton.TextButtonStyle woodTab;
    private TextButton.TextButtonStyle goldTab;
    private TextButton.TextButtonStyle buyStyle;
    private ScrollPane scroll;
    /** A fish whose card is scrolled into view and shown with a short pulse at the next rebuild, or null. */
    private String highlightFish;
    private final InventoryPictures pictures;
    /** The box pictures of the three shelves, loaded once (D-145). */
    private Texture lockedTrophy;
    /** The present of the surprise boxes (D-147), loaded on first use. */
    private Texture giftBox;
    private Texture giftLid;
    private final InventoryService inventory;
    private final AquariumWorld world;
    private final Wallet wallet;

    private final Amount coins;
    private final Table tabRow = new Table();
    private final Table questionBar = new Table();
    private final Table cards = new Table();

    private final Mode mode;
    /** Width of one card: narrower in the shop stall. */
    private final float cardWidth;
    private ItemCategory tab = ItemCategory.FISH;
    /** The thing waiting for "Yes" in the shop, or null. */
    private String confirming;
    /** The accessory waiting for a fish to be chosen, or null. */
    private String choosingFishFor;
    /** Cards in the list so far; a new row starts after every {@link #COLUMNS} cards. */
    private int cardCount;

    InventoryScreen(UiContext ui, InventoryPictures pictures, Mode mode) {
        super(ui.skin());
        this.ui = ui;
        this.mode = mode;
        this.cardWidth = mode == Mode.SHOP ? SHOP_CARD_WIDTH : BAG_CARD_WIDTH;
        this.pictures = pictures;
        this.inventory = ui.session().get(InventoryService.class);
        this.world = ui.session().get(AquariumWorld.class);
        this.wallet = ui.session().get(Wallet.class);
        sounds.preload("ui/win");

        Table root = newRootTable();
        root.top().pad(UiConfig.GAP * 2);

        Table header = new Table();
        // Geri, iki kapılı giriş ekranına döner.
        header.add(button(InventoryStrings.BACK, UiSkin.SECONDARY, () -> ui.nav().show(InventoryGameFeature.SCREEN)))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).left();
        // Başlık yok: dükkânda tezgâhın "SHOP" tabelası, envanterde sırt çantası ne olduğunu söyler.
        // Tabelasız tezgâh sadece kapıdaki küçük resimde (D-141).
        header.add().expandX();
        // The balance as the coin picture and a number (D-111).
        coins = new Amount(skin, ui.shapes(), Amount.Kind.COIN, () -> String.valueOf(wallet.balance(Currency.COIN)),
                HEADER_ICON);
        // Koyu dükkân arka planında para sayısı beyaz yazılır.
        coins.number().setStyle(skin.get(UiSkin.TITLE_LIGHT, Label.LabelStyle.class));
        header.add(coins).right();
        if (mode == Mode.SHOP) {
            root.add(header).growX().padBottom(UiConfig.GAP).row();
        }

        Table content = new Table();
        content.top();
        if (mode == Mode.SHOP) {
            // Dükkânda soru satırı yok: satın alma sorusu bir pop-up'ta sorulur, kartlara yer kalır.
            content.add(tabRow).padBottom(UiConfig.GAP).row();
        } else {
            // Sırt çantasında sekmeler üstteki kapağın üstünde, soru satırı çantanın içinde (D-118).
            content.add(tabRow).height(BackpackFrame.FLAP_HEIGHT).row();
            content.add().height(BackpackFrame.CONTENT_TOP - BackpackFrame.FLAP_HEIGHT).row();
            content.add(questionBar).height(UiConfig.MIN_TOUCH_SIZE).padTop(UiConfig.GAP / 2f)
                    .padBottom(UiConfig.GAP / 2f).row();
        }

        cards.top().left();
        scroll = new ScrollPane(cards);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        // Fare tekerleği sadece "scroll focus"u olan listeyi kaydırır; libGDX bunu ancak listeye
        // tıklanınca verir. Fare listenin üstüne gelince odağı hemen ver, tıklamak gerekmesin.
        scroll.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                stage.setScrollFocus(scroll);
            }
        });
        if (mode == Mode.SHOP) {
            // Akvaryum, koyulaştırılmış hâliyle arkada; içerik tahta tezgâhın içinde (D-117).
            setBackdrop(pictures.background(), SHOP_BACKDROP_TINT);
            float listWidth = COLUMNS * (cardWidth + UiConfig.GAP) + UiConfig.GAP * 2;
            content.add(scroll).width(listWidth).growY();
            content.pad(ShopStall.CONTENT_TOP, ShopStall.CONTENT_SIDE, ShopStall.CONTENT_BOTTOM,
                    ShopStall.CONTENT_SIDE);
            Stack stall = new Stack(new ShopStall(skin, ui.shapes(), pictures, true), content);
            // Tezgâh kartların genişliği kadar olur, pencere genişlese de yayılmaz; yanlarda akvaryum görünür.
            float stallWidth = listWidth + ShopStall.CONTENT_SIDE * 2 + UiConfig.GAP * 2;
            root.add(stall).width(stallWidth).growY().padTop(UiConfig.GAP * 2.5f);
            woodTab = tabStyle(WOOD_TAB, WOOD_TAB_DOWN, WOOD_TAB_OVER, WOOD_TAB_TEXT);
            goldTab = tabStyle(GOLD_TAB, GOLD_TAB, GOLD_TAB, GOLD_TAB_TEXT);
            buyStyle = tabStyle(BUY_RED, BUY_RED_DOWN, BUY_RED_OVER, Color.WHITE);
        } else {
            float listWidth = COLUMNS * (cardWidth + UiConfig.GAP) + UiConfig.GAP * 2;
            content.add(scroll).width(listWidth).growY();
            content.pad(6f, BackpackFrame.CONTENT_SIDE, BackpackFrame.CONTENT_BOTTOM, BackpackFrame.CONTENT_SIDE);
            // Dükkândaki gibi koyulaştırılmış akvaryum arkada (D-118).
            setBackdrop(pictures.background(), SHOP_BACKDROP_TINT);
            Stack backpack = new Stack(new BackpackFrame(skin, ui.shapes()), content);
            float bagWidth = listWidth + BackpackFrame.CONTENT_SIDE * 2 + UiConfig.GAP;
            // Üstteki sap çantanın üstünden taşar; ona yer bırakılır.
            // Başlık satırı yok: çanta ekranın üstüne kadar uzar, sadece taşan sapa yer kalır.
            // Back ve para, çantanın üst köşelerinin üstünde ayrı bir katmanda durur.
            root.add(backpack).width(bagWidth).growY().padTop(BackpackFrame.HANDLE_ROOM);
            Table overlay = new Table();
            overlay.setFillParent(true);
            overlay.top().pad(UiConfig.GAP * 2);
            overlay.add(header).growX();
            stage.addActor(overlay);
            woodTab = tabStyle(BAG_TAB, BAG_TAB_DOWN, BAG_TAB_OVER, Color.WHITE);
            goldTab = tabStyle(GOLD_TAB, GOLD_TAB, GOLD_TAB, GOLD_TAB_TEXT);
        }
    }

    @Override
    protected void onShow() {
        confirming = null;
        choosingFishFor = null;
        rebuild();
        stage.setScrollFocus(scroll);
    }

    @Override
    protected void update(float delta) {
    }

    @Override
    protected Color background() {
        return mode == Mode.SHOP ? SHOP_BACKGROUND : super.background();
    }

    // ------------------------------------------------------------ layout

    private void rebuild() {
        // Tamamlanmış ama henüz birleştirilmemiş bir set varsa Collection'da "!" çıkar (D-091).
        boolean setReady = !inventory.setsReadyToCombine().isEmpty();

        tabRow.clearChildren();
        addTabButton(tabRow, InventoryStrings.TAB_FISH, tab == ItemCategory.FISH, () -> switchTab(ItemCategory.FISH));
        addTabButton(tabRow, InventoryStrings.TAB_ACCESSORIES, tab == ItemCategory.ACCESSORY,
                () -> switchTab(ItemCategory.ACCESSORY));
        addTabButton(tabRow, InventoryStrings.TAB_DECORATIONS, tab == ItemCategory.DECORATION,
                () -> switchTab(ItemCategory.DECORATION));
        if (mode == Mode.MY_THINGS) {
            addTabButton(tabRow, InventoryStrings.TAB_COLLECTION, tab == ItemCategory.FISH_PART,
                    () -> switchTab(ItemCategory.FISH_PART), setReady);
        }

        rebuildQuestionBar();

        cards.clearChildren();
        cardCount = 0;
        if (choosingFishFor != null) {
            // Aksesuar için balık seçerken liste, balıkların kendisini gösterir.
            fillChooseFish();
        } else if (mode == Mode.SHOP) {
            fillShop();
        } else {
            switch (tab) {
                case FISH -> fillMyFish();
                case ACCESSORY -> fillMyAccessories();
                case DECORATION -> fillMyDecorations();
                case FISH_PART -> fillCollection();
            }
        }
        update(0f);
    }

    private void addTabButton(Table row, String text, boolean selected, Runnable action) {
        addTabButton(row, text, selected, action, false);
    }

    /** A tab button; with {@code badge} a pulsing "!" sits on its top right corner. */
    private void addTabButton(Table row, String text, boolean selected, Runnable action, boolean badge) {
        // Dükkânda tahta, çantada mavi kumaş sekmeler; seçili olan her ikisinde de altın renkli.
        Actor tabButton = styled(text, selected ? goldTab : woodTab, action);
        if (badge) {
            // Düğmenin sağ üst köşesine, biraz dışarı taşan bir "!" rozeti koy.
            Table corner = new Table();
            corner.top().right();
            corner.add(badge()).size(BADGE_SIZE).padTop(-BADGE_SIZE / 3f).padRight(-BADGE_SIZE / 3f);
            corner.setTouchable(Touchable.disabled);
            Stack stack = new Stack(tabButton, corner);
            tabButton = stack;
        }
        row.add(tabButton).minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE)
                .pad(0, UiConfig.GAP / 2, 0, UiConfig.GAP / 2);
    }

    /** The red "!" that says: something new is waiting here. */
    private Actor badge() {
        return new NewBadge(skin, ui.shapes(), BADGE_SIZE);
    }

    private void switchTab(ItemCategory newTab) {
        tab = newTab;
        confirming = null;
        choosingFishFor = null;
        rebuild();
    }

    /** The question of the moment: confirm a purchase, or choose the fish for an accessory. */
    private void rebuildQuestionBar() {
        questionBar.clearChildren();
        if (confirming != null) {
            String name = CAPACITY.equals(confirming) ? InventoryStrings.NEW_PLACE : InventoryStrings.name(confirming);
            long price = priceOf(confirming);
            questionBar.add(new Label(String.format(InventoryStrings.CONFIRM, name, price), skin, UiSkin.HEADING))
                    .padRight(UiConfig.GAP * 2);
            questionBar.add(button(InventoryStrings.YES, UiSkin.REWARD, this::confirmPurchase))
                    .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP);
            questionBar.add(button(InventoryStrings.NO, UiSkin.SECONDARY, () -> {
                confirming = null;
                rebuild();
            })).minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE);
        } else if (choosingFishFor != null) {
            questionBar.add(new Label(String.format(InventoryStrings.CHOOSE_FISH, InventoryStrings.name(choosingFishFor)),
                    skin, UiSkin.HEADING)).padRight(UiConfig.GAP * 2);
            // Balık düğmeleri artık bu satırda değil, aşağıdaki listede kart olarak durur;
            // böylece kaç balık olursa olsun soru yazısı ekrandan taşmaz.
            questionBar.add(button(InventoryStrings.CANCEL, UiSkin.SECONDARY, () -> {
                choosingFishFor = null;
                rebuild();
            })).minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE);
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.FISH) {
            String places = String.format(InventoryStrings.PLACES, inventory.fishIds().size(), inventory.capacity());
            int resting = inventory.restingFishIds().size();
            if (resting > 0) {
                places += "   " + String.format(InventoryStrings.IN_BAG, resting);
            }
            questionBar.add(new Label(places, skin, UiSkin.HEADING));
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.ACCESSORY) {
            // Aksesuar sekmesinin üstünde kısa bir açıklama: ne işe yaradığı.
            questionBar.add(new Label(InventoryStrings.ACCESSORIES_HINT, skin, UiSkin.HEADING));
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.FISH_PART) {
            // Her set bir kapsül: "Rainbow 4 / 4" ve "Complete!" düğmesi ya da "Fish made!".
            // Üçü eşit genişlikte yan yana; liste genişliğini aşmaz, kartlar kaymaz.
            List<String> sets = inventory.partSets();
            float listWidth = COLUMNS * (cardWidth + UiConfig.GAP);
            float chipWidth = (listWidth - UiConfig.GAP * (sets.size() - 1)) / Math.max(1, sets.size());
            for (String set : sets) {
                questionBar.add(setChip(set)).size(chipWidth, UiConfig.MIN_TOUCH_SIZE)
                        .padRight(UiConfig.GAP / 2f).padLeft(UiConfig.GAP / 2f);
            }
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.DECORATION) {
            questionBar.add(new Label(String.format(InventoryStrings.ON_SAND, inventory.placedDecorations().size(),
                    inventory.maxPlaced()), skin, UiSkin.HEADING)).padRight(UiConfig.GAP * 2);
            questionBar.add(button(InventoryStrings.DECORATE, UiSkin.REWARD,
                    () -> ui.nav().show(InventoryGameFeature.DECORATE_SCREEN)))
                    .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
        }
    }

    /** One set of the collection: its name, how many of the four parts are there, and what is next. */
    private Table setChip(String set) {
        Table chip = new Table();
        chip.setBackground(UiSkin.rounded(skin, SET_CHIP, 16));
        chip.pad(0f, UiConfig.GAP, 0f, UiConfig.GAP / 2f);
        Label name = new Label(InventoryStrings.capital(set), new Label.LabelStyle(skin.getFont("strong"), UiTheme.TEXT));
        chip.add(name).left();
        chip.add(new Label(String.format(InventoryStrings.SET_COUNT, inventory.ownedParts(set)), skin, UiSkin.SOFT))
                .padLeft(UiConfig.GAP / 2f);
        chip.add().expandX();
        if (inventory.canCombine(set)) {
            // Set tamam: "Complete!" ile parçalar balığa dönüşür.
            chip.add(button(InventoryStrings.COMBINE, UiSkin.REWARD, () -> combine(set)))
                    .height(UiConfig.MIN_TOUCH_SIZE - UiConfig.GAP / 2f);
        } else if (inventory.isCombined(set)) {
            chip.add(new Label(InventoryStrings.COMBINED, new Label.LabelStyle(skin.getFont("strong"), SET_DONE)))
                    .padRight(UiConfig.GAP / 2f);
        }
        return chip;
    }

    // ------------------------------------------------------------ shop

    private void fillShop() {
        if (tab == ItemCategory.FISH) {
            OptionalLong next = inventory.nextCapacityPrice();
            // A new place is not a fish of its own; the default fish stands for it.
            Table card = fishCard(FishType.DEFAULT, InventoryStrings.NEW_PLACE,
                    next.isPresent() ? String.format(InventoryStrings.PLACES, inventory.fishIds().size(), inventory.capacity())
                            : InventoryStrings.MAX_PLACES, next.isPresent() ? next.getAsLong() : NO_PRICE);
            if (next.isPresent()) {
                addCardButton(card, InventoryStrings.BUY, UiSkin.REWARD, () -> ask(CAPACITY));
            }
            addCard(card);
        }
        // Sürpriz kutu rafın ilk kartı; balıkta "+1 place" kartından hemen sonra gelir (D-145, D-147).
        addSurpriseCard();
        // Kartlar ucuzdan pahalıya dizilir; aynı fiyattakiler katalog sırasını korur (sıralama kararlı).
        List<CatalogItem> forSale = inventory.forSale(tab).stream()
                .sorted(Comparator.comparingLong(CatalogItem::price))
                .toList();
        for (CatalogItem item : forSale) {
            // Aksesuar her balık yeri için bir kez alınabilir (D-123); sınırda "Buy" düğmesi yok.
            boolean accessory = item.category() == ItemCategory.ACCESSORY;
            boolean owned = accessory && inventory.accessoryCount(item.id()) >= inventory.accessoryLimit();
            String info;
            if (owned) {
                info = InventoryStrings.ONE_PER_PLACE;
            } else if (accessory && inventory.accessoryCount(item.id()) > 0) {
                info = String.format(InventoryStrings.YOU_HAVE, inventory.accessoryCount(item.id()));
            } else if (item.category() == ItemCategory.DECORATION) {
                info = String.format(InventoryStrings.YOU_HAVE, inventory.decorationCount(item.id()));
            } else {
                info = "";
            }
            // The price is the coin picture and a number (D-111).
            long price = owned ? NO_PRICE : item.price();
            // Dükkândaki balığın tek bir eşya resmi yok; kartında bütün balık görünür.
            Table card = item.category() == ItemCategory.FISH
                    ? fishCard(item.fishType(), InventoryStrings.name(item.id()), info, price)
                    : card(pictures.item(item.id()), InventoryStrings.name(item.id()), info, false, price);
            if (!owned) {
                addCardButton(card, InventoryStrings.BUY, UiSkin.REWARD, () -> ask(item.id()));
            }
            addCard(card);
        }
    }

    // ------------------------------------------------------------ surprise boxes (D-145)

    /** The surprise box of this shelf: its picture, name, price, "Buy" and a round "?" in the corner. */
    private void addSurpriseCard() {
        // Resim kupa yolundaki kapalı hediye kutusu; ad iki satır: "Surprise" üstte, rafın adı altta.
        Table card = card(gift(), PICTURE_SIZE, surpriseName(tab).replaceFirst(" ", "\n"),
                InventoryStrings.SURPRISE_INFO, InventoryService.surprisePrice(tab));
        addCardButton(card, InventoryStrings.BUY, UiSkin.REWARD, this::askSurprise);
        // Sağ üst köşede sarı "?" : kutudan neyin hangi şansla çıkacağı.
        Texture round = ui.shapes().smoothFileOr("icons/circle.png", () -> ui.shapes().circle(128, Color.WHITE));
        TextureRegionDrawable circle = new TextureRegionDrawable(round);
        Color face = Color.valueOf("F5B820");
        PressButton help = new PressButton("?", skin.getFont(UiSkin.HEADING), Color.WHITE,
                circle.tint(Color.valueOf("C98A12")), circle.tint(face), circle.tint(PressButton.lighter(face)),
                SURPRISE_HELP, SURPRISE_HELP + PressButton.DEPTH, this::showChances);
        Table corner = new Table();
        corner.top().right();
        corner.add(help).size(SURPRISE_HELP, SURPRISE_HELP + PressButton.DEPTH).pad(UiConfig.GAP / 2f);
        Table both = new Table();
        both.stack(card, corner).grow();
        addCard(both);
    }

    /** A new closed present of the trophy road (its open box and its lid, D-147). */
    private GiftPicture gift() {
        // Resimler bir kez yüklenir; her kart ve her açılış kendi kutu-kapak ikilisini alır.
        if (giftBox == null) {
            giftBox = ui.shapes().smoothFileOr("trophies/gift-box-open.png", () -> ui.shapes().rect(64, 64, Color.PINK));
            giftLid = ui.shapes().smoothFileOr("trophies/gift-lid.png", () -> ui.shapes().rect(64, 32, Color.PINK));
        }
        return new GiftPicture(giftBox, giftLid);
    }

    private static String surpriseName(ItemCategory category) {
        return switch (category) {
            case FISH -> InventoryStrings.SURPRISE_FISH;
            case ACCESSORY -> InventoryStrings.SURPRISE_ACCESSORY;
            default -> InventoryStrings.SURPRISE_DECORATION;
        };
    }

    private void askSurprise() {
        ItemCategory shelf = tab;
        ConfirmPopup.show(stage, skin, ui.shapes(), String.format(InventoryStrings.CONFIRM, surpriseName(shelf),
                InventoryService.surprisePrice(shelf)), () -> openSurprise(shelf));
    }

    /** Pays and opens the box; then the child taps it open three times (SurpriseBoxOpening). */
    private void openSurprise(ItemCategory shelf) {
        SurpriseResult result = inventory.openSurpriseBox(shelf);
        if (!result.opened()) {
            showMessage(switch (result.status()) {
                case NOT_ENOUGH_COINS -> String.format(InventoryStrings.MISSING,
                        InventoryService.surprisePrice(shelf) - ui.session().get(Wallet.class).balance(Currency.COIN));
                case AQUARIUM_FULL -> InventoryStrings.FULL;
                case ACCESSORY_LIMIT -> InventoryStrings.NO_ACCESSORY_LEFT;
                default -> InventoryStrings.NOT_FOR_SALE;
            }, MESSAGE_SECONDS);
            rebuild();
            return;
        }
        String itemId = result.itemId();
        String name = InventoryStrings.name(itemId);
        Table reveal = shelf == ItemCategory.FISH
                ? fishCard(inventory.item(itemId).orElseThrow().fishType(), name,
                        inventory.restingFishIds().contains(result.fishId()) ? InventoryStrings.NOW_IN_BAG
                                : InventoryStrings.NOW_SWIMMING)
                : card(pictures.item(itemId), name, "", false);
        rebuild();   // coin ve kartlar arkada hemen güncellenir
        SurpriseBoxOpening.show(stage, skin, ui.shapes(), gift(), reveal,
                String.format(InventoryStrings.YOU_GOT, name), () -> sounds.play("ui/pop"), () -> {
                    sounds.play("ui/win");
                    rebuild();
                });
    }

    /** The list of what can come out, with each chance, most likely first. */
    private void showChances() {
        Table rows = new Table();
        for (SurpriseChance chance : inventory.surpriseChances(tab)) {
            Actor picture;
            if (tab == ItemCategory.FISH) {
                picture = new FishPicture(ui.shapes(), inventory.item(chance.itemId()).orElseThrow().fishType(),
                        CHANCE_PICTURE * 1.5f, CHANCE_PICTURE);
            } else {
                Image image = new Image(pictures.item(chance.itemId()));
                image.setScaling(Scaling.fit);
                picture = image;
            }
            rows.add(picture).size(CHANCE_PICTURE * 1.5f, CHANCE_PICTURE).padRight(UiConfig.GAP);
            rows.add(new Label(InventoryStrings.name(chance.itemId()), skin)).expandX().left();
            rows.add(new Label(String.format(InventoryStrings.CHANCE, percent(chance.percent())), skin, UiSkin.HEADING))
                    .right().padRight(UiConfig.GAP).row();
        }
        ChancesPopup.show(stage, skin, ui.shapes(), String.format(InventoryStrings.CHANCES_TITLE, surpriseName(tab)),
                rows);
    }

    /** "9.2" for small chances, "12" from 10 on: easy to read and still exact enough. */
    private static String percent(double value) {
        return value < 10 ? String.format(java.util.Locale.ROOT, "%.1f", value)
                : String.valueOf(Math.round(value));
    }

    private void ask(String itemId) {
        choosingFishFor = null;
        if (mode == Mode.SHOP) {
            // "Buy Hat for 40 coins?" ekranın ortasında sorulur (UC-5, adım 3-4); "No" hiçbir şeyi değiştirmez.
            String name = CAPACITY.equals(itemId) ? InventoryStrings.NEW_PLACE : InventoryStrings.name(itemId);
            ConfirmPopup.show(stage, skin, ui.shapes(), String.format(InventoryStrings.CONFIRM, name, priceOf(itemId)),
                    () -> {
                        confirming = itemId;
                        confirmPurchase();
                    });
            return;
        }
        confirming = itemId;
        rebuild();
    }

    private void confirmPurchase() {
        String itemId = confirming;
        confirming = null;
        // Yer yoksa balık yine alınır ve çantaya gider (D-148); mesaj nereye gittiğini söyler.
        boolean fish = inventory.item(itemId).map(i -> i.category() == ItemCategory.FISH).orElse(false);
        boolean toBag = fish && inventory.aquariumFull();
        PurchaseResult result = CAPACITY.equals(itemId) ? inventory.buyCapacity() : inventory.buy(itemId);
        String name = CAPACITY.equals(itemId) ? InventoryStrings.NEW_PLACE : InventoryStrings.name(itemId);
        showMessage(switch (result.status()) {
            case BOUGHT -> String.format(!fish ? InventoryStrings.BOUGHT
                    : toBag ? InventoryStrings.FISH_TO_BAG : InventoryStrings.FISH_ADDED, name);
            case NOT_ENOUGH_COINS -> String.format(InventoryStrings.MISSING, result.missingCoins());
            case AQUARIUM_FULL -> InventoryStrings.FULL;
            case ALREADY_OWNED -> InventoryStrings.ALREADY_OWNED;
            case ACCESSORY_LIMIT -> InventoryStrings.ACCESSORY_LIMIT;
            case CAPACITY_AT_MAXIMUM -> InventoryStrings.MAX_PLACES;
            case NOT_FOR_SALE -> InventoryStrings.NOT_FOR_SALE;
        }, MESSAGE_SECONDS);
        rebuild();
    }

    private long priceOf(String itemId) {
        if (CAPACITY.equals(itemId)) {
            return inventory.nextCapacityPrice().orElse(0);
        }
        return inventory.item(itemId).map(CatalogItem::price).orElse(0L);
    }

    // ------------------------------------------------------------ my things

    /** Every fish, swimming or resting, in a fixed order so "Fish 2" stays "Fish 2" (D-090). */
    /**
     * The fish to choose for an accessory, as cards with the whole fish (the question bar only
     * asks "Who gets the Bow?"). Every fish, swimming or resting (D-090), except the one that
     * already wears it; the list scrolls, so any number of fish fits.
     */
    private void fillChooseFish() {
        List<String> fish = inventory.allFishIds();
        List<String> wearers = inventory.wearersOf(choosingFishFor);
        for (int i = 0; i < fish.size(); i++) {
            String fishId = fish.get(i);
            if (wearers.contains(fishId)) {
                continue;   // it already wears it
            }
            String accessory = inventory.accessoryOf(fishId).orElse(null);
            Table card = bowlCard(inventory.fishTypeOf(fishId), accessory, fishName(i),
                    accessory == null ? InventoryStrings.NO_ACCESSORY : InventoryStrings.name(accessory));
            addCardButton(card, InventoryStrings.CHOOSE, UiSkin.REWARD, () -> chooseFish(fishId, accessory));
            addCard(card);
        }
    }

    /**
     * Puts the accessory on the chosen fish. If the fish already wears another one, a popup asks
     * first; "Yes" swaps them (the old one goes back into the inventory), "No" changes nothing.
     */
    private void chooseFish(String fishId, String wornNow) {
        String accessory = choosingFishFor;
        Runnable wear = () -> {
            inventory.wear(accessory, fishId);
            choosingFishFor = null;
            rebuild();
        };
        if (wornNow == null) {
            wear.run();
        } else {
            ConfirmPopup.show(stage, skin, ui.shapes(), String.format(InventoryStrings.SWAP_ACCESSORY,
                    InventoryStrings.name(wornNow), InventoryStrings.name(accessory)), wear);
        }
    }

    private void fillMyFish() {
        List<String> fish = inventory.allFishIds();
        List<String> resting = inventory.restingFishIds();
        for (int i = 0; i < fish.size(); i++) {
            String fishId = fish.get(i);
            boolean inBag = resting.contains(fishId);
            String accessory = inventory.accessoryOf(fishId).orElse(null);
            String look = inventory.lookOf(fishId).orElse(null);
            String info = (look == null ? "" : setFishName(look) + " - ")
                    + (inBag ? InventoryStrings.RESTING : InventoryStrings.SWIMMING) + " - "
                    + (accessory == null ? InventoryStrings.NO_ACCESSORY : InventoryStrings.name(accessory));
            // A set fish (D-091) is a fish of its set's kind (D-104), so every card draws the fish's own kind.
            Table card = bowlCard(inventory.fishTypeOf(fishId), accessory, fishName(i), info);
            if (fishId.equals(highlightFish)) {
                highlightFish = null;
                showNewFish(card);
            }
            if (inBag) {
                addCardButton(card, InventoryStrings.INTO_AQUARIUM, UiSkin.REWARD, () -> {
                    if (inventory.putInAquarium(fishId) == MoveResult.AQUARIUM_FULL) {
                        showMessage(InventoryStrings.FULL_FOR_RESTING, MESSAGE_SECONDS);
                    }
                    rebuild();
                });
            } else {
                addCardButton(card, InventoryStrings.INTO_BAG, null, () -> {
                    if (inventory.putInBag(fishId) == MoveResult.LAST_FISH) {
                        showMessage(InventoryStrings.LAST_FISH, MESSAGE_SECONDS);
                    }
                    rebuild();
                });
            }
            if (accessory != null) {
                // Düğme neyi çıkaracağını söyler: "Take off Bow".
                addCardButton(card, String.format(InventoryStrings.TAKE_OFF, InventoryStrings.name(accessory)),
                        UiSkin.SECONDARY, () -> {
                    inventory.takeOff(fishId);
                    rebuild();
                });
            }
            addCard(card);
        }
    }

    private void fillMyAccessories() {
        List<String> owned = inventory.owned(ItemCategory.ACCESSORY);
        if (owned.isEmpty()) {
            showNothingYet();
            return;
        }
        for (String accessory : owned) {
            List<String> wearers = inventory.wearersOf(accessory);
            int copies = inventory.accessoryCount(accessory);
            // Tek kopya: "Worn by Fish 2" / "Not worn"; birden fazla: "You have 3 (2 worn)" (D-123).
            String wearer = wearers.size() == 1 ? wearers.get(0) : null;
            String info;
            if (copies > 1) {
                info = String.format(InventoryStrings.ACCESSORY_COUNT, copies, wearers.size());
            } else {
                info = wearer == null ? InventoryStrings.NOT_WORN
                        : String.format(InventoryStrings.WORN_BY, fishName(inventory.allFishIds().indexOf(wearer)));
            }
            Table card = card(pictures.item(accessory), InventoryStrings.name(accessory), info, false);
            addCardButton(card, InventoryStrings.PUT_ON, null, () -> {
                choosingFishFor = accessory;
                confirming = null;
                rebuild();
            });
            if (wearer != null) {
                addCardButton(card, String.format(InventoryStrings.TAKE_OFF, InventoryStrings.name(accessory)),
                        UiSkin.SECONDARY, () -> {
                    inventory.takeOff(wearer);
                    rebuild();
                });
            }
            addCard(card);
        }
    }

    /** Owned decorations with their numbers; "Decorate" (in the question bar) puts them on the sand. */
    private void fillMyDecorations() {
        List<String> owned = inventory.owned(ItemCategory.DECORATION);
        if (owned.isEmpty()) {
            showNothingYet();
            return;
        }
        for (String decoration : owned) {
            int count = inventory.decorationCount(decoration);
            int onSand = count - inventory.inBag(decoration);
            addCard(card(pictures.item(decoration), InventoryStrings.name(decoration),
                    String.format(InventoryStrings.DECORATION_COUNT, count, onSand), false));
        }
    }

    /** Things only the trophy road gives: owned ones in color, the others dimmed. */
    private void fillCollection() {
        // Setlerin durumu kartların üstünde değil, çantanın soru satırında (rebuildQuestionBar).
        for (CatalogItem item : inventory.catalog()) {
            if (item.forSale()) {
                continue;
            }
            boolean owned = inventory.owns(item.id());
            if (owned) {
                addCard(card(pictures.item(item.id()), InventoryStrings.name(item.id()), InventoryStrings.OWNED, false));
            } else {
                // Henüz gelmemiş ödül sır kalır: kupa yolundaki kilitli kupa ve "???" (D-125).
                addCard(card(lockedTrophy(), InventoryStrings.SECRET, InventoryStrings.TROPHY_ONLY, false));
            }
        }
    }

    /** The locked trophy of the trophy road; loaded the first time the collection is shown. */
    private Texture lockedTrophy() {
        if (lockedTrophy == null) {
            lockedTrophy = ui.shapes().smoothFileOr(LOCKED_TROPHY, () -> ui.shapes().circle(64, Color.GRAY));
        }
        return lockedTrophy;
    }

    private void showNothingYet() {
        cards.add(new Label(InventoryStrings.NOTHING_YET, skin, UiSkin.SOFT)).pad(UiConfig.GAP * 2);
    }

    // ------------------------------------------------------------ cards

    private Table card(Texture picture, String name, String info, boolean dimmed) {
        return card(picture, name, info, dimmed, NO_PRICE);
    }

    private Table card(Texture picture, String name, String info, boolean dimmed, long price) {
        Image image = new Image(picture);
        image.setScaling(Scaling.fit);
        if (dimmed) {
            image.setColor(1f, 1f, 1f, DIMMED);
        }
        return card(image, PICTURE_SIZE, name, info, price);
    }

    /** A card with a whole fish of this kind (tail, body, fin, head) instead of a single picture. */
    private Table fishCard(FishType type, String name, String info) {
        return fishCard(type, name, info, NO_PRICE);
    }

    /**
     * A fish of the inventory in its own little fishbowl (D-118), wearing its accessory, so the
     * child sees the hat also while the fish rests in the bag.
     */
    private Table bowlCard(FishType type, String accessory, String name, String info) {
        float bowlWidth = PICTURE_SIZE * FishBowlPicture.ASPECT;
        return card(new FishBowlPicture(ui.shapes(), pictures, type, accessory, bowlWidth, PICTURE_SIZE), bowlWidth,
                name, info, NO_PRICE);
    }

    private Table fishCard(FishType type, String name, String info, long price) {
        return card(new FishPicture(ui.shapes(), type, FISH_PICTURE_WIDTH, PICTURE_SIZE), FISH_PICTURE_WIDTH, name, info,
                price);
    }

    /** @param price shown as the coin picture and a number, or {@link #NO_PRICE} */
    private Table card(Actor picture, float pictureWidth, String name, String info, long price) {
        Table card = new Table();
        card.top().pad(UiConfig.GAP);
        // Kutucuklu kart: krem kart, resim bir kutunun içinde; dükkânda turuncu ve parlayan,
        // çantada açık mavi (D-117, D-118).
        card.setBackground(UiSkin.rounded(skin, SHOP_CARD, 16));
        card.pad(UiConfig.GAP / 2f);
        Table box = new Table();
        box.setBackground(UiSkin.rounded(skin, SHOP_BOX_EDGE, 12));
        Table inner = new Table();
        inner.setBackground(UiSkin.rounded(skin, mode == Mode.SHOP ? SHOP_BOX : BAG_BOX, 10));
        Table holder = new Table();
        holder.add(picture).size(pictureWidth, PICTURE_SIZE);
        if (mode == Mode.SHOP) {
            Image glow = new Image(pictures.glow());
            glow.setScaling(Scaling.fit);
            inner.add(new Stack(glow, holder)).grow();
        } else {
            inner.add(holder).grow();
        }
        box.add(inner).grow().pad(3f);
        card.add(box).size(cardWidth - UiConfig.GAP, SHOP_BOX_HEIGHT).padBottom(UiConfig.GAP / 2).row();
        Label title = new Label(name, skin, UiSkin.HEADING);
        title.setAlignment(Align.center);
        card.add(title).width(cardWidth - UiConfig.GAP * 2).row();
        if (price != NO_PRICE) {
            card.add(Amount.of(skin, ui.shapes(), Amount.Kind.COIN, price, PRICE_ICON)).padTop(UiConfig.GAP / 4).row();
        }
        if (info.isEmpty()) {
            return card;
        }
        Label line = new Label(info, skin, UiSkin.SOFT);
        line.setAlignment(Align.center);
        line.setWrap(true);
        card.add(line).width(cardWidth - UiConfig.GAP * 2).padBottom(UiConfig.GAP / 2).row();
        return card;
    }

    private void addCardButton(Table card, String text, String style, Runnable action) {
        // Dükkânda "Buy" kırmızı tezgâh düğmesidir.
        TextButton button = mode == Mode.SHOP && InventoryStrings.BUY.equals(text) ? styled(text.toUpperCase(), buyStyle, action)
                : style == null ? button(text, action) : button(text, style, action);
        // Uzun yazılar ("Into the aquarium", "Take off Top hat") düğmeden taşmasın diye küçültülür.
        float room = cardWidth - UiConfig.GAP * 2 - BUTTON_TEXT_MARGIN;
        float wide = button.getLabel().getPrefWidth();
        if (wide > room) {
            // Dikkat: yazı tiplerinin kendi ölçeği var (UiFonts) ve Label.setFontScale onu
            // çarpmaz, yerine geçer. Bu yüzden yeni ölçek, yazı tipinin ölçeğinden hesaplanır.
            float fontScale = button.getLabel().getStyle().font.getData().scaleX;
            button.getLabel().setFontScale(fontScale * room / wide);
        }
        card.add(button)
                .width(cardWidth - UiConfig.GAP * 2).height(UiConfig.MIN_TOUCH_SIZE).padTop(UiConfig.GAP / 2).row();
    }

    // ------------------------------------------------------------ part sets (D-091)

    /** Puts the set together, then shows the big unlock moment; afterwards Inventory, Fish is open. */
    private void combine(String set) {
        SetFish made = inventory.combine(set);
        sounds.play("ui/win");
        String name = InventoryStrings.capital(set);
        stage.addActor(new SetFishReveal(skin, ui.shapes(), ui.decorationRandom(), pictures,
                inventory.fishTypeOf(made.fishId()),
                String.format(InventoryStrings.UNLOCKED, name),
                made.inBag() ? InventoryStrings.NOW_IN_BAG : InventoryStrings.NOW_SWIMMING,
                () -> {
                    highlightFish = made.fishId();
                    switchTab(ItemCategory.FISH);
                }));
        rebuild();
    }

    /**
     * The list shows one row of cards at a time, so a new fish in a lower row would be out of
     * sight: scroll down to its card and let it pulse twice.
     */
    private void showNewFish(Table card) {
        stage.addAction(Actions.run(() -> {
            scroll.layout();
            scroll.scrollTo(card.getX(), card.getY(), card.getWidth(), card.getHeight(), true, true);
            if (!UiMotion.reduced()) {
                card.setTransform(true);
                card.setOrigin(Align.center);
                card.addAction(Actions.sequence(
                        Actions.scaleTo(1.08f, 1.08f, 0.25f, Interpolation.sine),
                        Actions.scaleTo(1f, 1f, 0.25f, Interpolation.sine),
                        Actions.scaleTo(1.08f, 1.08f, 0.25f, Interpolation.sine),
                        Actions.scaleTo(1f, 1f, 0.25f, Interpolation.sine)));
            }
        }));
    }

    private static String setFishName(String set) {
        return String.format(InventoryStrings.SET_FISH, InventoryStrings.capital(set));
    }

    @Override
    public void dispose() {
        sounds.dispose();
        super.dispose();
    }

    /** A text button with its own style (the shop's wooden tabs and red "Buy", D-117). */
    private TextButton styled(String text, TextButton.TextButtonStyle style, Runnable action) {
        TextButton button = new TextButton(text, style);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                guarded(action);
            }
        });
        return button;
    }

    /** A rounded button style in the given colors, with the text font of the normal buttons. */
    private TextButton.TextButtonStyle tabStyle(Color up, Color down, Color over, Color text) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle(skin.get(TextButton.TextButtonStyle.class));
        style.up = UiSkin.rounded(skin, up);
        style.down = UiSkin.rounded(skin, down);
        style.over = UiSkin.rounded(skin, over);
        style.checked = null;
        style.fontColor = text;
        style.downFontColor = text;
        style.overFontColor = text;
        return style;
    }

    private void addCard(Table card) {
        if (cardCount > 0 && cardCount % COLUMNS == 0) {
            cards.row();
        }
        cards.add(card).width(cardWidth).fillY().pad(UiConfig.GAP / 2).top();
        cardCount++;
    }

    /**
     * The name the child gave the fish (D-140), or "Fish 2" by its place in the fixed order. The
     * fish is found by its id, so the name stays right even if the two lists differ.
     */
    private String fishName(int index) {
        List<String> ids = inventory.allFishIds();
        String fishId = index >= 0 && index < ids.size() ? ids.get(index) : null;
        String given = world.allFish().stream()
                .filter(fish -> fish.id().equals(fishId))
                .map(FishEntity::name)
                .filter(name -> name != null)
                .findFirst().orElse(null);
        return given != null ? given : String.format(InventoryStrings.FISH_NAME, index + 1);
    }
}
