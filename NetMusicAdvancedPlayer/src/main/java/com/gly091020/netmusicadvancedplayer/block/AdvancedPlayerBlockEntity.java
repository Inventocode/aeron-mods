package com.gly091020.netmusicadvancedplayer.block;

import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.init.InitDataComponent;
import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.list.PlayListUtil;
import com.gly091020.netmusicadvancedplayer.menu.AdvancedPlayerMenu;
import com.gly091020.netmusicadvancedplayer.network.pack.MusicToClientPack;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerData;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerPlayingData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ticks.TickPriority;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.*;

public class AdvancedPlayerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int COUNT = 18;
    private static final Random RANDOM = new Random();
    @Nullable
    public LyricRecord lyricRecord;
    @NotNull
    private AdvancedPlayerData advancedPlayerData = new AdvancedPlayerData();
    @NotNull
    private AdvancedPlayerPlayingData advancedPlayerPlayingData = new AdvancedPlayerPlayingData();
    private NonNullList<ItemStack> items = NonNullList.withSize(COUNT, ItemStack.EMPTY);

    private int currentTick = 0;
    public AdvancedPlayerBlockEntity(BlockPos pos, BlockState state) {
        super(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ENTITY.get(), pos, state);
    }

    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider provider) {
        return this.saveWithoutMetadata(provider);
    }

    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public int getContainerSize() {
        return COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (!itemstack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int index) {
        return index >= 0 && index < this.items.size() ? this.items.get(index) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItem(int index, int count) {
        ItemStack itemstack = this.getItem(index);
        if (itemstack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int removeCount = Math.min(count, itemstack.getCount());
        ItemStack result = itemstack.split(removeCount);

        if (itemstack.isEmpty()) {
            this.items.set(index, ItemStack.EMPTY);
        }
        this.setChanged();
        return result;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int index) {
        if (index >= 0 && index < this.items.size()) {
            ItemStack itemstack = this.items.get(index);
            if (!itemstack.isEmpty()) {
                this.items.set(index, ItemStack.EMPTY);
                return itemstack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int index, @NotNull ItemStack stack) {
        if (index >= 0 && index < this.items.size()) {
            this.items.set(index, stack);
            if (!stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) {
                stack.setCount(this.getMaxStackSize());
            }
            this.setChanged();
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(
                this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.5,
                this.worldPosition.getZ() + 0.5
        ) <= 64.0;
    }

    @Override
    public void clearContent() {
        Collections.fill(this.items, ItemStack.EMPTY);
        this.setChanged();
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int i, @NotNull Inventory inventory) {
        return new AdvancedPlayerMenu(i, inventory, this, ContainerLevelAccess.create(Objects.requireNonNull(level), getBlockPos()));
    }

    @Override
    public boolean canPlaceItem(int index, @NotNull ItemStack stack) {
        return ItemMusicCD.getSongInfo(stack) != null && getItem(index).isEmpty() || (ItemStack.isSameItem(getItem(index), stack) &&
                getItem(index).getCount() + stack.getCount() <= getMaxStackSize());
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.loadAdditional(tag, provider);
        this.advancedPlayerData = AdvancedPlayerData.load(tag);
        this.advancedPlayerPlayingData = AdvancedPlayerPlayingData.load(tag);
        ContainerHelper.loadAllItems(tag, items, provider);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.saveAdditional(tag, provider);
        AdvancedPlayerData.save(tag, advancedPlayerData);
        AdvancedPlayerPlayingData.save(tag, advancedPlayerPlayingData);
        ContainerHelper.saveAllItems(tag, items, provider);
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("block.netmusicadvancedplayer.advanced_player");
    }

    @Override
    public @NotNull NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public void setItems(@NotNull NonNullList<ItemStack> nonNullList) {
        items = nonNullList;
        setChanged();
    }

    public @NotNull AdvancedPlayerData getAdvancedPlayerData() {
        return advancedPlayerData;
    }

    public void setAdvancedPlayerData(AdvancedPlayerData advancedPlayerData) {
        if(advancedPlayerData == null)return;
        this.advancedPlayerData = advancedPlayerData;
        setChanged();
    }

    public void setAdvancedPlayerPlayingData(@NotNull AdvancedPlayerPlayingData advancedPlayerPlayingData) {
        boolean needPlay = !this.advancedPlayerPlayingData.isPlay && advancedPlayerPlayingData.isPlay;
        this.advancedPlayerPlayingData = advancedPlayerPlayingData;
        if(needPlay)tryPlay();
        setChanged();
    }

    @Nullable
    public ItemMusicCD.SongInfo getInfo(){
        if(NetMusicAdvancedPlayer.hasPlayList())
            return PlayListUtil.getInfo(this);
        return getItem(advancedPlayerPlayingData.index).get(InitDataComponent.SONG_INFO);
    }

    public static void tick(Level level, BlockPos blockPos, BlockState blockState, AdvancedPlayerBlockEntity blockEntity) {
        if(!blockEntity.canPlay(blockEntity.getInfo())){
            blockEntity.advancedPlayerPlayingData.isPlay = false;
            blockEntity.setChanged();
        }
        if(!blockEntity.advancedPlayerPlayingData.isPlay) {
            blockEntity.currentTick = 0;
            blockEntity.lyricRecord = null;
        }
        if (blockEntity.currentTick > 0) {
            blockEntity.currentTick--;
        }
        if (0 < blockEntity.getCurrentTime() && blockEntity.getCurrentTime() < 16 && blockEntity.getCurrentTime() % 5 == 0) {
            blockEntity.advancedPlayerPlayingData.isPlay = false;
            blockEntity.setChanged();
            level.scheduleTick(blockPos, blockState.getBlock(), 5, TickPriority.HIGH);
        }
    }

    public void setPlayToClient(@NotNull ItemMusicCD.SongInfo songInfo) {
        currentTick = songInfo.songTime * 20;
        advancedPlayerPlayingData.isPlay = true;
        setChanged();
        PacketDistributor.sendToAllPlayers(new MusicToClientPack(getBlockPos(), songInfo));
    }

    public boolean next(){
        setChanged();
        if(NetMusicAdvancedPlayer.hasPlayList())return PlayListUtil.next(this);
        switch (this.getAdvancedPlayerData().getPlaybackMode()){
            case SINGLE_REPEAT -> {
                return true;
            }
            case RANDOM -> {
                List<Integer> cdIndices = new ArrayList<>();
                for (int i = 0; i < this.getContainerSize(); i++) {
                    ItemStack stack = this.getItem(i);
                    if (!stack.isEmpty() && canPlay(ItemMusicCD.getSongInfo(stack))) {
                        cdIndices.add(i);
                    }
                }
                if (cdIndices.isEmpty()) {
                    return false;
                }
                this.getAdvancedPlayerPlayingData().index = cdIndices.get(RANDOM.nextInt(cdIndices.size()));
                return true;
            }
            case SEQUENTIAL -> {
                var index = this.getAdvancedPlayerPlayingData().index;
                index++;
                if(index > getItemCount() - 1){
                    index = 0;
                    this.getAdvancedPlayerPlayingData().index = index;
                    return false;
                }
                this.getAdvancedPlayerPlayingData().index = index;
                return true;
            }
            case LIST_REPEAT -> {
                var index = this.getAdvancedPlayerPlayingData().index;
                index++;
                if(index > getItemCount() - 1){
                    index = 0;
                    this.getAdvancedPlayerPlayingData().index = index;
                }
                this.getAdvancedPlayerPlayingData().index = index;
                return true;
            }
        }
        return false;
    }

    public boolean canPlay(ItemMusicCD.SongInfo info){
        if(NetMusicAdvancedPlayer.hasPlayList())return PlayListUtil.canPlay(info);
        return info != null && !info.vip;
    }

    public int getItemCount(){
        var count = 0;
        for(ItemStack stack: getItems())
            if(!stack.isEmpty())count++;
        return count;
    }

    public void tryPlay(){
        setChanged();
        ItemMusicCD.SongInfo songInfo = getInfo();
        if(songInfo != null)
            setPlayToClient(songInfo);
        else if(advancedPlayerPlayingData.index != 0) {
            advancedPlayerPlayingData.index = 0;
            tryPlay();
        }
    }

    public int getCurrentTime() {
        return currentTick;
    }

    public @NotNull AdvancedPlayerPlayingData getAdvancedPlayerPlayingData() {
        return advancedPlayerPlayingData;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if(level != null){
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            level.neighborChanged(getBlockPos().above(), getBlockState().getBlock(), getBlockPos());
            level.neighborChanged(getBlockPos().below(), getBlockState().getBlock(), getBlockPos());
            level.neighborChanged(getBlockPos().south(), getBlockState().getBlock(), getBlockPos());
            level.neighborChanged(getBlockPos().north(), getBlockState().getBlock(), getBlockPos());
            level.neighborChanged(getBlockPos().east(), getBlockState().getBlock(), getBlockPos());
            level.neighborChanged(getBlockPos().west(), getBlockState().getBlock(), getBlockPos());
        }
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction direction) {
        int[] slots = new int[getContainerSize()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int i, @NotNull ItemStack itemStack, @Nullable Direction direction) {
        return advancedPlayerData.getIoMode().getExecute(direction).canInput();
    }

    @Override
    public boolean canTakeItemThroughFace(int i, @NotNull ItemStack itemStack, @NotNull Direction direction) {
        return advancedPlayerData.getIoMode().getExecute(direction).canOutput();
    }

    public void setPlay(boolean isPlay){
        this.advancedPlayerPlayingData.isPlay = isPlay;
        setChanged();
    }

    @Override
    public void onChunkUnloaded() {
        advancedPlayerPlayingData.isPlay = false;
        super.onChunkUnloaded();
    }

    @Override
    public void onLoad() {
        advancedPlayerPlayingData.isPlay = false;
        super.onLoad();
    }
}
