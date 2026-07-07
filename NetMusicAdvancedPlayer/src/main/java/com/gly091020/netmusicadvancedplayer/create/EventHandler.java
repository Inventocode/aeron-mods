package com.gly091020.netmusicadvancedplayer.create;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber
public class EventHandler {
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(CreateRegistry.MOVING_ADVANCED_PLAYER_MENU.get(), MovingAdvancedPlayerScreen::new);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event){
        MovingMusicManager.tick();
    }

    @SubscribeEvent
    public static void onStart(ServerStartingEvent event){
        MovingMusicManager.init();
    }
}
