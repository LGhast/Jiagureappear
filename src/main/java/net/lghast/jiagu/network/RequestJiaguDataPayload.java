package net.lghast.jiagu.network;

import net.lghast.jiagu.JiaguReappear;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record RequestJiaguDataPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestJiaguDataPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(JiaguReappear.MOD_ID, "request_jiagu_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestJiaguDataPayload> STREAM_CODEC =
            StreamCodec.unit(new RequestJiaguDataPayload());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                JiaguDataSyncPayload.send(player);
            }
        });
    }
}
