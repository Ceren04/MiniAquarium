package com.miniakvaryum.domain.feature.mood.api;

import com.miniakvaryum.domain.feature.mood.MoodConfig;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/**
 * The mood of every fish (backlog E3.F6, E2.F5). The mood is never saved; only the game time of
 * each fish's last meal is, because it is a fact. Game time includes the time the app was closed
 * (at most 24 h per break), so a child who stays away finds hungry, unhappy fish.
 *
 * <p>Rules ({@link MoodConfig}, D-097): hunger grows from 0 (just fed) to 1 after
 * {@code fullHungerHours}; dirt counts from 0 (clean) to 1 at {@code fullDirtPercent}. The mood score
 * is {@code 100 x (1 - hunger) x (1 - dirt)}: happy from {@code happyMinScore}, unhappy below
 * {@code unhappyBelowScore}, normal in between. Dirt lowers the mood of every fish alike; hunger is
 * each fish's own.
 */
public final class MoodService {

    private static final long MILLIS_PER_HOUR = 3_600_000L;

    private final Map<String, Long> lastFedMillis;
    private final LongSupplier now;
    private final IntSupplier dirtPercent;
    private final MoodConfig config;
    private final Runnable onChange;

    /**
     * @param lastFedMillis saved game time of the last meal per fish id
     * @param fishIds       the fish in the aquarium now; a fish without a saved meal counts as fed now
     * @param now           game time in milliseconds
     * @param dirtPercent   dirt level of the aquarium, 0 to 100
     * @param onChange      asks for a save
     */
    public MoodService(Map<String, Long> lastFedMillis, Collection<String> fishIds, LongSupplier now,
            IntSupplier dirtPercent, MoodConfig config, Runnable onChange) {
        this.lastFedMillis = new HashMap<>(Objects.requireNonNull(lastFedMillis, "lastFedMillis"));
        this.now = Objects.requireNonNull(now, "now");
        this.dirtPercent = Objects.requireNonNull(dirtPercent, "dirtPercent");
        this.config = Objects.requireNonNull(config, "config");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        long start = now.getAsLong();
        for (String id : fishIds) {
            this.lastFedMillis.putIfAbsent(id, start);
        }
    }

    /** Returns the mood of a fish. A fish this service does not know counts as just fed. */
    public Mood moodOf(String fishId) {
        return moodForScore(moodScore(fishId));
    }

    /**
     * The mood word of a score, by the thresholds of {@link com.miniakvaryum.domain.feature.mood.MoodConfig}.
     * The UI uses it to color a single cause the same way the mood would be with that cause alone.
     */
    public Mood moodForScore(int score) {
        if (score >= config.happyMinScore()) {
            return Mood.HAPPY;
        }
        return score < config.unhappyBelowScore() ? Mood.UNHAPPY : Mood.NORMAL;
    }

    /** The mood as a number from 0 (very unhappy) to 100 (fed and clean), rounded down. */
    public int moodScore(String fishId) {
        return (int) Math.floor(100 * (1 - hunger(fishId)) * (1 - dirtShare()) + 1e-9);
    }

    /** How hungry the fish is: 0 just fed, 1 not fed for {@code fullHungerHours} or longer. */
    public double hunger(String fishId) {
        double hours = (double) hungryMillis(fishId) / MILLIS_PER_HOUR;
        return Math.min(1.0, hours / config.fullHungerHours());
    }

    /** How much the dirt lowers the mood of every fish: 0 clean, 1 from {@code fullDirtPercent}. */
    public double dirtShare() {
        return Math.min(1.0, (double) dirtPercent() / config.fullDirtPercent());
    }

    /** Dirt level of the aquarium now, 0 to 100. */
    public int dirtPercent() {
        return Math.max(0, Math.min(100, dirtPercent.getAsInt()));
    }

    /** Whole hours since the fish last ate (a started hour does not count). */
    public long hungryHours(String fishId) {
        return hungryMillis(fishId) / MILLIS_PER_HOUR;
    }

    private long hungryMillis(String fishId) {
        long nowMillis = now.getAsLong();
        // A fish seen for the first time (bought in the shop or made from a set, D-102) counts as
        // fed now and gets hungry from then on.
        long last = lastFedMillis.computeIfAbsent(fishId, id -> nowMillis);
        return Math.max(0, nowMillis - last);
    }

    /** The fish ate a pellet now. */
    public void fed(String fishId) {
        Objects.requireNonNull(fishId, "fishId");
        lastFedMillis.put(fishId, now.getAsLong());
        onChange.run();
    }

    /** For the save: game time of the last meal per fish id. */
    public Map<String, Long> savedLastFedMillis() {
        return Map.copyOf(lastFedMillis);
    }
}
