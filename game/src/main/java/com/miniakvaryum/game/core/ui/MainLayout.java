package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The extension points of the main screen. The main screen itself is empty; everything on it
 * is put there by features through this interface.
 *
 * <pre>
 *  +--------------------------------------------------------------+
 *  | status  status                       [toggle] [= Menu]       |  top bar
 *  +--------------------------------------------------------------+
 *  |                                                  | button  | |  the menu, open after
 *  |                                                  | button  | |  a tap on "Menu" (D-140)
 *  |                    world layers (by z)                       |  taps and drags go to
 *  |                                                              |  the World...Handlers
 *  +--------------------------------------------------------------+
 * </pre>
 */
public interface MainLayout {

    /**
     * Adds something that is drawn in the aquarium. World units equal stage units, so an actor
     * at (100, 200) is drawn at world position (100, 200).
     *
     * @param z     drawing order: lower values are drawn first (further back)
     * @param actor a Scene2D actor or group; use {@code act(delta)} to follow the domain state
     */
    void addWorldLayer(int z, Actor actor);

    /**
     * Adds a text to the top bar that is refreshed every frame, for example the coin balance.
     *
     * @param text returns the text to show now
     */
    void addStatus(Supplier<String> text);

    /**
     * Adds a widget to the top bar, after the status texts added so far, for example the energy
     * bar. The widget follows the domain state in its own {@code act(delta)}.
     *
     * @param widget a Scene2D actor; its preferred size is used
     */
    void addStatusWidget(Actor widget);

    /**
     * Adds a button to the menu: the list that opens under the "Menu" button at the right end of
     * the top bar (D-140). The menu closes when one of its buttons is used.
     *
     * @return the button, in case the feature wants to change its label later
     */
    TextButton addButton(String label, Runnable onClick);

    /**
     * Adds a button with a picture instead of a text to the menu, for children who cannot read
     * yet (for example the games fish). The picture keeps its proportions.
     *
     * @param height height of the picture inside the button
     */
    Button addPictureButton(Texture picture, float height, Runnable onClick);

    /**
     * Adds a button that stays highlighted while switched on, for example "feed mode". Toggles stay
     * in the top bar itself, in front of the "Menu" button, so they are one tap away.
     *
     * @param onToggle receives the new state after every click
     */
    TextButton addToggle(String label, Consumer<Boolean> onToggle);

    /**
     * Registers a handler for taps into the aquarium. Handlers are asked in registration order
     * until one returns true.
     */
    void addWorldTapHandler(WorldTapHandler handler);

    /**
     * Registers a handler for finger movements over the aquarium. Handlers are asked in
     * registration order until one returns true. A drag always starts with a tap, which goes to
     * the {@link WorldTapHandler}s first.
     */
    void addWorldDragHandler(WorldDragHandler handler);

    /** Where the head of every swimming fish is this frame, to attach things to it (D-108). */
    FishHeads fishHeads();

    /** Adds a line to the F3 debug overlay. */
    void addDebugLine(Supplier<String> line);

    /** Shows a short text near the bottom of the main screen. */
    void showMessage(String text, float seconds);
}
