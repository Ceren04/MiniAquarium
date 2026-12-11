package com.miniakvaryum.android;

import com.miniakvaryum.domain.core.time.BootIdProvider;
import java.util.Optional;

public final class AndroidBootIdProvider implements BootIdProvider {

    @Override
    public Optional<String> currentBootId() {
        return Optional.empty();
    }
}
