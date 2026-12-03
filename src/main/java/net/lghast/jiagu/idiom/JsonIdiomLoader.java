package net.lghast.jiagu.idiom;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.utils.LoadStats;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class JsonIdiomLoader {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new Gson();

    public static Map<String, IdiomInfo> loadAll() {
        Map<String, IdiomInfo> map = new HashMap<>();
        LoadStats stats = new LoadStats("Idiom data");
        Path file = findResource();
        if (file != null && Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                if (root != null) {
                    for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                        parseEntry(entry.getKey(), entry.getValue(), map, stats, file.getFileName().toString());
                    }
                }
            } catch (Exception e) {
                LOGGER.error("Failed to parse idiom JSON file", e);
            }
        } else {
            LOGGER.warn("No idiom JSON data loaded from mod jar.");
        }
        stats.log();
        return map;
    }

    public static Map<String, IdiomInfo> loadAll(Map<String, String> files) {
        Map<String, IdiomInfo> map = new HashMap<>();
        LoadStats stats = new LoadStats("Idiom data");

        files.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(".json"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> parseJson(entry.getValue(), entry.getKey(), map, stats));

        if (map.isEmpty()) {
            LOGGER.warn("No idiom JSON data loaded from resource packs.");
        }
        stats.log();
        return map;
    }

    private static void parseJson(String text, String source, Map<String, IdiomInfo> map, LoadStats stats) {
        JsonObject root;
        try {
            root = GSON.fromJson(text, JsonObject.class);
        } catch (Exception e) {
            LOGGER.error("Failed to parse idiom JSON: {}", source, e);
            return;
        }
        if (root == null) return;

        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            parseEntry(entry.getKey(), entry.getValue(), map, stats, source);
        }
    }

    private static void parseEntry(String id, JsonElement element, Map<String, IdiomInfo> map,
                                   LoadStats stats, String source) {
        if (id == null || id.isBlank()) {
            stats.skip(source, "<empty>", "empty idiom id");
            return;
        }
        if (!element.isJsonObject()) {
            stats.skip(source, id, "entry is not an object");
            return;
        }

        JsonObject obj = element.getAsJsonObject();
        JsonElement charactersElem = obj.get("characters");
        JsonElement iconElem = obj.get("icon");
        if (charactersElem == null || iconElem == null
                || !charactersElem.isJsonPrimitive() || !iconElem.isJsonPrimitive()) {
            stats.skip(source, id, "missing characters/icon");
            return;
        }

        String characters;
        String icon;
        try {
            characters = charactersElem.getAsString();
            icon = iconElem.getAsString();
        } catch (Exception e) {
            stats.skip(source, id, "characters/icon is not a string");
            return;
        }

        if (characters.isBlank() || icon.isBlank()) {
            stats.skip(source, id, "blank characters/icon");
            return;
        }

        if (map.putIfAbsent(id, new IdiomInfo(characters, icon)) != null) {
            stats.duplicate(source, id);
        } else {
            stats.loaded();
        }
    }

    private static Path findResource() {
        IModFileInfo modFileInfo = ModList.get().getModFileById(JiaguReappear.MOD_ID);
        if (modFileInfo != null) {
            Path path = modFileInfo.getFile().findResource("data/jiagureappear/idiom/idioms.json");
            if (path != null && Files.exists(path)) {
                return path;
            }
        }

        try {
            URL url = JiaguReappear.class.getClassLoader().getResource("data/jiagureappear/idiom/idioms.json");
            if (url != null) {
                return Paths.get(url.toURI());
            }
        } catch (Exception ignored) {}

        return null;
    }
}
