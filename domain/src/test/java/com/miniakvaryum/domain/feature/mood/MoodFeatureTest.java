package com.miniakvaryum.domain.feature.mood;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.aquarium.api.food.FishFed;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import com.miniakvaryum.domain.feature.mood.api.MoodService;
import com.miniakvaryum.domain.testsupport.TestGame;
import org.junit.jupiter.api.Test;

/** Wiring of the mood feature in the full game: meals from events, save, time away. */
class MoodFeatureTest {

    private static final long HOUR = 3_600_000L;

    private final TestGame game = new TestGame();

    /** Dirt places new spots at random while the app was closed; give it enough values (all 0.5). */
    private void scriptDirtSpots() {
        for (int i = 0; i < 200; i++) {
            game.random.doubles(0.5).ints(0);
        }
    }

    private static String firstFish(GameSession session) {
        return session.get(AquariumWorld.class).fish().get(0).id();
    }

    @Test
    void aNewGameHasHappyFish() {
        GameSession session = game.startFullGame();
        assertThat(session.get(MoodService.class).moodOf(firstFish(session))).isEqualTo(Mood.HAPPY);
    }

    @Test
    void stayingAwayForADayMakesTheFishUnhappyAndAMealIsRemembered() {
        GameSession session = game.startFullGame();
        String fish = firstFish(session);
        session.saveNow();

        game.clock.advanceMillis(30 * HOUR);                   // counts as 24 h (the cap)
        scriptDirtSpots();
        GameSession later = game.startFullGame();
        MoodService mood = later.get(MoodService.class);
        assertThat(mood.hungryHours(fish)).isEqualTo(24);
        assertThat(mood.moodOf(fish)).isEqualTo(Mood.UNHAPPY);

        later.events().publish(new FishFed(fish, 1));          // the aquarium publishes this after a meal
        assertThat(mood.hungryHours(fish)).isZero();
        later.saveNow();

        MoodService reloaded = game.startFullGame().get(MoodService.class);
        assertThat(reloaded.hungryHours(fish)).isZero();
        assertThat(reloaded.savedLastFedMillis()).containsKey(fish);
    }
}
