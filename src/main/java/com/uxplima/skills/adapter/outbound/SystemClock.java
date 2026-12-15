package com.uxplima.skills.adapter.outbound;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import com.uxplima.skills.application.port.Clock;

public final class SystemClock implements Clock {

    @Override
    public long millis() {
        return System.currentTimeMillis();
    }

    @Override
    public ZonedDateTime now() {
        return ZonedDateTime.now(ZoneId.systemDefault());
    }
}
