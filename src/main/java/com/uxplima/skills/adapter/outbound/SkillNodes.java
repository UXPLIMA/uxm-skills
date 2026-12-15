package com.uxplima.skills.adapter.outbound;

import java.util.Collection;
import java.util.Objects;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

import com.uxplima.skills.domain.Skill;

public final class SkillNodes {

    private SkillNodes() {}

    public static void declare(PluginManager manager, Collection<Skill> skills) {
        Objects.requireNonNull(manager, "manager");
        Objects.requireNonNull(skills, "skills");
        for (Skill skill : skills) {
            String node = skill.earnPermission();
            if (manager.getPermission(node) == null) {
                manager.addPermission(
                        new Permission(node, "Earn in " + skill.id().value(), PermissionDefault.TRUE));
            }
        }
    }
}
