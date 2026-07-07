package com.gly091020.netmusicadvancedplayer.data;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = NetMusicAdvancedPlayer.MODID)
public class AdvancedPlayerDataGenerator {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        if(event.includeServer()){
            generator.addProvider(true, new AdvancedPlayerBlockStateProvider(output, existingFileHelper));
            generator.addProvider(true, new AdvancedPlayerLootTableProvider(output, lookupProvider));
            generator.addProvider(true, new AdvancedPlayerBlockTagsProvider(output, lookupProvider, existingFileHelper));
            generator.addProvider(true, new AdvancedPlayerRecipeProvider(output, lookupProvider));
        }
    }
}
