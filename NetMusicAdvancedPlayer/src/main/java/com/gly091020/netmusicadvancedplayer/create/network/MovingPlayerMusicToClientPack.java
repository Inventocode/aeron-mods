package com.gly091020.netmusicadvancedplayer.create.network;

import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record MovingPlayerMusicToClientPack(int entityID, BlockPos localPos, ItemMusicCD.SongInfo songInfo) implements CustomPacketPayload {
    public static final Type<MovingPlayerMusicToClientPack> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "moving_player_music_to_client"));
    public static final StreamCodec<ByteBuf, MovingPlayerMusicToClientPack> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            MovingPlayerMusicToClientPack::entityID,
            BlockPos.STREAM_CODEC,
            MovingPlayerMusicToClientPack::localPos,
            ItemMusicCD.SongInfo.STREAM_CODEC,
            MovingPlayerMusicToClientPack::songInfo,
            MovingPlayerMusicToClientPack::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
