package cn.tohsaka.factory.zstdmc;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;


/**
 * 轻量级服务端性能监控器，用于根据 TPS 动态调整 Zstd 压缩等级。
 * 专为低内存/ARM 手机服务器设计。
 */
@EventBusSubscriber(modid = Zstdmc.MODID)
public class ServerPerformanceMonitor {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final long NANOS_PER_TICK = 50_000_000L; // 20 TPS
    private static final int SAMPLE_WINDOW_TICKS = 40; // 2 秒一个采样窗口

    private static MinecraftServer server;
    private static long lastTickTime = System.nanoTime();
    private static double currentTps = 20.0;
    private static int tickCounter = 0;
    private static long windowStartTime = System.nanoTime();
    private static long windowTickNanos = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (server == null) {
            server = event.getServer();
        }

        long now = System.nanoTime();
        long elapsed = now - lastTickTime;
        lastTickTime = now;

        // 单个 tick 耗时累加
        windowTickNanos += Math.min(elapsed, NANOS_PER_SECOND); // 防止卡顿导致异常值
        tickCounter++;

        if (tickCounter >= SAMPLE_WINDOW_TICKS) {
            long windowElapsed = now - windowStartTime;
            // TPS = 理论上应完成的 tick 数 / 实际消耗时间
            double expectedTicks = (double) windowElapsed / NANOS_PER_TICK;
            currentTps = Math.min(20.0, (SAMPLE_WINDOW_TICKS / expectedTicks) * 20.0);

            // 重置窗口
            tickCounter = 0;
            windowTickNanos = 0;
            windowStartTime = now;
        }
    }

    /**
     * 获取最近一个采样窗口的平均 TPS，范围 [0, 20]。
     */
    public static double getCurrentTps() {
        return currentTps;
    }

    public static MinecraftServer getServer() {
        return server;
    }
}
