package com.github.tartaricacid.netmusic.client.audio;

import com.github.tartaricacid.netmusic.NetMusic;
import com.github.tartaricacid.netmusic.client.api.AudioStreamHandlerManager;
import com.github.tartaricacid.netmusic.config.GeneralConfig;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author SQwatermark
 */
public class NetMusicAudioStream implements AudioStream {
    private static final ExecutorService AUDIO_STREAM_EXECUTOR = Executors.newFixedThreadPool(
            2,
            r -> {
                Thread t = new Thread(r, "NetMusic-AudioStream-Downloader");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }
    );

    // 低内存/手机端：限制缓冲池大小，避免音频播放期间占用过多堆内存
    private static final int MAX_BUFFER_POOL_SIZE = Math.max(4, Runtime.getRuntime().availableProcessors() * 2);
    private static final int PRELOAD_BUFFER_COUNT = 3;
    private static final int ASYNC_LOAD_BUFFER_COUNT = 2;
    private static final int LOW_MEMORY_THRESHOLD = 2 * 1024 * 1024 * 1024; // 2GB

    private final AudioInputStream stream;
    private final int frameSize;
    private final byte[] frame;
    private final int streamingBufferSize;
    private final ConcurrentLinkedQueue<ByteBuffer> audioDataQueue = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<ByteBuffer> freeBufferPool = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean loading = new AtomicBoolean(false);
    private final boolean lowMemory;

    private volatile Throwable failed;

    public NetMusicAudioStream(URL url) throws UnsupportedAudioFileException, IOException {
        AudioInputStream originalInputStream = AudioStreamHandlerManager.handle(url);
        AudioFormat originalFormat = originalInputStream.getFormat();
        AudioFormat targetFormat = getTargetPCMAudioFormat(originalFormat);
        AudioInputStream targetInputStream = AudioSystem.getAudioInputStream(targetFormat, originalInputStream);

        if (GeneralConfig.ENABLE_STEREO.get()) {
            targetFormat = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, originalFormat.getSampleRate(), 16,
                    1, 2, originalFormat.getSampleRate(), false);
        } else {
            targetFormat = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, originalFormat.getSampleRate(), 16,
                    2, 4, originalFormat.getSampleRate(), false);
        }

        this.stream = AudioSystem.getAudioInputStream(targetFormat, targetInputStream);
        this.frameSize = stream.getFormat().getFrameSize();
        this.frame = new byte[frameSize];
        this.streamingBufferSize = calculateBufferSize(stream.getFormat(), 1);
        this.lowMemory = Runtime.getRuntime().maxMemory() > 0 && Runtime.getRuntime().maxMemory() < LOW_MEMORY_THRESHOLD;
        pumpBuffers(PRELOAD_BUFFER_COUNT);
    }

    private static int calculateBufferSize(AudioFormat format, int seconds) {
        float bytesPerSample = format.getSampleSizeInBits() / 8f;
        int channels = format.getChannels();
        float sampleRate = format.getSampleRate();

        return (int) (seconds * bytesPerSample * channels * sampleRate);
    }

    private ByteBuffer acquireBuffer() {
        ByteBuffer buffer = freeBufferPool.poll();
        if (buffer == null) {
            return BufferUtils.createByteBuffer(streamingBufferSize);
        }
        buffer.clear();
        return buffer;
    }

    private void releaseBuffer(ByteBuffer buffer) {
        if (buffer == null || buffer.capacity() != streamingBufferSize) {
            return;
        }
        if (freeBufferPool.size() < MAX_BUFFER_POOL_SIZE) {
            buffer.clear();
            freeBufferPool.offer(buffer);
        }
    }

    public void pumpBuffers(int readCount) {
        try {
            for (int i = 0; i < readCount; i++) {
                ByteBuffer byteBuffer = acquireBuffer();
                int count;
                int bytesRead = 0;
                do {
                    count = this.stream.read(frame);
                    if (count != -1) {
                        byteBuffer.put(frame, 0, count);
                        bytesRead += count;
                    }
                } while (count != -1 && bytesRead + frameSize <= streamingBufferSize);

                if (byteBuffer.position() > 0) {
                    byteBuffer.flip();
                    audioDataQueue.offer(byteBuffer);
                } else {
                    // 空缓冲归还池，避免浪费
                    releaseBuffer(byteBuffer);
                }

                if (count == -1) {
                    break;
                }
            }
        } catch (Throwable e) {
            NetMusic.LOGGER.error("Failed to read audio stream", e);
            this.failed = e;
            try {
                this.stream.close();
            } catch (IOException ignore) {}
        }
    }

    private AudioFormat getTargetPCMAudioFormat(AudioFormat originalFormat) {
        int sampleSizeInBits = originalFormat.getSampleSizeInBits();
        if (sampleSizeInBits == AudioSystem.NOT_SPECIFIED) {
            // mp3 没有位深, 默认转换为 16 位深
            sampleSizeInBits = 16;
        }
        int frameSize = (sampleSizeInBits / 8) * originalFormat.getChannels();
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, originalFormat.getSampleRate(), sampleSizeInBits,
                originalFormat.getChannels(), frameSize, originalFormat.getSampleRate(), false);
    }

    @Override
    public AudioFormat getFormat() {
        return stream.getFormat();
    }

    private void loadAudioData() {
        // 低内存环境下减少预加载阈值，降低峰值内存占用
        int preloadThreshold = lowMemory ? 2 : 4;
        if (failed == null && audioDataQueue.size() < preloadThreshold && loading.compareAndSet(false, true)) {
            AUDIO_STREAM_EXECUTOR.submit(() -> {
                try {
                    pumpBuffers(ASYNC_LOAD_BUFFER_COUNT);
                } finally {
                    loading.set(false);
                }
            });
        }
    }

    /**
     * 从流中读取音频数据，并返回一个最多包含指定字节数的字节缓冲区。
     * 该方法从流中读取音频帧并将其添加到输出缓冲区，直到缓冲区至少
     * 包含指定数量的字节或到达流的末尾。
     *
     * @param size 要读取的最大字节数
     * @return 字节缓冲区，最多包含要读取的指定字节数
     * @throws IOException 如果在读取音频数据时发生I/O错误
     */
    @Override
    public ByteBuffer read(int size) {
        // 预载音频数据
        loadAudioData();
        // 如果队列中的数据不足以满足请求的大小, 返回 null
        if (size <= 0 || (float) size / streamingBufferSize > audioDataQueue.size()) {
            return null;
        }

        int bytesToRead = size;
        ByteBuffer byteBuffer = BufferUtils.createByteBuffer(size);
        do {
            ByteBuffer buffer = audioDataQueue.peek();
            if (buffer == null) {
                break;
            }
            if (buffer.remaining() <= bytesToRead) {
                bytesToRead -= buffer.remaining();
                byteBuffer.put(buffer);
                audioDataQueue.poll();
                // 完整消费的缓冲归还池，减少 GC 压力
                releaseBuffer(buffer);
            } else {
                int oldLimit = buffer.limit();
                buffer.limit(buffer.position() + bytesToRead);
                byteBuffer.put(buffer);
                buffer.limit(oldLimit);
                bytesToRead = 0;
            }
        } while (bytesToRead > 0);
        byteBuffer.flip();
        // 返回包含读取数据的 ByteBuffer
        return byteBuffer;
    }

    @Override
    public void close() throws IOException {
        try {
            stream.close();
        } finally {
            // 清空队列与缓冲池，避免流关闭后仍占用内存
            ByteBuffer buffer;
            while ((buffer = audioDataQueue.poll()) != null) {
                releaseBuffer(buffer);
            }
            freeBufferPool.clear();
        }
    }
}
