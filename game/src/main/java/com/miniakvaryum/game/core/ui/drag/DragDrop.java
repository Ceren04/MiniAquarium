package com.miniakvaryum.game.core.ui.drag;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Drag and drop for the learning games, made for small fingers:
 * <ul>
 *   <li>the item floats a little above the finger (so the finger does not cover it) and grows a
 *       little while it is carried;</li>
 *   <li>a target lights up while the item is over it;</li>
 *   <li>let go over a target, the {@link DropListener} decides; a wrong drop, or a drop next to
 *       every target, lets the item glide softly back to where it started.</li>
 * </ul>
 * Items and targets must be in the same stage. A target counts when the middle of the item is
 * inside it.
 */
public final class DragDrop {

    /** How far the item floats above the finger, in stage units. */
    public static final float LIFT = 40f;
    private static final float CARRY_SCALE = 1.15f;
    private static final float TARGET_SCALE = 1.08f;
    private static final float BACK_SECONDS = 0.35f;
    private static final Color LIT = new Color(1.25f, 1.25f, 1.25f, 1f);

    private final DropListener listener;
    private final List<Actor> targets = new ArrayList<>();
    private final Map<Actor, Color> targetColors = new HashMap<>();
    private final List<Runnable> onPickUp = new ArrayList<>();
    private java.util.function.Consumer<Actor> onTap;
    private Actor lit;

    public DragDrop(DropListener listener) {
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /** Adds a place where items can be dropped. */
    public void addTarget(Actor target) {
        targets.add(target);
        targetColors.put(target, new Color(target.getColor()));
    }

    /** Forgets every target, for a new round. */
    public void clearTargets() {
        unlight();
        targets.clear();
        targetColors.clear();
    }

    /** Runs whenever an item is picked up, for example to hide the "How to play" hand. */
    public void onPickUp(Runnable action) {
        onPickUp.add(action);
    }

    /**
     * Lets a tap on an item (finger down and up without moving) do something, for example answer
     * with it. The item stays where it is.
     */
    public void onTap(java.util.function.Consumer<Actor> action) {
        onTap = action;
    }

    /** Makes an item draggable. Its position when it is picked up is its home. */
    public void addItem(Actor item) {
        item.setTouchable(Touchable.enabled);
        item.addListener(new InputListener() {
            private static final float TAP_DISTANCE = 14f;
            private final Vector2 home = new Vector2();
            private final Vector2 down = new Vector2();
            private boolean moved;
            private int homeIndex;
            private int pointer = -1;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int finger, int button) {
                if (pointer != -1 || item.hasActions()) {
                    return false;
                }
                pointer = finger;
                down.set(event.getStageX(), event.getStageY());
                moved = false;
                home.set(item.getX(), item.getY());
                homeIndex = item.getZIndex();
                item.toFront();
                item.setOrigin(Align.center);
                item.setScale(CARRY_SCALE);
                onPickUp.forEach(Runnable::run);
                follow(event);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int finger) {
                if (finger == pointer) {
                    moved |= down.dst(event.getStageX(), event.getStageY()) > TAP_DISTANCE;
                    follow(event);
                    light(targetUnder(item));
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int finger, int button) {
                if (finger != pointer) {
                    return;
                }
                pointer = -1;
                if (!moved && onTap != null) {
                    item.setScale(1f);
                    item.setPosition(home.x, home.y);
                    onTap.accept(item);
                    return;
                }
                Actor target = targetUnder(item);
                unlight();
                item.setScale(1f);
                if (target == null || !listener.dropped(item, target)) {
                    item.setTouchable(Touchable.disabled);
                    item.addAction(Actions.sequence(
                            Actions.moveTo(home.x, home.y, BACK_SECONDS, Interpolation.pow2Out),
                            Actions.run(() -> {
                                item.setZIndex(homeIndex);
                                item.setTouchable(Touchable.enabled);
                            })));
                }
            }

            private void follow(InputEvent event) {
                Vector2 finger = item.getParent().stageToLocalCoordinates(
                        new Vector2(event.getStageX(), event.getStageY()));
                item.setPosition(finger.x, finger.y + LIFT, Align.center);
            }
        });
    }

    private Actor targetUnder(Actor item) {
        Vector2 middle = item.localToStageCoordinates(new Vector2(item.getWidth() / 2f, item.getHeight() / 2f));
        for (int i = targets.size() - 1; i >= 0; i--) {
            Actor target = targets.get(i);
            if (!target.isVisible() || target.getStage() == null) {
                continue;
            }
            Vector2 local = target.stageToLocalCoordinates(new Vector2(middle));
            if (local.x >= 0 && local.y >= 0 && local.x <= target.getWidth() && local.y <= target.getHeight()) {
                return target;
            }
        }
        return null;
    }

    private void light(Actor target) {
        if (target == lit) {
            return;
        }
        unlight();
        if (target != null) {
            lit = target;
            target.setOrigin(Align.center);
            target.setScale(TARGET_SCALE);
            target.setColor(targetColors.get(target).cpy().mul(LIT));
        }
    }

    private void unlight() {
        if (lit != null) {
            lit.setScale(1f);
            lit.setColor(targetColors.getOrDefault(lit, Color.WHITE));
            lit = null;
        }
    }
}
