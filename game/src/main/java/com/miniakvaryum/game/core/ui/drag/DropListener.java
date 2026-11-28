package com.miniakvaryum.game.core.ui.drag;

import com.badlogic.gdx.scenes.scene2d.Actor;

/** Decides what happens when a dragged item is let go over a target. */
@FunctionalInterface
public interface DropListener {

    /**
     * @param item   the dragged item, still where the finger let it go
     * @param target the target under the middle of the item
     * @return true if the drop is right: the item stays and the listener places it (for example
     *         moves it into the tank); false if it is wrong: the item glides back home
     */
    boolean dropped(Actor item, Actor target);
}
