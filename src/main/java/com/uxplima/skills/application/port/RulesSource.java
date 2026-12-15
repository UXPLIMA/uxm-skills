package com.uxplima.skills.application.port;

import java.util.Map;
import java.util.Set;

import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarmSettings;
import com.uxplima.skills.domain.boost.BoostCalendar;
import com.uxplima.skills.domain.boost.Multipliers;
import com.uxplima.skills.domain.resource.ResourceCatalogue;
import com.uxplima.skills.domain.source.SourceCatalogue;

public interface RulesSource {

    SkillCatalogue catalogue();

    SourceCatalogue sources();

    ResourceCatalogue resources();

    AntiFarmSettings antiFarm();

    Multipliers multipliers();

    BoostCalendar calendar();

    default com.uxplima.skills.domain.points.PointRules points() {
        return com.uxplima.skills.domain.points.PointRules.off();
    }

    Map<String, Integer> specialisationNodes();

    int specialisationDefault();

    java.util.List<String> levelUpActions();

    java.util.List<String> capstoneActions();

    boolean cancelledEventsPay();

    Set<SkillId> chosenSkills(java.util.UUID player);
}
