package com.uxplima.skills.api;

import java.util.List;

public interface SkillsPublication {

    int VERSION = 1;

    int version();

    List<PublishedSource> sources();

    List<String> skills();

    int levelOf(java.util.UUID player, String skill);

    int totalLevelOf(java.util.UUID player);
}
