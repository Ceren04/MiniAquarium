package com.miniakvaryum.game.feature.trophies;

import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.trophies.api.TrophyService;
import com.miniakvaryum.domain.feature.trophies.api.TrophyUnlocked;
import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * UI of the trophy road: the "Trophies" button in the top bar (with the number of presents
 * waiting, "Trophies (2)"), the message "New trophy!" when an approval reaches a trophy, and the
 * {@link TrophyRoadScreen}.
 */
public final class TrophiesGameFeature implements GameFeature {

    private static final float MESSAGE_SECONDS = 3f;

    @Override
    public String id() {
        return "trophies";
    }

    private static final float TROPHY_ICON = 38f;
    private static final float TROPHY_GAP = 6f;

    @Override
    public void install(UiContext ui) {
        TrophyService trophies = ui.session().get(TrophyService.class);
        TrophyIcons icons = new TrophyIcons(ui.shapes());
        RewardReveal reveal = new AnimatedReveal(ui.skin(), icons);
        ui.nav().register(TrophyRoadScreen.ID, () -> new TrophyRoadScreen(ui, icons, reveal));

        TextButton button = ui.main().addButton(TrophyStrings.TROPHIES, () -> ui.nav().show(TrophyRoadScreen.ID));
        // A trophy picture before the word (D-111).
        Image cup = new Image(icons.trophy());
        cup.setScaling(Scaling.fit);
        button.clearChildren();
        button.add(cup).size(TROPHY_ICON).padRight(TROPHY_GAP);
        button.add(button.getLabel());
        TextButton.TextButtonStyle normal = button.getStyle();
        TextButton.TextButtonStyle waiting = ui.skin().get(UiSkin.REWARD, TextButton.TextButtonStyle.class);
        button.addAction(Actions.forever(Actions.run(() -> {
            int ready = trophies.readyCount();
            String label = ready > 0 ? String.format(TrophyStrings.TROPHIES_READY, ready) : TrophyStrings.TROPHIES;
            if (!label.contentEquals(button.getText())) {
                button.setText(label);
                // Yellow while presents wait: the reward color of the design tokens.
                button.setStyle(ready > 0 ? waiting : normal);
            }
        })));

        // Approvals happen in the parent area; the message waits there and shows on the main screen.
        ui.session().events().subscribe(TrophyUnlocked.class,
                e -> ui.main().showMessage(TrophyStrings.NEW_TROPHY, MESSAGE_SECONDS));
    }
}
