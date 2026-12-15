package com.uxplima.skills.application.port;

import java.time.ZonedDateTime;

public interface Clock {

    long millis();

    ZonedDateTime now();
}
