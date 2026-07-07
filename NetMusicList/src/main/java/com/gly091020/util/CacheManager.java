package com.gly091020.util;

import com.github.tartaricacid.netmusic.NetMusic;
import com.gly091020.NetMusicList;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@ApiStatus.Experimental
public class CacheManager {
    // LRU + 过期缓存：使用 LinkedHashMap 按访问顺序排序，并记录写入时间戳
    private static final Map<String, CacheEntry> musicCache = new LinkedHashMap<>(16, 0.75f, true);
    private static final Gson GSON = new Gson();
    private static final ExecutorService EXECUTOR_SERVICE = Executors.newFixedThreadPool(
            Math.max(2, Runtime.getRuntime().availableProcessors()),
            r -> {
                Thread t = new Thread(r, "NetMusicList-Cache-Downloader");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }
    );
    public static final String DIR_NAME = "netMusicListCache";
    public static final String INDEX_FILE_NAME = "index.json";
    public static Path PATH = FMLPaths.CONFIGDIR.get().resolve(DIR_NAME);
    public static final List<FileDownloadThread> threads = new CopyOnWriteArrayList<>();

    // 默认缓存上限与过期时间；低内存环境自动收紧
    private static final long LOW_MEMORY_THRESHOLD = 2L * 1024 * 1024 * 1024;
    private static final long DEFAULT_CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000; // 7 天
    private static final int DEFAULT_MAX_CACHE_ENTRIES = 512;
    private static final int LOW_MEMORY_MAX_CACHE_ENTRIES = 128;

    private static final class CacheEntry {
        final String uuid;
        final long timestamp;

        CacheEntry(String uuid, long timestamp) {
            this.uuid = uuid;
            this.timestamp = timestamp;
        }
    }

    public static void firstTimeInit(){
        // 这TM是第一次启动调用的！
        // gly的英语一向很差的
        // 已经重命名了
        if(!NetMusicList.CONFIG.enableCache)return;
        try {
            if (PATH.toFile().isFile()) {
                Files.createDirectory(PATH);
            }
            Files.writeString(PATH.resolve(INDEX_FILE_NAME), "{}");
        } catch (IOException e) {
            NetMusicList.LOGGER.error("缓存无法创建：", e);
        }
    }

    @SuppressWarnings("all")
    public static void load(){
        if(!NetMusicList.CONFIG.enableCache)return;
        if(NetMusicList.CONFIG.globalCache){
            PATH = Paths.get(System.getProperty("user.home")).resolve(DIR_NAME);
        }
        try{
            String json = Files.readString(PATH.resolve(INDEX_FILE_NAME));
            Map<String, Object> raw = GSON.fromJson(json, TypeToken.get(Object.class));
            musicCache.clear();
            if (raw != null) {
                for (Map.Entry<String, Object> entry : raw.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    if (value instanceof String uuid) {
                        // 兼容旧版格式：只有 uuid，没有时间戳
                        musicCache.put(key, new CacheEntry(uuid, System.currentTimeMillis()));
                    } else if (value instanceof Map map) {
                        String uuid = (String) map.get("uuid");
                        Object ts = map.get("timestamp");
                        long timestamp = ts instanceof Number ? ((Number) ts).longValue() : System.currentTimeMillis();
                        if (uuid != null) {
                            musicCache.put(key, new CacheEntry(uuid, timestamp));
                        }
                    }
                }
            }
            checkCache();
        }catch (Exception e){
            NetMusicList.LOGGER.error("缓存读取失败：", e);
            firstTimeInit();
        }
    }

    public static void save(){
        if(!NetMusicList.CONFIG.enableCache)return;
        try{
            Map<String, Map<String, Object>> serialized = new LinkedHashMap<>();
            for (Map.Entry<String, CacheEntry> entry : musicCache.entrySet()) {
                CacheEntry cacheEntry = entry.getValue();
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("uuid", cacheEntry.uuid);
                map.put("timestamp", cacheEntry.timestamp);
                serialized.put(entry.getKey(), map);
            }
            Files.writeString(PATH.resolve(INDEX_FILE_NAME), GSON.toJson(serialized));
        } catch (Exception e) {
            NetMusicList.LOGGER.error("缓存写入失败：", e);
        }
    }

    private static boolean isLowMemory() {
        long maxMemory = Runtime.getRuntime().maxMemory();
        return maxMemory > 0 && maxMemory < LOW_MEMORY_THRESHOLD;
    }

    private static int getMaxCacheEntries() {
        return isLowMemory() ? LOW_MEMORY_MAX_CACHE_ENTRIES : DEFAULT_MAX_CACHE_ENTRIES;
    }

    private static long getCacheTtlMs() {
        return DEFAULT_CACHE_TTL_MS;
    }

    private static boolean isExpired(CacheEntry entry) {
        return System.currentTimeMillis() - entry.timestamp > getCacheTtlMs();
    }

    private static CacheEntry getValidEntry(long resourceId) {
        String key = String.valueOf(resourceId);
        CacheEntry entry = musicCache.get(key);
        if (entry == null) {
            return null;
        }
        if (isExpired(entry)) {
            deleteCache(resourceId);
            return null;
        }
        return entry;
    }

    private static void evictOldestIfNeeded() {
        int max = getMaxCacheEntries();
        while (musicCache.size() > max) {
            Iterator<Map.Entry<String, CacheEntry>> it = musicCache.entrySet().iterator();
            if (it.hasNext()) {
                Map.Entry<String, CacheEntry> oldest = it.next();
                deleteCache(Long.parseLong(oldest.getKey()));
            }
        }
    }

    public static int checkCache(boolean andClear){
        if(!NetMusicList.CONFIG.enableCache)return 0;
        var keys = new ArrayList<String>();
        musicCache.forEach((k, v) -> {
            if (isExpired(v)) {
                keys.add(k);
                return;
            }
            var file = PATH.resolve(v.uuid + ".mp3");
            try {
                if(!file.toFile().isFile() || isHtmlOrErrorResponse(Files.readAllBytes(file)))keys.add(k);
            } catch (IOException e) {
                keys.add(k);
            }
        });
        keys.forEach(l -> {
            if(andClear)deleteCache(Long.parseLong(l));
            musicCache.remove(l);
        });
        if(!keys.isEmpty())save();
        return keys.size();
    }

    public static int checkCache(){
        return checkCache(false);
    }

    private static void startDownload(String downloadUrl, long resourceId, String fileType, String uuid){
        if(!NetMusicList.CONFIG.enableCache)return;
        var thread = new FileDownloadThread(downloadUrl, resourceId, fileType, uuid);
        EXECUTOR_SERVICE.submit(thread);
        threads.add(thread);
    }

    public static void startImgDownload(long resourceId, String uuid){
        if(!NetMusicList.CONFIG.enableCache)return;
        EXECUTOR_SERVICE.submit(() -> {
            try {
                startDownload(NetMusicListUtil.getIconUrl(NetMusic.NET_EASE_WEB_API.song(resourceId))
                        .toString(), resourceId, ".png", uuid);
            } catch (Exception e) {
                NetMusicList.LOGGER.error("出现错误：", e);
            }
        });
    }

    public static void startSongDownload(long resourceId, String uuid){
        if(!NetMusicList.CONFIG.enableCache)return;
        EXECUTOR_SERVICE.submit(() -> {
            try {
                startDownload(pasteUrl(resourceId), resourceId, ".mp3", uuid);
            } catch (Exception e) {
                NetMusicList.LOGGER.error("出现错误：", e);
            }
        });
    }

    public static void startLycDownload(long resourceId, String uuid){
        if(!NetMusicList.CONFIG.enableCache)return;
        EXECUTOR_SERVICE.submit(() -> {
            try {
                var lyc = NetMusicListUtil.getLyric(NetMusic.NET_EASE_WEB_API.lyric(resourceId));
                if(lyc == null)return;
                Files.createDirectories(PATH);
                Files.writeString(PATH.resolve(uuid + ".lyc.json"), lyc.toJson(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            } catch (Exception e) {
                NetMusicList.LOGGER.error("出现错误：", e);
            }
        });
    }

    @SuppressWarnings("all")
    public static String pasteUrl(long resourceId){
        if(NetMusicListUtil.hasLoginNeed()){
            var r = LoginNeedUtil.getUrl("?id=" + resourceId);
            if(r != null)return r;
        }
        try {
            return NetMusicListUtil.resolveRedirect(new URL(String.format("https://music.163.com/song/media/outer/url?id=%s.mp3", resourceId)), 3, Map.of()).toString();
        } catch (IOException e) {
            return String.format("https://music.163.com/song/media/outer/url?id=%s.mp3", resourceId);
        }
    }

    private static void addCache(long resourceId, String uuid){
        if(!NetMusicList.CONFIG.enableCache)return;
        String key = String.valueOf(resourceId);
        // 写入时刷新时间戳，保持最近使用
        musicCache.put(key, new CacheEntry(uuid, System.currentTimeMillis()));
        evictOldestIfNeeded();
        save();
    }

    public static boolean hasCache(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return false;
        return getValidEntry(resourceId) != null;
    }

    public static Path getImageCache(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return null;
        CacheEntry entry = getValidEntry(resourceId);
        if(entry == null)return null;
        var path = PATH.resolve(entry.uuid + ".png");
        if(path.toFile().isFile()){
            return path;
        }
        return null;
    }

    public static String getSongCache(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return null;
        CacheEntry entry = getValidEntry(resourceId);
        if(entry == null)return null;
        var path = PATH.resolve(entry.uuid + ".mp3");
        if(path.toFile().isFile()){
            return path.toFile().toURI().toString();
        }
        return null;
    }

    public static NetMusicListUtil.Lyric getLycCache(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return null;
        CacheEntry entry = getValidEntry(resourceId);
        if(entry == null)return null;
        var path = PATH.resolve(entry.uuid + ".lyc.json");
        if(path.toFile().isFile()){
            try {
                return NetMusicListUtil.Lyric.fromJson(Files.readString(path));
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private static int expirationCheckCounter = 0;

    public static void tick() {
        if(!NetMusicList.CONFIG.enableCache)return;
        List<FileDownloadThread> toRemove = new ArrayList<>();
        for (FileDownloadThread t : threads) {
            if (t.isCompleted()) {
                if(Objects.equals(t.getFileType(), ".mp3")) {
                    addCache(t.getResourceId(), t.getThreadId());
                }
                toRemove.add(t);
            } else if (t.isFailed()) {
                NetMusicList.LOGGER.error("缓存出现错误：{}", t.getErrorMessage());
                toRemove.add(t);
            }
        }
        threads.removeAll(toRemove);

        // 每 600 tick（约 30 秒）执行一次过期检查与 LRU 淘汰
        if (++expirationCheckCounter >= 600) {
            expirationCheckCounter = 0;
            int removed = checkCache(true);
            evictOldestIfNeeded();
            if (removed > 0) {
                NetMusicList.LOGGER.debug("清理 {} 条过期缓存", removed);
            }
        }
    }

    public static float getDownloadProgress(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return 0;
        for(FileDownloadThread thread: threads){
            if(thread.getResourceId() == resourceId && Objects.equals(thread.getFileType(), ".mp3")){
                return thread.getProgress();
            }
        }
        return 0f;
    }

    public static List<FileDownloadThread> getThreads(){
        return new ArrayList<>(threads);
    }

    public static void deleteCache(long resourceId){
        if(!NetMusicList.CONFIG.enableCache)return;
        String key = String.valueOf(resourceId);
        CacheEntry entry = musicCache.get(key);
        if(entry == null)return;
        List<Path> paths = new ArrayList<>();
        paths.add(PATH.resolve(entry.uuid + ".lyc.json"));
        paths.add(PATH.resolve(entry.uuid + ".png"));
        paths.add(PATH.resolve(entry.uuid + ".mp3"));
        paths.forEach(path -> {
            if(path != null) {
                try {
                    Files.delete(path);
                } catch (IOException ignored) {}
            }
        });
        musicCache.remove(key);
        save();
    }

    private static final String[] HTML_STARTS = {
            "<!DOCTYPE html",
            "<html",
            "<?xml",
            "{",
            "[",
            "HTTP/",
            "Error",
            "404",
            "500"
    };
    /**
     * 快速检查文件是否是HTML或错误响应
     */
    public static boolean isHtmlOrErrorResponse(byte[] data) {
        if (data == null || data.length < 10) {
            return false;
        }

        // 将前1KB转换为字符串进行检查
        int checkLength = Math.min(data.length, 1024);
        String fileStart = new String(data, 0, checkLength, StandardCharsets.UTF_8).trim();

        // 检查常见的HTML/错误响应开头
        for (String htmlStart : HTML_STARTS) {
            if (fileStart.startsWith(htmlStart)) {
                return true;
            }
        }

        // 检查是否包含明显的HTML标签
        if (fileStart.contains("<head>") ||
                fileStart.contains("<body>") ||
                fileStart.contains("<title>") ||
                fileStart.contains("</html>") ||
                fileStart.contains("DOCTYPE") ||
                fileStart.contains("html>")) {
            return true;
        }

        // 检查JSON响应（常见于API错误）
        if ((fileStart.startsWith("{") && fileStart.contains("\"error\"")) ||
                (fileStart.startsWith("[") && fileStart.contains("\"error\""))) {
            return true;
        }

        return false;
    }
}