package net.lghast.jiagu.network;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.config.SyncedServerConfig;
import net.lghast.jiagu.common.system.data.JiaguDataSource;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record JiaguDataHashPayload(int dataHash, int configHash) implements CustomPacketPayload {
    private static final long REQUEST_INTERVAL_MS = 5_000L;

    private static long lastRequestAt;
    private static boolean requested;

    public static final CustomPacketPayload.Type<JiaguDataHashPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(JiaguReappear.MOD_ID, "jiagu_data_hash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, JiaguDataHashPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, JiaguDataHashPayload::dataHash,
                    ByteBufCodecs.VAR_INT, JiaguDataHashPayload::configHash,
                    JiaguDataHashPayload::new
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player) {
        SyncedServerConfig.captureFromConfig();
        PacketDistributor.sendToPlayer(player,
                new JiaguDataHashPayload(JiaguDataSource.dataHash(), SyncedServerConfig.configHash()));
    }

    public static void handle(JiaguDataHashPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (JiaguDataSource.dataHash() == payload.dataHash()
                    && SyncedServerConfig.isSynced()
                    && SyncedServerConfig.configHash() == payload.configHash()) {
                markSynced();
                return;
            }

            long now = System.currentTimeMillis();
            if (requested && now - lastRequestAt < REQUEST_INTERVAL_MS) {
                return;
            }
            requested = true;
            lastRequestAt = now;
            PacketDistributor.sendToServer(new RequestJiaguDataPayload());
        });
    }

    public static void markSynced() {
        reset();
    }

    public static void reset() {
        requested = false;
        lastRequestAt = 0L;
    }
}
