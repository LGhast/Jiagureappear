package net.lghast.jiagu.config;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.character.CharacterInfo;
import net.lghast.jiagu.lzh.LzhMappings;
import net.lghast.jiagu.network.JiaguDataHashPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@SuppressWarnings("unused")
@EventBusSubscriber(modid = JiaguReappear.MOD_ID)
public class ConfigEventHandler {
    @SubscribeEvent
    public static void onLoadConfig(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == CommonConfig.SPEC) {
            CharacterInfo.reloadFromConfig();
        }
    }

    @SubscribeEvent
    public static void onReloadConfig(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == CommonConfig.SPEC) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null || FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
                SyncedServerConfig.captureFromConfig();
            }
            CharacterInfo.reloadFromConfig();
            LzhMappings.reloadFromConfig();

            if (server != null) {
                server.execute(() -> {
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        JiaguDataHashPayload.send(player);
                    }
                });
            }
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        SyncedServerConfig.captureFromConfig();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SyncedServerConfig.clear();
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        LzhMappings.initialize();
    }
}
