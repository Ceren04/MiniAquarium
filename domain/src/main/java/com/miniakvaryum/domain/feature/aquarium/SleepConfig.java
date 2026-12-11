package com.miniakvaryum.domain.feature.aquarium;

/**
 * How the fish behave while they sleep at bedtime (D-114). Which actions a sleeping fish chooses
 * is in the {@code ASLEEP} column of {@link ActionWeights}; these are the numbers of those actions.
 *
 * @param speedFactor   a sleeping SLOW_MOVE is this part of {@link FishConfig#slowSpeed()} (0 &lt; f &lt;= 1)
 * @param moveDurationS duration of one sleeping SLOW_MOVE in seconds
 * @param idleMinS      shortest sleeping IDLE in seconds
 * @param idleMaxS      longest sleeping IDLE in seconds
 */
public record SleepConfig(double speedFactor, double moveDurationS, double idleMinS, double idleMaxS) {

    public SleepConfig {
        if (speedFactor <= 0 || speedFactor > 1) {
            throw new IllegalArgumentException("speedFactor must be in (0, 1]");
        }
        if (moveDurationS <= 0 || idleMinS <= 0 || idleMaxS < idleMinS) {
            throw new IllegalArgumentException("need moveDurationS > 0 and 0 < idleMinS <= idleMaxS");
        }
    }

    /**
     * A sleeping fish drifts at 30 % of its normal slow speed for 4 s, and rests 5 to 12 s
     * between drifts (awake: 1 to 2.5 s).
     */
    public static SleepConfig defaults() {
        return new SleepConfig(0.3, 4.0, 5.0, 12.0);
    }
}
