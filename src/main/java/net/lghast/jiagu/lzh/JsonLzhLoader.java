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
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class JsonLzhLoader {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new Gson();

    public enum Category {
        ITEM,
        ENTITY,
        ENCHANTMENT,
        EFFECT,
        POTION
    }

    public static Map<Category, Map<String, String>> loadAll() {
        Map<Category, Map<String, String>> result = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            result.put(category, new HashMap<>());
        }

        LoadStats stats = new LoadStats("LZH mappings");
        IModFileInfo modFileInfo = ModList.get().getModFileById(JiaguReappear.MOD_ID);
        if (modFileInfo == null) return result;

        Path root = modFileInfo.getFile().findResource("data/jiagureappear/lzh");
        if (root == null || !Files.exists(root)) {
            LOGGER.warn("LZH mapping folder not found.");
            return result;
        }

        try (DirectoryStream<Path> namespaceDirs = Files.newDirectoryStream(root)) {
            for (Path namespaceDir : namespaceDirs) {
                if (!Files.isDirectory(namespaceDir)) continue;

                String namespace = namespaceDir.getFileName().toString();
                if (isNamespaceUnavailable(namespace)) continue;

                try (DirectoryStream<Path> files = Files.newDirectoryStream(namespaceDir,
                        path -> path.getFileName().toString().endsWith(".json"))) {
                    for (Path file : files) {
                        parseFile(file, namespace, result, stats);
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("Error reading LZH mapping directory", e);
        }

        logCategories(result, stats);
        return result;
    }

    public static Map<Category, Map<String, String>> loadAll(Map<String, String> files) {
        Map<Category, Map<String, String>> result = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            result.put(category, new HashMap<>());
        }

        LoadStats stats = new LoadStats("LZH mappings");
        files.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(".json"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    String key = entry.getKey();
                    int slash = key.lastIndexOf('/');
                    if (slash <= 0) {
                        stats.skip(key, "<path>", "invalid LZH mapping path");
                        return;
                    }
                    String namespace = key.substring(0, slash);
                    if (isNamespaceUnavailable(namespace)) {
                        return;
                    }
                    String categoryName = key.substring(slash + 1, key.length() - 5);
                    parseJson(entry.getValue(), key, namespace, categoryName, result, stats);
                });

        logCategories(result, stats);
        return result;
    }

    private static void logCategories(Map<Category, Map<String, String>> result, LoadStats stats) {
        result.forEach((category, map) -> LOGGER.info("LZH {}: {}", category, map.size()));
        stats.log();
    }

    private static boolean isNamespaceUnavailable(String namespace) {
        return !"minecraft".equals(namespace) && ModUtils.isModUnloaded(namespace);
    }

    private static void parseFile(Path file, String namespace,
                                  Map<Category, Map<String, String>> result, LoadStats stats) {
        String fileName = file.getFileName().toString();
        String categoryName = fileName.substring(0, fileName.length() - 5);
        try {
            parseJson(Files.readString(file, StandardCharsets.UTF_8),
                    fileName, namespace, categoryName, result, stats);
        } catch (Exception e) {
            LOGGER.error("Failed to parse LZH mapping file: {}", file, e);
        }
    }

    private static void parseJson(String text, String source, String namespace, String categoryName,
                                  Map<Category, Map<String, String>> result, LoadStats stats) {
        Category category;
        try {
            category = Category.valueOf(categoryName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            stats.skip(source, source, "unknown LZH category");
            return;
        }

        JsonObject root;
        try {
            root = GSON.fromJson(text, JsonObject.class);
        } catch (Exception e) {
            LOGGER.error("Failed to parse LZH mapping JSON: {}", source, e);
            return;
        }
        if (root == null) return;

        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String path = entry.getKey();
            if (path == null || path.isBlank()) {
                stats.skip(source, "<empty>", "empty mapping key");
                continue;
            }

            String name;
            try {
                name = entry.getValue().getAsString();
            } catch (Exception e) {
                stats.skip(source, path, "value is not a string");
                continue;
            }
            if (name == null || name.isBlank()) {
                stats.skip(source, path, "blank mapping value");
                continue;
            }

            String id = path.contains(":") ? path : namespace + ":" + path;
            if (result.get(category).putIfAbsent(id, name) != null) {
                stats.duplicate(source, id);
            } else {
                stats.loaded();
            }
        }
    }
}
