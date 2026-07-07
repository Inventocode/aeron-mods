package com.gly091020.netmusicadvancedplayer.create.network;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record OpenMovingPlayerPacket(int entityID, BlockPos localPos) implements CustomPacketPayload{
    public static final CustomPacketPayload.Type<OpenMovingPlayerPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "open_moving_player"));
    public static final StreamCodec<ByteBuf, OpenMovingPlayerPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            OpenMovingPlayerPacket::entityID,
            BlockPos.STREAM_CODEC,
            OpenMovingPlayerPacket::localPos,
            OpenMovingPlayerPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
