package net.lghast.jiagu.config;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.zip.CRC32;

public final class SyncedServerConfig {
    private static volatile Snapshot snapshot;

    private SyncedServerConfig() {
    }

    public static void captureFromConfig() {
        set(
                CommonConfig.CHARACTER_DISASSEMBLING_MAPPINGS.get(),
                CommonConfig.CHARACTER_MAPPINGS.get(),
                CommonConfig.ITEM_LZH.get(),
                CommonConfig.ENTITY_LZH.get(),
                CommonConfig.ENCHANTMENT_LZH.get(),
                CommonConfig.EFFECT_LZH.get(),
                CommonConfig.POTION_LZH.get(),
                CommonConfig.RECEIVER_MAPPINGS.get()
        );
    }

    public static void set(List<? extends String> characterDisassemblingMappings,
                           List<? extends String> characterMappings,
                           List<? extends String> itemLzh,
                           List<? extends String> entityLzh,
                           List<? extends String> enchantmentLzh,
                           List<? extends String> effectLzh,
                           List<? extends String> potionLzh,
                           List<? extends String> receiverMappings) {
        snapshot = new Snapshot(
                copy(characterDisassemblingMappings),
                copy(characterMappings),
                copy(itemLzh),
                copy(entityLzh),
                copy(enchantmentLzh),
                copy(effectLzh),
                copy(potionLzh),
                copy(receiverMappings)
        );
    }

    public static void clear() {
        snapshot = null;
    }

    public static boolean isSynced() {
        Snapshot current = snapshot;
        return current != null;
    }

    public static int configHash() {
        Snapshot current = snapshot;
        return current == null ? 0 : current.hash();
    }

    public static List<String> characterDisassemblingMappings() {
        Snapshot current = snapshot;
        return current != null
                ? current.characterDisassemblingMappings()
                : copy(CommonConfig.CHARACTER_DISASSEMBLING_MAPPINGS.get());
    }

    public static List<String> characterMappings() {
        Snapshot current = snapshot;
        return current != null
                ? current.characterMappings()
                : copy(CommonConfig.CHARACTER_MAPPINGS.get());
    }

    public static List<String> itemLzh() {
        Snapshot current = snapshot;
        return current != null ? current.itemLzh() : copy(CommonConfig.ITEM_LZH.get());
    }

    public static List<String> entityLzh() {
        Snapshot current = snapshot;
        return current != null ? current.entityLzh() : copy(CommonConfig.ENTITY_LZH.get());
    }

    public static List<String> enchantmentLzh() {
        Snapshot current = snapshot;
        return current != null ? current.enchantmentLzh() : copy(CommonConfig.ENCHANTMENT_LZH.get());
    }

    public static List<String> effectLzh() {
        Snapshot current = snapshot;
        return current != null ? current.effectLzh() : copy(CommonConfig.EFFECT_LZH.get());
    }

    public static List<String> potionLzh() {
        Snapshot current = snapshot;
        return current != null ? current.potionLzh() : copy(CommonConfig.POTION_LZH.get());
    }

    public static List<String> receiverMappings() {
        Snapshot current = snapshot;
        return current != null ? current.receiverMappings() : copy(CommonConfig.RECEIVER_MAPPINGS.get());
    }

    private static List<String> copy(List<? extends String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream().filter(Objects::nonNull).map(String::valueOf).toList();
    }

    public record Snapshot(List<String> characterDisassemblingMappings,
                           List<String> characterMappings,
                           List<String> itemLzh,
                           List<String> entityLzh,
                           List<String> enchantmentLzh,
                           List<String> effectLzh,
                           List<String> potionLzh,
                           List<String> receiverMappings) {
        public Snapshot {
            characterDisassemblingMappings = copy(characterDisassemblingMappings);
            characterMappings = copy(characterMappings);
            itemLzh = copy(itemLzh);
            entityLzh = copy(entityLzh);
            enchantmentLzh = copy(enchantmentLzh);
            effectLzh = copy(effectLzh);
            potionLzh = copy(potionLzh);
            receiverMappings = copy(receiverMappings);
        }

        private int hash() {
            CRC32 crc = new CRC32();
            update(crc, characterDisassemblingMappings);
            update(crc, characterMappings);
            update(crc, itemLzh);
            update(crc, entityLzh);
            update(crc, enchantmentLzh);
            update(crc, effectLzh);
            update(crc, potionLzh);
            update(crc, receiverMappings);
            return (int) crc.getValue();
        }

        private static void update(CRC32 crc, List<String> values) {
            for (String value : values) {
                crc.update(value.getBytes(StandardCharsets.UTF_8));
                crc.update(0);
            }
            crc.update(0xFF);
        }
    }
}
