package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.domain.feature.inventory.api.PurchaseResult;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import java.util.List;
import java.util.OptionalLong;

/**
 * Shop and inventory in one screen (plan V11, UC-5).
 *
 * <pre>
 *  [Back]          My aquarium                       Coins: 120
 *              [ My things ]  [ Shop ]
 *    [ Fish ] [ Accessories ] [ Decorations ] [ Collection ]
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

    private enum Mode { MY_THINGS, SHOP }

    private static final int COLUMNS = 4;
    private static final float CARD_WIDTH = 250f;
    private static final float PICTURE_SIZE = 96f;
    private static final float LIST_WIDTH = 1100f;
    private static final float LIST_HEIGHT = 360f;
    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float DIMMED = 0.3f;
    private static final List<String> SETS = List.of("rainbow", "gold", "crystal");
    /** Stands for "one more place" in the confirm question. */
    private static final String CAPACITY = InventoryService.CAPACITY_ID;

    private final UiContext ui;
    private final InventoryPictures pictures;
    private final InventoryService inventory;
    private final Wallet wallet;

    private final Label coins;
    private final Table modeRow = new Table();
    private final Table tabRow = new Table();
    private final Table questionBar = new Table();
    private final Table cards = new Table();

    private Mode mode = Mode.MY_THINGS;
    private ItemCategory tab = ItemCategory.FISH;
    /** The thing waiting for "Yes" in the shop, or null. */
    private String confirming;
    /** The accessory waiting for a fish to be chosen, or null. */
    private String choosingFishFor;
    /** Cards in the list so far; a new row starts after every {@link #COLUMNS} cards. */
    private int cardCount;

    InventoryScreen(UiContext ui, InventoryPictures pictures) {
        super(ui.skin());
        this.ui = ui;
        this.pictures = pictures;
        this.inventory = ui.session().get(InventoryService.class);
        this.wallet = ui.session().get(Wallet.class);

        Table root = newRootTable();
        root.top().pad(UiConfig.GAP * 2);

        Table header = new Table();
        header.add(button(InventoryStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).left();
        header.add(new Label(InventoryStrings.TITLE, skin, UiSkin.TITLE)).expandX();
        coins = new Label("", skin, UiSkin.HEADING);
        header.add(coins).right();
        root.add(header).growX().padBottom(UiConfig.GAP).row();

        root.add(modeRow).padBottom(UiConfig.GAP).row();
        root.add(tabRow).padBottom(UiConfig.GAP).row();
        root.add(questionBar).height(UiConfig.MIN_TOUCH_SIZE).padBottom(UiConfig.GAP).row();

        cards.top().left();
        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        root.add(scroll).size(LIST_WIDTH, LIST_HEIGHT);
    }

    @Override
    protected void onShow() {
        confirming = null;
        choosingFishFor = null;
        rebuild();
    }

    @Override
    protected void update(float delta) {
        coins.setText(String.format(InventoryStrings.COINS, wallet.balance(Currency.COIN)));
    }

    // ------------------------------------------------------------ layout

    private void rebuild() {
        modeRow.clearChildren();
        addTabButton(modeRow, InventoryStrings.MY_THINGS, mode == Mode.MY_THINGS, () -> switchMode(Mode.MY_THINGS));
        addTabButton(modeRow, InventoryStrings.SHOP, mode == Mode.SHOP, () -> switchMode(Mode.SHOP));

        tabRow.clearChildren();
        addTabButton(tabRow, InventoryStrings.TAB_FISH, tab == ItemCategory.FISH, () -> switchTab(ItemCategory.FISH));
        addTabButton(tabRow, InventoryStrings.TAB_ACCESSORIES, tab == ItemCategory.ACCESSORY,
                () -> switchTab(ItemCategory.ACCESSORY));
        addTabButton(tabRow, InventoryStrings.TAB_DECORATIONS, tab == ItemCategory.DECORATION,
                () -> switchTab(ItemCategory.DECORATION));
        if (mode == Mode.MY_THINGS) {
            addTabButton(tabRow, InventoryStrings.TAB_COLLECTION, tab == ItemCategory.FISH_PART,
                    () -> switchTab(ItemCategory.FISH_PART));
        }

        rebuildQuestionBar();

        cards.clearChildren();
        cardCount = 0;
        if (mode == Mode.SHOP) {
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
        row.add(selected ? button(text, action) : button(text, UiSkin.SECONDARY, action))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE).pad(0, UiConfig.GAP / 2, 0, UiConfig.GAP / 2);
    }

    private void switchMode(Mode newMode) {
        mode = newMode;
        if (mode == Mode.SHOP && tab == ItemCategory.FISH_PART) {
            tab = ItemCategory.FISH;
        }
        confirming = null;
        choosingFishFor = null;
        rebuild();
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
            List<String> fish = inventory.fishIds();
            String wearer = inventory.wearerOf(choosingFishFor).orElse(null);
            for (int i = 0; i < fish.size(); i++) {
                String fishId = fish.get(i);
                if (fishId.equals(wearer)) {
                    continue;   // it already wears it
                }
                questionBar.add(button(fishName(i), () -> {
                    inventory.wear(choosingFishFor, fishId);
                    choosingFishFor = null;
                    rebuild();
                })).minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP / 2);
            }
            questionBar.add(button(InventoryStrings.CANCEL, UiSkin.SECONDARY, () -> {
                choosingFishFor = null;
                rebuild();
            })).minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE);
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.FISH) {
            questionBar.add(new Label(String.format(InventoryStrings.PLACES, inventory.fishIds().size(),
                    inventory.capacity()), skin, UiSkin.HEADING));
        } else if (mode == Mode.MY_THINGS && tab == ItemCategory.DECORATION) {
            questionBar.add(new Label(String.format(InventoryStrings.ON_SAND, inventory.placedDecorations().size(),
                    inventory.maxPlaced()), skin, UiSkin.HEADING)).padRight(UiConfig.GAP * 2);
            questionBar.add(button(InventoryStrings.DECORATE, UiSkin.REWARD,
                    () -> ui.nav().show(InventoryGameFeature.DECORATE_SCREEN)))
                    .minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
        }
    }

    // ------------------------------------------------------------ shop

    private void fillShop() {
        if (tab == ItemCategory.FISH) {
            OptionalLong next = inventory.nextCapacityPrice();
            Table card = card(pictures.fish(), InventoryStrings.NEW_PLACE,
                    next.isPresent() ? String.format(InventoryStrings.PLACES, inventory.fishIds().size(), inventory.capacity())
                            : InventoryStrings.MAX_PLACES, false);
            if (next.isPresent()) {
                addCardButton(card, InventoryStrings.BUY + " (" + String.format(InventoryStrings.PRICE, next.getAsLong()) + ")",
                        UiSkin.REWARD, () -> ask(CAPACITY));
            }
            addCard(card);
        }
        List<CatalogItem> forSale = inventory.forSale(tab);
        for (CatalogItem item : forSale) {
            // Only accessories exist once; fish and decorations can be bought again.
            boolean owned = item.category() == ItemCategory.ACCESSORY && inventory.owns(item.id());
            String info;
            if (owned) {
                info = InventoryStrings.OWNED;
            } else if (item.category() == ItemCategory.DECORATION) {
                info = String.format(InventoryStrings.PRICE_AND_COUNT, item.price(), inventory.decorationCount(item.id()));
            } else {
                info = String.format(InventoryStrings.PRICE, item.price());
            }
            Table card = card(pictures.item(item.id()), InventoryStrings.name(item.id()), info, false);
            if (!owned) {
                addCardButton(card, InventoryStrings.BUY, UiSkin.REWARD, () -> ask(item.id()));
            }
            addCard(card);
        }
    }

    private void ask(String itemId) {
        confirming = itemId;
        choosingFishFor = null;
        rebuild();
    }

    private void confirmPurchase() {
        String itemId = confirming;
        confirming = null;
        PurchaseResult result = CAPACITY.equals(itemId) ? inventory.buyCapacity() : inventory.buy(itemId);
        String name = CAPACITY.equals(itemId) ? InventoryStrings.NEW_PLACE : InventoryStrings.name(itemId);
        showMessage(switch (result.status()) {
            case BOUGHT -> String.format(InventoryStrings.BOUGHT, name);
            case NOT_ENOUGH_COINS -> String.format(InventoryStrings.MISSING, result.missingCoins());
            case AQUARIUM_FULL -> InventoryStrings.FULL;
            case ALREADY_OWNED -> InventoryStrings.ALREADY_OWNED;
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

    private void fillMyFish() {
        List<String> fish = inventory.fishIds();
        for (int i = 0; i < fish.size(); i++) {
            String fishId = fish.get(i);
            String accessory = inventory.accessoryOf(fishId).orElse(null);
            Table card = card(pictures.fish(), fishName(i),
                    accessory == null ? InventoryStrings.NO_ACCESSORY : InventoryStrings.name(accessory), false);
            if (accessory != null) {
                addCardButton(card, InventoryStrings.TAKE_OFF, UiSkin.SECONDARY, () -> {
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
            String wearer = inventory.wearerOf(accessory).orElse(null);
            String info = wearer == null ? InventoryStrings.NOT_WORN
                    : String.format(InventoryStrings.WORN_BY, fishName(inventory.fishIds().indexOf(wearer)));
            Table card = card(pictures.item(accessory), InventoryStrings.name(accessory), info, false);
            addCardButton(card, InventoryStrings.PUT_ON, null, () -> {
                choosingFishFor = accessory;
                confirming = null;
                rebuild();
            });
            if (wearer != null) {
                addCardButton(card, InventoryStrings.TAKE_OFF, UiSkin.SECONDARY, () -> {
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
        Table progress = new Table();
        for (String set : SETS) {
            progress.add(new Label(String.format(InventoryStrings.SET_PROGRESS, InventoryStrings.capital(set),
                    inventory.ownedCount("part." + set + ".")), skin, UiSkin.SOFT)).padRight(UiConfig.GAP * 3);
        }
        cards.add(progress).colspan(COLUMNS).left().padBottom(UiConfig.GAP).row();
        for (CatalogItem item : inventory.catalog()) {
            if (item.forSale()) {
                continue;
            }
            boolean owned = inventory.owns(item.id());
            addCard(card(pictures.item(item.id()), InventoryStrings.name(item.id()),
                    owned ? InventoryStrings.OWNED : InventoryStrings.TROPHY_ONLY, !owned));
        }
    }

    private void showNothingYet() {
        cards.add(new Label(InventoryStrings.NOTHING_YET, skin, UiSkin.SOFT)).pad(UiConfig.GAP * 2);
    }

    // ------------------------------------------------------------ cards

    private Table card(Texture picture, String name, String info, boolean dimmed) {
        Table card = new Table();
        card.setBackground(UiSkin.card(skin));
        card.top().pad(UiConfig.GAP);
        Image image = new Image(picture);
        image.setScaling(Scaling.fit);
        if (dimmed) {
            image.setColor(1f, 1f, 1f, DIMMED);
        }
        card.add(image).size(PICTURE_SIZE).padBottom(UiConfig.GAP / 2).row();
        Label title = new Label(name, skin, UiSkin.HEADING);
        title.setAlignment(Align.center);
        card.add(title).width(CARD_WIDTH - UiConfig.GAP * 2).row();
        Label line = new Label(info, skin, UiSkin.SOFT);
        line.setAlignment(Align.center);
        line.setWrap(true);
        card.add(line).width(CARD_WIDTH - UiConfig.GAP * 2).padBottom(UiConfig.GAP / 2).row();
        return card;
    }

    private void addCardButton(Table card, String text, String style, Runnable action) {
        card.add(style == null ? button(text, action) : button(text, style, action))
                .width(CARD_WIDTH - UiConfig.GAP * 2).height(UiConfig.MIN_TOUCH_SIZE).padTop(UiConfig.GAP / 2).row();
    }

    private void addCard(Table card) {
        if (cardCount > 0 && cardCount % COLUMNS == 0) {
            cards.row();
        }
        cards.add(card).width(CARD_WIDTH).fillY().pad(UiConfig.GAP / 2).top();
        cardCount++;
    }

    private static String fishName(int index) {
        return String.format(InventoryStrings.FISH_NAME, index + 1);
    }
}
