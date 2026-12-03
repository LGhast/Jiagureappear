package net.lghast.jiagu.event;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.common.system.data.JiaguDataReloadListener;
import net.lghast.jiagu.network.JiaguDataHashPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

@SuppressWarnings("unused")
@EventBusSubscriber(modid = JiaguReappear.MOD_ID)
public class DataEvents {
    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new JiaguDataReloadListener());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(JiaguDataHashPayload::send);
    }
}
