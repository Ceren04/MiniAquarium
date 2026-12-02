package com.miniakvaryum.domain.feature.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class SecurityConfigTest {

    @Test
    void eachNumericSettingMustBePositive() {
        assertThatThrownBy(() -> new SecurityConfig(0, 1, 1, List.of(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SecurityConfig(1, 0, 1, List.of(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SecurityConfig(1, 1, 0, List.of(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lockoutScheduleMustNotBeEmpty() {
        assertThatThrownBy(() -> new SecurityConfig(1, 1, 1, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
