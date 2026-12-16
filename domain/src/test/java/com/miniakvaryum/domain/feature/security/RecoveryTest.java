package com.miniakvaryum.domain.feature.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.security.api.ParentAccessException;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.security.api.PinService;
import com.miniakvaryum.domain.feature.security.api.VerifyResult;
import com.miniakvaryum.domain.feature.security.api.VerifyStatus;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A forgotten PIN: the secret date lets parents set a new PIN (D-137). */
class RecoveryTest {

    private static final SecurityConfig CONFIG = new SecurityConfig(4, 5, 1_000, List.of(30, 60, 300, 900));
    private static final LocalDate WEDDING = LocalDate.of(2010, 6, 21);

    private final TestGame game = new TestGame();
    private GameSession session;
    private PinService pins;
    private ParentSession parent;

    @BeforeEach
    void setUp() {
        session = game.start(new SecurityFeature(CONFIG));
        pins = session.get(PinService.class);
        parent = session.get(ParentSession.class);
        pins.setPin("1234");
    }

    private void setWedding() {
        parent.unlock("1234");
        parent.setRecovery(WEDDING);
        parent.lock();
    }

    @Test
    void theSecretDateIsSetOnlyInTheOpenParentArea() {
        assertThat(pins.hasRecovery()).isFalse();
        assertThatThrownBy(() -> parent.setRecovery(WEDDING)).isInstanceOf(ParentAccessException.class);

        setWedding();

        assertThat(pins.hasRecovery()).isTrue();
        // Only a salted hash is kept, never the date itself.
        assertThat(pins.recoveryState().orElseThrow().hashB64()).doesNotContain("2010");
    }

    @Test
    void theRightDateAllowsANewPin() {
        setWedding();

        assertThat(pins.checkRecovery(WEDDING).status()).isEqualTo(VerifyStatus.OK);
        pins.replacePinAfterRecovery("5678");

        assertThat(pins.verify("1234").status()).isEqualTo(VerifyStatus.WRONG);
        assertThat(pins.verify("5678").status()).isEqualTo(VerifyStatus.OK);
        assertThat(pins.hasRecovery()).isTrue();
        // One right date allows one new PIN only.
        assertThatThrownBy(() -> pins.replacePinAfterRecovery("1111")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aNewPinNeedsTheRightDateFirst() {
        setWedding();

        assertThatThrownBy(() -> pins.replacePinAfterRecovery("5678")).isInstanceOf(IllegalStateException.class);
        assertThat(pins.verify("1234").status()).isEqualTo(VerifyStatus.OK);
    }

    @Test
    void oneWrongDateLocksForThirtySeconds() {
        setWedding();

        VerifyResult wrong = pins.checkRecovery(WEDDING.plusDays(1));
        assertThat(wrong.status()).isEqualTo(VerifyStatus.LOCKED);
        assertThat(wrong.lockedRemainingMillis()).isEqualTo(30_000L);

        // While locked, not even the right date is checked.
        game.clock.advanceMillis(29_999);
        assertThat(pins.checkRecovery(WEDDING).status()).isEqualTo(VerifyStatus.LOCKED);
        game.clock.advanceMillis(1);
        assertThat(pins.checkRecovery(WEDDING).status()).isEqualTo(VerifyStatus.OK);
    }

    @Test
    void withoutASecretDateThereIsNoRecovery() {
        assertThat(pins.checkRecovery(WEDDING).status()).isEqualTo(VerifyStatus.NOT_SET);
    }

    @Test
    void theSecretDateAndItsLockAreSaved() {
        setWedding();
        pins.checkRecovery(WEDDING.minusYears(1));
        session.saveNow();

        PinService later = game.start(new SecurityFeature(CONFIG)).get(PinService.class);

        assertThat(later.hasRecovery()).isTrue();
        assertThat(later.checkRecovery(WEDDING).status()).isEqualTo(VerifyStatus.LOCKED);
    }
}
