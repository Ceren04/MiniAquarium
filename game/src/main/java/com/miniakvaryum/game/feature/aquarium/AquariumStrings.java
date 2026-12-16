package com.miniakvaryum.game.feature.aquarium;

/** User-visible texts of the aquarium UI. */
final class AquariumStrings {

    static final String FEED_BUTTON = "Feed";
    static final String NO_FOOD_FREE = "No food available";
    static final String FOOD_IN_THE_WATER = "Let the fish eat first!";
    static final String LEVEL_UP = "%s is now level %d!";
    static final String FISH_NUMBER = "Fish %d";

    // The info card of a fish (FishInfoPanel)
    static final String CARD_TITLE = "%s - Level %d";
    static final String MOOD = "Mood";
    /** How full the fish is (the opposite of hungry), easier for children to read (D-101). */
    static final String FULLNESS = "Fullness";
    static final String WATER = "Water";
    static final String NAME_BUTTON = "Name";
    static final String BAG_BUTTON = "Into the bag";

    // After "Into the bag" on the card (D-140)
    static final String IN_THE_BAG = "%s is resting in the bag.";
    static final String LAST_FISH = "One fish must stay in the aquarium!";

    // The naming screen (FishNameScreen, D-140)
    static final String NAME_TITLE = "Name your fish";
    static final String NAME_HINT = "Up to %d letters. Leave it empty for \"%s\".";
    static final String NAME_SAVE = "Save";
    static final String NAME_BACK = "Back";

    private AquariumStrings() {
    }
}
