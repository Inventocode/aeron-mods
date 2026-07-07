package com.gly091020.netmusicadvancedplayer.create.network;

import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.client.audio.MusicPlayManager;
import com.gly091020.netmusicadvancedplayer.create.MovingAdvancedPlayerSound;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import static com.gly091020.netmusicadvancedplayer.network.ClientHandler.getLyric;

public class ClientHandler {
    public static void handleMovingPlayerMusicToClientPack(MovingPlayerMusicToClientPack pack, IPayloadContext iPayloadContext) {
        var entity = iPayloadContext.player().level().getEntity(pack.entityID());
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;

        MusicPlayManager.play(pack.songInfo().songUrl, pack.songInfo().songName, (url) ->
                new MovingAdvancedPlayerSound(pack.localPos(), url, pack.songInfo(), null, contraptionEntity));
    }

    public static void handleUpdateClientMovingPlayerDataPacket(UpdateMovingPlayerDataPacketSTC packet, IPayloadContext iPayloadContext) {
        var entity = iPayloadContext.player().level().getEntity(packet.entityID());
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;
        var contraption = contraptionEntity.getContraption();
        var a = contraption.getActorAt(packet.localPos());
        if(a == null)return;
        a.right.blockEntityData = packet.tag();
        var r = contraption.getBlocks().remove(packet.localPos());
        contraption.getBlocks().put(packet.localPos(), new StructureTemplate.StructureBlockInfo(r.pos(), r.state(), packet.tag()));
    }
}
