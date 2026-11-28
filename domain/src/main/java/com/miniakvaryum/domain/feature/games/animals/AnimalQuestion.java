package com.miniakvaryum.domain.feature.games.animals;

import java.util.List;

/** One sound of "Who says that?" and the animals offered, in the order they are shown. */
public record AnimalQuestion(Animal answer, List<Animal> options) {

    public AnimalQuestion {
        options = List.copyOf(options);
    }
}
