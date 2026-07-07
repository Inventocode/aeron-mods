package com.gly091020.netmusicadvancedplayer.list;

import com.github.tartaricacid.netmusic.NetMusic;
import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netMusicListNeoforge.NetMusicList;
import com.gly091020.netMusicListNeoforge.item.NetMusicListItem;
import com.gly091020.netMusicListNeoforge.util.CacheManager;
import com.gly091020.netMusicListNeoforge.util.NetMusicListUtil;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Random;

public class PlayListUtil {
    private static final Random RANDOM = new Random();
    @Nullable
    public static LyricRecord getCacheLyric(String url){
        long id;
        try {
            id = NetMusicListUtil.getIdFromUrl(url);
        } catch (IllegalAccessException e) {
            return null;
        }
        var lyric = CacheManager.getLycCache(id);
        return lyric == null ? null : lyric.toLyricRecord();
    }

    public static ItemMusicCD.SongInfo getInfo(AdvancedPlayerBlockEntity blockEntity){
        return getInfo(blockEntity, blockEntity.getAdvancedPlayerPlayingData().index);
    }

    public static ItemMusicCD.SongInfo getInfo(AdvancedPlayerBlockEntity blockEntity, int index){
        var count = 0;
        for(ItemStack stack: blockEntity.getItems()){
            if(stack.is(NetMusicList.MUSIC_LIST_ITEM)){
                var list = NetMusicListItem.getSongInfoList(stack);
                if(count + list.size() >= index + 1){
                    if(!(index - count >= 0 && index - count < list.size()))return null;
                    return list.get(index - count);
                }

                count += list.size();
            }
            else if(ItemMusicCD.getSongInfo(stack) != null){
                count++;
                if(count == index + 1)return ItemMusicCD.getSongInfo(stack);
            }
        }
        return null;
    }

    public static int getCount(AdvancedPlayerBlockEntity blockEntity){
        var count = 0;
        for(ItemStack stack: blockEntity.getItems()){
            if(stack.is(NetMusicList.MUSIC_LIST_ITEM))count += NetMusicListItem.getSongInfoList(stack).size();
            else if(ItemMusicCD.getSongInfo(stack) != null)count++;
        }
        return count;
    }

    public static boolean next(AdvancedPlayerBlockEntity blockEntity){
        switch (blockEntity.getAdvancedPlayerData().getPlaybackMode()){
            case SINGLE_REPEAT -> {
                return true;
            }
            case RANDOM -> {
                if(getCount(blockEntity) == 0)return false;
                var retry = 0;
                var index = -1;
                while (retry < 10){
                    index = RANDOM.nextInt(getCount(blockEntity));
                    if(canPlay(getInfo(blockEntity, index)))break;
                    retry++;
                }
                if(!canPlay(getInfo(blockEntity, index)))return false;
                blockEntity.getAdvancedPlayerPlayingData().index = index;
                return true;
            }
            case SEQUENTIAL -> {
                var index = blockEntity.getAdvancedPlayerPlayingData().index;
                index++;
                if(index > getCount(blockEntity) - 1){
                    index = 0;
                    blockEntity.getAdvancedPlayerPlayingData().index = index;
                    return false;
                }
                blockEntity.getAdvancedPlayerPlayingData().index = index;
                return true;
            }
            case LIST_REPEAT -> {
                var index = blockEntity.getAdvancedPlayerPlayingData().index;
                index++;
                if(index > getCount(blockEntity) - 1){
                    index = 0;
                    blockEntity.getAdvancedPlayerPlayingData().index = index;
                }
                blockEntity.getAdvancedPlayerPlayingData().index = index;
                return true;
            }
        }
        return false;
    }

    public static final boolean LOGIN_NEED = ModList.get().isLoaded("net_music_login_need");

    public static boolean canPlay(ItemMusicCD.SongInfo info){
        if(info != null && LOGIN_NEED)return true;
        return info != null && !info.vip;
    }

    public static LyricRecord getLyric(String url){
        try {
            return NetMusicListUtil.getLyric(NetMusic.NET_EASE_WEB_API.lyric(NetMusicListUtil.getIdFromUrl(url))).toLyricRecord();
        } catch (Exception e) {
            return null;
        }
    }
}
