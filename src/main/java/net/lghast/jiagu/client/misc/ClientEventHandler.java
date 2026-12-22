package net.lghast.jiagu.client.misc;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.character.CharacterInfo;
import net.lghast.jiagu.client.particle.*;
import net.lghast.jiagu.client.screen.*;
import net.lghast.jiagu.common.content.item.CharacterItem;
import net.lghast.jiagu.common.content.item.LeiStonesAmethystItem;
import net.lghast.jiagu.common.content.item.PrescriptionItem;
import net.lghast.jiagu.common.system.data.JiaguDataReloader;
import net.lghast.jiagu.common.system.data.JiaguDataSource;
import net.lghast.jiagu.common.content.item.PrescriptionUserItem;
import net.lghast.jiagu.config.ClientConfig;
import net.lghast.jiagu.config.SyncedServerConfig;
import net.lghast.jiagu.network.JiaguDataHashPayload;
import net.lghast.jiagu.network.JiaguDataSyncPayload;
import net.lghast.jiagu.network.OpenCharacterCrafterPayload;
import net.lghast.jiagu.network.OpenPrescriptionGuiPayload;
import net.lghast.jiagu.register.system.ModMenus;
import net.lghast.jiagu.register.system.ModTags;
import net.lghast.jiagu.utils.ModUtils;
import net.lghast.jiagu.lzh.LzhMappings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@OnlyIn(Dist.CLIENT)
@SuppressWarnings("unused")
@ParametersAreNonnullByDefault
@EventBusSubscriber(modid = JiaguReappear.MOD_ID)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        SyncedServerConfig.clear();
        JiaguDataSource.clearNetworkData();
        JiaguDataSyncPayload.reset();
        JiaguDataHashPayload.reset();
        JiaguDataReloader.reloadFromSource();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        while (ModKeyBindings.OPEN_CHARACTER_CRAFTER.consumeClick()) {
            if (minecraft.screen == null) {
                Objects.requireNonNull(minecraft.getConnection()).send(new OpenCharacterCrafterPayload());
            }
        }

        while (ModKeyBindings.OPEN_PRESCRIPTION_GUI.consumeClick()) {
            if (minecraft.player.getMainHandItem().getItem() instanceof PrescriptionUserItem) {
                Objects.requireNonNull(minecraft.getConnection()).send(new OpenPrescriptionGuiPayload());
            }
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();

        if (!stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP)) {
            appendCharacterTooltip(stack, tooltip);
            appendPrescriptionTooltip(stack, tooltip);
            appendLeiStonesTooltip(stack, tooltip);
        }

        if(!stack.is(ModTags.WENCHANG_ALTAR_DISPLAYABLE)) {
            int insertIndex = findInsertIndex(tooltip);

            String name = LzhMappings.getLzhName(stack);
            if(name == null) return;

            if(stack.is(Items.ENCHANTED_BOOK)){
                var componentType = EnchantmentHelper.getComponentType(stack);
                ItemEnchantments enchantments = stack.getOrDefault(componentType, ItemEnchantments.EMPTY);

                if(!enchantments.isEmpty()) {
                    var entry = enchantments.entrySet().iterator().next();
                    Holder<Enchantment> enchantmentHolder = entry.getKey();
                    int level = entry.getIntValue();

                    String enchantName = ModUtils.modifyName(enchantmentHolder, level);
                    if(enchantName == null) {
                        tooltip.add(insertIndex, Component.translatable("tooltip.jiagureappear.lzh", name)
                                .withStyle(ChatFormatting.GRAY));
                        return;
                    }

                    tooltip.add(insertIndex, Component.translatable("tooltip.jiagureappear.lzh_appended", name, enchantName)
                            .withStyle(ChatFormatting.GRAY));
                    return;
                }
            }

            tooltip.add(insertIndex, Component.translatable("tooltip.jiagureappear.lzh", name)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static void appendCharacterTooltip(ItemStack stack, List<Component> tooltip) {
        if (!(stack.getItem() instanceof CharacterItem)) {
            return;
        }
        String inscription = CharacterItem.getInscription(stack);
        if (!isNormalInscription(inscription) || !shouldShowCharacterStructureInfo()) {
            return;
        }

        List<Component> lines = new ArrayList<>();
        if (ClientConfig.DISPLAY_DISASSEMBLY_INFO.get()) {
            String from = CharacterInfo.getCharacterDisassembly(inscription);
            if (from != null) {
                lines.add(Component.translatable("item.jiagureappear.character.from", from)
                        .withStyle(ChatFormatting.GRAY));
            }
        }

        if (ClientConfig.DISPLAY_ASSEMBLY_INFO.get()) {
            String to = CharacterInfo.getCharacterAssemblySimple(inscription);
            if (!to.isEmpty()) {
                char[] toChars = to.toCharArray();
                if (toChars.length <= 9) {
                    StringBuilder stringBuilder = new StringBuilder();
                    for (char c : toChars) {
                        stringBuilder.append(c).append(" ");
                    }
                    lines.add(Component.translatable("item.jiagureappear.character.to", stringBuilder.toString().trim())
                            .withStyle(ChatFormatting.GRAY));
                } else {
                    lines.add(Component.translatable("item.jiagureappear.character.to_long")
                            .withStyle(ChatFormatting.GRAY));
                    int groupCount = (toChars.length + 8) / 9;

                    for (int i = 0; i < groupCount; i++) {
                        StringBuilder stringBuilder = new StringBuilder();
                        int start = i * 9;
                        int end = Math.min(start + 9, toChars.length);
                        for (int j = start; j < end; j++) {
                            stringBuilder.append(toChars[j]).append(" ");
                        }
                        lines.add(Component.literal(stringBuilder.toString().trim())
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        }

        if (!lines.isEmpty()) {
            tooltip.addAll(Math.min(2, tooltip.size()), lines);
        }
    }

    private static void appendPrescriptionTooltip(ItemStack stack, List<Component> tooltip) {
        MobEffect effect;
        if (stack.getItem() instanceof PrescriptionItem) {
            effect = PrescriptionItem.getEffect(stack);
        } else if (stack.getItem() instanceof PrescriptionUserItem userItem) {
            effect = userItem.getContainedPrescriptionEffect(stack);
        } else {
            return;
        }

        Component line;
        if (effect != null) {
            String lzhName = ModUtils.modifyName(effect);
            if (lzhName == null) {
                lzhName = effect.getDisplayName().getString();
            }
            if (isLzhLanguage()) {
                line = Component.translatable("tooltip.jiagureappear.prescription_lzh", lzhName)
                        .withStyle(ChatFormatting.GRAY);
            } else {
                line = Component.translatable("tooltip.jiagureappear.prescription", lzhName, effect.getDisplayName())
                        .withStyle(ChatFormatting.GRAY);
            }
        } else {
            line = Component.translatable("tooltip.jiagureappear.prescription_no")
                    .withStyle(ChatFormatting.DARK_GRAY);
        }
        tooltip.add(Math.min(1, tooltip.size()), line);
    }

    private static void appendLeiStonesTooltip(ItemStack stack, List<Component> tooltip) {
        if (!(stack.getItem() instanceof LeiStonesAmethystItem leiStones)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stoneStack = leiStones.getStoneStack(player);
        Component line;
        if (stoneStack.isEmpty()) {
            line = Component.translatable("tooltip.jiagureappear.shot_no")
                    .withStyle(ChatFormatting.DARK_GRAY);
        } else {
            String shotName = stoneStack.getHoverName().getString();
            line = Component.translatable("tooltip.jiagureappear.shot", shotName)
                    .withStyle(ChatFormatting.GRAY);
        }
        tooltip.add(Math.min(1, tooltip.size()), line);
    }

    private static boolean isNormalInscription(String inscription) {
        return !CharacterItem.DEFAULT_INSCRIPTION.equals(inscription)
                && !CharacterItem.SIMPLE_INSCRIPTION.equals(inscription)
                && !CharacterItem.SIMPLE_INSCRIPTION_2.equals(inscription)
                && !CharacterItem.REVERSAL_INSCRIPTION.equals(inscription)
                && !CharacterItem.COMPLEX_INSCRIPTION.equals(inscription);
    }

    private static boolean shouldShowCharacterStructureInfo() {
        if (!ClientConfig.DISPLAY_STRUCTURE_INFO_WHEN_SHIFT.get()) {
            return true;
        }
        return Screen.hasShiftDown();
    }

    private static boolean isLzhLanguage() {
        return "lzh".equals(Minecraft.getInstance().getLanguageManager().getSelected());
    }

    private static int findInsertIndex(List<Component> tooltip) {
        for (int i = 0; i < tooltip.size(); i++) {
            Component line = tooltip.get(i);
            String content = line.getString();

            if (content.trim().isEmpty()) {
                continue;
            }

            if (content.contains(Component.translatable("item.durability").getString())) {
                return i;
            }
        }

        return Math.max(1, tooltip.size());
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.JIAGU_PARTICLES.get(), JiaguParticles.Provider::new);
        event.registerSpriteSet(ModParticles.JIAGU_FLOATING_PARTICLES.get(), JiaguFloatingParticles.Provider::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.PRESCRIPTION_MENU.get(), PrescriptionScreen::new);
        event.register(ModMenus.DICTIONARY_MENU.get(), DictionaryScreen::new);
        event.register(ModMenus.YAOWANG_GOURD_MENU.get(), YaowangGourdScreen::new);
        event.register(ModMenus.AUTO_DISASSEMBLER_MENU.get(), AutoDisassemblerScreen::new);
        event.register(ModMenus.CANGJIE_MORPHER_MENU.get(), CangjieMorpherScreen::new);
        event.register(ModMenus.RUBBING_MACHINE_MENU.get(), RubbingMachineScreen::new);
        event.register(ModMenus.CHARACTER_CRAFTER_MENU.get(), CharacterCrafterScreen::new);
    }
}
