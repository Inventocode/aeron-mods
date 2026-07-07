package com.gly091020.netmusicadvancedplayer.network.pack;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record UpdatePlayModePack(BlockPos pos, AdvancedPlayerData data) implements CustomPacketPayload {
    public static final Type<UpdatePlayModePack> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "update_play_mode"));
    public static final StreamCodec<ByteBuf, UpdatePlayModePack> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            UpdatePlayModePack::pos,
            ByteBufCodecs.fromCodec(AdvancedPlayerData.CODEC),
            UpdatePlayModePack::data,
            UpdatePlayModePack::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
