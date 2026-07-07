package com.gly091020.netmusicadvancedplayer.create;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerPlayingData;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.apache.commons.lang3.tuple.MutablePair;

public class AdvancedPlayerMovementBehaviour implements MovementBehaviour {
    @Override
    public void tick(MovementContext context) {
        if(context.world.isClientSide)return;
        var p = AdvancedPlayerPlayingData.load(context.blockEntityData);
        if(!context.disabled){
            var fakeEntity = new AdvancedPlayerBlockEntity(BlockPos.ZERO, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get().defaultBlockState());
            if(fakeEntity.getInfo() != null) {
                fakeEntity.getAdvancedPlayerPlayingData().isPlay = true;
                saveData(context, fakeEntity.saveWithoutMetadata(context.world.registryAccess()));
            }
        }
        if(p.isPlay && !MovingMusicManager.hasMusic(context.contraption.entity, context.localPos)){
            var fakeEntity = new AdvancedPlayerBlockEntity(BlockPos.ZERO, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get().defaultBlockState());
            fakeEntity.loadCustomOnly(context.blockEntityData, context.world.registryAccess());
            if(context.disabled || fakeEntity.getInfo() == null){
                fakeEntity.getAdvancedPlayerPlayingData().isPlay = false;
                saveData(context, fakeEntity.saveWithoutMetadata(context.world.registryAccess()));
                return;
            }
            MovingMusicManager.add(new MovingMusicManager.MovingMusicData(context.contraption.entity,
                    context.localPos, fakeEntity.getInfo().songTime, fakeEntity.getInfo()));
        }
    }

    public void saveData(MovementContext context, CompoundTag data){
        var localPos = context.localPos;
        var entity = context.contraption.entity;
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;
        Contraption contraption = contraptionEntity.getContraption();
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(localPos);
        if(actor == null)return;
        MovementContext ctx = actor.right;
        if(ctx == null)return;

        ctx.blockEntityData = data;
        var old = contraption.getBlocks().remove(localPos);
        contraption.getBlocks().put(localPos,
                new StructureTemplate.StructureBlockInfo(old.pos(), old.state(), data));
    }
}
