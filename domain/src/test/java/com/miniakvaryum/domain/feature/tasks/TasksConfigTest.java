package com.miniakvaryum.domain.feature.tasks;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TasksConfigTest {

    @Test
    void titleLimitMustBePositive() {
        assertThatThrownBy(() -> new TasksConfig(0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rewardLimitMustNotBeNegative() {
        assertThatThrownBy(() -> new TasksConfig(1, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
