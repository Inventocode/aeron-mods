package com.gly091020.netmusicadvancedplayer.create.network;

import com.gly091020.netmusicadvancedplayer.create.MovingAdvancedPlayerMenu;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jetbrains.annotations.NotNull;

public class ServerHandler {
    public static void handleOpenMovingPlayerPacket(OpenMovingPlayerPacket packet, IPayloadContext iPayloadContext) {
        var player = iPayloadContext.player();
        var localPos = packet.localPos();
        var entity = player.level().getEntity(packet.entityID());
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;
        player.openMenu(new MenuProvider() {
            @Override
            public @NotNull Component getDisplayName() {
                return Component.translatable("block.netmusicadvancedplayer.advanced_player");
            }

            @Override
            public @NotNull AbstractContainerMenu createMenu(int i, @NotNull Inventory inventory, @NotNull Player player) {
                return new MovingAdvancedPlayerMenu(i, inventory, localPos, contraptionEntity);
            }

            @Override
            public void writeClientSideData(@NotNull AbstractContainerMenu menu, @NotNull RegistryFriendlyByteBuf buffer) {
                if(menu instanceof MovingAdvancedPlayerMenu movingAdvancedPlayerMenu){
                    buffer.writeBlockPos(movingAdvancedPlayerMenu.getLocalPos());
                    buffer.writeInt(movingAdvancedPlayerMenu.getContraptionEntity().getId());
                }
            }
        });
    }

    public static void handleUpdateMovingPlayerDataPacket(UpdateMovingPlayerDataPacketCTS packet, IPayloadContext iPayloadContext) {
        var player = iPayloadContext.player();
        var localPos = packet.localPos();
        var entity = player.level().getEntity(packet.entityID());
        if(!(entity instanceof AbstractContraptionEntity contraptionEntity))return;
        Contraption contraption = contraptionEntity.getContraption();
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(localPos);
        if(actor == null)return;
        MovementContext ctx = actor.right;
        if(ctx == null)return;

        ctx.blockEntityData = packet.data();
        var old = contraption.getBlocks().remove(localPos);
        contraption.getBlocks().put(localPos,
                new StructureTemplate.StructureBlockInfo(old.pos(), old.state(), packet.data()));
    }
}
