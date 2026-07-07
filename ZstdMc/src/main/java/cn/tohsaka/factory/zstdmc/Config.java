package cn.tohsaka.factory.zstdmc;

import cn.tohsaka.factory.zstdmc.codec.ZstdNativeLoader;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@SuppressWarnings("ALL")
@EventBusSubscriber(modid = Zstdmc.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // 基础压缩等级（非自适应或原生正常时使用）
    private static final ModConfigSpec.IntValue COMPRESSION_LEVEL = BUILDER.defineInRange("compression_level", 7, 1, 15);

    // 自适应压缩总开关
    private static final ModConfigSpec.BooleanValue ADAPTIVE_COMPRESSION = BUILDER.define("adaptive_compression", true);

    // TPS 阈值
    private static final ModConfigSpec.DoubleValue LOW_TPS_THRESHOLD = BUILDER.defineInRange("low_tps_threshold", 18.0, 1.0, 20.0);
    private static final ModConfigSpec.DoubleValue CRITICAL_TPS_THRESHOLD = BUILDER.defineInRange("critical_tps_threshold", 15.0, 1.0, 20.0);

    // 压缩等级
    private static final ModConfigSpec.IntValue NORMAL_LEVEL = BUILDER.defineInRange("normal_level", 7, 1, 15);
    private static final ModConfigSpec.IntValue LOW_LEVEL = BUILDER.defineInRange("low_level", 3, 1, 15);
    private static final ModConfigSpec.IntValue CRITICAL_LEVEL = BUILDER.defineInRange("critical_level", 1, 1, 15);

    // 低内存/ARM 手机服务器专用覆盖
    private static final ModConfigSpec.BooleanValue LOW_MEMORY_OVERRIDE = BUILDER.define("low_memory_override", true);
    private static final ModConfigSpec.IntValue LOW_MEMORY_LEVEL = BUILDER.defineInRange("low_memory_level", 2, 1, 15);
    private static final ModConfigSpec.DoubleValue LOW_MEMORY_THRESHOLD_GB = BUILDER.defineInRange("low_memory_threshold_gb", 4.0, 0.5, 16.0);

    // Java 回退（无原生库）时强制降低等级，避免纯 Java Zstd 吃掉过多 CPU
    private static final ModConfigSpec.BooleanValue JAVA_FALLBACK_OVERRIDE = BUILDER.define("java_fallback_override", true);
    private static final ModConfigSpec.IntValue JAVA_FALLBACK_LEVEL = BUILDER.defineInRange("java_fallback_level", 3, 1, 15);

    static final ModConfigSpec SPEC = BUILDER.build();
    private static int level;
    private static boolean adaptiveCompression;
    private static double lowTpsThreshold;
    private static double criticalTpsThreshold;
    private static int normalLevel;
    private static int lowLevel;
    private static int criticalLevel;
    private static boolean lowMemoryOverride;
    private static int lowMemoryLevel;
    private static double lowMemoryThresholdGb;
    private static boolean javaFallbackOverride;
    private static int javaFallbackLevel;

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        level = COMPRESSION_LEVEL.get();
        adaptiveCompression = ADAPTIVE_COMPRESSION.get();
        lowTpsThreshold = LOW_TPS_THRESHOLD.get();
        criticalTpsThreshold = CRITICAL_TPS_THRESHOLD.get();
        normalLevel = NORMAL_LEVEL.get();
        lowLevel = LOW_LEVEL.get();
        criticalLevel = CRITICAL_LEVEL.get();
        lowMemoryOverride = LOW_MEMORY_OVERRIDE.get();
        lowMemoryLevel = LOW_MEMORY_LEVEL.get();
        lowMemoryThresholdGb = LOW_MEMORY_THRESHOLD_GB.get();
        javaFallbackOverride = JAVA_FALLBACK_OVERRIDE.get();
        javaFallbackLevel = JAVA_FALLBACK_LEVEL.get();
    }

    public static int getLevel(){
        // Java 回退：无原生库时 CPU 压力大，强制降等级
        if (javaFallbackOverride && !ZstdNativeLoader.isNativeAvailable()) {
            return javaFallbackLevel;
        }

        // 低内存环境：无论 TPS 如何都使用低等级，减少 CPU 占用
        if (lowMemoryOverride && isLowMemoryEnvironment()) {
            return lowMemoryLevel;
        }

        if (adaptiveCompression) {
            double tps = ServerPerformanceMonitor.getCurrentTps();
            if (tps <= criticalTpsThreshold) {
                return criticalLevel;
            } else if (tps <= lowTpsThreshold) {
                return lowLevel;
            } else {
                return normalLevel;
            }
        }
        return level;
    }

    private static boolean isLowMemoryEnvironment() {
        long maxMemory = Runtime.getRuntime().maxMemory();
        long thresholdBytes = (long) (lowMemoryThresholdGb * 1024 * 1024 * 1024);
        return maxMemory > 0 && maxMemory < thresholdBytes;
    }

    public static boolean isAdaptiveCompression() {
        return adaptiveCompression;
    }

    public static boolean isLowMemoryOverride() {
        return lowMemoryOverride;
    }

    public static boolean isJavaFallbackOverride() {
        return javaFallbackOverride;
    }
}
