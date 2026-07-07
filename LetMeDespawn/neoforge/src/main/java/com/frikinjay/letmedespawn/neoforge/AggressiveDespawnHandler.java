package com.frikinjay.letmedespawn.neoforge;

import com.frikinjay.letmedespawn.LetMeDespawn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

/**
 * 针对低配/手机服务器的激进怪物消失策略。
 * 仅当配置中 enableAggressiveDespawn = true 时生效。
 */
@EventBusSubscriber(modid = LetMeDespawn.MOD_ID)
public class AggressiveDespawnHandler {

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var config = LetMeDespawn.config;
        if (config == null || !config.isEnableAggressiveDespawn()) {
            return;
        }

        int interval = config.getAggressiveDespawnIntervalTicks();
        if (interval <= 0) {
            return;
        }

        tickCounter++;
        if (tickCounter < interval) {
            return;
        }
        tickCounter = 0;

        double maxDistance = config.getForceDespawnPlayerDistance();
        int maxPerChunk = config.getMaxPersistentMobsPerChunk();

        for (ServerLevel level : event.getServer().getAllLevels()) {
            Map<BlockPos, List<Mob>> persistentMobsByChunk = new HashMap<>();

            // 使用覆盖主世界范围的 AABB 查询已加载怪物
            AABB worldBounds = new AABB(
                    -30000000.0, -2048.0, -30000000.0,
                    30000000.0, 2048.0, 30000000.0
            );
            List<Mob> allMobs = level.getEntitiesOfClass(Mob.class, worldBounds);

            for (Mob mob : allMobs) {
                // 只处理持久化怪物
                if (!mob.isPersistenceRequired()) {
                    continue;
                }
                // 跳过重命名、驯服、拴住的实体
                if (mob.hasCustomName()) {
                    continue;
                }
                if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
                    continue;
                }
                if (mob.getLeashHolder() != null) {
                    continue;
                }

                BlockPos chunkPos = new BlockPos(mob.chunkPosition().x, 0, mob.chunkPosition().z);
                persistentMobsByChunk.computeIfAbsent(chunkPos, k -> new ArrayList<>()).add(mob);

                // 远离玩家的强制消失
                if (maxDistance > 0 && isFarFromAllPlayers(mob, maxDistance)) {
                    despawnMob(mob);
                }
            }

            // 每个区块持久化怪物数量上限
            if (maxPerChunk > 0) {
                for (List<Mob> mobs : persistentMobsByChunk.values()) {
                    if (mobs.size() > maxPerChunk) {
                        // 按离玩家距离排序，优先消失最远的
                        mobs.sort(Comparator.comparingDouble(AggressiveDespawnHandler::nearestPlayerDistanceSqr));
                        for (int i = maxPerChunk; i < mobs.size(); i++) {
                            despawnMob(mobs.get(i));
                        }
                    }
                }
            }
        }
    }

    private static boolean isFarFromAllPlayers(Mob mob, double maxDistance) {
        double maxDistSqr = maxDistance * maxDistance;
        for (Player player : mob.level().players()) {
            if (player.distanceToSqr(mob) < maxDistSqr) {
                return false;
            }
        }
        return true;
    }

    private static double nearestPlayerDistanceSqr(Mob mob) {
        double min = Double.MAX_VALUE;
        for (Player player : mob.level().players()) {
            double dist = player.distanceToSqr(mob);
            if (dist < min) {
                min = dist;
            }
        }
        return min;
    }

    private static void despawnMob(Mob mob) {
        // 如果曾捡起过物品，掉落装备
        if (com.frikinjay.almanac.Almanac.pickedItems) {
            com.frikinjay.letmedespawn.mixin.MobMixin.dropEquipmentOnDiscard(mob);
        }
        mob.discard();
    }
}
