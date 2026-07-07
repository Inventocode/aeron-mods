package cn.tohsaka.factory.zstdmc.codec;

import cn.tohsaka.factory.zstdmc.metric.ZstdMetric;
import com.github.luben.zstd.Zstd;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.VarInt;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * Zstd 解压解码器（重写版）。
 * 优化点：
 * 1. 使用 Netty 池化直接缓冲区作为解压目标，避免堆外内存抖动。
 * 2. 严格的安全校验：解压长度、压缩长度边界检查。
 * 3. 错误时正确释放临时缓冲区并抛出 DecoderException，不再吞异常透传原始数据。
 * 4. 输入缓冲区非直接时，原生库场景下复制到直接缓冲以提升效率。
 */
public class ZstdCompressionDecoder extends ByteToMessageDecoder {
    private int threshold;
    private boolean validateDecompressed;
    private static final int MAX_PACKET_SIZE = 16 * 1024 * 1024; // 16 MiB，与原版一致
    private static final int MAX_COMPRESSED_RATIO = 100; // 解压/压缩比上限，防止 zip bomb

    public ZstdCompressionDecoder(int threshold, boolean validateDecompressed) {
        this.threshold = threshold;
        this.validateDecompressed = validateDecompressed;
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        if (in.readableBytes() == 0) {
            return;
        }

        in.markReaderIndex();
        int decompressedLength;
        try {
            decompressedLength = VarInt.read(in);
        } catch (Exception e) {
            // 数据不足，等待下一次 decode
            in.resetReaderIndex();
            return;
        }

        if (decompressedLength == 0) {
            // 未压缩包：直接透传剩余可读字节
            if (in.readableBytes() > 0) {
                out.add(in.readRetainedSlice(in.readableBytes()));
            }
            return;
        }

        // 校验解压长度
        if (decompressedLength < threshold) {
            throw new DecoderException("Zstd: Badly compressed packet - size of " + decompressedLength + " is below threshold of " + threshold);
        }
        if (decompressedLength > MAX_PACKET_SIZE) {
            throw new DecoderException("Zstd: Packet too large (" + decompressedLength + " > " + MAX_PACKET_SIZE + ")");
        }

        int compressedLength = in.readableBytes();
        if (compressedLength <= 0) {
            // 压缩数据尚未到达，回退等待
            in.resetReaderIndex();
            return;
        }

        // 基本 zip-bomb 防护：要求压缩数据至少为解压数据的 1/MAX_COMPRESSED_RATIO
        if (compressedLength * MAX_COMPRESSED_RATIO < decompressedLength) {
            throw new DecoderException("Zstd: Suspicious compression ratio (" + decompressedLength + "/" + compressedLength + ")");
        }

        ByteBuf sourceCopy = null;
        ByteBuf outBuf = null;
        try {
            ByteBuffer source = in.nioBuffer(in.readerIndex(), compressedLength);

            // 原生库偏好直接缓冲
            if (ZstdNativeLoader.isNativeAvailable() && !source.isDirect()) {
                sourceCopy = ctx.alloc().directBuffer(compressedLength);
                in.getBytes(in.readerIndex(), sourceCopy);
                source = sourceCopy.nioBuffer(0, compressedLength);
            }

            outBuf = ctx.alloc().directBuffer(decompressedLength);
            ByteBuffer dest = outBuf.nioBuffer(0, decompressedLength);

            long result = Zstd.decompress(dest, source);
            if (Zstd.isError(result)) {
                throw new DecoderException("Zstd decompression failed: " + Zstd.getErrorName(result));
            }

            int actualDecompressed = (int) result;
            if (validateDecompressed && actualDecompressed != decompressedLength) {
                throw new DecoderException("Zstd: Decompressed size mismatch (expected " + decompressedLength + ", got " + actualDecompressed + ")");
            }

            outBuf.writerIndex(actualDecompressed);
            in.skipBytes(compressedLength);
            out.add(outBuf);
            ZstdMetric.update(ctx, compressedLength, actualDecompressed, 0, 0);
        } catch (Exception e) {
            if (outBuf != null) {
                outBuf.release();
            }
            if (e instanceof DecoderException) {
                throw e;
            }
            throw new DecoderException("Zstd decompression error", e);
        } finally {
            if (sourceCopy != null) {
                sourceCopy.release();
            }
        }
    }

    public void setThreshold(int threshold, boolean validateDecompressed) {
        this.threshold = threshold;
        this.validateDecompressed = validateDecompressed;
    }
}
