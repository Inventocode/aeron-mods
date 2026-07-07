package com.gly091020.netmusicadvancedplayer.block;

import com.github.tartaricacid.netmusic.block.BlockMusicPlayer;
import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerDataComponent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.TickPriority;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class AdvancedPlayerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 6, 14);
    public AdvancedPlayerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec((properties) -> new BlockMusicPlayer());
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection().getOpposite();
        return this.defaultBlockState().setValue(FACING, direction);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new AdvancedPlayerBlockEntity(blockPos, blockState);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, Level level,
                                                        @NotNull BlockPos pos, @NotNull Player player,
                                                        @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof AdvancedPlayerBlockEntity advancedPlayer) {
                MenuProvider menuProvider = new SimpleMenuProvider(
                        advancedPlayer,
                        advancedPlayer.getDefaultName()
                );
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.openMenu(menuProvider, buf -> buf.writeBlockPos(pos));
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected @NotNull List<ItemStack> getDrops(@NotNull BlockState state, LootParams.@NotNull Builder builder) {
        var drops = super.getDrops(state, builder);
        BlockEntity blockentity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockentity instanceof AdvancedPlayerBlockEntity advancedPlayerBlockEntity) {
            for (ItemStack stack : drops) {
                if (stack.is(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM)) {
                    stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(advancedPlayerBlockEntity.getItems()));
                    stack.set(NetMusicAdvancedPlayer.ADVANCED_PLAYER_DATA_COMPONENT, AdvancedPlayerDataComponent.of(advancedPlayerBlockEntity.getAdvancedPlayerData()));
                    break;
                }
            }
        }
        return drops;
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity advancedPlayerBlockEntity){
            if(!level.isClientSide && player.isCreative() && !advancedPlayerBlockEntity.isEmpty()){
                ItemStack stack = new ItemStack(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM.get(), 1);
                stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(advancedPlayerBlockEntity.getItems()));
                stack.set(NetMusicAdvancedPlayer.ADVANCED_PLAYER_DATA_COMPONENT, AdvancedPlayerDataComponent.of(advancedPlayerBlockEntity.getAdvancedPlayerData()));
                ItemEntity itemEntity = new ItemEntity(EntityType.ITEM, level);
                itemEntity.setItem(stack);
                itemEntity.setPos(pos.getCenter());
                level.addFreshEntity(itemEntity);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull BlockState state, @NotNull HitResult target, @NotNull LevelReader level, @NotNull BlockPos pos, @NotNull Player player) {
        if(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity advancedPlayerBlockEntity){
            ItemStack stack = super.getCloneItemStack(state, target, level, pos, player);
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(advancedPlayerBlockEntity.getItems()));
            stack.set(NetMusicAdvancedPlayer.ADVANCED_PLAYER_DATA_COMPONENT, AdvancedPlayerDataComponent.of(advancedPlayerBlockEntity.getAdvancedPlayerData()));
            return stack;
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> blockEntityType) {
        if(!blockEntityType.equals(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ENTITY.get()))return null;
        return (level1, blockPos, blockState, t) -> {
            if(t instanceof AdvancedPlayerBlockEntity entity && !level.isClientSide)AdvancedPlayerBlockEntity.tick(level1, blockPos, blockState, entity);
        };
    }

    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource source) {
        if(!(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity blockEntity))return;
        if(!blockEntity.next()){
            blockEntity.getAdvancedPlayerPlayingData().isPlay = false;
            return;
        }
        ItemMusicCD.SongInfo songInfo = blockEntity.getInfo();
        if (songInfo != null) {
            blockEntity.setPlayToClient(songInfo);
        }else{
            blockEntity.getAdvancedPlayerPlayingData().isPlay = false;
            blockEntity.setChanged();
        }
        level.neighborChanged(pos.above(), state.getBlock(), pos);
        level.neighborChanged(pos.below(), state.getBlock(), pos);
        level.neighborChanged(pos.west(), state.getBlock(), pos);
        level.neighborChanged(pos.east(), state.getBlock(), pos);
        level.neighborChanged(pos.south(), state.getBlock(), pos);
        level.neighborChanged(pos.north(), state.getBlock(), pos);
    }

    @Override
    public boolean isSignalSource(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction) {
        if(!(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity blockEntity))return 0;
        switch (blockEntity.getAdvancedPlayerData().getRedstoneMode().getExecute(direction.getOpposite())){
            case IS_PLAYING -> {
                if(blockEntity.getAdvancedPlayerPlayingData().isPlay)return 15;
            }
        }
        return 0;
    }

    @Override
    protected int getDirectSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction) {
        return 0;
    }

    @Override
    protected void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Block block, @NotNull BlockPos blockPos, boolean b) {
        if(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity blockEntity) {
            for (Direction direction : Direction.values()) {
                var inputSignal = level.getSignal(pos.relative(direction), direction.getOpposite());
                if (inputSignal == 0) continue;
                switch (blockEntity.getAdvancedPlayerData().getRedstoneMode().getExecute(direction)){
                    case STOP_MUSIC -> blockEntity.setPlay(false);
                    case NEXT_MUSIC -> {
                        var old = blockEntity.getInfo();
                        if(blockEntity.next()) {
                            var _new = blockEntity.getInfo();
                            if(old != null && _new != null && Objects.equals(old.songUrl, _new.songUrl)) {
                                blockEntity.getAdvancedPlayerPlayingData().isPlay = false;
                                blockEntity.setChanged();
                                level.scheduleTick(blockEntity.getBlockPos(), blockEntity.getBlockState().getBlock(), 10, TickPriority.HIGH);
                            }else{
                                blockEntity.tryPlay();
                            }
                        }
                    }
                }
            }
        }

        super.neighborChanged(state, level, pos, block, blockPos, b);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter getter, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }
}
