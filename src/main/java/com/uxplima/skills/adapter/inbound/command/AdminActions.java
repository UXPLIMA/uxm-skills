package com.uxplima.skills.adapter.inbound.command;

import com.uxplima.uxmlib.command.Sender;

public interface AdminActions {

    void reloadContent();

    void give(Sender sender, String player, String skill, long amount);

    void take(Sender sender, String player, String skill, long amount);

    void set(Sender sender, String player, String skill, long amount);

    void setLevel(Sender sender, String player, String skill, int level);

    void addLevels(Sender sender, String player, String skill, int levels);

    void resetSkill(Sender sender, String player, String skill);

    void resetAll(Sender sender, String player);

    void warnAboutWipe(Sender sender, String word);

    void wipe(Sender sender);

    void boost(Sender sender, String player, double multiplier, int minutes);

    void boostServer(Sender sender, double multiplier, int minutes);

    void clearBoosts(Sender sender);

    void backup(Sender sender);

    void restore(Sender sender, String file);

    void inspect(Sender sender, String player);

    void diagnose(Sender sender);

    void importFrom(Sender sender, String folder);

    void addModifier(Sender sender, String player, String stat, String id, double amount, int minutes);

    void removeModifier(Sender sender, String player, String stat, String id);

    void markHeldItem(Sender sender, double multiplier);

    void printCurves(Sender sender);

    void markHeldItemSkill(Sender sender, String skill, double multiplier);

    void markHeldItemStat(Sender sender, String stat, double amount);

    void recalculate(Sender sender);
}
