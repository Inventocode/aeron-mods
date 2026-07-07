package com.gly091020.netmusicadvancedplayer.network.pack;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerData;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerPlayingData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record UpdatePlayingPack(BlockPos pos, AdvancedPlayerPlayingData data) implements CustomPacketPayload {
    public static final Type<UpdatePlayingPack> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "update_playing"));
    public static final StreamCodec<ByteBuf, UpdatePlayingPack> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            UpdatePlayingPack::pos,
            ByteBufCodecs.fromCodec(AdvancedPlayerPlayingData.CODEC),
            UpdatePlayingPack::data,
            UpdatePlayingPack::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
