package com.gly091020.netmusicadvancedplayer.create.network;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record UpdateMovingPlayerDataPacketSTC(int entityID, BlockPos localPos, CompoundTag tag) implements CustomPacketPayload {
    public static final Type<UpdateMovingPlayerDataPacketSTC> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "update_client_moving_player_data"));
    public static final StreamCodec<ByteBuf, UpdateMovingPlayerDataPacketSTC> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            UpdateMovingPlayerDataPacketSTC::entityID,
            BlockPos.STREAM_CODEC,
            UpdateMovingPlayerDataPacketSTC::localPos,
            ByteBufCodecs.fromCodec(CompoundTag.CODEC),
            UpdateMovingPlayerDataPacketSTC::tag,
            UpdateMovingPlayerDataPacketSTC::new
    );

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
