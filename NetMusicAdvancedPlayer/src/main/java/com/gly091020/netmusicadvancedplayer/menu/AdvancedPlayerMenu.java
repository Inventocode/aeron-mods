package com.gly091020.netmusicadvancedplayer.menu;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;

public class AdvancedPlayerMenu extends AbstractContainerMenu {
    private final AdvancedPlayerBlockEntity blockEntity;
    private final ContainerLevelAccess access;
    public AdvancedPlayerMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory,
                playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), ContainerLevelAccess.NULL);
    }

    public AdvancedPlayerMenu(int containerId, Inventory playerInventory, BlockEntity blockEntity, ContainerLevelAccess access) {
        super(NetMusicAdvancedPlayer.ADVANCED_PLAYER_MENU.get(), containerId);
        if(!(blockEntity instanceof AdvancedPlayerBlockEntity advancedPlayerBlockEntity))throw new RuntimeException();
        this.blockEntity = advancedPlayerBlockEntity;
        this.access = access;
        addContainerSlots();
        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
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
        return AbstractContainerMenu.stillValid(access, player, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get());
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
}
