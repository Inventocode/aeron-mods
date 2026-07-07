package com.gly091020.netmusicadvancedplayer.data;

import com.github.tartaricacid.netmusic.NetMusic;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class AdvancedPlayerBlockStateProvider extends BlockStateProvider {
    public AdvancedPlayerBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, NetMusicAdvancedPlayer.MODID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        simpleBlock(
                NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get(),
                new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath(NetMusic.MOD_ID,
                        "block/music_player"))
        );
    }
}
