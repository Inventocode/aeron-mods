package cn.tohsaka.factory.zstdmc.codec;

import cn.tohsaka.factory.zstdmc.Zstdmc;
import com.github.luben.zstd.util.Native;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 负责加载 Zstd 原生库。
 * 原生库失败时自动回退到 Java 实现，但会明显提示性能差异。
 */
public final class ZstdNativeLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(ZstdNativeLoader.class);
    private static volatile boolean nativeAvailable = false;
    private static volatile boolean attempted = false;

    private ZstdNativeLoader() {}

    public static synchronized void tryLoad() {
        if (attempted) {
            return;
        }
        attempted = true;

        // 不要显式禁用原生库；优先尝试加载。
        // 某些 Android/ARM 环境可能不支持特定原生库，此时捕获异常并回退。
        try {
            Native.load();
            nativeAvailable = true;
            LOGGER.info("[{}] Zstd native library loaded successfully.", Zstdmc.MODID);
        } catch (Throwable t) {
            nativeAvailable = false;
            LOGGER.warn("[{}] Failed to load Zstd native library, falling back to Java implementation. " +
                    "Compression performance will be significantly reduced on low-end servers.", Zstdmc.MODID, t);
        }
    }

    public static boolean isNativeAvailable() {
        if (!attempted) {
            tryLoad();
        }
        return nativeAvailable;
    }
}
