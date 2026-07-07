package com.gly091020.netmusicadvancedplayer.create;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.create.network.UpdateMovingPlayerDataPacketCTS;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class MovingAdvancedPlayerMenu extends AbstractContainerMenu {
    private final AdvancedPlayerBlockEntity blockEntity;
    private final AbstractContraptionEntity contraptionEntity;
    private final BlockPos localPos;
    public MovingAdvancedPlayerMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory,
                extraData.readBlockPos(),
                (AbstractContraptionEntity) playerInventory.player.level().getEntity(extraData.readInt()));
    }

    public MovingAdvancedPlayerMenu(int containerId, Inventory playerInventory, BlockPos localPos, AbstractContraptionEntity contraptionEntity) {
        super(CreateRegistry.MOVING_ADVANCED_PLAYER_MENU.get(), containerId);
        this.blockEntity = getBlockEntity(localPos, contraptionEntity);
        this.contraptionEntity = contraptionEntity;
        this.localPos = localPos;
        addContainerSlots();
        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
    }

    public AdvancedPlayerBlockEntity getBlockEntity(BlockPos localPos, AbstractContraptionEntity contraptionEntity){
        Contraption contraption = contraptionEntity.getContraption();
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(localPos);
        if(actor == null)return null;
        MovementContext ctx = actor.right;
        if(ctx == null)return null;
        var data = ctx.blockEntityData;
        var menu = this;
        var entity = new AdvancedPlayerBlockEntity(localPos, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get().defaultBlockState()){
            @Override
            public void setChanged() {
                menu.saveAndSent(this);
            }
        };
        entity.loadCustomOnly(data, contraptionEntity.level().registryAccess());
        return entity;
    }

    public void saveAndSent(AdvancedPlayerBlockEntity entity){
        var data = entity.saveWithoutMetadata(Objects.requireNonNull(Minecraft.getInstance().level).registryAccess());
        PacketDistributor.sendToServer(new UpdateMovingPlayerDataPacketCTS(contraptionEntity.getId(), localPos, data));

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

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack itemStack1 = slot.getItem();
            itemstack = itemStack1.copy();
            int containerSize = blockEntity.getContainerSize();
            if (index < containerSize) {
                if (!this.moveItemStackTo(itemStack1, containerSize, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            }
            else {
                if (!this.moveItemStackTo(itemStack1, 0, containerSize, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (itemStack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (itemStack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, itemStack1);
        }
        return itemstack;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if(!contraptionEntity.isAlive())return false;
        var a = contraptionEntity.getContraption().getActorAt(localPos);
        if(a == null)return false;
        return a.getRight().position.distanceTo(player.position()) < 5;
    }

    public AdvancedPlayerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    private void addContainerSlots() {
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                int x = 8 + col * 18;
                int y = 18 + row * 18 - 1 + 23;

                this.addSlot(new Slot(blockEntity, index, x, y) {
                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return blockEntity.canPlaceItem(this.getContainerSlot(), stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return blockEntity.getMaxStackSize();
                    }
                });
            }
        }
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9 + 9;
                int x = 8 + col * 18;
                int y = 86 + row * 18;

                this.addSlot(new Slot(playerInventory, index, x, y));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int col = 0; col < 9; col++) {
            int x = 8 + col * 18;
            int y = 144;

            this.addSlot(new Slot(playerInventory, col, x, y));
        }
    }

    public BlockPos getLocalPos() {
        return localPos;
    }

    public AbstractContraptionEntity getContraptionEntity() {
        return contraptionEntity;
    }
}
