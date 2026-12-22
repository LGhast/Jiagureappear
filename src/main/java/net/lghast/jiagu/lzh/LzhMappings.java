package net.lghast.jiagu.lzh;

import net.lghast.jiagu.common.content.item.PrescriptionItem;
import net.lghast.jiagu.common.system.data.JiaguDataSource;
import net.lghast.jiagu.config.SyncedServerConfig;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Maps items, entities, enchantments, potions and effects to Classical Chinese
 * names, with reverse lookup of items by a single character.
 * Data comes from JSON plus config overrides.
 */
public class LzhMappings {
    private static final Object LOCK = new Object();

    private static volatile Map<ResourceLocation, String> itemCache = Map.of();
    private static volatile Map<ResourceLocation, String> entityCache = Map.of();
    private static volatile Map<ResourceLocation, String> enchantmentCache = Map.of();
    private static volatile Map<ResourceLocation, String> potionCache = Map.of();
    private static volatile Map<ResourceLocation, String> effectCache = Map.of();
    private static volatile Map<ResourceLocation, String> eggCache = Map.of();
    private static volatile Map<ResourceLocation, ResourceLocation> receiverCache = Map.of();
    private static volatile Map<Character, List<ResourceLocation>> itemCharIndex = Map.of();
    private static volatile Map<Character, List<ResourceLocation>> potionCharIndex = Map.of();
    private static volatile Map<Character, List<ResourceLocation>> eggCharIndex = Map.of();
    private static volatile Map<Character, List<ResourceLocation>> effectCharIndex = Map.of();
    private static volatile Map<Character, List<ResourceLocation>> enchantmentCharIndex = Map.of();

    private static volatile boolean initialized = false;
    private static final AtomicInteger REVISION = new AtomicInteger();

    public static void initialize() {
        synchronized (LOCK) {
            if (initialized) return;

            Map<JsonLzhLoader.Category, Map<String, String>> loaded = JiaguDataSource.hasSource()
                    ? JsonLzhLoader.loadAll(JiaguDataSource.files(JiaguDataSource.LZH))
                    : JsonLzhLoader.loadAll();
            Map<String, String> receivers = JiaguDataSource.hasSource()
                    ? JsonReceiverLoader.loadAll(JiaguDataSource.files(JiaguDataSource.RECEIVER))
                    : JsonReceiverLoader.loadAll();

            apply(loaded, receivers);
            initialized = true;
            REVISION.incrementAndGet();
        }
    }

    public static void applyData(Map<JsonLzhLoader.Category, Map<String, String>> loaded,
                                 Map<String, String> loadedReceivers) {
        synchronized (LOCK) {
            apply(loaded, loadedReceivers);
            initialized = true;
            REVISION.incrementAndGet();
        }
    }

    private static void apply(Map<JsonLzhLoader.Category, Map<String, String>> loaded,
                              Map<String, String> loadedReceivers) {
        Map<String, String> items = new HashMap<>(loaded.get(JsonLzhLoader.Category.ITEM));
        Map<String, String> entities = new HashMap<>(loaded.get(JsonLzhLoader.Category.ENTITY));
        Map<String, String> enchantments = new HashMap<>(loaded.get(JsonLzhLoader.Category.ENCHANTMENT));
        Map<String, String> potions = new HashMap<>(loaded.get(JsonLzhLoader.Category.POTION));
        Map<String, String> effects = new HashMap<>(loaded.get(JsonLzhLoader.Category.EFFECT));
        Map<String, String> receivers = new HashMap<>(loadedReceivers);

        applyConfigMappings(SyncedServerConfig.itemLzh(), items);
        applyConfigMappings(SyncedServerConfig.entityLzh(), entities);
        applyConfigMappings(SyncedServerConfig.enchantmentLzh(), enchantments);
        applyConfigMappings(SyncedServerConfig.effectLzh(), effects);
        applyConfigMappings(SyncedServerConfig.potionLzh(), potions);
        applyConfigMappings(SyncedServerConfig.receiverMappings(), receivers);

        Map<ResourceLocation, String> itemsById = new HashMap<>();
        Map<ResourceLocation, String> eggsById = new HashMap<>();
        for (Map.Entry<String, String> entry : items.entrySet()) {
            ResourceLocation key = ResourceLocation.tryParse(entry.getKey());
            if (key == null) continue;
            itemsById.put(key, entry.getValue());
            if (entry.getValue().startsWith("孳") && entry.getValue().endsWith("之卵")) {
                eggsById.put(key, entry.getValue().replace("孳", "").replace("之卵", ""));
            }
        }

        Map<ResourceLocation, ResourceLocation> receiversById = new HashMap<>();
        for (Map.Entry<String, String> entry : receivers.entrySet()) {
            ResourceLocation key = ResourceLocation.tryParse(entry.getKey());
            ResourceLocation receiver = ResourceLocation.tryParse(entry.getValue());
            if (key != null && receiver != null) {
                receiversById.put(key, receiver);
            }
        }

        itemCache = Collections.unmodifiableMap(itemsById);
        entityCache = Collections.unmodifiableMap(toIdMap(entities));
        enchantmentCache = Collections.unmodifiableMap(toIdMap(enchantments));
        potionCache = Collections.unmodifiableMap(toIdMap(potions));
        effectCache = Collections.unmodifiableMap(toIdMap(effects));
        eggCache = Collections.unmodifiableMap(eggsById);
        receiverCache = Collections.unmodifiableMap(receiversById);
        itemCharIndex = buildCharIndex(itemCache);
        potionCharIndex = buildCharIndex(potionCache);
        eggCharIndex = buildCharIndex(eggCache);
        effectCharIndex = buildCharIndex(effectCache);
        enchantmentCharIndex = buildCharIndex(enchantmentCache);
    }

    public static int revision() {
        return REVISION.get();
    }

    private static Map<ResourceLocation, String> toIdMap(Map<String, String> source) {
        Map<ResourceLocation, String> result = new HashMap<>();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            ResourceLocation key = ResourceLocation.tryParse(entry.getKey());
            if (key != null) {
                result.put(key, entry.getValue());
            }
        }
        return result;
    }

    private static Map<Character, List<ResourceLocation>> buildCharIndex(Map<ResourceLocation, String> source) {
        Map<Character, Set<ResourceLocation>> grouped = new HashMap<>();
        for (Map.Entry<ResourceLocation, String> entry : source.entrySet()) {
            for (char character : entry.getValue().toCharArray()) {
                grouped.computeIfAbsent(character, ignored -> new LinkedHashSet<>()).add(entry.getKey());
            }
        }

        Map<Character, List<ResourceLocation>> result = new HashMap<>();
        for (Map.Entry<Character, Set<ResourceLocation>> entry : grouped.entrySet()) {
            List<ResourceLocation> locations = new ArrayList<>(entry.getValue());
            ModUtils.sortResourceLocation(locations);
            result.put(entry.getKey(), List.copyOf(locations));
        }
        return Collections.unmodifiableMap(result);
    }

    private static void applyConfigMappings(List<? extends String> mappings, Map<String, String> targetMap) {
        for (String mapping : mappings) {
            parseAndPutMapping(mapping, targetMap);
        }
    }

    private static void parseAndPutMapping(String mapping, Map<String, String> targetMap) {
        if (mapping == null || mapping.trim().isEmpty()) return;

        String[] parts = mapping.split(",", 2);
        if (parts.length == 2) {
            String key = parts[0].trim();
            String value = parts[1].trim();
            if (!key.isEmpty() && !value.isEmpty()) {
                targetMap.put(key, value);
            }
        }
    }

    public static void reloadFromConfig() {
        synchronized (LOCK) {
            initialized = false;
            initialize();
        }
    }

    private static void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public static String getLzhName(ItemStack stack) {
        ensureInitialized();
        if (stack.isEmpty()) {
            return null;
        }

        if (isPotion(stack)) {
            return getPotionLzhName(stack);
        }

        ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return itemCache.get(itemKey);
    }

    /**
     * Converts the base potion name into its variant: splash (噴劑),
     * lingering (滯劑) or tipped arrow (之矢).
     */
    private static String getPotionLzhName(ItemStack stack) {
        ensureInitialized();
        PotionContents potionContents = stack.getComponents().get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) return null;
        Optional<Holder<Potion>> potionHolder = potionContents.potion();
        if (potionHolder.isEmpty()) return null;

        Potion potion = potionHolder.get().value();

        ResourceLocation potionKey = BuiltInRegistries.POTION.getKey(potion);
        if (potionKey != null) {
            String name = potionCache.get(potionKey);
            if (name == null) return null;

            if (stack.is(Items.SPLASH_POTION)) {
                return name.replace("之", "").replace("劑", "噴劑");
            }
            if (stack.is(Items.LINGERING_POTION)) {
                return name.replace("之", "").replace("劑", "滯劑");
            }
            if (stack.is(Items.TIPPED_ARROW)) {
                return name.replace("之", "").replace("劑", "之矢");
            }
            return potionCache.get(potionKey);
        }

        return null;
    }

    private static boolean isPotion(ItemStack stack) {
        PotionContents potionContents = stack.getComponents().get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) return false;
        Optional<Holder<Potion>> potionHolder = potionContents.potion();
        return potionHolder.isPresent();
    }

    public static String getLzhName(Entity entity) {
        ensureInitialized();
        EntityType<?> entityType = entity.getType();
        ResourceLocation entityKey = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);

        return entityCache.get(entityKey);
    }

    public static String getLzhName(EntityType<?> entityType) {
        ensureInitialized();
        ResourceLocation entityKey = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);

        return entityCache.get(entityKey);
    }

    public static String getLzhName(Holder<Enchantment> enchantment) {
        ensureInitialized();
        try {
            ResourceLocation enchantId = getEnchantmentId(enchantment);
            String result = enchantmentCache.get(enchantId);
            if (result != null) {
                return result;
            }
        } catch (Exception ignored) {}

        return null;
    }

    public static String getLzhName(MobEffect effect) {
        ensureInitialized();
        ResourceLocation effectKey = BuiltInRegistries.MOB_EFFECT.getKey(effect);

        if (effectKey != null) {
            return effectCache.get(effectKey);
        }

        return null;
    }

    /**
     * Returns items whose lzh name contains the single character, plus
     * matching potions (skipped when the character is "劑").
     */
    public static List<ItemStack> getItemStacksWith(String inscription) {
        if (inscription.length() != 1) return new ArrayList<>();

        ensureInitialized();
        List<ResourceLocation> rlList = itemCharIndex.getOrDefault(inscription.charAt(0), List.of());

        List<ItemStack> itemList = new ArrayList<>();

        if (!rlList.isEmpty()) {
            for (ResourceLocation location : rlList) {
                if (location.getPath().equals("character")) continue;
                itemList.add(new ItemStack(BuiltInRegistries.ITEM.get(location)));
            }
        }

        if (!inscription.equals("劑")) {
            List<ResourceLocation> potionList = potionCharIndex.getOrDefault(inscription.charAt(0), List.of());
            if (!potionList.isEmpty()) {
                for (ResourceLocation location : potionList) {
                    Potion potion = BuiltInRegistries.POTION.get(location);
                    if (potion == null) continue;

                    ItemStack potionStack = new ItemStack(Items.POTION);
                    potionStack.set(DataComponents.POTION_CONTENTS,
                            new PotionContents(BuiltInRegistries.POTION.wrapAsHolder(potion)));
                    itemList.add(potionStack);
                }
            }
        }
        return itemList;
    }

    public static List<ItemStack> getSpawnEggsWith(String inscription) {
        if (inscription.length() != 1) return new ArrayList<>();

        ensureInitialized();
        List<ResourceLocation> rlList = eggCharIndex.getOrDefault(inscription.charAt(0), List.of());

        if (rlList.isEmpty()) return new ArrayList<>();

        List<ItemStack> itemList = new ArrayList<>();
        for (ResourceLocation location : rlList) {
            itemList.add(new ItemStack(BuiltInRegistries.ITEM.get(location)));
        }

        return itemList;
    }

    public static List<ItemStack> getPrescriptionsWith(String inscription) {
        if (inscription.length() != 1) return new ArrayList<>();

        ensureInitialized();
        List<ResourceLocation> rlList = effectCharIndex.getOrDefault(inscription.charAt(0), List.of());

        if (rlList.isEmpty()) return new ArrayList<>();

        List<ItemStack> itemList = new ArrayList<>();
        for (ResourceLocation location : rlList) {
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(location);
            if (effect == null) continue;

            ItemStack stack = new ItemStack(ModItems.PRESCRIPTION.asItem());
            PrescriptionItem.setEffect(stack, BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect));
            itemList.add(stack);
        }

        return itemList;
    }

    /**
     * Returns the receiver item for each enchantment whose name contains the
     * character, named after the enchantment (receiverCache: enchantment->item).
     */
    public static List<ItemStack> getReceiverItemsWith(String inscription) {
        if (inscription.length() != 1) return new ArrayList<>();

        ensureInitialized();
        List<ResourceLocation> rlList = enchantmentCharIndex.getOrDefault(inscription.charAt(0), List.of());

        if (rlList.isEmpty()) return new ArrayList<>();

        List<ItemStack> itemList = new ArrayList<>();
        for (ResourceLocation location : rlList) {
            ResourceLocation receiverLocation = receiverCache.get(location);
            if (receiverLocation == null) continue;

            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(receiverLocation));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(enchantmentCache.get(location)));
            itemList.add(stack);
        }

        return itemList;
    }

    public static ItemStack getPrescriptionWith(String name) {
        ensureInitialized();

        ResourceLocation location = null;
        for (Map.Entry<ResourceLocation, String> entry : effectCache.entrySet()) {
            if (Objects.equals(entry.getValue(), name)) {
                location = entry.getKey();
                break;
            }
        }

        if (location == null) return ItemStack.EMPTY;

        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(location);
        if (effect == null) return ItemStack.EMPTY;

        ItemStack stack = new ItemStack(ModItems.PRESCRIPTION.asItem());
        PrescriptionItem.setEffect(stack, BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect));

        return stack;
    }

    public static ResourceLocation getEnchantmentId(Holder<Enchantment> enchantmentHolder) {
        return enchantmentHolder.unwrapKey()
                .map(ResourceKey::location)
                .orElse(null);
    }
}
