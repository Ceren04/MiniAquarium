package com.miniakvaryum.domain.feature.games.difference;

import java.util.List;

/**
 * One round of "Spot the difference": the background, what is in the left and the right picture
 * and where the differences are.
 *
 * @param left  items of the left picture, drawn in this order
 * @param right items of the right picture, drawn in this order
 */
public record DifferencePuzzle(String background, List<SceneItem> left, List<SceneItem> right,
        List<Difference> differences) {

    public DifferencePuzzle {
        left = List.copyOf(left);
        right = List.copyOf(right);
        differences = List.copyOf(differences);
    }

    /**
     * @param area where a tap finds it (the changed item and 12 units around it)
     */
    public record Difference(DifferenceKind kind, SceneItem.Area area) {
    }
}
