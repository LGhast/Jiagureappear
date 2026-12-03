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
import java.util.*;

public class JsonCharacterLoader {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new Gson();

    public record CharacterJsonData(
            Map<String, CharacterInfo.CharacterData> characterData,
            Map<String, CharacterInfo.StructureData> characterComponents) {}

    public static CharacterJsonData loadAll() {
        Map<String, CharacterInfo.CharacterData> dataMap = new HashMap<>();
        Map<String, CharacterInfo.StructureData> componentMap = new HashMap<>();
        LoadStats stats = new LoadStats("Character data");

        Path directory = findResource("data/jiagureappear/character");
        if (directory != null && Files.isDirectory(directory)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(directory,
                    path -> path.getFileName().toString().endsWith(".json"))) {
                for (Path file : files) {
                    parseFile(file, dataMap, componentMap, stats);
                }
            } catch (IOException e) {
                LOGGER.error("Error reading character JSON directory", e);
            }
        }

        Path file = findResource("data/jiagureappear/character.json");
        if (file != null && Files.isRegularFile(file)) {
            parseFile(file, dataMap, componentMap, stats);
        }

        if (dataMap.isEmpty() && componentMap.isEmpty()) {
            LOGGER.warn("No character JSON data loaded from mod jar.");
        }
        stats.log();
        return new CharacterJsonData(dataMap, componentMap);
    }

    public static CharacterJsonData loadAll(Map<String, String> files) {
        Map<String, CharacterInfo.CharacterData> dataMap = new HashMap<>();
        Map<String, CharacterInfo.StructureData> componentMap = new HashMap<>();
        LoadStats stats = new LoadStats("Character data");

        files.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(".json"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> parseJson(entry.getValue(), entry.getKey(), dataMap, componentMap, stats));

        if (dataMap.isEmpty() && componentMap.isEmpty()) {
            LOGGER.warn("No character JSON data loaded from resource packs.");
        }
        stats.log();
        return new CharacterJsonData(dataMap, componentMap);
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

    private static void parseFile(Path file,
                                  Map<String, CharacterInfo.CharacterData> dataMap,
                                  Map<String, CharacterInfo.StructureData> componentMap,
                                  LoadStats stats) {
        try {
            parseJson(Files.readString(file, StandardCharsets.UTF_8),
                    file.getFileName().toString(), dataMap, componentMap, stats);
        } catch (Exception e) {
            LOGGER.error("Failed to parse character JSON file: {}", file, e);
        }
    }

    private static void parseJson(String text, String source,
                                  Map<String, CharacterInfo.CharacterData> dataMap,
                                  Map<String, CharacterInfo.StructureData> componentMap,
                                  LoadStats stats) {
        JsonObject root;
        try {
            root = GSON.fromJson(text, JsonObject.class);
        } catch (Exception e) {
            LOGGER.error("Failed to parse character JSON: {}", source, e);
            return;
        }
        if (root == null) return;

        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            try {
                parseEntry(entry.getKey(), entry.getValue().getAsJsonObject(),
                        dataMap, componentMap, stats, source);
            } catch (Exception e) {
                stats.skip(source, entry.getKey(), "not a JSON object");
            }
        }
    }

    private static void parseEntry(String character, JsonObject obj,
                                   Map<String, CharacterInfo.CharacterData> dataMap,
                                   Map<String, CharacterInfo.StructureData> componentMap,
                                   LoadStats stats, String source) {
        if (character == null || character.isEmpty()) {
            stats.skip(source, "<empty>", "empty character key");
            return;
        }

        JsonElement valueElem = obj.get("value");
        JsonElement identifierElem = obj.get("identifier");
        if (valueElem != null || identifierElem != null) {
            if (valueElem == null || identifierElem == null) {
                stats.skip(source, character, "value and identifier must be provided together");
            } else {
                try {
                    int value = valueElem.getAsInt();
                    String identifier = identifierElem.getAsString();
                    if (identifier == null || identifier.isBlank()) {
                        stats.skip(source, character, "blank identifier");
                    } else if (dataMap.putIfAbsent(character,
                            new CharacterInfo.CharacterData(value, identifier)) != null) {
                        stats.duplicate(source, character);
                    } else {
                        stats.loaded();
                    }
                } catch (Exception e) {
                    stats.skip(source, character, "invalid value/identifier");
                }
            }
        }

        JsonElement structureElem = obj.get("structure");
        JsonElement componentsElem = obj.get("components");
        if (structureElem == null && componentsElem == null) {
            return;
        }
        if (structureElem == null || componentsElem == null) {
            stats.skip(source, character, "structure and components must be provided together");
            return;
        }
        if (!componentsElem.isJsonArray()) {
            stats.skip(source, character, "components is not an array");
            return;
        }

        String structureName;
        try {
            structureName = structureElem.getAsString();
        } catch (Exception e) {
            stats.skip(source, character, "structure is not a string");
            return;
        }

        CharacterStructure structure;
        try {
            structure = CharacterStructure.valueOf(structureName.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            stats.skip(source, character, "unknown structure '" + structureName + "'");
            return;
        }

        List<String> components = new ArrayList<>();
        for (JsonElement element : componentsElem.getAsJsonArray()) {
            if (!element.isJsonPrimitive() || element.getAsString().isBlank()) {
                stats.skip(source, character, "blank component");
                return;
            }
            components.add(element.getAsString());
        }
        if (components.isEmpty()) {
            stats.skip(source, character, "empty components");
            return;
        }

        if (componentMap.putIfAbsent(character,
                new CharacterInfo.StructureData(structure, components)) != null) {
            stats.duplicate(source, character);
        }
    }
}
