package com.gly091020.netmusicadvancedplayer.network.pack;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record NextMusicCTSPacket(BlockPos pos) implements CustomPacketPayload{
    public static final CustomPacketPayload.Type<NextMusicCTSPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "next_music"));
    public static final StreamCodec<ByteBuf, NextMusicCTSPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            NextMusicCTSPacket::pos,
            NextMusicCTSPacket::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
