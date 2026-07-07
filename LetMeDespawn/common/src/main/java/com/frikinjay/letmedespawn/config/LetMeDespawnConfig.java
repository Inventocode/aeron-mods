package com.frikinjay.letmedespawn.config;

import com.frikinjay.almanac.Almanac;
import com.frikinjay.letmedespawn.LetMeDespawn;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LetMeDespawnConfig {
    private Set<String> mobNames = new HashSet<>(List.of("corpse:corpse"));

    // 以下为手机/低配服务器优化的可选配置，默认关闭以保持原版行为
    private boolean enableAggressiveDespawn = false;
    private int aggressiveDespawnIntervalTicks = 600;
    private double forceDespawnPlayerDistance = 64.0;
    private int maxPersistentMobsPerChunk = 4;

    public Set<String> getMobNames() {
        return mobNames;
    }

    public void addMobName(String mobName) {
        mobNames.add(mobName);
        save();
    }

    public void removeMobName(String mobName) {
        mobNames.remove(mobName);
        save();
    }

    public boolean isEnableAggressiveDespawn() {
        return enableAggressiveDespawn;
    }

    public int getAggressiveDespawnIntervalTicks() {
        return aggressiveDespawnIntervalTicks;
    }

    public double getForceDespawnPlayerDistance() {
        return forceDespawnPlayerDistance;
    }

    public int getMaxPersistentMobsPerChunk() {
        return maxPersistentMobsPerChunk;
    }

    public static LetMeDespawnConfig load() {
        return Almanac.loadConfig(LetMeDespawn.CONFIG_FILE, LetMeDespawnConfig.class);
    }

    public void save() {
        Almanac.saveConfig(LetMeDespawn.CONFIG_FILE, this);
    }
}