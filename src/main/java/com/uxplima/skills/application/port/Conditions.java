package com.uxplima.skills.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface Conditions {

    boolean pass(UUID player, List<String> conditions);

    Optional<String> firstFailure(UUID player, List<String> conditions);
}
