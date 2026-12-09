package com.miniakvaryum.game.core.ui;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class UiMotionTest {

    @AfterEach
    void reset() {
        UiMotion.setReduced(false);
    }

    @Test
    void reducedMotionCanBeEnabledAndDisabled() {
        UiMotion.setReduced(true);
        assertThat(UiMotion.reduced()).isTrue();

        UiMotion.setReduced(false);
        assertThat(UiMotion.reduced()).isFalse();
    }
}
