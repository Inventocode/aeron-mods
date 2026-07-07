package com.gly091020.netmusicadvancedplayer.data;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class AdvancedPlayerLootTableProvider extends LootTableProvider {
    public AdvancedPlayerLootTableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider) {
        super(output, Set.of(), List.of(
                new SubProviderEntry(Block::new, LootContextParamSets.BLOCK)
        ), provider);
    }

    private static class Block extends BlockLootSubProvider {
        protected Block(HolderLookup.Provider provider) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), provider);
        }

        @Override
        protected void generate() {
            dropSelf(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get());
        }

        @Override
        protected @NotNull Iterable<net.minecraft.world.level.block.Block> getKnownBlocks() {
            return List.of(
                    NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get()
            );
        }
    }
}
