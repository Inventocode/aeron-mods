package com.gly091020.netmusicadvancedplayer.network;

import com.github.tartaricacid.netmusic.NetMusic;
import com.github.tartaricacid.netmusic.api.lyric.LyricParser;
import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.client.audio.MusicPlayManager;
import com.github.tartaricacid.netmusic.config.GeneralConfig;
import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.list.PlayListUtil;
import com.gly091020.netmusicadvancedplayer.network.pack.MusicToClientPack;
import com.gly091020.netmusicadvancedplayer.sound.AdvancedPlayerSound;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ClientHandler {
    public static void handleMusicToClientPack(MusicToClientPack musicToClientPack, IPayloadContext context) {
        LyricRecord[] record = new LyricRecord[1];

        record[0] = getLyric(musicToClientPack.songInfo());

        MusicPlayManager.play(musicToClientPack.songInfo().songUrl, musicToClientPack.songInfo().songName, (url) ->
                new AdvancedPlayerSound(musicToClientPack.pos(), url, musicToClientPack.songInfo(), record[0]));
    }

    public static LyricRecord getLyric(ItemMusicCD.SongInfo songInfo){
        final Pattern PATTERN = Pattern.compile("^.*?\\?id=(\\d+)\\.mp3$");
        if(NetMusicAdvancedPlayer.hasPlayList()){
            var lyric = PlayListUtil.getCacheLyric(songInfo.songUrl);
            if(lyric != null)return lyric;
        }
        if (GeneralConfig.ENABLE_PLAYER_LYRICS.get() && songInfo.songUrl.startsWith("https://music.163.com/")) {
            if(NetMusicAdvancedPlayer.hasPlayList()) {
                var lyric = PlayListUtil.getLyric(songInfo.songUrl);
                if (lyric != null) return lyric;
            }
            Matcher matcher = PATTERN.matcher(songInfo.songUrl);
            if (matcher.find()) {
                long musicId = Long.parseLong(matcher.group(1));

                try {
                    String lyric = NetMusic.NET_EASE_WEB_API.lyric(musicId);
                    return LyricParser.parseLyric(lyric, songInfo.songName);
                } catch (IOException e) {
                    NetMusicAdvancedPlayer.LOGGER.error("解析歌词错误", e);
                }
            }
        }
        return null;
    }
}
