package com.gly091020.netmusicadvancedplayer.network.pack;

import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record MusicToClientPack(BlockPos pos, ItemMusicCD.SongInfo songInfo) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MusicToClientPack> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "music_to_client"));
    public static final StreamCodec<ByteBuf, MusicToClientPack> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            MusicToClientPack::pos,
            ItemMusicCD.SongInfo.STREAM_CODEC,
            MusicToClientPack::songInfo,
            MusicToClientPack::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
