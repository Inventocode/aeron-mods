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

public record UpdateMovingPlayerDataPacketCTS(int entityID, BlockPos localPos, CompoundTag data) implements CustomPacketPayload{
    public static final Type<UpdateMovingPlayerDataPacketCTS> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "update_moving_player_data"));
    public static final StreamCodec<ByteBuf, UpdateMovingPlayerDataPacketCTS> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            UpdateMovingPlayerDataPacketCTS::entityID,
            BlockPos.STREAM_CODEC,
            UpdateMovingPlayerDataPacketCTS::localPos,
            ByteBufCodecs.fromCodec(CompoundTag.CODEC),
            UpdateMovingPlayerDataPacketCTS::data,
            UpdateMovingPlayerDataPacketCTS::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
