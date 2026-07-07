package cn.tohsaka.factory.zstdmc.codec;

import cn.tohsaka.factory.zstdmc.Config;
import cn.tohsaka.factory.zstdmc.metric.ZstdMetric;
import com.github.luben.zstd.Zstd;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import net.minecraft.network.VarInt;

import java.nio.ByteBuffer;

/**
 * Zstd 压缩编码器（重写版）。
 * 优化点：
 * 1. 优先使用原生 Zstd；输入非直接缓冲区时先复制到直接缓冲区，提升原生库效率。
 * 2. 压缩等级带滞后策略，避免 TPS 抖动导致等级频繁跳变。
 * 3. 小包/不可压缩包直接透传，减少 CPU 浪费。
 * 4. 输出仍直接写入 Netty 缓冲区，避免额外拷贝。
 */
public class ZstdCompressionEncoder extends MessageToByteEncoder<ByteBuf> {
    private int threshold;
    private int currentLevel = -1;
    private long lastLevelUpdate = 0;
    private static final long LEVEL_HOLD_MILLIS = 500; // 至少 500ms 才允许变更等级
    private static final int SMALL_PACKET_CUTOFF = 64; // 小于 64 字节直接透传

    public ZstdCompressionEncoder(int threshold) {
        this.threshold = threshold;
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, ByteBuf msg, ByteBuf out) throws Exception {
        int readableBytes = msg.readableBytes();
        if (readableBytes == 0) {
            VarInt.write(out, 0);
            return;
        }

        // 小包直接透传：低于阈值或极小数据压缩收益极低
        if (readableBytes < threshold || readableBytes < SMALL_PACKET_CUTOFF) {
            VarInt.write(out, 0);
            out.writeBytes(msg);
            return;
        }

        int level = resolveCompressionLevel();
        ByteBuffer source = msg.nioBuffer(msg.readerIndex(), readableBytes);
        ByteBuf sourceCopy = null;

        // 原生库对直接缓冲区效率更高；若当前为堆缓冲区且原生可用，复制到池化直接缓冲区
        if (ZstdNativeLoader.isNativeAvailable() && !source.isDirect()) {
            sourceCopy = ctx.alloc().directBuffer(readableBytes);
            msg.getBytes(msg.readerIndex(), sourceCopy);
            source = sourceCopy.nioBuffer(0, readableBytes);
        }

        try {
            int maxCompressedSize = (int) Zstd.compressBound(readableBytes);

            // 先写入解压长度（VarInt），随后紧跟压缩数据
            int lengthMarkerSize = varIntSize(readableBytes);
            out.ensureWritable(lengthMarkerSize + maxCompressedSize);
            VarInt.write(out, readableBytes);

            ByteBuffer dest = out.nioBuffer(out.writerIndex(), out.writableBytes());
            int compressedSize = Zstd.compress(dest, source, level);

            // 压缩后反而更大或几乎无收益：回退为透传
            if (compressedSize >= readableBytes - 8) {
                out.writerIndex(out.writerIndex() - lengthMarkerSize);
                VarInt.write(out, 0);
                out.writeBytes(msg);
                ZstdMetric.update(ctx, readableBytes, 0, 0, 0);
                return;
            }

            out.writerIndex(out.writerIndex() + compressedSize);
            ZstdMetric.update(ctx, 0, 0, readableBytes, compressedSize);
        } finally {
            if (sourceCopy != null) {
                sourceCopy.release();
            }
        }
    }

    private int resolveCompressionLevel() {
        long now = System.currentTimeMillis();
        if (now - lastLevelUpdate < LEVEL_HOLD_MILLIS) {
            if (currentLevel == -1) {
                currentLevel = Config.getLevel();
            }
            return currentLevel;
        }
        lastLevelUpdate = now;
        currentLevel = Config.getLevel();
        return currentLevel;
    }

    private static int varIntSize(int value) {
        int size = 0;
        while ((value & -128) != 0) {
            value >>>= 7;
            size++;
        }
        return size + 1;
    }

    public int getThreshold() {
        return this.threshold;
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }
}
