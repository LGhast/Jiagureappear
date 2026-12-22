package net.lghast.jiagu.client.cache;

import net.lghast.jiagu.idiom.IdiomDescriptionLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class IdiomDescriptionCache {
    public record Layout(List<Component> lines, float scale) {
    }

    private static final String[] NO_PAGES = new String[0];
    private static final Map<String, String[]> PAGES = new HashMap<>();
    private static final Map<String, Layout> LAYOUTS = new HashMap<>();

    private IdiomDescriptionCache() {
    }

    public static String[] pages(String idiomId, String language) {
        String key = language + '\u0000' + idiomId;
        String[] cached = PAGES.get(key);
        if (cached != null) {
            return cached;
        }
        String description = IdiomDescriptionLoader.load(
                Minecraft.getInstance().getResourceManager(), idiomId, language);
        String[] pages;
        if (description == null || description.isEmpty()) {
            pages = NO_PAGES;
        } else {
            pages = description.replace("\r\n", "\n").replace('\r', '\n').split("\n===\n", -1);
        }
        PAGES.put(key, pages);
        return pages;
    }

    public static Layout layout(String key, String text, Font font, int width, int maxHeight, float initialScale) {
        String cacheKey = key + '\u0000' + width + '\u0000' + maxHeight + '\u0000' + font.lineHeight;
        Layout cached = LAYOUTS.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        Layout layout = compute(text, font, width, maxHeight, initialScale);
        LAYOUTS.put(cacheKey, layout);
        return layout;
    }

    private static Layout compute(String text, Font font, int width, int maxHeight, float initialScale) {
        float scale = initialScale;
        List<Component> lines;
        int lineStep;
        while (true) {
            lines = buildLines(text, font, (int) (width / scale));
            lineStep = (int) (font.lineHeight * scale) + 1;
            if (lines.size() * lineStep <= maxHeight || scale <= 0.3f) {
                break;
            }
            scale -= 0.05f;
        }
        return new Layout(lines, scale);
    }

    private static List<Component> buildLines(String text, Font font, int maxWidth) {
        List<Component> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines.add(Component.literal(""));
                continue;
            }
            StringBuilder line = new StringBuilder();
            int lineWidth = 0;
            for (int i = 0; i < paragraph.length(); i++) {
                char c = paragraph.charAt(i);
                int charWidth = font.width(String.valueOf(c));
                if (!line.isEmpty() && lineWidth + charWidth > maxWidth) {
                    if (isPunctuation(c)) {
                        line.append(c);
                        lineWidth += charWidth;
                    } else {
                        lines.add(Component.literal(line.toString()));
                        line.setLength(0);
                        line.append(c);
                        lineWidth = charWidth;
                    }
                } else {
                    line.append(c);
                    lineWidth += charWidth;
                }
            }
            if (!line.isEmpty()) {
                lines.add(Component.literal(line.toString()));
            }
        }
        return lines;
    }

    public static void clear() {
        PAGES.clear();
        LAYOUTS.clear();
    }

    private static boolean isPunctuation(char c) {
        return "，。！？；：、”’）》】〉…,.!?;:)]}".indexOf(c) >= 0;
    }
}
