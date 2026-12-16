package com.miniakvaryum.domain.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.miniakvaryum.domain.core.save.SaveData;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishLeveledUp;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodService;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.economy.EconomyConfig;
import com.miniakvaryum.domain.feature.economy.EconomyFeature;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests the wiring of the feature (install, save, load). The simulation rules have their own tests. */
class AquariumFeatureTest {

    private static final long HOUR = 3_600_000L;

    private final TestGame game = new TestGame();

    /** Starts economy + aquarium. Scripts the random start positions: x then y for each fish. */
    private GameSession start(double... positionDraws) {
        game.random.doubles(positionDraws);
        return game.start(new EconomyFeature(EconomyConfig.defaults()), game.bedtime(),
                new AquariumFeature(TestGame.threeFish()));
    }

    @Test
    void newGameCreatesThreeUnnamedFishInsideTheSwimArea() {
        GameSession session = start(0.0, 0.0, 0.5, 0.5, 1.0, 1.0);

        List<FishEntity> fish = session.get(AquariumWorld.class).fish();

        assertThat(fish).extracting(FishEntity::toData).containsExactly(
                new FishData("id-1", null, 0, 0, FishType.BLUE),
                new FishData("id-2", null, 0, 0, FishType.SALMON),
                new FishData("id-3", null, 0, 0, FishType.KOI));
        // Random 0 / 0.5 / 1 map to the lower-left corner, the middle and the upper-right corner.
        assertThat(fish.get(0).state().position()).isEqualTo(new Vec2(70, 115));
        assertThat(fish.get(1).state().position()).isEqualTo(new Vec2(640, 360));
        assertThat(fish.get(2).state().position()).isEqualTo(new Vec2(1210, 605));
    }

    @Test
    void newFishStartIdleFacingRightWithoutAClaim() {
        FishEntity fish = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class).fish().get(0);

        assertThat(fish.state().action()).isEqualTo(ActionType.IDLE);
        assertThat(fish.state().facing()).isEqualTo(1);
        assertThat(fish.state().velocity()).isEqualTo(Vec2.ZERO);
        assertThat(fish.state().remainingS()).isZero();
        assertThat(fish.state().claimedPelletId()).isNull();
    }

    @Test
    void featureProvidesWorldAndFoodService() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);

        assertThat(session.get(AquariumWorld.class).food().pellets()).isEmpty();
        assertThat(session.find(FoodService.class)).isPresent();
    }

    @Test
    void fishFactsSurviveARestartButPositionsAreNotSaved() {
        GameSession session = start(0.0, 0.0, 0.5, 0.5, 1.0, 1.0);
        FishEntity first = session.get(AquariumWorld.class).fish().get(0);
        first.recordFeeding();
        first.recordFeeding();
        first.addAquariumMillis(5 * HOUR);
        session.saveNow();

        List<FishEntity> reloaded = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class).fish();

        assertThat(reloaded).extracting(FishEntity::id).containsExactly("id-1", "id-2", "id-3");
        assertThat(reloaded.get(0).feedCount()).isEqualTo(2);
        assertThat(reloaded.get(0).aquariumMillis()).isEqualTo(5 * HOUR);
        assertThat(reloaded.get(0).state().position()).isEqualTo(new Vec2(640, 360));
    }

    @Test
    void creditedOfflineTimeIsAddedToTheAgeOfEveryFish() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        session.saveNow();

        game.clock.advanceMillis(2 * HOUR);
        List<FishEntity> reloaded = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class).fish();

        assertThat(reloaded).extracting(FishEntity::aquariumMillis).containsExactly(2 * HOUR, 2 * HOUR, 2 * HOUR);
    }

    @Test
    void aRestingFishKeepsItsTypeAndPlaceButGetsNoOfflineTime() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        session.get(AquariumWorld.class).restFish("id-2");
        session.saveNow();

        game.clock.advanceMillis(2 * HOUR);
        AquariumWorld reloaded = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class);

        assertThat(reloaded.isResting("id-2")).isTrue();
        assertThat(reloaded.fish()).extracting(FishEntity::id).containsExactly("id-1", "id-3");
        assertThat(reloaded.allFish()).extracting(FishEntity::aquariumMillis).containsExactly(2 * HOUR, 0L, 2 * HOUR);
        assertThat(reloaded.allFish()).extracting(FishEntity::fishType)
                .containsExactly(FishType.BLUE, FishType.SALMON, FishType.KOI);
    }

    @Test
    void aNameGivenToAFishSurvivesARestartAlsoWhileItRests() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        AquariumWorld world = session.get(AquariumWorld.class);
        world.restFish("id-2");

        assertThat(world.renameFish("id-1", " Nemo ")).isTrue();
        assertThat(world.renameFish("id-2", "Dory")).isTrue();
        assertThat(world.renameFish("id-2", "Dory")).isFalse();
        assertThat(world.renameFish("nobody", "Bob")).isFalse();
        session.saveNow();

        AquariumWorld reloaded = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class);

        assertThat(reloaded.allFish()).extracting(FishEntity::name).containsExactly("Nemo", "Dory", null);
    }

    /** Enough random values for the fish to pick their next actions in a few frames. */
    private void scriptFishChoices() {
        for (int i = 0; i < 60; i++) {
            game.random.doubles(0.5).ints(0);
        }
    }

    private static void makeLevelTwo(FishEntity fish, long extraMillis) {
        for (int i = 0; i < 20; i++) {
            fish.recordFeeding();
        }
        fish.addAquariumMillis(extraMillis);
    }

    @Test
    void reachingANewLevelIsAnnouncedOnce() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        scriptFishChoices();
        List<FishLeveledUp> events = new ArrayList<>();
        session.events().subscribe(FishLeveledUp.class, events::add);

        session.tick(0.1);
        assertThat(events).isEmpty();

        makeLevelTwo(session.get(AquariumWorld.class).fish().get(0), 48 * HOUR);
        session.tick(0.1);
        session.tick(0.1);

        assertThat(events).containsExactly(new FishLeveledUp("id-1", 2));
    }

    @Test
    void aLevelReachedWhileTheAppWasClosedIsAnnouncedAfterTheFirstFrame() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        makeLevelTwo(session.get(AquariumWorld.class).fish().get(0), 40 * HOUR);   // 40 h: still level 1
        session.saveNow();

        game.clock.advanceMillis(10 * HOUR);                                   // 50 h after the restart
        GameSession restarted = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        scriptFishChoices();
        List<FishLeveledUp> events = new ArrayList<>();
        restarted.events().subscribe(FishLeveledUp.class, events::add);
        assertThat(events).isEmpty();

        restarted.tick(0.1);
        assertThat(events).containsExactly(new FishLeveledUp("id-1", 2));
    }

    @Test
    void saveSectionContainsOnlyTheFacts() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        session.saveNow();

        JsonObject first = game.store.lastSaved().sections().get("aquarium").data()
                .getAsJsonObject().getAsJsonArray("fish").get(0).getAsJsonObject();

        assertThat(first.keySet()).containsExactlyInAnyOrder("id", "feedCount", "aquariumMillis", "fishType");
        assertThat(first.get("fishType").getAsString()).isEqualTo("BLUE");
        assertThat(first.get("id").getAsString()).isEqualTo("id-1");
    }

   @Test
    void gameLoopLetsEveryIdleFishChooseAnAction() {
        // 6 start-position draws, then per fish: idle duration and look-around
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5,
                                0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        game.random.ints(3, 3, 3);   // one action draw per fish; 3 falls into IDLE

        session.tick(0.016);
        session.tick(0.016);

        assertThat(session.get(AquariumWorld.class).fish()).allSatisfy(fish -> {
        assertThat(fish.state().action()).isEqualTo(ActionType.IDLE);
        assertThat(fish.state().remainingS()).isGreaterThan(0);
        });
    }

    @Test
    void theFishSleepOnceTheClockReachesBedtime() {
        GameSession session = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);   // started at 15:00
        game.localClock.set(LocalDateTime.of(2026, 11, 24, 22, 0));     // later it is night
        game.random.ints(0, 0, 0);               // per fish: SLOW_MOVE in the ASLEEP column
        game.random.doubles(0.25, 0.25, 0.25);   // per fish: drift angle, straight up

        session.tick(0.016);

        AquariumConfig config = TestGame.threeFish();
        double sleepySpeed = config.fish().slowSpeed() * config.sleep().speedFactor();
        assertThat(session.get(AquariumWorld.class).fish()).allSatisfy(fish -> {
            assertThat(fish.state().action()).isEqualTo(ActionType.SLOW_MOVE);
            assertThat(fish.state().velocity().length()).isCloseTo(sleepySpeed, within(1e-9));
        });
    }

    @Test
    void theFishOfANewGameAreABlueTangASalmonAndAKoi() {
        List<FishEntity> fish = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class).fish();

        assertThat(fish).extracting(FishEntity::fishType).containsExactly(FishType.BLUE, FishType.SALMON, FishType.KOI);
    }

    @Test
    void fishFromAVersionOneSaveOrWithAnUnknownTypeAreClownFish() {
        start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).saveNow();
        SaveData saved = game.store.lastSaved();
        JsonObject section = saved.sections().get("aquarium").data().getAsJsonObject();
        JsonArray fish = section.getAsJsonArray("fish");
        fish.get(0).getAsJsonObject().remove("fishType");               // a save from before D-100
        fish.get(1).getAsJsonObject().addProperty("fishType", 7);       // a test build wrote numbers
        Map<String, SaveSection> sections = new LinkedHashMap<>(saved.sections());
        sections.put("aquarium", new SaveSection(1, section));
        game.store.save(SaveData.of(saved.time(), sections));

        GameSession restarted = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);

        assertThat(restarted.get(AquariumWorld.class).fish()).extracting(FishEntity::fishType)
                .containsExactly(FishType.CLOWN, FishType.CLOWN, FishType.CLOWN);
    }

    @Test
    void aTypeOfANewerVersionIsReadAsTheDefaultType() {
        start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).saveNow();
        game.store.lastSaved().sections().get("aquarium").data().getAsJsonObject().getAsJsonArray("fish")
                .get(2).getAsJsonObject().addProperty("fishType", "DRAGON");

        GameSession restarted = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);

        assertThat(restarted.get(AquariumWorld.class).fish().get(2).fishType()).isEqualTo(FishType.DEFAULT);
    }

    @Test
    void changingTheTypeOfAnUnknownFishOrToTheSameTypeChangesNothing() {
        AquariumWorld world = start(0.5, 0.5, 0.5, 0.5, 0.5, 0.5).get(AquariumWorld.class);

        assertThat(world.changeFishType("nobody", FishType.CLOWN)).isFalse();
        assertThat(world.changeFishType("id-1", FishType.BLUE)).isFalse();
        assertThatThrownBy(() -> world.changeFishType("id-1", null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void aFishWithoutATypeIsAClownFishAndKeepsItsTypeInTheSave() {
        assertThat(new FishData("f", null, 0, 0).fishType()).isEqualTo(FishType.CLOWN);
        assertThat(new FishData("f", null, 0, 0, null).fishType()).isEqualTo(FishType.CLOWN);

        FishEntity fish = new FishEntity(new FishData("f", "Nemo", 3, 10, FishType.CLOWN), Vec2.ZERO);
        fish.setFishType(FishType.CLOWN);
        assertThat(fish.toData()).isEqualTo(new FishData("f", "Nemo", 3, 10, FishType.CLOWN));
        assertThatThrownBy(() -> fish.setFishType(null)).isInstanceOf(NullPointerException.class);
    }
}
