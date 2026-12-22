package net.lghast.jiagu.idiom;

import net.lghast.jiagu.JiaguReappear;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IdiomDescriptionLoader {
    public static String load(ResourceManager resourceManager, String idiomId, String lang) {
        if (resourceManager == null) {
            return null;
        }
        for (String candidate : getLanguageCandidates(lang)) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                    JiaguReappear.MOD_ID, "idioms/" + candidate + "/" + idiomId + ".txt");
            Optional<Resource> resource = resourceManager.getResource(location);
            if (resource.isEmpty()) {
                continue;
            }
            try (Reader reader = resource.get().openAsReader()) {
                StringBuilder builder = new StringBuilder();
                char[] buffer = new char[4096];
                int read;
                while ((read = reader.read(buffer)) >= 0) {
                    builder.append(buffer, 0, read);
                }
                return builder.toString();
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    private static List<String> getLanguageCandidates(String lang) {
        List<String> candidates = new ArrayList<>();
        if (!"lzh".equals(lang)) {
            candidates.add(lang);
        }
        candidates.add("zh_tw");
        candidates.add("zh_cn");
        return candidates.stream().distinct().toList();
    }
}
