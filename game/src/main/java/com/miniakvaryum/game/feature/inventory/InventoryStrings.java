package com.miniakvaryum.game.feature.inventory;

import java.util.Map;

/** Every text of the shop and the inventory. In-game texts are English (D-057). */
final class InventoryStrings {

    /** Title of the screen with the two doors (D-119). */
    static final String HUB_TITLE = "Shop and Inventory";
    static final String MY_THINGS = "Inventory";
    static final String SHOP = "Shop";
    static final String BACK = "Back";

    static final String TAB_FISH = "Fish";
    static final String TAB_ACCESSORIES = "Accessories";
    static final String TAB_DECORATIONS = "Decorations";
    static final String TAB_COLLECTION = "Collection";

    /** Use with String.format: coins. */
    /** Use with String.format: fish, places. */
    static final String PLACES = "Fish: %d / %d places";
    /** Use with String.format: number of the fish (1, 2, ...). */
    static final String FISH_NAME = "Fish %d";
    static final String NEW_PLACE = "+1 place";
    static final String MAX_PLACES = "The aquarium is as big as it gets";

    /** Use with String.format: coins. */
    static final String BUY = "Buy";
    static final String OWNED = "You have it";
    static final String TROPHY_ONLY = "Trophy road";
    /** Use with String.format: item name, price. */
    static final String CONFIRM = "Buy %s for %d coins?";
    /** Surprise boxes (D-145). */
    static final String SURPRISE_FISH = "Surprise Fish";
    static final String SURPRISE_ACCESSORY = "Surprise Accessory";
    static final String SURPRISE_DECORATION = "Surprise Decoration";
    static final String SURPRISE_INFO = "What is inside?";
    static final String TAP_THE_BOX = "Tap the box 3 times!";
    static final String MORE_TAPS = "%d more taps!";
    static final String ONE_MORE_TAP = "One more tap!";
    static final String YOU_GOT = "You got %s!";
    static final String NICE = "Nice!";
    static final String CHANCES_TITLE = "%s: what can be inside";
    static final String CHANCE = "%s %%";
    static final String CLOSE = "Close";
    static final String NO_ACCESSORY_LEFT = "You have every accessory once for every fish place";
    static final String YES = "Yes";
    static final String NO = "No";
    /** Use with String.format: item name. */
    static final String BOUGHT = "Super! You got: %s";
    /** Use with String.format: coins missing. */
    static final String MISSING = "You need %d more coins";
    static final String FULL = "The aquarium is full. Buy a new place first!";
    /** A bought fish (D-148): it swims if a place was free, otherwise it waits in the bag. */
    static final String FISH_ADDED = "Super! Your new fish %s was added to your aquarium.";
    static final String FISH_TO_BAG = "Super! You got %s. The aquarium is full, so it waits in your bag.";
    static final String ALREADY_OWNED = "You already have it";
    /** Shop: there is already one of this accessory for every fish place (D-123). */
    static final String ACCESSORY_LIMIT = "You have one for every fish place";
    static final String ONE_PER_PLACE = "One for every place";
    /** Above the accessories in the bag. */
    static final String ACCESSORIES_HINT = "Your accessories are here. Put them on any fish you like!";
    /** Name of a collection thing the trophy road has not given yet. */
    static final String SECRET = "???";
    /** My things: copies of an accessory and how many fish wear one. */
    static final String ACCESSORY_COUNT = "You have %d (%d worn)";
    static final String NOT_FOR_SALE = "This is not for sale";

    static final String SWIMMING = "Swimming";
    static final String RESTING = "Resting in the bag";
    static final String INTO_BAG = "Into the bag";
    static final String INTO_AQUARIUM = "Into the aquarium";
    /** Use with String.format: number of resting fish. */
    static final String IN_BAG = "In the bag: %d";
    static final String LAST_FISH = "One fish must stay in the aquarium!";
    static final String FULL_FOR_RESTING = "The aquarium is full. Put another fish in the bag or buy a new place!";

    // Parça setleri (D-091)
    static final String COMBINE = "Complete!";
    static final String COMBINED = "Fish made!";
    /** Use with String.format: set name ("Rainbow"). */
    static final String UNLOCKED = "%s fish unlocked!";
    static final String NOW_SWIMMING = "It is swimming in your aquarium now.";
    static final String NOW_IN_BAG = "The aquarium is full, so it waits in your bag.";
    static final String GREAT = "Great!";
    /** Use with String.format: set name ("Rainbow"). */
    static final String SET_FISH = "%s fish";

    static final String NOTHING_YET = "Nothing here yet. Have a look in the shop!";
    static final String NO_ACCESSORY = "No accessory";
    /** Use with String.format: fish name. */
    static final String WORN_BY = "Worn by %s";
    static final String NOT_WORN = "Not worn";
    static final String PUT_ON = "Put on";
    /** Use with String.format: accessory. */
    static final String TAKE_OFF = "Take off %s";
    /** Use with String.format: item name. */
    static final String CHOOSE_FISH = "Who gets the %s?";
    static final String CANCEL = "Cancel";
    static final String CHOOSE = "Choose";
    /** Use with String.format: accessory the fish wears now, new accessory. */
    static final String SWAP_ACCESSORY = "This fish already wears the %s. Take it off and put on the %s?";

    static final String DECORATE = "Decorate";
    static final String DONE = "Done";
    static final String DECORATE_HINT = "Drag your decorations onto the sand!";
    static final String BAG_EMPTY = "Your bag is empty. Drag a decoration here to put it back, or buy more in the shop!";
    /** Use with String.format: how many are left in the bag. */
    static final String COUNT = "x %d";
    /** Use with String.format: owned, on the sand. */
    static final String DECORATION_COUNT = "You have %d (%d on the sand)";
    /** Use with String.format: on the sand, most on the sand. */
    static final String ON_SAND = "On the sand: %d / %d";
    /** Use with String.format: most decorations on the sand. */
    static final String SAND_FULL = "The sand is full (%d). Drag one back into the bag first.";
    /** Use with String.format: price, how many owned. */
    static final String YOU_HAVE = "You have %d";

    /** Use with String.format: set name, parts owned. */
    /** Parts of a set the child has, next to the set name in the collection. */
    static final String SET_COUNT = "%d / 4";

    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("fish.clown", "Clownfish"),
            Map.entry("fish.puffer", "Pufferfish"),
            Map.entry("fish.legend", "Legend fish"),
            Map.entry("fish.anchovy", "Anchovy"),
            Map.entry("fish.mackerel", "Mackerel"),
            Map.entry("fish.beige", "Beige fish"),
            Map.entry("fish.brown", "Brown fish"),
            Map.entry("fish.salmon", "Salmon"),
            Map.entry("fish.dot", "Spotted trout"),
            Map.entry("fish.cat", "Catfish"),
            Map.entry("fish.halibut", "Halibut"),
            Map.entry("fish.yellow", "Yellow grouper"),
            Map.entry("fish.white", "White fish"),
            Map.entry("fish.blue", "Blue tang"),
            Map.entry("fish.koi", "Koi"),
            Map.entry("fish.jet", "Jet fish"),
            Map.entry("fish.jade", "Jade fish"),
            Map.entry("acc.hat", "Top hat"),
            Map.entry("acc.bow", "Bow"),
            Map.entry("acc.glasses", "Glasses"),
            Map.entry("acc.scarf", "Scarf"),
            Map.entry("acc.crown", "Crown"),
            Map.entry("acc.beret", "Beret"),
            Map.entry("acc.party", "Party hat"),
            Map.entry("acc.straw", "Straw hat"),
            Map.entry("acc.detective", "Detective cap"),
            Map.entry("acc.captain", "Captain's cap"),
            Map.entry("acc.santa", "Santa hat"),
            Map.entry("acc.pirate", "Pirate hat"),
            Map.entry("acc.musketeer", "Musketeer hat"),
            Map.entry("acc.wizard", "Wizard hat"),
            Map.entry("deco.rock", "Rock"),
            Map.entry("deco.plant", "Plant"),
            Map.entry("deco.shell", "Shell"),
            Map.entry("deco.coral", "Coral"),
            Map.entry("deco.starfish", "Starfish"),
            Map.entry("deco.clam", "Clam"),
            Map.entry("deco.driftwood", "Driftwood"),
            Map.entry("deco.barrel", "Barrel"),
            Map.entry("deco.sponge", "Tube sponge"),
            Map.entry("deco.anemone", "Sea anemone"),
            Map.entry("deco.helmet", "Diving helmet"),
            Map.entry("deco.anchor", "Anchor"),
            Map.entry("deco.fancoral", "Orange coral"),
            Map.entry("deco.arch", "Rock arch"),
            Map.entry("deco.pearl", "Pearl shell"),
            Map.entry("deco.crystals", "Crystals"),
            Map.entry("deco.ruins", "Old ruins"),
            Map.entry("deco.chest", "Treasure chest"),
            Map.entry("deco.castle", "Castle"));

    private InventoryStrings() {
    }

    /** Name of a thing for the child, e.g. "Hat" or "Gold tail". */
    static String name(String itemId) {
        String known = NAMES.get(itemId);
        if (known != null) {
            return known;
        }
        if (itemId.startsWith("part.")) {
            String[] parts = itemId.split("\\.");
            if (parts.length == 3) {
                return capital(parts[1]) + " " + parts[2];
            }
        }
        return itemId;
    }

    static String capital(String word) {
        return word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }
}
