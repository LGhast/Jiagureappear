package net.lghast.jiagu.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.config.SyncedServerConfig;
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
import java.util.concurrent.atomic.AtomicInteger;

public record JiaguDataSyncPayload(int session, int index, int total, String chunk) implements CustomPacketPayload {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int CHUNK_SIZE = 16000;
    private static final int MAX_CHUNKS = 4096;
    private static final long CHUNK_TIMEOUT_MS = 30_000L;
    private static final AtomicInteger SESSION = new AtomicInteger();

    private static String[] chunks = new String[0];
    private static int received;
    private static int currentSession = Integer.MIN_VALUE;
    private static long lastChunkAt;

    public static final CustomPacketPayload.Type<JiaguDataSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(JiaguReappear.MOD_ID, "jiagu_data_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, JiaguDataSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, JiaguDataSyncPayload::session,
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
        SyncedServerConfig.captureFromConfig();

        JsonObject data = new JsonObject();
        for (Map.Entry<String, Map<String, String>> folder : JiaguDataSource.allFiles().entrySet()) {
            JsonObject files = new JsonObject();
            for (Map.Entry<String, String> file : folder.getValue().entrySet()) {
                files.addProperty(file.getKey(), file.getValue());
            }
            data.add(folder.getKey(), files);
        }

        JsonObject config = new JsonObject();
        config.add("character_disassembling_mappings",
                toJsonArray(SyncedServerConfig.characterDisassemblingMappings()));
        config.add("character_mappings", toJsonArray(SyncedServerConfig.characterMappings()));
        config.add("item_lzh", toJsonArray(SyncedServerConfig.itemLzh()));
        config.add("entity_lzh", toJsonArray(SyncedServerConfig.entityLzh()));
        config.add("enchantment_lzh", toJsonArray(SyncedServerConfig.enchantmentLzh()));
        config.add("effect_lzh", toJsonArray(SyncedServerConfig.effectLzh()));
        config.add("potion_lzh", toJsonArray(SyncedServerConfig.potionLzh()));
        config.add("receiver_mappings", toJsonArray(SyncedServerConfig.receiverMappings()));

        JsonObject root = new JsonObject();
        root.add("data", data);
        root.add("config", config);

        String json = root.toString();
        int total = Math.max(1, (json.length() + CHUNK_SIZE - 1) / CHUNK_SIZE);
        int session = SESSION.incrementAndGet();
        for (int i = 0; i < total; i++) {
            int from = Math.min(json.length(), i * CHUNK_SIZE);
            int to = Math.min(json.length(), from + CHUNK_SIZE);
            PacketDistributor.sendToPlayer(player,
                    new JiaguDataSyncPayload(session, i, total, json.substring(from, to)));
        }
    }

    public static void handle(JiaguDataSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (payload.total() <= 0 || payload.total() > MAX_CHUNKS) {
                return;
            }
            if (payload.index() < 0 || payload.index() >= payload.total()) {
                return;
            }

            long now = System.currentTimeMillis();
            if (payload.session() != currentSession
                    || payload.total() != chunks.length
                    || now - lastChunkAt > CHUNK_TIMEOUT_MS) {
                currentSession = payload.session();
                chunks = new String[payload.total()];
                received = 0;
            }

            if (chunks[payload.index()] != null) {
                return;
            }

            chunks[payload.index()] = payload.chunk();
            received++;
            lastChunkAt = now;
            if (received < chunks.length) {
                return;
            }

            String json = String.join("", chunks);
            reset();

            try {
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                JsonObject data = root.getAsJsonObject("data");
                Map<String, Map<String, String>> folders = new LinkedHashMap<>();
                for (String folder : List.of(JiaguDataSource.CHARACTER, JiaguDataSource.COUNTERPART,
                        JiaguDataSource.IDIOM, JiaguDataSource.LZH, JiaguDataSource.RECEIVER)) {
                    JsonObject files = data == null ? null : data.getAsJsonObject(folder);
                    Map<String, String> loaded = new LinkedHashMap<>();
                    if (files != null) {
                        for (String key : files.keySet()) {
                            loaded.put(key, files.get(key).getAsString());
                        }
                    }
                    folders.put(folder, loaded);
                }

                JsonObject config = root.getAsJsonObject("config");
                SyncedServerConfig.set(
                        readStringList(config, "character_disassembling_mappings"),
                        readStringList(config, "character_mappings"),
                        readStringList(config, "item_lzh"),
                        readStringList(config, "entity_lzh"),
                        readStringList(config, "enchantment_lzh"),
                        readStringList(config, "effect_lzh"),
                        readStringList(config, "potion_lzh"),
                        readStringList(config, "receiver_mappings"));

                JiaguDataSource.setFromNetwork(folders);
                JiaguDataReloader.reloadFromSource();
                JiaguDataHashPayload.markSynced();
            } catch (Exception exception) {
                LOGGER.error("Failed to apply synced jiagu data", exception);
            }
        });
    }

    public static void reset() {
        chunks = new String[0];
        received = 0;
        currentSession = Integer.MIN_VALUE;
        lastChunkAt = 0L;
    }

    private static JsonArray toJsonArray(List<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    private static List<String> readStringList(JsonObject root, String key) {
        if (root == null) {
            return List.of();
        }
        JsonArray array = root.getAsJsonArray(key);
        if (array == null) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonElement element : array) {
            if (element != null && !element.isJsonNull()) {
                values.add(element.getAsString());
            }
        }
        return List.copyOf(values);
    }
}
