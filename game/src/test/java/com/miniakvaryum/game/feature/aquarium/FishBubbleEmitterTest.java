package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.JavaRandomSource;
import java.util.List;
import org.junit.jupiter.api.Test;

class FishBubbleEmitterTest {

    private static final double CEILING = 640;

    private final BubbleField field = new BubbleField(new JavaRandomSource(3), CEILING, 9);
    private final FishBubbleEmitter emitter = new FishBubbleEmitter(new JavaRandomSource(4));

    private void run(double seconds, List<FishBubbleEmitter.Source> fish) {
        for (double t = 0; t < seconds; t += 0.1) {
            emitter.update(0.1, fish, field);
        }
    }

    @Test
    void noBubbleBeforeTheFirstDelay() {
        emitter.update(FishBubbleEmitter.MIN_FIRST_DELAY_SECONDS - 0.5,
                List.of(new FishBubbleEmitter.Source("f", 500, 300, 1)), field);
        assertThat(field.bubbles()).isEmpty();
    }

    @Test
    void everyFishBlowsBubblesWithinTheLongestInterval() {
        run(FishBubbleEmitter.MAX_INTERVAL_SECONDS + 0.5, List.of(new FishBubbleEmitter.Source("f", 500, 300, 1)));
        assertThat(field.bubbles()).isNotEmpty();
    }

    @Test
    void bubblesStartAtTheMouthInFrontOfTheFish() {
        run(FishBubbleEmitter.MAX_INTERVAL_SECONDS + 0.5, List.of(new FishBubbleEmitter.Source("r", 500, 300, 1)));
        for (BubbleField.Bubble b : field.bubbles()) {
            assertThat(b.x()).isGreaterThan(500 + FishBubbleEmitter.MOUTH_OFFSET_X - 15);
        }
    }

    @Test
    void aFishFacingLeftBlowsToTheLeft() {
        run(FishBubbleEmitter.MAX_INTERVAL_SECONDS + 0.5, List.of(new FishBubbleEmitter.Source("l", 500, 300, -1)));
        assertThat(field.bubbles()).isNotEmpty();
        for (BubbleField.Bubble b : field.bubbles()) {
            assertThat(b.x()).isLessThan(500 - FishBubbleEmitter.MOUTH_OFFSET_X + 15);
        }
    }

    @Test
    void fishOnlyBlowTheSmallPictures() {
        run(60, List.of(new FishBubbleEmitter.Source("a", 500, 100, 1), new FishBubbleEmitter.Source("b", 700, 100, -1)));
        // the field removes bubbles at the surface, so look at what exists while fish keep blowing
        for (BubbleField.Bubble b : field.bubbles()) {
            assertThat(b.variant()).isGreaterThanOrEqualTo(5);
        }
    }

    @Test
    void severalFishDoNotBlowInStep() {
        List<FishBubbleEmitter.Source> fish = List.of(
                new FishBubbleEmitter.Source("a", 100, 100, 1), new FishBubbleEmitter.Source("b", 300, 100, 1),
                new FishBubbleEmitter.Source("c", 500, 100, 1), new FishBubbleEmitter.Source("d", 700, 100, 1));
        // with random start delays the first puffs of four fish almost never fall into the same 0.1 s step
        int puffSteps = 0;
        for (int i = 0; i < 120; i++) {
            int before = field.bubbles().size();
            emitter.update(0.1, fish, field);
            if (field.bubbles().size() > before) {
                puffSteps++;
            }
        }
        assertThat(puffSteps).isGreaterThan(1);
    }
}
