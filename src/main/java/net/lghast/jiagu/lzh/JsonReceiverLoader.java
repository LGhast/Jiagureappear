package net.lghast.jiagu.lzh;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.utils.LoadStats;
import net.lghast.jiagu.utils.ModUtils;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class JsonReceiverLoader {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new Gson();

    public static Map<String, String> loadAll() {
        Map<String, String> result = new HashMap<>();
        LoadStats stats = new LoadStats("Receiver mappings");

        IModFileInfo modFileInfo = ModList.get().getModFileById(JiaguReappear.MOD_ID);
        if (modFileInfo == null) return result;

        Path root = modFileInfo.getFile().findResource("data/jiagureappear/receiver");
        if (root == null || !Files.exists(root)) {
            LOGGER.warn("Receiver mapping folder not found.");
            return result;
        }

        try (DirectoryStream<Path> files = Files.newDirectoryStream(root,
                path -> path.getFileName().toString().endsWith(".json"))) {
            for (Path file : files) {
                parseFile(file, result, stats);
            }
        } catch (IOException e) {
            LOGGER.error("Error reading receiver mapping directory", e);
        }

        stats.log();
        return result;
    }

    public static Map<String, String> loadAll(Map<String, String> files) {
        Map<String, String> result = new HashMap<>();
        LoadStats stats = new LoadStats("Receiver mappings");

        files.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(".json"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    String key = entry.getKey();
                    String fileName = key;
                    int slash = key.lastIndexOf('/');
                    if (slash >= 0) {
                        fileName = key.substring(slash + 1);
                    }
                    if (!fileName.endsWith(".json")) {
                        return;
                    }
                    String namespace = fileName.substring(0, fileName.length() - 5);
                    if (!"minecraft".equals(namespace) && ModUtils.isModUnloaded(namespace)) {
                        return;
                    }
                    parseJson(entry.getValue(), key, namespace, result, stats);
                });

        stats.log();
        return result;
    }

    private static void parseFile(Path file, Map<String, String> result, LoadStats stats) {
        String fileName = file.getFileName().toString();
        String namespace = fileName.substring(0, fileName.length() - 5);
        if (!"minecraft".equals(namespace) && ModUtils.isModUnloaded(namespace)) {
            return;
        }

        try {
            parseJson(Files.readString(file, StandardCharsets.UTF_8),
                    fileName, namespace, result, stats);
        } catch (Exception e) {
            LOGGER.error("Failed to parse receiver mapping file: {}", file, e);
        }
    }

    private static void parseJson(String text, String source, String namespace,
                                  Map<String, String> result, LoadStats stats) {
        JsonObject root;
        try {
            root = GSON.fromJson(text, JsonObject.class);
        } catch (Exception e) {
            LOGGER.error("Failed to parse receiver mapping JSON: {}", source, e);
            return;
        }
        if (root == null) return;

        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String enchantPath = entry.getKey();
            if (enchantPath == null || enchantPath.isBlank()) {
                stats.skip(source, "<empty>", "empty enchantment key");
                continue;
            }

            String receiverId;
            try {
                receiverId = entry.getValue().getAsString();
            } catch (Exception e) {
                stats.skip(source, enchantPath, "value is not a string");
                continue;
            }
            if (receiverId == null || receiverId.isBlank()) {
                stats.skip(source, enchantPath, "blank receiver value");
                continue;
            }

            String enchantId = enchantPath.contains(":")
                    ? enchantPath
                    : namespace + ":" + enchantPath;
            if (result.putIfAbsent(enchantId, receiverId) != null) {
                stats.duplicate(source, enchantId);
            } else {
                stats.loaded();
            }
        }
    }
}
