package com.gly091020.netmusicadvancedplayer.item;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.client.renderer.AdvancedPlayerItemRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AdvancedPlayerItem extends BlockItem {
    public static final IClientItemExtensions ITEM_EXTENSIONS = FMLEnvironment.dist == Dist.CLIENT ? new IClientItemExtensions() {
        @Override
        public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
            Minecraft minecraft = Minecraft.getInstance();
            return new AdvancedPlayerItemRenderer(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
        }
    } : null;
    public AdvancedPlayerItem(Properties properties) {
        super(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get(), properties);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(@NotNull BlockPos pos, @NotNull Level level, @Nullable Player player, @NotNull ItemStack stack, @NotNull BlockState state) {
        super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        if(level.getBlockEntity(pos) instanceof AdvancedPlayerBlockEntity blockEntity){
            var data = stack.get(NetMusicAdvancedPlayer.ADVANCED_PLAYER_DATA_COMPONENT);
            if(data == null)return true;
            blockEntity.setAdvancedPlayerData(data.getData());
        }
        return true;
    }
}
