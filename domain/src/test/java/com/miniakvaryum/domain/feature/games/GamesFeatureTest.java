package com.miniakvaryum.domain.feature.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.energy.api.EnergyService;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.FinishResult;
import com.miniakvaryum.domain.feature.games.api.GameFinished;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.domain.feature.games.api.GamesService;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.api.StartResult;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The games rules in the full game: energy, bedtime, stars, coins, records, save. */
class GamesFeatureTest {

    private final TestGame game = new TestGame();

    private static GameRun started(GamesService games, GameId id, Level level) {
        StartResult result = games.start(id, level);
        assertThat(result.status()).isEqualTo(StartResult.Status.OK);
        return result.run().orElseThrow();
    }

    @Test
    void aGameCostsEnergyAndPaysCoinsByLevelOnce() {
        GameSession session = game.startFullGame();
        GamesService games = session.get(GamesService.class);
        EnergyService energy = session.get(EnergyService.class);
        Wallet wallet = session.get(Wallet.class);
        energy.setForDevelopment(100);
        long coins = wallet.balance(Currency.COIN);

        GameRun run = started(games, GameId.SEA_SUMS, Level.HARD);
        assertThat(energy.energy()).isEqualTo(100 - games.energyCost());
        FinishResult result = games.finish(run, 0, 30_000);

        assertThat(result.stars()).isEqualTo(3);
        assertThat(result.coins()).isEqualTo(Level.HARD.coins());
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(coins + Level.HARD.coins());
        assertThatThrownBy(() -> games.finish(run, 0, 30_000)).isInstanceOf(IllegalStateException.class);
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(coins + Level.HARD.coins());
    }

    @Test
    void noStartWithoutEnergyOrAtBedtimeAndNothingIsPaid() {
        GameSession session = game.startFullGame();
        GamesService games = session.get(GamesService.class);
        EnergyService energy = session.get(EnergyService.class);

        energy.setForDevelopment(games.energyCost() - 1);
        StartResult tired = games.start(GameId.PIXEL_ART, Level.EASY);
        assertThat(tired.status()).isEqualTo(StartResult.Status.NOT_ENOUGH_ENERGY);
        assertThat(tired.minutesToWait()).isPositive();
        assertThat(tired.run()).isEmpty();

        energy.setForDevelopment(100);
        game.localClock.set(LocalDateTime.of(2026, 11, 24, 21, 30));
        assertThat(games.isBedtime()).isTrue();
        assertThat(games.start(GameId.PIXEL_ART, Level.EASY).status()).isEqualTo(StartResult.Status.BEDTIME);
        assertThat(energy.energy()).isEqualTo(100);
    }

    @Test
    void quittingKeepsTheEnergySpentAndPaysNothing() {
        GameSession session = game.startFullGame();
        GamesService games = session.get(GamesService.class);
        session.get(EnergyService.class).setForDevelopment(100);
        long coins = session.get(Wallet.class).balance(Currency.COIN);

        GameRun run = started(games, GameId.FISH_HOME, Level.EASY);
        games.quit(run);

        assertThat(session.get(EnergyService.class).energy()).isEqualTo(100 - games.energyCost());
        assertThat(session.get(Wallet.class).balance(Currency.COIN)).isEqualTo(coins);
        assertThatThrownBy(() -> games.finish(run, 0, 1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void starsByMistakesNewBestAndTotal() {
        GameSession session = game.startFullGame();
        GamesService games = session.get(GamesService.class);
        session.get(EnergyService.class).setForDevelopment(100);
        List<GameFinished> finished = new ArrayList<>();
        session.events().subscribe(GameFinished.class, finished::add);

        // Spot the difference, Easy: 0-1 mistakes 3 stars, 2-4 2 stars, more 1 star.
        FinishResult first = games.finish(started(games, GameId.SPOT_THE_DIFFERENCE, Level.EASY), 5, 60_000);
        assertThat(first.stars()).isEqualTo(1);
        assertThat(first.newBest()).isFalse();
        FinishResult second = games.finish(started(games, GameId.SPOT_THE_DIFFERENCE, Level.EASY), 3, 70_000);
        assertThat(second.stars()).isEqualTo(2);
        assertThat(second.newBest()).isTrue();
        FinishResult third = games.finish(started(games, GameId.SPOT_THE_DIFFERENCE, Level.EASY), 4, 40_000);
        assertThat(third.newBest()).isFalse();
        assertThat(third.record().bestStars()).isEqualTo(2);
        assertThat(third.record().leastMistakes()).isEqualTo(3);
        assertThat(third.record().bestMillis()).isEqualTo(40_000);
        assertThat(third.record().finished()).isEqualTo(3);

        games.finish(started(games, GameId.SPOT_THE_DIFFERENCE, Level.HARD), 0, 1);
        assertThat(games.totalStars()).isEqualTo(2 + 3);
        assertThat(finished).hasSize(4);
    }

    @Test
    void recordsTutorialsAndGroupSurviveARestart() {
        GameSession session = game.startFullGame();
        GamesService games = session.get(GamesService.class);
        session.get(EnergyService.class).setForDevelopment(100);
        GameRun run = started(games, GameId.COUNT_THE_FISH, Level.MEDIUM);
        games.finish(run, 1, 12_000);
        games.markTutorialSeen(GameId.COUNT_THE_FISH);
        assertThat(games.movedUpTo(AgeGroup.SMART_FISH)).isFalse();
        session.saveNow();

        GamesService again = game.startFullGame().get(GamesService.class);
        assertThat(again.record(GameId.COUNT_THE_FISH, Level.MEDIUM).bestStars()).isEqualTo(3);
        assertThat(again.record(GameId.COUNT_THE_FISH, Level.EASY).finished()).isZero();
        assertThat(again.tutorialSeen(GameId.COUNT_THE_FISH)).isTrue();
        assertThat(again.tutorialSeen(GameId.SEA_SUMS)).isFalse();
        assertThat(again.totalStars()).isEqualTo(3);
        assertThat(again.movedUpTo(AgeGroup.SMART_FISH)).isFalse();
        assertThat(again.movedUpTo(AgeGroup.OCEAN_SCIENTISTS)).isTrue();
        session.get(EnergyService.class);
        GameRun next = started(again, GameId.SEA_SUMS, Level.EASY);
        assertThat(next.number()).isGreaterThan(run.number());
    }
}
