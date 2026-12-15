package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.domain.feature.inventory.api.PlacedDecoration;
import com.miniakvaryum.domain.feature.inventory.api.SandArea;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.drag.DragDrop;
import java.util.List;

/**
 * Decorating the aquarium by drag and drop (plan V11, D-089).
 *
 * <pre>
 *  [Done]        Drag your decorations onto the sand!
 *        +-------------------------------------------+
 *        | <  [rock x2] [plant x1] [shell x1] ...  > |   drag from here onto the sand
 *        +-------------------------------------------+
 *
 *                       (water)
 *  ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
 *     [rock]        [plant]              [castle]          sand: drag to move,
 *  ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~     drag back to the bag to take out
 * </pre>
 * The screen uses the fixed 1280 x 720 view, so its coordinates are the world coordinates of the
 * aquarium and a decoration stands here exactly where it stands in the aquarium. Where it stands
 * is the middle of its bottom edge; a decoration let go above the sand slides down onto it.
 *
 * <p>The bag shows only decorations that are still in it (none "x 0") and at most as many as fit
 * on the screen; the arrows and the mouse wheel move through the rest (D-116). It is no scroll
 * pane, because a scroll pane would take the drags that are meant for the decorations.
 */
final class DecorateScreen extends BaseScreen {

    private static final float BAG_ITEM_SIZE = 88f;
    private static final float BAG_TOP_MARGIN = 92f;
    /** Room for the pictures and, below them, the whole "x 1". */
    private static final float BAG_HEIGHT = 150f;
    /** How strongly the bag bar shows while the mouse or a dragged decoration is over it. */
    private static final float BAR_ALPHA = 0.55f;
    /** How far above the sand a decoration may be let go and still count as "on the sand". */
    private static final float SAND_TARGET_EXTRA = 260f;
    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float EMPTY_ALPHA = 0.3f;
    private static final Color SAND_HINT = new Color(1f, 1f, 1f, 0.12f);
    private static final float BAG_SIDE_MARGIN = 40f;
    private static final float ARROW_WIDTH = 64f;

    private final InventoryPictures pictures;
    private final InventoryService inventory;
    private final SandArea sand;

    /** Decorations on the sand, rebuilt after every change. */
    private final Group scene = new Group();
    /** The bag at the top, rebuilt after every change. */
    private final Group bag = new Group();
    /** Index of the first decoration shown in the bag; the arrows move it. */
    private int bagStart;

    DecorateScreen(UiContext ui, InventoryPictures pictures) {
        super(ui.skin(), false);
        this.pictures = pictures;
        this.inventory = ui.session().get(InventoryService.class);
        this.sand = inventory.sand();

        Image background = new Image(pictures.background());
        background.setBounds(0, 0, UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        background.setTouchable(Touchable.disabled);
        stage.addActor(background);

        // A soft band shows where decorations can stand.
        Image sandHint = new Image(ui.shapes().rect(4, 4, Color.WHITE));
        sandHint.setColor(SAND_HINT);
        sandHint.setBounds((float) sand.minX(), (float) sand.minY(),
                (float) (sand.maxX() - sand.minX()), (float) (sand.maxY() - sand.minY()));
        sandHint.setTouchable(Touchable.disabled);
        stage.addActor(sandHint);

        stage.addActor(scene);
        stage.addActor(bag);

        Table top = new Table();
        top.setFillParent(true);
        top.top().pad(UiConfig.GAP * 1.5f);
        top.add(button(InventoryStrings.DONE, UiSkin.SECONDARY, () -> ui.nav().show(InventoryGameFeature.MY_THINGS_SCREEN)))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).left();
        top.add(new Label(InventoryStrings.DECORATE_HINT, skin, UiSkin.HEADING)).expandX();
        stage.addActor(top);
    }

    @Override
    protected void onShow() {
        rebuild();
    }

    // ------------------------------------------------------------ layout

    private void rebuild() {
        scene.clearChildren();
        bag.clearChildren();
        DragDrop drag = new DragDrop(this::dropped);
        drag.onTap(item -> { });      // a tap without moving leaves everything where it is

        // Targets: the sand (with room above it, so tall things count too), then the bag on top.
        Actor sandTarget = new Actor();
        sandTarget.setTouchable(Touchable.disabled);
        sandTarget.setBounds((float) sand.minX(), 0, (float) (sand.maxX() - sand.minX()),
                (float) sand.maxY() + SAND_TARGET_EXTRA);
        scene.addActor(sandTarget);
        drag.addTarget(sandTarget);

        for (PlacedDecoration placed : DecorationLayer.backToFront(inventory.placedDecorations())) {
            Texture picture = pictures.item(placed.itemId());
            Image image = new Image(picture);
            float width = DecorationSizes.width(placed.itemId());
            float height = DecorationSizes.height(placed.itemId(), picture);
            image.setBounds((float) placed.x() - width / 2, (float) placed.y(), width, height);
            image.setUserObject(placed);
            scene.addActor(image);
            drag.addItem(image);
        }

        // Sadece çantada hâlâ olan dekorlar gösterilir ("x 0" olanlar gizli).
        List<String> owned = inventory.owned(ItemCategory.DECORATION).stream()
                .filter(decoration -> inventory.inBag(decoration) > 0).toList();
        float step = BAG_ITEM_SIZE + UiConfig.GAP;
        int fit = (int) ((UiConfig.VIEW_WIDTH - BAG_SIDE_MARGIN * 2 - ARROW_WIDTH * 2 - UiConfig.GAP * 3) / step);
        boolean paged = owned.size() > fit;
        bagStart = Math.max(0, Math.min(bagStart, owned.size() - fit));
        List<String> shown = paged ? owned.subList(bagStart, bagStart + fit) : owned;
        float arrows = paged ? ARROW_WIDTH * 2 : 0f;
        float bagWidth = Math.max(shown.size(), 1) * step + UiConfig.GAP * 3 + arrows;
        float bagX = (UiConfig.VIEW_WIDTH - bagWidth) / 2;
        float bagY = UiConfig.VIEW_HEIGHT - BAG_TOP_MARGIN - BAG_HEIGHT;
        // Çanta şeridi normalde saydam, arkadaki su görünür; fare ya da sürüklenen dekor
        // üstüne gelince yarı saydam beyaz bir şerit çıkar: "buraya bırakabilirsin".
        DropBar bagBackground = new DropBar(UiSkin.card(skin));
        bagBackground.setBounds(bagX, bagY, bagWidth, BAG_HEIGHT);
        bag.addActor(bagBackground);
        drag.addTarget(bagBackground);
        if (owned.isEmpty()) {
            Label empty = new Label(InventoryStrings.BAG_EMPTY, skin, UiSkin.LIGHT);
            empty.setAlignment(Align.center);
            empty.setBounds(bagX, bagY, bagWidth, BAG_HEIGHT);
            bag.addActor(empty);
        }
        if (paged) {
            addArrow("<", bagX, bagY, bagStart > 0, -fit);
            addArrow(">", bagX + bagWidth - ARROW_WIDTH, bagY, bagStart + fit < owned.size(), fit);
            // Fare tekerleği de çantayı kaydırır; fare çantanın üstüne gelince odağı alır.
            bagBackground.addListener(new InputListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    stage.setScrollFocus(bagBackground);
                }

                @Override
                public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                    float amount = amountY != 0 ? amountY : amountX;
                    moveBag(amount > 0 ? 1 : -1);
                    return true;
                }
            });
        }
        float x = bagX + UiConfig.GAP * 2 + (paged ? ARROW_WIDTH : 0f);
        for (String decoration : shown) {
            int left = inventory.inBag(decoration);
            Image item = new Image(pictures.item(decoration));
            item.setScaling(Scaling.fit);
            item.setBounds(x, bagY + BAG_HEIGHT - BAG_ITEM_SIZE - UiConfig.GAP, BAG_ITEM_SIZE, BAG_ITEM_SIZE);
            item.setUserObject(decoration);
            // Beyaz yazı: saydam şeritte mavi suyun üstünde okunur.
            Label count = new Label(String.format(InventoryStrings.COUNT, left), skin, UiSkin.LIGHT);
            count.setTouchable(Touchable.disabled);
            count.setAlignment(Align.center);
            count.setBounds(x, bagY + UiConfig.GAP / 2, BAG_ITEM_SIZE, UiConfig.GAP * 2);
            bag.addActor(count);
            if (left > 0) {
                bag.addActor(item);
                drag.addItem(item);
            } else {
                item.setColor(1f, 1f, 1f, EMPTY_ALPHA);
                item.setTouchable(Touchable.disabled);
                bag.addActor(item);
            }
            x += BAG_ITEM_SIZE + UiConfig.GAP;
        }
    }

    /**
     * The bag's background: not drawn while nothing is over it, so the water shows through. It
     * shows as a soft white bar while the mouse is over it, and while a dragged decoration is over
     * it (DragDrop then scales the target a little).
     */
    private static final class DropBar extends Image {
        private final Vector2 mouse = new Vector2();

        DropBar(Drawable background) {
            super(background);
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            boolean dragOver = getScaleX() != 1f;
            if (dragOver || mouseOver()) {
                super.draw(batch, parentAlpha * BAR_ALPHA);
            }
        }

        /** True while the mouse is inside the bar, also over a picture standing on it. */
        private boolean mouseOver() {
            if (getStage() == null) {
                return false;
            }
            getStage().screenToStageCoordinates(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            return mouse.x >= getX() && mouse.x <= getX() + getWidth()
                    && mouse.y >= getY() && mouse.y <= getY() + getHeight();
        }
    }

    /** One arrow at the side of the bag; it moves the bag by a whole row of decorations. */
    private void addArrow(String text, float x, float bagY, boolean enabled, int by) {
        TextButton arrow = button(text, UiSkin.SECONDARY, () -> moveBag(by));
        arrow.setBounds(x + UiConfig.GAP / 2, bagY + (BAG_HEIGHT - UiConfig.MIN_TOUCH_SIZE) / 2,
                ARROW_WIDTH - UiConfig.GAP, UiConfig.MIN_TOUCH_SIZE);
        if (!enabled) {
            arrow.setColor(1f, 1f, 1f, EMPTY_ALPHA);
            arrow.setTouchable(Touchable.disabled);
        }
        bag.addActor(arrow);
    }

    /** Moves the first shown decoration; the bag is rebuilt after the click or wheel event. */
    private void moveBag(int by) {
        bagStart += by;
        stage.addAction(Actions.run(this::rebuild));
    }

    // ------------------------------------------------------------ drop

    /**
     * A decoration was let go over the sand or over the bag. From the bag onto the sand: put it
     * there. On the sand onto the sand: move it. On the sand onto the bag: take it back. Every
     * other drop lets it glide back.
     */
    private boolean dropped(Actor item, Actor target) {
        boolean ontoBag = target.getParent() == bag;
        Object what = item.getUserObject();
        if (what instanceof PlacedDecoration placed) {
            if (ontoBag) {
                inventory.takeBack(placed.id());
            } else {
                Vector2 foot = footOf(item);
                inventory.move(placed.id(), foot.x, foot.y);
            }
        } else if (what instanceof String decoration && !ontoBag) {
            Vector2 foot = footOf(item);
            if (inventory.place(decoration, foot.x, foot.y).isEmpty()) {
                showMessage(String.format(InventoryStrings.SAND_FULL, inventory.maxPlaced()), MESSAGE_SECONDS);
                return false;
            }
        } else {
            return false;
        }
        // Rebuild after the drag has finished, not inside it.
        stage.addAction(Actions.run(this::rebuild));
        return true;
    }

    /** Middle of the bottom edge of the dragged picture, in world (= stage) coordinates. */
    private static Vector2 footOf(Actor item) {
        return item.localToStageCoordinates(new Vector2(item.getWidth() / 2, 0));
    }
}
