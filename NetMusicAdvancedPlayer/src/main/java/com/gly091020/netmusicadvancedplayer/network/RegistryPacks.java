package com.gly091020.netmusicadvancedplayer.network;

import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.create.CreateRegistry;
import com.gly091020.netmusicadvancedplayer.network.pack.MusicToClientPack;
import com.gly091020.netmusicadvancedplayer.network.pack.NextMusicCTSPacket;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayModePack;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayingPack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = NetMusicAdvancedPlayer.MODID)
public class RegistryPacks {
    private static final String PROTOCOL_VERSION = "1.0.0";

    @SubscribeEvent
    public static void registerPayloadHandlers(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(
                UpdatePlayModePack.TYPE,
                UpdatePlayModePack.STREAM_CODEC,
                ServerHandler::handleUpdatePlayModePack
        );

        registrar.playToServer(
                UpdatePlayingPack.TYPE,
                UpdatePlayingPack.STREAM_CODEC,
                ServerHandler::handleUpdatePlayingPack
        );

        registrar.playToServer(
                NextMusicCTSPacket.TYPE,
                NextMusicCTSPacket.STREAM_CODEC,
                ServerHandler::handleNextMusicCTSPacket
        );

        if (FMLEnvironment.dist.isClient()) {
            registrar.playToClient(
                    MusicToClientPack.TYPE,
                    MusicToClientPack.STREAM_CODEC,
                    ClientHandler::handleMusicToClientPack
            );
        } else {
            registrar.playToClient(
                    MusicToClientPack.TYPE,
                    MusicToClientPack.STREAM_CODEC,
                    (musicToClientPack, iPayloadContext) -> {}
            );
        }

        if(NetMusicAdvancedPlayer.hasCreate())
            CreateRegistry.registerPayloadHandlers(registrar);
    }
}
