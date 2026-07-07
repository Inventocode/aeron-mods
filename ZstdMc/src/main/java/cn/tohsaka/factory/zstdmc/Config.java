package cn.tohsaka.factory.zstdmc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
@SuppressWarnings("ALL")
@EventBusSubscriber(modid = Zstdmc.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // 基础压缩等级（非自适应模式下使用）
    private static final ModConfigSpec.IntValue COMPRESSION_LEVEL = BUILDER.defineInRange("compression_level", 7, 1, 15);

    // 自适应压缩：根据 TPS 动态调整压缩等级，低配手机服务器建议开启
    private static final ModConfigSpec.BooleanValue ADAPTIVE_COMPRESSION = BUILDER.define("adaptive_compression", true);
    private static final ModConfigSpec.DoubleValue LOW_TPS_THRESHOLD = BUILDER.defineInRange("low_tps_threshold", 18.0, 1.0, 20.0);
    private static final ModConfigSpec.DoubleValue CRITICAL_TPS_THRESHOLD = BUILDER.defineInRange("critical_tps_threshold", 15.0, 1.0, 20.0);
    private static final ModConfigSpec.IntValue NORMAL_LEVEL = BUILDER.defineInRange("normal_level", 7, 1, 15);
    private static final ModConfigSpec.IntValue LOW_LEVEL = BUILDER.defineInRange("low_level", 3, 1, 15);
    private static final ModConfigSpec.IntValue CRITICAL_LEVEL = BUILDER.defineInRange("critical_level", 1, 1, 15);

    static final ModConfigSpec SPEC = BUILDER.build();
    private static int level;
    private static boolean adaptiveCompression;
    private static double lowTpsThreshold;
    private static double criticalTpsThreshold;
    private static int normalLevel;
    private static int lowLevel;
    private static int criticalLevel;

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
    }

    public static int getLevel(){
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

    public static boolean isAdaptiveCompression() {
        return adaptiveCompression;
    }
}
