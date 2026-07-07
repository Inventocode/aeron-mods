package com.gly091020.netmusicadvancedplayer.create;


import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.create.network.MovingPlayerMusicToClientPack;
import com.gly091020.netmusicadvancedplayer.create.network.UpdateMovingPlayerDataPacketSTC;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerPlayingData;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.tuple.MutablePair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MovingMusicManager {
    private static final Map<MovingMusicData, Integer> musics = new HashMap<>();

    public static void add(MovingMusicData movingMusicData){
        musics.put(movingMusicData, 0);
        PacketDistributor.sendToAllPlayers(new MovingPlayerMusicToClientPack(movingMusicData.entity.getId(),
                movingMusicData.localPos, movingMusicData.songInfo));
    }

    public static void tick(){
        musics.replaceAll((data, integer) -> integer + 1);
        var removeMusic = new ArrayList<MovingMusicData>();
        musics.forEach((movingMusicData, integer) -> {
            if(!movingMusicData.entity.isAlive()){
                removeMusic.add(movingMusicData);
                return;
            }

            var c = movingMusicData.entity.getContraption();
            var actor = c.getActorAt(movingMusicData.localPos);
            if(actor == null){
                removeMusic.add(movingMusicData);
                return;
            }
            var p = AdvancedPlayerPlayingData.load(actor.right.blockEntityData);
            if(!p.isPlay || actor.right.disabled){
                removeMusic.add(movingMusicData);
                return;
            }

            if(integer >= movingMusicData.lengthSecond * 20){
                next(movingMusicData);
                removeMusic.add(movingMusicData);
            }
        });
        removeMusic.forEach(musics::remove);
    }

    public static void next(MovingMusicData data){
        var localPos = data.localPos;
        var entity = data.entity;
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;
        Contraption contraption = contraptionEntity.getContraption();
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(localPos);
        if(actor == null)return;
        MovementContext ctx = actor.right;
        if(ctx == null)return;

        var fakeEntity = new AdvancedPlayerBlockEntity(BlockPos.ZERO, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get().defaultBlockState());
        fakeEntity.loadCustomOnly(ctx.blockEntityData, entity.level().registryAccess());
        fakeEntity.getAdvancedPlayerPlayingData().isPlay = fakeEntity.next();
        var newData = fakeEntity.saveWithoutMetadata(entity.level().registryAccess());
        ctx.blockEntityData = newData;
        var old = contraption.getBlocks().remove(localPos);
        contraption.getBlocks().put(localPos,
                new StructureTemplate.StructureBlockInfo(old.pos(), old.state(), newData));
        PacketDistributor.sendToAllPlayers(new UpdateMovingPlayerDataPacketSTC(entity.getId(), data.localPos, newData));
    }

    public record MovingMusicData(AbstractContraptionEntity entity, BlockPos localPos, long lengthSecond, ItemMusicCD.SongInfo songInfo){
    }

    public static boolean hasMusic(AbstractContraptionEntity entity, BlockPos localPos){
        return musics.keySet().stream().anyMatch(data -> data.entity.getId() == entity.getId() &&
                data.localPos == localPos);
    }

    public static void init(){
        musics.clear();
    }
}
