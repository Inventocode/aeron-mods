package com.gly091020.netmusicadvancedplayer.data;

import com.github.tartaricacid.netmusic.init.InitItems;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class AdvancedPlayerRecipeProvider extends RecipeProvider {
    public AdvancedPlayerRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> providerCompletableFuture) {
        super(output, providerCompletableFuture);
    }

    @Override
    protected void buildRecipes(@NotNull RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(
                RecipeCategory.MISC,
                NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM.get())
                .requires(InitItems.MUSIC_PLAYER.get())
                .unlockedBy("has_player", has(InitItems.MUSIC_PLAYER.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "normal_to_advanced"));
        ShapelessRecipeBuilder.shapeless(
                RecipeCategory.MISC,
                InitItems.MUSIC_PLAYER.get())
                .requires(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM.get())
                .unlockedBy("has_advanced_player", has(NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM.get()))
                .save(output, ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "advanced_to_normal"));
    }
}
