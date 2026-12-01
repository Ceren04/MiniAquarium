package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.core.util.JavaRandomSource;
import org.junit.jupiter.api.Test;

class BubbleFieldTest {

    private static final double CEILING = 640;

    private BubbleField field() {
        return new BubbleField(new JavaRandomSource(1), CEILING, 9);
    }

    @Test
    void bubbleRisesAndSwaysAroundItsStartX() {
        BubbleField field = field();
        assertThat(field.spawn(300, 100, 4)).isTrue();
        BubbleField.Bubble bubble = field.bubbles().get(0);
        double lastY = bubble.y();
        for (int i = 0; i < 100; i++) {
            field.update(0.05);
            assertThat(bubble.y()).isGreaterThan(lastY);
            assertThat(Math.abs(bubble.x() - 300)).isLessThanOrEqualTo(12.0 + 1e-9);
            lastY = bubble.y();
        }
    }

    @Test
    void bubbleIsRemovedAtTheSurface() {
        BubbleField field = field();
        field.spawn(300, 600, 0);
        for (int i = 0; i < 200 && !field.bubbles().isEmpty(); i++) {
            field.update(0.1);
        }
        assertThat(field.bubbles()).isEmpty();
    }

    @Test
    void bubbleFadesInAndFadesOutNearTheSurface() {
        BubbleField field = field();
        field.spawn(300, 100, 3);
        BubbleField.Bubble bubble = field.bubbles().get(0);
        assertThat(bubble.alpha()).isEqualTo(0.0);
        field.update(BubbleField.FADE_IN_SECONDS);
        assertThat(bubble.alpha()).isCloseTo(1.0, within(1e-9));
        BubbleField high = field();
        high.spawn(300, CEILING - 1, 3);
        high.update(1.0 / 1000);
        assertThat(high.bubbles().get(0).alpha()).isLessThan(0.05);
    }

    @Test
    void biggerBubblesRiseFasterOnAverage() {
        double big = averageRise(0);
        double small = averageRise(8);
        assertThat(big).isGreaterThan(small);
    }

    private double averageRise(int variant) {
        BubbleField field = new BubbleField(new JavaRandomSource(7), CEILING, 9);
        double total = 0;
        int n = 40;
        for (int i = 0; i < n; i++) {
            field.spawn(100, 100, variant);
        }
        field.update(1.0);
        for (BubbleField.Bubble b : field.bubbles()) {
            total += b.y() - 100;
        }
        return total / n;
    }

    @Test
    void neverMoreThanTheLimitAndNothingAboveTheSurface() {
        BubbleField field = field();
        for (int i = 0; i < BubbleField.MAX_BUBBLES + 20; i++) {
            field.spawn(100, 100, 2);
        }
        assertThat(field.bubbles()).hasSize(BubbleField.MAX_BUBBLES);
        assertThat(new BubbleField(new JavaRandomSource(1), CEILING, 9).spawn(100, CEILING, 2)).isFalse();
    }

    @Test
    void variantIsClampedIntoTheRange() {
        BubbleField field = field();
        field.spawn(1, 1, 99);
        field.spawn(1, 1, -5);
        assertThat(field.bubbles().get(0).variant()).isEqualTo(8);
        assertThat(field.bubbles().get(1).variant()).isEqualTo(0);
    }

    @Test
    void sameSeedGivesTheSameBubbles() {
        BubbleField a = new BubbleField(new JavaRandomSource(5), CEILING, 9);
        BubbleField b = new BubbleField(new JavaRandomSource(5), CEILING, 9);
        a.spawn(10, 10, 3);
        b.spawn(10, 10, 3);
        a.update(1);
        b.update(1);
        assertThat(a.bubbles().get(0).x()).isEqualTo(b.bubbles().get(0).x());
        assertThat(a.bubbles().get(0).y()).isEqualTo(b.bubbles().get(0).y());
    }

    @Test
    void zeroVariantsAreRejected() {
        assertThatThrownBy(() -> new BubbleField(new JavaRandomSource(1), CEILING, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
