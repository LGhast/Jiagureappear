package net.lghast.jiagu.client.screen;

import net.lghast.jiagu.character.CharacterInfo;
import net.lghast.jiagu.character.CharacterQuality;
import net.lghast.jiagu.lzh.LzhMappings;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DictionaryLookupCache {
    private static final int MAX_LOOKUPS = 16;
    private static final int MAX_LIST_MODES = 8;

    public record Lookup(String text,
                         Map<LookupSection, List<ItemStack>> items,
                         EnumSet<LookupSection> available) {
        public List<ItemStack> items(LookupSection section) {
            return items.getOrDefault(section, List.of());
        }

        public boolean hasContent(LookupSection section) {
            return available.contains(section);
        }
    }

    private final Map<String, Lookup> lookups = new LinkedHashMap<>(MAX_LOOKUPS, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Lookup> eldest) {
            return size() > MAX_LOOKUPS;
        }
    };

    private final Map<String, List<String>> listModes = new LinkedHashMap<>(MAX_LIST_MODES, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<String>> eldest) {
            return size() > MAX_LIST_MODES;
        }
    };

    public Lookup get(String rawText) {
        String text = CharacterInfo.counterpart(rawText == null ? "" : rawText.trim());
        String key = dataKey() + text;
        Lookup cached = lookups.get(key);
        if (cached != null) {
            return cached;
        }
        Lookup lookup = build(text);
        lookups.put(key, lookup);
        return lookup;
    }

    public List<String> listMode(String rawText, boolean[] qualityFilters) {
        String text = CharacterInfo.counterpart(rawText == null ? "" : rawText.trim());
        String key = dataKey() + filterKey(qualityFilters) + '\u0000' + text;
        List<String> cached = listModes.get(key);
        if (cached != null) {
            return cached;
        }
        List<String> result = buildListMode(text, qualityFilters);
        listModes.put(key, result);
        return result;
    }

    private String dataKey() {
        return CharacterInfo.revision() + ":" + LzhMappings.revision() + ":"
                + net.lghast.jiagu.common.system.data.JiaguDataSource.revision() + ":";
    }

    private static String filterKey(boolean[] qualityFilters) {
        int mask = 0;
        for (int i = 0; i < qualityFilters.length; i++) {
            if (qualityFilters[i]) {
                mask |= 1 << i;
            }
        }
        return Integer.toString(mask);
    }

    private static Lookup build(String text) {
        Map<LookupSection, List<ItemStack>> items = new EnumMap<>(LookupSection.class);
        EnumSet<LookupSection> available = EnumSet.noneOf(LookupSection.class);
        if (text.isEmpty()) {
            return new Lookup(text, items, available);
        }

        if (CharacterInfo.canBeDisassembled(text)) {
            available.add(LookupSection.ASSEMBLY_RECIPE);
        }

        addIfPresent(items, available, LookupSection.ASSEMBLY_LIST, CharacterInfo.getCharacterItemAssembly(text));
        addIfPresent(items, available, LookupSection.RELATED_ITEMS, LzhMappings.getItemStacksWith(text));
        addIfPresent(items, available, LookupSection.RELATED_ENCHANTMENTS, LzhMappings.getReceiverItemsWith(text));
        addIfPresent(items, available, LookupSection.RELATED_EFFECTS, LzhMappings.getPrescriptionsWith(text));
        addIfPresent(items, available, LookupSection.RELATED_ENTITIES, LzhMappings.getSpawnEggsWith(text));

        return new Lookup(text, items, available);
    }

    private static void addIfPresent(Map<LookupSection, List<ItemStack>> items, EnumSet<LookupSection> available,
                                     LookupSection section, List<ItemStack> stacks) {
        items.put(section, stacks);
        if (!stacks.isEmpty()) {
            available.add(section);
        }
    }

    private static List<String> buildListMode(String text, boolean[] qualityFilters) {
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, CharacterInfo.CharacterData> entry : CharacterInfo.characterData().entrySet()) {
            String inscription = entry.getKey();
            int value = entry.getValue().intValue();
            if (value >= 5000 && value < 6000) continue;

            CharacterQuality quality = CharacterInfo.getQuality(inscription);
            if (quality == CharacterQuality.RUST) continue;

            int qualityIndex = quality.ordinal();
            if (qualityIndex >= qualityFilters.length || !qualityFilters[qualityIndex]) continue;

            if (!text.isEmpty() && !inscription.equals(text) && !isMadeFrom(inscription, text)) {
                continue;
            }

            result.add(inscription);
        }

        result.sort(Comparator.comparingInt(CharacterInfo::getIntValue));
        return result;
    }

    private static boolean isMadeFrom(String inscription, String component) {
        List<String> components = CharacterInfo.getComponents(inscription);
        return components != null && components.contains(component);
    }
}
