package com.gly091020.netmusicadvancedplayer.create;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.create.network.*;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;

public class CreateRegistry {
    public static DeferredHolder<MenuType<?>, MenuType<MovingAdvancedPlayerMenu>> MOVING_ADVANCED_PLAYER_MENU;
    public static void registry(IEventBus bus){
        bus.addListener(EventHandler::onRegisterScreens);
        NeoForge.EVENT_BUS.register(EventHandler.class);
    }

    public static void registryAdvancedPlayerBlock(Block block){
        MovementBehaviour.REGISTRY.register(block,
                new AdvancedPlayerMovementBehaviour());
        MovingInteractionBehaviour.REGISTRY.register(block,
                new AdvancedPlayerMovingInteractionBehaviour());
        MOVING_ADVANCED_PLAYER_MENU = NetMusicAdvancedPlayer.MENUS.register("moving_advanced_player",
                () -> IMenuTypeExtension.create(MovingAdvancedPlayerMenu::new));
    }

    public static void registerPayloadHandlers(PayloadRegistrar registrar){
        registrar.playToServer(
                OpenMovingPlayerPacket.TYPE,
                OpenMovingPlayerPacket.STREAM_CODEC,
                ServerHandler::handleOpenMovingPlayerPacket
        );
        registrar.playToServer(
                UpdateMovingPlayerDataPacketCTS.TYPE,
                UpdateMovingPlayerDataPacketCTS.STREAM_CODEC,
                ServerHandler::handleUpdateMovingPlayerDataPacket
        );

        if(FMLEnvironment.dist.isClient()) {
            registrar.playToClient(
                    MovingPlayerMusicToClientPack.TYPE,
                    MovingPlayerMusicToClientPack.STREAM_CODEC,
                    ClientHandler::handleMovingPlayerMusicToClientPack
            );
            registrar.playToClient(
                    UpdateMovingPlayerDataPacketSTC.TYPE,
                    UpdateMovingPlayerDataPacketSTC.STREAM_CODEC,
                    ClientHandler::handleUpdateClientMovingPlayerDataPacket
            );
        } else {
            registrar.playToClient(
                    MovingPlayerMusicToClientPack.TYPE,
                    MovingPlayerMusicToClientPack.STREAM_CODEC,
                    (movingPlayerMusicToClientPack, iPayloadContext) -> {}
            );

            registrar.playToClient(
                    UpdateMovingPlayerDataPacketSTC.TYPE,
                    UpdateMovingPlayerDataPacketSTC.STREAM_CODEC,
                    (updateMovingPlayerDataPacketSTC, iPayloadContext) -> {}
            );
        }
    }
}
