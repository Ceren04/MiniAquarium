package com.miniakvaryum.domain.feature.mood;

/**
 * Numbers of the mood rules (D-095, D-097).
 *
 * <p>Hunger and dirt are each a part between 0 and 1; the mood score is
 * {@code 100 x (1 - hunger) x (1 - dirt)}, so either one alone can make a fish unhappy, and a little of
 * both together is worse than either alone.
 *
 * @param fullHungerHours   after this many hours without food the hunger is full (1)
 * @param fullDirtPercent   from this dirt level on the dirt part is full (1)
 * @param happyMinScore     a score of at least this is happy
 * @param unhappyBelowScore a score below this is unhappy; between the two it is normal
 */
public record MoodConfig(int fullHungerHours, int fullDirtPercent, int happyMinScore, int unhappyBelowScore) {

    public MoodConfig {
        if (fullHungerHours < 1) {
            throw new IllegalArgumentException("fullHungerHours must be >= 1");
        }
        if (fullDirtPercent < 1 || fullDirtPercent > 100) {
            throw new IllegalArgumentException("need 1 <= fullDirtPercent <= 100");
        }
        if (unhappyBelowScore < 1 || happyMinScore <= unhappyBelowScore || happyMinScore > 100) {
            throw new IllegalArgumentException("need 1 <= unhappyBelowScore < happyMinScore <= 100");
        }
    }

    /**
     * Hunger is full after 24 h, dirt at 75 %. Happy from a score of 50 (alone: fed less than 12 h ago, or
     * dirt up to 37 %), unhappy below 15 (alone: about 20.4 h hungry, or dirt 64 % and more).
     */
    public static MoodConfig defaults() {
        return new MoodConfig(24, 75, 50, 15);
    }
}
