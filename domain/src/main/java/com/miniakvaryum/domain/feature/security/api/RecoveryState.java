package com.miniakvaryum.domain.feature.security.api;

/**
 * The saved secret date that lets parents set a new PIN when they forgot it (D-137). Like the
 * PIN, the date itself is never stored, only a salted hash.
 *
 * @param saltB64               random salt, Base64 encoded
 * @param hashB64               PBKDF2 hash of the date ("2010-06-21") with that salt, Base64 encoded
 * @param iterations            PBKDF2 iteration count that was used for this hash
 * @param lockedUntilGameMillis game time until which a new try is locked after a wrong date; 0 if not locked
 */
public record RecoveryState(String saltB64, String hashB64, int iterations, long lockedUntilGameMillis) {
}
