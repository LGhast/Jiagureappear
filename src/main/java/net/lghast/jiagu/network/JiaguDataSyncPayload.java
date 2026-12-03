package net.lghast.jiagu.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.common.system.data.JiaguDataReloader;
import net.lghast.jiagu.common.system.data.JiaguDataSource;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record JiaguDataSyncPayload(int index, int total, String chunk) implements CustomPacketPayload {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int CHUNK_SIZE = 16000;

    private static final List<String> RECEIVED = new ArrayList<>();
    private static int expected;
    private static long lastChunkAt;

    public static final CustomPacketPayload.Type<JiaguDataSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(JiaguReappear.MOD_ID, "jiagu_data_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, JiaguDataSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, JiaguDataSyncPayload::index,
                    ByteBufCodecs.VAR_INT, JiaguDataSyncPayload::total,
                    ByteBufCodecs.STRING_UTF8, JiaguDataSyncPayload::chunk,
                    JiaguDataSyncPayload::new
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player) {
        if (JiaguDataSource.hasNoData()) {
            return;
        }

        JsonObject root = new JsonObject();
        for (Map.Entry<String, Map<String, String>> folder : JiaguDataSource.allFiles().entrySet()) {
            JsonObject files = new JsonObject();
            for (Map.Entry<String, String> file : folder.getValue().entrySet()) {
                files.addProperty(file.getKey(), file.getValue());
            }
            root.add(folder.getKey(), files);
        }

        String json = root.toString();
        int total = Math.max(1, (json.length() + CHUNK_SIZE - 1) / CHUNK_SIZE);
        for (int i = 0; i < total; i++) {
            int from = Math.min(json.length(), i * CHUNK_SIZE);
            int to = Math.min(json.length(), from + CHUNK_SIZE);
            PacketDistributor.sendToPlayer(player, new JiaguDataSyncPayload(i, total, json.substring(from, to)));
        }
    }

    public static void handle(JiaguDataSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            long now = System.currentTimeMillis();
            if (payload.index() == 0
                    || payload.total() != expected
                    || payload.index() != RECEIVED.size()
                    || now - lastChunkAt > 30_000L) {
                RECEIVED.clear();
                expected = payload.total();
            }
            lastChunkAt = now;

            RECEIVED.add(payload.chunk());
            if (RECEIVED.size() < expected) {
                return;
            }
            if (RECEIVED.size() != expected) {
                RECEIVED.clear();
                expected = 0;
                return;
            }

            String json = String.join("", RECEIVED);
            RECEIVED.clear();
            expected = 0;
            lastChunkAt = 0L;

            try {
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                Map<String, Map<String, String>> folders = new LinkedHashMap<>();
                for (String folder : List.of(JiaguDataSource.CHARACTER, JiaguDataSource.COUNTERPART,
                        JiaguDataSource.IDIOM, JiaguDataSource.LZH, JiaguDataSource.RECEIVER)) {
                    JsonObject files = root.getAsJsonObject(folder);
                    Map<String, String> loaded = new LinkedHashMap<>();
                    if (files != null) {
                        for (String key : files.keySet()) {
                            loaded.put(key, files.get(key).getAsString());
                        }
                    }
                    folders.put(folder, loaded);
                }

                JiaguDataSource.setFromNetwork(folders);
                JiaguDataReloader.reloadFromSource();
                JiaguDataHashPayload.markSynced();
            } catch (Exception exception) {
                LOGGER.error("Failed to apply synced jiagu data", exception);
            }
        });
    }
}
