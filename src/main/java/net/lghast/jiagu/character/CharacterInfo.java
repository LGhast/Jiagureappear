package net.lghast.jiagu.character;

import net.lghast.jiagu.common.content.item.CharacterItem;
import net.lghast.jiagu.config.SyncedServerConfig;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Central registry of jiagu inscription data loaded from JSON.
 * Provides numeric value, quality, disassembly components, assembly relations
 * and random "lucky" inscriptions.
 */
public class CharacterInfo {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Object LOCK = new Object();

    public record CharacterData(int intValue, String identifier) {}
    public record StructureData(CharacterStructure structure, List<String> components) {}

    private static volatile Map<String, CharacterData> baseData = Map.of();
    private static volatile Map<String, StructureData> baseComponents = Map.of();
    private static volatile Map<String, String> baseCounterparts = Map.of();
    private static volatile Map<String, List<String>> extraComponents = Map.of();
    private static volatile Map<String, CharacterData> extraData = Map.of();
    private static volatile Snapshot snapshot = Snapshot.empty();
    private static final AtomicInteger REVISION = new AtomicInteger();

    static {
        loadCoreData();
    }

    private static void loadCoreData() {
        JsonCharacterLoader.CharacterJsonData data = JsonCharacterLoader.loadAll();
        Map<String, CharacterData> dataMap = copyData(data.characterData());
        Map<String, StructureData> componentMap = copyStructureData(data.characterComponents());
        Map<String, String> counterpartMap = copyCounterparts(JsonCounterpartLoader.loadAll());

        synchronized (LOCK) {
            baseData = dataMap;
            baseComponents = componentMap;
            baseCounterparts = counterpartMap;
            rebuildSnapshotLocked();
        }
    }

    /**
     * Numeric value used for sorting and quality. All characters, including
     * foreign scripts, are registered in character.json; unknown ones return 0.
     */
    public static int getIntValue(String character) {
        CharacterData data = snapshot.data().get(character);
        return data == null ? 0 : data.intValue();
    }

    public static String getIdentifier(String character) {
        CharacterData data = snapshot.data().get(character);
        return data == null ? CharacterItem.DEFAULT_INSCRIPTION : data.identifier();
    }

    /**
     * Maps the numeric value to a quality tier.
     * Note: values in [4000, 6000) intentionally fall through to STONE.
     */
    public static CharacterQuality getQuality(String character){
        int value = getIntValue(character);
        if(value>=0 && value<1000){
            return CharacterQuality.STONE;
        }
        if(value<2000){
            return CharacterQuality.IRON;
        }
        if(value<3000){
            return CharacterQuality.GOLD;
        }
        if(value<4000){
            return CharacterQuality.DIAMOND;
        }
        if(value>=6000 && value<7000){
            return CharacterQuality.COPPER;
        }
        if(value>=7000){
            return CharacterQuality.RUST;
        }
        return CharacterQuality.STONE;
    }

    public static SoundEvent getBreakSound(String inscription) {
        return switch (getQuality(inscription)) {
            case STONE -> SoundEvents.STONE_BREAK;
            case IRON -> SoundEvents.CHAIN_BREAK;
            case GOLD -> SoundEvents.METAL_BREAK;
            case COPPER, RUST -> SoundEvents.COPPER_BREAK;
            case DIAMOND -> SoundEvents.CALCITE_BREAK;
        };
    }

    public static boolean canBeDisassembled(String inscription){
        return snapshot.components().containsKey(inscription);
    }

    public static Set<String> disassemblableCharacters() {
        return snapshot.components().keySet();
    }

    public static List<String> getComponents(String inscription){
        StructureData data = snapshot.components().get(inscription);
        return data == null ? null : data.components();
    }

    public static CharacterStructure getStructure(String inscription){
        StructureData data = snapshot.components().get(inscription);
        return data == null ? null : data.structure();
    }

    public static Map<String, CharacterData> characterData() {
        return snapshot.data();
    }

    public static boolean hasCharacter(String inscription) {
        return snapshot.data().containsKey(inscription);
    }

    public static List<String> findAssemblyCandidates(List<String> grid) {
        if (grid == null || grid.size() != 9) {
            return List.of();
        }
        String key = layoutKey(grid);
        if (key == null) {
            return List.of();
        }
        return snapshot.assemblyIndex().getOrDefault(key, List.of());
    }

    /**
     * Rebuilds extra mappings from config strings.
     * Component format: "字=a,b". Data format: "字,int,identifier".
     */
    public static void reloadFromConfig() {
        Map<String, List<String>> newComponentMap = new HashMap<>();
        List<String> componentMappings = SyncedServerConfig.characterDisassemblingMappings();
        for (String mapping : componentMappings) {
            try {
                String[] parts = mapping.split("=");
                if (parts.length != 2) continue;
                if (parts[0] != null && parts[1] !=null) {
                    newComponentMap.put(parts[0], List.of(parts[1].split(",")));
                }
            } catch (Exception e) {
                LOGGER.warn("Invalid component mapping: {}", mapping);
            }
        }

        Map<String, CharacterData> newDataMap = new HashMap<>();
        List<String> dataMappings = SyncedServerConfig.characterMappings();
        for (String mapping : dataMappings) {
            try {
                String[] parts = mapping.split(",");
                if (parts.length != 3) continue;
                if (parts[0] != null && parts[1] !=null && parts[2] !=null) {
                    double rawValue = Double.parseDouble(parts[1]);
                    if (!Double.isFinite(rawValue) || rawValue < 0 || rawValue >= 7000) {
                        LOGGER.warn("Character value out of range: {}", mapping);
                        continue;
                    }
                    if (!parts[2].matches("[a-z0-9_.-]+")) {
                        LOGGER.warn("Invalid character identifier: {}", mapping);
                        continue;
                    }
                    newDataMap.put(parts[0], new CharacterData((int) rawValue, parts[2]));
                }
            } catch (Exception e) {
                LOGGER.warn("Invalid character data mapping: {}", mapping);
            }
        }

        synchronized (LOCK) {
            extraComponents = Collections.unmodifiableMap(newComponentMap);
            extraData = Collections.unmodifiableMap(newDataMap);
            rebuildSnapshotLocked();
            REVISION.incrementAndGet();
        }
    }

    public static int revision() {
        return REVISION.get();
    }

    public static void applyData(JsonCharacterLoader.CharacterJsonData data, Map<String, String> counterparts) {
        Map<String, CharacterData> dataMap = copyData(data.characterData());
        Map<String, StructureData> componentMap = copyStructureData(data.characterComponents());
        Map<String, String> counterpartMap = copyCounterparts(counterparts);

        synchronized (LOCK) {
            baseData = dataMap;
            baseComponents = componentMap;
            baseCounterparts = counterpartMap;
            rebuildSnapshotLocked();
            REVISION.incrementAndGet();
        }
    }

    public static String getCharacterAssembly(String searchValue){
        StringBuilder result = new StringBuilder();
        for (String key : snapshot.charactersByComponent().getOrDefault(searchValue, Set.of())) {
            result.append(key).append(" ");
        }
        return ModUtils.insertLineBreaks(result.toString().trim(), 14);
    }

    public static List<ItemStack> getCharacterItemAssembly(String searchValue) {
        List<ItemStack> result = new ArrayList<>();
        for (String key : snapshot.charactersByComponent().getOrDefault(searchValue, Set.of())) {
            ItemStack stack = new ItemStack(ModItems.CHARACTER_ITEM.asItem());
            CharacterItem.setInscription(stack, key);
            result.add(stack);
        }
        result.sort(Comparator.comparingInt(stack -> getIntValue(CharacterItem.getInscription(stack))));
        return result;
    }

    public static String getCharacterAssemblySimple(String searchValue){
        StringBuilder result = new StringBuilder();
        for (String key : snapshot.charactersByComponent().getOrDefault(searchValue, Set.of())) {
            if (key.length() > 1) continue;
            result.append(key);
        }
        return result.toString();
    }

    /**
     * Builds a display string such as "木+口×2".
     *
     * @return null when the character cannot be disassembled
     */
    public static String getCharacterDisassembly(String searchValue) {
        List<String> list = CharacterInfo.getComponents(searchValue);
        if (list == null || list.isEmpty()) return null;
        List<String> convertedComponents = getConvertedComponents(list);

        Map<String, Integer> componentCount = new LinkedHashMap<>();
        for (String component : convertedComponents) {
            componentCount.put(component, componentCount.getOrDefault(component, 0) + 1);
        }

        StringBuilder stringBuilder = new StringBuilder();
        for (Map.Entry<String, Integer> entry : componentCount.entrySet()) {
            String component = entry.getKey();
            int count = entry.getValue();
            if (!stringBuilder.isEmpty()) {
                stringBuilder.append("+");
            }
            stringBuilder.append(component);
            if (count > 1) {
                stringBuilder.append("×").append(count);
            }
        }

        return stringBuilder.toString();
    }

    /**
     * Replaces special component placeholders (simple/simple2/complex/reversal)
     * with their localized names; single characters pass through unchanged.
     */
    private static List<String> getConvertedComponents(List<String> list) {
        List<String> convertedComponents = new ArrayList<>();
        for (String component : list) {
            if (component.length() == 1) {
                convertedComponents.add(component);
                continue;
            }
            String finalComponent = switch (component) {
                case CharacterItem.SIMPLE_INSCRIPTION ->
                        Component.translatable("tooltip.jiagureappear.character_item_simple_simplified").getString();
                case CharacterItem.SIMPLE_INSCRIPTION_2 ->
                        Component.translatable("tooltip.jiagureappear.character_item_simple2_simplified").getString();
                case CharacterItem.COMPLEX_INSCRIPTION ->
                        Component.translatable("tooltip.jiagureappear.character_item_complex_simplified").getString();
                case CharacterItem.REVERSAL_INSCRIPTION ->
                        Component.translatable("tooltip.jiagureappear.character_item_reversal_simplified").getString();
                default -> component;
            };
            convertedComponents.add(finalComponent);
        }
        return convertedComponents;
    }

    public static String getLuckyInscription(RandomSource random){
        List<String> inscriptions = snapshot.lucky();
        if (inscriptions.isEmpty()) {
            return CharacterItem.DEFAULT_INSCRIPTION;
        }
        return inscriptions.get(random.nextInt(inscriptions.size()));
    }

    public static String getLuckyInscriptionAdvanced(RandomSource random){
        List<String> inscriptions = snapshot.luckyAdvanced();
        if (inscriptions.isEmpty()) {
            return CharacterItem.DEFAULT_INSCRIPTION;
        }
        return inscriptions.get(random.nextInt(inscriptions.size()));
    }

    public static String getLuckyInscriptionAny(RandomSource random){
        List<String> inscriptions = snapshot.luckyAny();
        if (inscriptions.isEmpty()) {
            return CharacterItem.DEFAULT_INSCRIPTION;
        }
        return inscriptions.get(random.nextInt(inscriptions.size()));
    }

    public static String counterpart(String inscription){
        return snapshot.counterparts().getOrDefault(inscription, inscription);
    }

    private static void rebuildSnapshotLocked() {
        Map<String, CharacterData> effectiveData = new LinkedHashMap<>(baseData);
        effectiveData.putAll(extraData);

        Map<String, StructureData> effectiveComponents = new LinkedHashMap<>();
        for (Map.Entry<String, StructureData> entry : baseComponents.entrySet()) {
            StructureData base = entry.getValue();
            List<String> components = extraComponents.getOrDefault(entry.getKey(), base.components());
            effectiveComponents.put(entry.getKey(), new StructureData(base.structure(), components));
        }
        for (Map.Entry<String, List<String>> entry : extraComponents.entrySet()) {
            if (!effectiveComponents.containsKey(entry.getKey())) {
                effectiveComponents.put(entry.getKey(), new StructureData(null, entry.getValue()));
            }
        }

        Map<String, Set<String>> charactersByComponent = new HashMap<>();
        Map<String, List<String>> assemblyIndex = new HashMap<>();
        for (Map.Entry<String, StructureData> entry : effectiveComponents.entrySet()) {
            String character = entry.getKey();
            StructureData structureData = entry.getValue();
            List<String> components = structureData.components();
            for (String component : components) {
                charactersByComponent
                        .computeIfAbsent(component, ignored -> new LinkedHashSet<>())
                        .add(character);
            }
            List<String> layout = CharacterResolver.layout(components, structureData.structure());
            String key = layoutKey(layout);
            if (key != null) {
                assemblyIndex.computeIfAbsent(key, ignored -> new ArrayList<>()).add(character);
            }
        }

        Map<String, Set<String>> immutableCharactersByComponent = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : charactersByComponent.entrySet()) {
            immutableCharactersByComponent.put(
                    entry.getKey(),
                    Collections.unmodifiableSet(new LinkedHashSet<>(entry.getValue())));
        }

        Map<String, List<String>> immutableAssemblyIndex = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : assemblyIndex.entrySet()) {
            immutableAssemblyIndex.put(entry.getKey(), List.copyOf(entry.getValue()));
        }

        List<String> lucky = new ArrayList<>();
        List<String> luckyAdvanced = new ArrayList<>();
        for (Map.Entry<String, CharacterData> entry : baseData.entrySet()) {
            int value = entry.getValue().intValue();
            if (value < 1000) {
                String character = entry.getKey();
                luckyAdvanced.add(character);
                if (!baseComponents.containsKey(character)) {
                    lucky.add(character);
                }
            }
        }

        snapshot = new Snapshot(
                Collections.unmodifiableMap(effectiveData),
                Collections.unmodifiableMap(effectiveComponents),
                baseCounterparts,
                Collections.unmodifiableMap(immutableAssemblyIndex),
                Collections.unmodifiableMap(immutableCharactersByComponent),
                List.copyOf(lucky),
                List.copyOf(luckyAdvanced),
                List.copyOf(baseComponents.keySet())
        );
    }

    private static String layoutKey(List<String> layout) {
        int minX = 3;
        int minY = 3;
        boolean hasComponent = false;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (layout.get(y * 3 + x) != null) {
                    hasComponent = true;
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                }
            }
        }
        if (!hasComponent) {
            return null;
        }

        StringBuilder key = new StringBuilder();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                String component = layout.get(y * 3 + x);
                if (component != null) {
                    key.append(x - minX).append(',').append(y - minY).append('=').append(component).append(';');
                }
            }
        }
        return key.toString();
    }

    private static Map<String, CharacterData> copyData(Map<String, CharacterData> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    private static Map<String, StructureData> copyStructureData(Map<String, StructureData> source) {
        Map<String, StructureData> result = new LinkedHashMap<>();
        for (Map.Entry<String, StructureData> entry : source.entrySet()) {
            StructureData data = entry.getValue();
            result.put(entry.getKey(), new StructureData(data.structure(), List.copyOf(data.components())));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, String> copyCounterparts(Map<String, String> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    private record Snapshot(Map<String, CharacterData> data,
                            Map<String, StructureData> components,
                            Map<String, String> counterparts,
                            Map<String, List<String>> assemblyIndex,
                            Map<String, Set<String>> charactersByComponent,
                            List<String> lucky,
                            List<String> luckyAdvanced,
                            List<String> luckyAny) {
        private static Snapshot empty() {
            return new Snapshot(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                    List.of(), List.of(), List.of());
        }
    }
}
