package com.miniakvaryum.domain.feature.games.difference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.difference.DifferenceRound.Outcome;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Plan C1 rules: taps, mistakes, the pause after wild tapping, hints. */
class DifferenceRoundTest {

    private static final DifferenceContent.Item FISH = DifferenceContent.defaults().items().get(0);

    private static DifferencePuzzle twoDifferences() {
        SceneItem a = new SceneItem(FISH, 100, 200, 50, false, 0);
        SceneItem b = new SceneItem(FISH, 400, 200, 50, false, 0);
        return new DifferencePuzzle("reef", List.of(a, b), List.of(b), List.of(
                new DifferencePuzzle.Difference(DifferenceKind.MISSING, a.area().grow(12)),
                new DifferencePuzzle.Difference(DifferenceKind.COLOR, b.area().grow(12))));
    }

    @Test
    void foundOnceThenNothingAndTheMarginCounts() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 5);
        // 12 units outside the fish still finds it.
        float edge = 100 + 50 * FISH.aspect() / 2f + 10;
        assertThat(round.tap(edge, 200, 1).outcome()).isEqualTo(Outcome.FOUND);
        assertThat(round.tap(100, 200, 2).outcome()).isEqualTo(Outcome.ALREADY_FOUND);
        assertThat(round.mistakes()).isZero();
        assertThat(round.tap(400, 200, 3)).isEqualTo(new DifferenceRound.Tap(Outcome.FOUND, 1));
        assertThat(round.done()).isTrue();
    }

    @Test
    void threeQuickMissesPauseTheTapsForTwoSeconds() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 5);
        assertThat(round.tap(250, 50, 1.0f).outcome()).isEqualTo(Outcome.MISS);
        assertThat(round.tap(250, 50, 2.0f).outcome()).isEqualTo(Outcome.MISS);
        assertThat(round.tap(250, 50, 3.0f).outcome()).isEqualTo(Outcome.MISS_AND_PAUSE);
        assertThat(round.tap(100, 200, 4.0f).outcome()).isEqualTo(Outcome.PAUSED);
        assertThat(round.mistakes()).isEqualTo(3);
        assertThat(round.tap(100, 200, 5.1f).outcome()).isEqualTo(Outcome.FOUND);
    }

    @Test
    void slowMissesDoNotPause() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 5);
        round.tap(250, 50, 0f);
        round.tap(250, 50, 4f);
        assertThat(round.tap(250, 50, 9.5f).outcome()).isEqualTo(Outcome.MISS);
        assertThat(round.mistakes()).isEqualTo(3);
    }

    @Test
    void aHintShowsAnOpenDifferenceAndCountsAsAMistake() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 5);
        round.tap(100, 200, 1);
        assertThat(round.hint()).hasValue(1);
        assertThat(round.mistakes()).isEqualTo(1);
        round.tap(400, 200, 2);
        assertThat(round.hint()).isEmpty();
        assertThat(round.mistakes()).isEqualTo(1);
    }

    @Test
    void hintsRunOut() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 1);
        assertThat(round.hintsLeft()).isEqualTo(1);
        assertThat(round.hint()).hasValue(0);
        assertThat(round.hintsLeft()).isZero();
        assertThat(round.hint()).isEmpty();
        assertThat(round.mistakes()).isEqualTo(1);
        assertThat(DifferenceRound.hintsOf(Level.EASY)).isEqualTo(1);
        assertThat(DifferenceRound.hintsOf(Level.MEDIUM)).isEqualTo(1);
        assertThat(DifferenceRound.hintsOf(Level.HARD)).isEqualTo(2);
        assertThatThrownBy(() -> new DifferenceRound(twoDifferences(), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSecondHintShowsAnotherDifference() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 3);
        assertThat(round.hint()).hasValue(0);
        assertThat(round.hint()).hasValue(1);
        assertThat(round.hint()).hasValue(0); // all were shown: from the start again
    }

    @Test
    void noHints() {
        DifferenceRound round = new DifferenceRound(twoDifferences(), 0);
        assertThat(round.hasHints()).isFalse();
        assertThat(round.hint()).isEmpty();
        assertThat(round.mistakes()).isZero();
    }
}
