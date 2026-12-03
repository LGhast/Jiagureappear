package net.lghast.jiagu.character;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.utils.LoadStats;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class JsonCounterpartLoader {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new Gson();

    public static Map<String, String> loadAll() {
        Map<String, String> result = new HashMap<>();
        LoadStats stats = new LoadStats("Counterpart data");

        Path directory = findResource("data/jiagureappear/counterpart");
        if (directory != null && Files.isDirectory(directory)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(directory,
                    path -> path.getFileName().toString().endsWith(".json"))) {
                for (Path file : files) {
                    parseFile(file, result, stats);
                }
            } catch (IOException e) {
                LOGGER.error("Error reading counterpart JSON directory", e);
            }
        }

        Path file = findResource("data/jiagureappear/counterpart.json");
        if (file != null && Files.isRegularFile(file)) {
            parseFile(file, result, stats);
        }

        if (result.isEmpty()) {
            LOGGER.warn("No counterpart JSON data loaded from mod jar.");
        }
        stats.log();
        return result;
    }

    public static Map<String, String> loadAll(Map<String, String> files) {
        Map<String, String> result = new HashMap<>();
        LoadStats stats = new LoadStats("Counterpart data");

        files.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(".json"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> parseJson(entry.getValue(), entry.getKey(), result, stats));

        if (result.isEmpty()) {
            LOGGER.warn("No counterpart JSON data loaded from resource packs.");
        }
        stats.log();
        return result;
    }

    private static Path findResource(String resourcePath) {
        IModFileInfo modFileInfo = ModList.get().getModFileById(JiaguReappear.MOD_ID);
        if (modFileInfo != null) {
            Path path = modFileInfo.getFile().findResource(resourcePath);
            if (path != null && Files.exists(path)) {
                return path;
            }
        }

        try {
            URL url = JiaguReappear.class.getClassLoader().getResource(resourcePath);
            if (url != null) {
                return Paths.get(url.toURI());
            }
        } catch (Exception ignored) {}

        return null;
    }

    private static void parseFile(Path file, Map<String, String> result, LoadStats stats) {
        try {
            parseJson(Files.readString(file, StandardCharsets.UTF_8),
                    file.getFileName().toString(), result, stats);
        } catch (Exception e) {
            LOGGER.error("Failed to parse counterpart JSON file: {}", file, e);
        }
    }

    private static void parseJson(String text, String source, Map<String, String> result, LoadStats stats) {
        JsonObject root;
        try {
            root = GSON.fromJson(text, JsonObject.class);
        } catch (Exception e) {
            LOGGER.error("Failed to parse counterpart JSON: {}", source, e);
            return;
        }
        if (root == null) return;

        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String simplified = entry.getKey();
            if (simplified == null || simplified.isBlank()) {
                stats.skip(source, "<empty>", "empty simplified key");
                continue;
            }

            String traditional;
            try {
                traditional = entry.getValue().getAsString();
            } catch (Exception e) {
                stats.skip(source, simplified, "value is not a string");
                continue;
            }
            if (traditional == null || traditional.isBlank()) {
                stats.skip(source, simplified, "blank traditional value");
                continue;
            }

            if (result.putIfAbsent(simplified, traditional) != null) {
                stats.duplicate(source, simplified);
            } else {
                stats.loaded();
            }
        }
    }
}
