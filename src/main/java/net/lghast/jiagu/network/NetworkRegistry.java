package net.lghast.jiagu.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@SuppressWarnings("unused")
@EventBusSubscriber()
public class NetworkRegistry {
    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1.0");

        registrar.playToServer(
                OpenPrescriptionGuiPayload.TYPE,
                OpenPrescriptionGuiPayload.STREAM_CODEC,
                OpenPrescriptionGuiPayload::handle
        );

        registrar.playToServer(
                CraftPrescriptionPayload.TYPE,
                CraftPrescriptionPayload.STREAM_CODEC,
                CraftPrescriptionPayload::handle
        );

        registrar.playToServer(
                OpenCharacterCrafterPayload.TYPE,
                OpenCharacterCrafterPayload.STREAM_CODEC,
                OpenCharacterCrafterPayload::handle
        );

        registrar.playToClient(
                IdiomCollectedPayload.TYPE,
                IdiomCollectedPayload.STREAM_CODEC,
                IdiomCollectedPayload::handle
        );

        registrar.playToClient(
                JiaguDataHashPayload.TYPE,
                JiaguDataHashPayload.STREAM_CODEC,
                JiaguDataHashPayload::handle
        );

        registrar.playToServer(
                RequestJiaguDataPayload.TYPE,
                RequestJiaguDataPayload.STREAM_CODEC,
                (payload, context) -> RequestJiaguDataPayload.handle(context)
        );

        registrar.playToClient(
                JiaguDataSyncPayload.TYPE,
                JiaguDataSyncPayload.STREAM_CODEC,
                JiaguDataSyncPayload::handle
        );
    }
}
