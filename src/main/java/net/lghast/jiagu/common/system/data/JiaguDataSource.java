package net.lghast.jiagu.common.system.data;

import net.lghast.jiagu.JiaguReappear;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

public final class JiaguDataSource {
    public static final String CHARACTER = "character";
    public static final String COUNTERPART = "counterpart";
    public static final String IDIOM = "idiom";
    public static final String LZH = "lzh";
    public static final String RECEIVER = "receiver";

    private static final String[] FOLDERS = {CHARACTER, COUNTERPART, IDIOM, LZH, RECEIVER};
    private static final Logger LOGGER = LogManager.getLogger();

    @Nullable
    private static volatile ResourceManager serverManager;
    @Nullable
    private static volatile ResourceManager fallbackManager;
    private static volatile boolean authoritative;
    @Nullable
    private static volatile Map<String, Map<String, String>> networkFiles;

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();
    private static final AtomicInteger REVISION = new AtomicInteger();

    private JiaguDataSource() {
    }

    public static void setServerResourceManager(@Nullable ResourceManager manager) {
        authoritative = true;
        if (manager != serverManager) {
            serverManager = manager;
            invalidate();
        }
    }

    public static void setFallbackResourceManager(@Nullable ResourceManager manager) {
        if (!authoritative && networkFiles == null && manager != fallbackManager) {
            fallbackManager = manager;
            invalidate();
        }
    }

    public static void invalidate() {
        CACHE.clear();
        REVISION.incrementAndGet();
    }

    public static int revision() {
        return REVISION.get();
    }

    public static boolean hasSource() {
        return networkFiles != null || serverManager != null || fallbackManager != null;
    }

    public static Map<String, String> files(String folder) {
        Map<String, Map<String, String>> network = networkFiles;
        if (network != null) {
            return network.getOrDefault(folder, Map.of());
        }

        Map<String, String> cached = CACHE.get(folder);
        if (cached != null) {
            return cached;
        }

        ResourceManager manager = serverManager != null ? serverManager : fallbackManager;
        if (manager == null) {
            return Map.of();
        }

        Map<String, String> loaded = read(manager, folder);
        CACHE.put(folder, loaded);
        return loaded;
    }

    public static Map<String, Map<String, String>> allFiles() {
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        for (String folder : FOLDERS) {
            result.put(folder, files(folder));
        }
        return result;
    }

    public static boolean hasNoData() {
        for (String folder : FOLDERS) {
            if (!files(folder).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static void setFromNetwork(Map<String, Map<String, String>> folders) {
        Map<String, Map<String, String>> copy = new LinkedHashMap<>();
        for (String folder : FOLDERS) {
            Map<String, String> files = folders.get(folder);
            copy.put(folder, files == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(files)));
        }
        networkFiles = Collections.unmodifiableMap(copy);
        invalidate();
    }

    public static int dataHash() {
        CRC32 crc = new CRC32();
        for (String folder : FOLDERS) {
            Map<String, String> files = files(folder);
            List<String> keys = new ArrayList<>(files.keySet());
            keys.sort(Comparator.naturalOrder());
            for (String key : keys) {
                crc.update(key.getBytes(StandardCharsets.UTF_8));
                crc.update(0);
                crc.update(files.get(key).getBytes(StandardCharsets.UTF_8));
                crc.update(0);
            }
        }
        return (int) crc.getValue();
    }

    @SuppressWarnings("resource")
    private static Map<String, String> read(ResourceManager manager, String folder) {
        Map<ResourceLocation, List<Resource>> stacks = manager.listResourceStacks(folder,
                location -> location.getNamespace().equals(JiaguReappear.MOD_ID)
                        && location.getPath().endsWith(".json"));

        List<FileEntry> entries = new ArrayList<>();
        for (Map.Entry<ResourceLocation, List<Resource>> entry : stacks.entrySet()) {
            String path = entry.getKey().getPath();
            if (!path.startsWith(folder + "/")) {
                continue;
            }

            Resource best = null;
            String bestPack = "";
            int bestTier = Integer.MIN_VALUE;
            for (Resource resource : entry.getValue()) {
                String packId = resource.source().packId();
                int tier = tierOf(packId);
                if (best == null || tier > bestTier) {
                    best = resource;
                    bestTier = tier;
                    bestPack = packId;
                }
            }
            if (best == null) {
                continue;
            }

            String text = readText(best);
            if (text != null) {
                entries.add(new FileEntry(path.substring(folder.length() + 1), text, bestTier, bestPack));
            }
        }

        entries.sort(Comparator.comparingInt(FileEntry::tier)
                .thenComparing(FileEntry::pack)
                .thenComparing(FileEntry::name));

        Map<String, String> result = new LinkedHashMap<>();
        for (FileEntry entry : entries) {
            result.put(entry.name(), entry.text());
        }
        return Collections.unmodifiableMap(result);
    }

    private static int tierOf(String packId) {
        return packId.startsWith("mod/") || packId.equals("vanilla") ? 0 : 1;
    }

    @Nullable
    private static String readText(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            StringBuilder builder = new StringBuilder();
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) >= 0) {
                builder.append(buffer, 0, read);
            }
            return builder.toString();
        } catch (Exception exception) {
            LOGGER.error("Failed to read jiagu data file", exception);
            return null;
        }
    }

    private record FileEntry(String name, String text, int tier, String pack) {
    }
}
