package com.gly091020.netmusicadvancedplayer;

import com.github.tartaricacid.netmusic.init.InitBlocks;
import com.github.tartaricacid.netmusic.init.InitItems;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlock;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.gly091020.netmusicadvancedplayer.create.CreateRegistry;
import com.gly091020.netmusicadvancedplayer.item.AdvancedPlayerItem;
import com.gly091020.netmusicadvancedplayer.menu.AdvancedPlayerMenu;
import com.gly091020.netmusicadvancedplayer.util.AdvancedPlayerDataComponent;
import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(NetMusicAdvancedPlayer.MODID)
public class NetMusicAdvancedPlayer {
    public static final String MODID = "netmusicadvancedplayer";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);

    public static final DeferredHolder<Block, AdvancedPlayerBlock> ADVANCED_PLAYER_BLOCK = BLOCKS.register("advanced_player", () ->
            createAdvancedPlayerBlock(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(0.5F).noOcclusion()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_PLAYER_BLOCK_ITEM = ITEMS.register("advanced_player", () -> new AdvancedPlayerItem(new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedPlayerBlockEntity>> ADVANCED_PLAYER_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register("advanced_player", () ->
            BlockEntityType.Builder.of(AdvancedPlayerBlockEntity::new, ADVANCED_PLAYER_BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<AdvancedPlayerMenu>> ADVANCED_PLAYER_MENU = MENUS.register("advanced_player",
            () -> IMenuTypeExtension.create(AdvancedPlayerMenu::new));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AdvancedPlayerDataComponent>> ADVANCED_PLAYER_DATA_COMPONENT = DATA_COMPONENT_TYPES.register("advanced_player_data", () ->
            DataComponentType.<AdvancedPlayerDataComponent>builder()
                    .persistent(AdvancedPlayerDataComponent.CODEC)
                    .build()
    );
    public static final Logger LOGGER = LogUtils.getLogger();

    public NetMusicAdvancedPlayer(IEventBus bus){
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITY_TYPES.register(bus);
        MENUS.register(bus);
        DATA_COMPONENT_TYPES.register(bus);

        if(hasCreate())
            CreateRegistry.registry(bus);
    }

    public static AdvancedPlayerBlock createAdvancedPlayerBlock(BlockBehaviour.Properties properties){
        var b = new AdvancedPlayerBlock(properties);
        if(hasCreate())
            CreateRegistry.registryAdvancedPlayerBlock(b);
        return b;
    }

    public static boolean hasPlayList(){
        return ModList.get().isLoaded("net_music_list");
    }

    public static boolean hasCreate(){
        return ModList.get().isLoaded("create");
    }

    @EventBusSubscriber
    public static class EventHandler{
        @SubscribeEvent
        public static void onCreativeModeTabBuildContents(BuildCreativeModeTabContentsEvent event) {
            if(!event.getTab().equals(InitItems.NET_MUSIC_TAB.get()))return;
            event.insertAfter(InitItems.MUSIC_PLAYER.get().getDefaultInstance(),
                    ADVANCED_PLAYER_BLOCK_ITEM.get().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}
