package net.lghast.jiagu.common.content.item;

import net.lghast.jiagu.register.system.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ParametersAreNonnullByDefault
public class CharacterItem extends Item{
    public static final String DEFAULT_INSCRIPTION = "default";
    public static final String SIMPLE_INSCRIPTION = "simple";
    public static final String SIMPLE_INSCRIPTION_2 = "simple2";
    public static final String REVERSAL_INSCRIPTION = "reversal";
    public static final String COMPLEX_INSCRIPTION = "complex";
    private static final String LEGACY_INSCRIPTION_KEY = "inscription";

    public CharacterItem(Properties properties) {
        super(properties.stacksTo(64).component(ModDataComponents.INSCRIPTION, DEFAULT_INSCRIPTION));
    }

    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        if (hasExplicitInscription(stack)) {
            return;
        }
        String legacyInscription = getLegacyInscription(stack);
        if (legacyInscription == null) {
            return;
        }
        setInscription(stack, legacyInscription);
    }

    public static String getInscription(ItemStack stack){
        String explicitInscription = getInscriptionPatch(stack).orElse(null);
        if (explicitInscription != null) {
            return explicitInscription;
        }
        String legacyInscription = getLegacyInscription(stack);
        return Objects.requireNonNullElse(legacyInscription, DEFAULT_INSCRIPTION);
    }

    private static boolean hasExplicitInscription(ItemStack stack) {
        return getInscriptionPatch(stack).isPresent();
    }

    private static Optional<String> getInscriptionPatch(ItemStack stack) {
        for (var entry : stack.getComponentsPatch().entrySet()) {
            if (entry.getKey() == ModDataComponents.INSCRIPTION.get()) {
                return entry.getValue().map(value -> (String) value);
            }
        }
        return Optional.empty();
    }

    private static String getLegacyInscription(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag tag = customData.copyTag();
        if (!tag.contains(LEGACY_INSCRIPTION_KEY, Tag.TAG_STRING)) {
            return null;
        }
        String inscription = tag.getString(LEGACY_INSCRIPTION_KEY);
        return inscription.isEmpty() ? null : inscription;
    }

    public static void setInscription(ItemStack stack, String inscription){
        stack.set(ModDataComponents.INSCRIPTION.get(), inscription);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(LEGACY_INSCRIPTION_KEY));
    }

    public static void setInscription(ItemStack stack, char inscription){
        setInscription(stack, String.valueOf(inscription));
    }

    public static String getConvertedInscription(ItemStack stack){
        String inscription = getInscription(stack);
        if(inscription == null) return null;

        Component component = switch (inscription){
            case DEFAULT_INSCRIPTION -> Component.translatable("tooltip.jiagureappear.character_item_default");
            case SIMPLE_INSCRIPTION -> Component.translatable("tooltip.jiagureappear.character_item_simple");
            case SIMPLE_INSCRIPTION_2 -> Component.translatable("tooltip.jiagureappear.character_item_simple2");
            case REVERSAL_INSCRIPTION -> Component.translatable("tooltip.jiagureappear.character_item_reversal");
            case COMPLEX_INSCRIPTION -> Component.translatable("tooltip.jiagureappear.character_item_complex");
            default ->  Component.literal(inscription);
        };
        return component.getString();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> components, TooltipFlag tooltipFlag) {
        String inscription = getInscription(stack);
        switch (inscription) {
            case DEFAULT_INSCRIPTION:
                components.add(Component.translatable("tooltip.jiagureappear.character_item_default")
                        .withStyle(ChatFormatting.DARK_GRAY));
                break;
            case SIMPLE_INSCRIPTION:
                components.add(Component.translatable("tooltip.jiagureappear.character_item_simple")
                        .withStyle(ChatFormatting.GRAY));
                break;
            case SIMPLE_INSCRIPTION_2:
                components.add(Component.translatable("tooltip.jiagureappear.character_item_simple2")
                        .withStyle(ChatFormatting.GRAY));
                break;
            case REVERSAL_INSCRIPTION:
                components.add(Component.translatable("tooltip.jiagureappear.character_item_reversal")
                        .withStyle(ChatFormatting.GRAY));
                break;
            case COMPLEX_INSCRIPTION:
                components.add(Component.translatable("tooltip.jiagureappear.character_item_complex")
                        .withStyle(ChatFormatting.GRAY));
                break;
            default:
                components.add(Component.translatable("tooltip.jiagureappear.character_item", inscription)
                        .withStyle(ChatFormatting.GRAY));
                break;
        }
        super.appendHoverText(stack, context, components, tooltipFlag);
    }
}
