package com.gly091020.netmusicadvancedplayer.client;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.client.renderer.AdvancedPlayerRenderer;
import com.gly091020.netmusicadvancedplayer.client.renderer.ModelAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.item.AdvancedPlayerItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = NetMusicAdvancedPlayer.MODID, value = Dist.CLIENT)
public class EventHandler {
    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(NetMusicAdvancedPlayer.ADVANCED_PLAYER_MENU.get(), AdvancedPlayerScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ENTITY.get(),
                AdvancedPlayerRenderer::new
        );
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(AdvancedPlayerItem.ITEM_EXTENSIONS, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK_ITEM.get());
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModelAdvancedPlayer.LAYER, ModelAdvancedPlayer::createBodyLayer);
    }
}
