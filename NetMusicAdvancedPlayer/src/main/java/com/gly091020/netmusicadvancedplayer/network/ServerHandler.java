package com.gly091020.netmusicadvancedplayer.network;

import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.network.pack.NextMusicCTSPacket;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayModePack;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayingPack;
import net.minecraft.world.ticks.TickPriority;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ServerHandler {
    public static void handleUpdatePlayModePack(UpdatePlayModePack updatePlayModePack, IPayloadContext context) {
        var player = context.player();
        if(!(player.level().getBlockEntity(updatePlayModePack.pos()) instanceof AdvancedPlayerBlockEntity blockEntity))return;
        blockEntity.setAdvancedPlayerData(updatePlayModePack.data());
    }

    public static void handleUpdatePlayingPack(UpdatePlayingPack updatePlayingPack, IPayloadContext context) {
        var player = context.player();
        if(!(player.level().getBlockEntity(updatePlayingPack.pos()) instanceof AdvancedPlayerBlockEntity blockEntity))return;
        blockEntity.setAdvancedPlayerPlayingData(updatePlayingPack.data());
    }

    public static void handleNextMusicCTSPacket(NextMusicCTSPacket nextMusicCTSPacket, IPayloadContext context) {
        var player = context.player();
        if(!(player.level().getBlockEntity(nextMusicCTSPacket.pos()) instanceof AdvancedPlayerBlockEntity blockEntity))return;
        blockEntity.getAdvancedPlayerPlayingData().isPlay = false;
        blockEntity.setChanged();
        player.level().scheduleTick(blockEntity.getBlockPos(), blockEntity.getBlockState().getBlock(), 10, TickPriority.HIGH);
    }
}
