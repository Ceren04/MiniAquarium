package com.miniakvaryum.android;

import com.miniakvaryum.domain.core.time.Clock;

public final class AndroidClock implements Clock {

    @Override
    public long wallMillis() {
        return System.currentTimeMillis();
    }

    @Override
    public long monotonicNanos() {
        return System.nanoTime();
    }
}
