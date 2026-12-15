package com.uxplima.skills.application.port;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@FunctionalInterface
public interface Actions {

    void run(UUID player, List<String> lines, Map<String, ?> values);
}
