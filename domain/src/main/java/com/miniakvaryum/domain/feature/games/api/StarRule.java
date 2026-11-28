package com.miniakvaryum.domain.feature.games.api;

/**
 * Stars by mistakes: at most {@code threeStarsMax} mistakes give 3 stars, at most
 * {@code twoStarsMax} give 2, more give 1. A finished game never gives 0 stars (no losing).
 */
public record StarRule(int threeStarsMax, int twoStarsMax) {

    public StarRule {
        if (threeStarsMax < 0 || twoStarsMax < threeStarsMax) {
            throw new IllegalArgumentException("need 0 <= threeStarsMax <= twoStarsMax");
        }
    }

    public int stars(int mistakes) {
        if (mistakes < 0) {
            throw new IllegalArgumentException("mistakes < 0");
        }
        if (mistakes <= threeStarsMax) {
            return 3;
        }
        return mistakes <= twoStarsMax ? 2 : 1;
    }
}
