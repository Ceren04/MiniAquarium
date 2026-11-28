package com.miniakvaryum.domain.feature.games.animals;

/**
 * The animals of "Who says that?" (plan A1). The name in lower case is the picture
 * ({@code assets/games/sounds/animal-<name>.png}) and the sound ({@code assets/sounds/animals/<name>.ogg}).
 *
 * @param says   the speech bubble of the megaphone
 * @param word   the English word shown when the child found it
 * @param family animals of one family sound or look alike; Easy never offers two of one family
 */
public enum Animal {
    CAT("Meow!", "Cat!", Family.PET),
    DOG("Woof woof!", "Dog!", Family.PET),
    LION("Roar!", "Lion!", Family.WILD),
    WOLF("Awoooo!", "Wolf!", Family.WILD),
    BIRD("Tweet tweet!", "Bird!", Family.BIRD),
    ROOSTER("Cock-a-doodle-doo!", "Rooster!", Family.BIRD),
    DUCK("Quack quack!", "Duck!", Family.BIRD),
    COW("Moo!", "Cow!", Family.FARM),
    SHEEP("Baa!", "Sheep!", Family.FARM),
    GOAT("Maa!", "Goat!", Family.FARM),
    HORSE("Neigh!", "Horse!", Family.FARM),
    BEE("Buzz!", "Bee!", Family.SMALL),
    SNAKE("Hiss!", "Snake!", Family.SMALL);

    /** Groups of animals that are easy to mix up. */
    public enum Family { PET, WILD, BIRD, FARM, SMALL }

    private final String says;
    private final String word;
    private final Family family;

    Animal(String says, String word, Family family) {
        this.says = says;
        this.word = word;
        this.family = family;
    }

    public String says() {
        return says;
    }

    public String word() {
        return word;
    }

    public Family family() {
        return family;
    }

    /** The file name part: "cat", "rooster". */
    public String file() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The animal that sounds most like this one, or null: lion-wolf, cat-dog, bird-duck. */
    public Animal soundAlike() {
        return switch (this) {
            case LION -> WOLF;
            case WOLF -> LION;
            case CAT -> DOG;
            case DOG -> CAT;
            case BIRD -> DUCK;
            case DUCK -> BIRD;
            default -> null;
        };
    }

    /** Sheep and goat sound almost the same: they are never offered together (plan A1). */
    public boolean neverWith(Animal other) {
        return this == SHEEP && other == GOAT || this == GOAT && other == SHEEP;
    }
}
