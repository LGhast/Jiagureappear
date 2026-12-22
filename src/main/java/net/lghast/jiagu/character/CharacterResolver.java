package net.lghast.jiagu.character;

import net.lghast.jiagu.common.content.item.PrescriptionItem;
import net.lghast.jiagu.common.content.item.TaoistTalismanItem;
import net.lghast.jiagu.common.system.datacomponent.Spell;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CharacterResolver {
    private CharacterResolver() {}

    public static List<String> layout(String inscription) {
        return layout(CharacterInfo.getComponents(inscription), CharacterInfo.getStructure(inscription));
    }

    public static List<String> layout(List<String> components, CharacterStructure structure) {
        if (components == null || components.isEmpty()) {
            return Collections.nCopies(9, null);
        }

        if (structure != null) {
            List<String> layout = structure.getComponentList(components);
            if (layout.size() == 9) {
                return layout;
            }
        }

        List<String> layout = new ArrayList<>(Collections.nCopies(9, null));
        int count = Math.min(components.size(), 3);
        int startCol = (3 - count) / 2;
        for (int i = 0; i < count; i++) {
            layout.set(3 + startCol + i, components.get(i));
        }
        return layout;
    }

    @Nullable
    public static String morpherResult(ItemStack stack) {
        if (stack.is(ModItems.TAOIST_TALISMAN)) {
            Spell spell = TaoistTalismanItem.getSpell(stack);
            if (spell.isEmpty()) {
                return ModUtils.modifyName(stack);
            }
            String spellName = spell.spellName();
            return spellName == null || spellName.isEmpty() ? null : spellName;
        }
        if (stack.is(ModItems.PRESCRIPTION)) {
            MobEffect effect = PrescriptionItem.getEffect(stack);
            return effect != null ? ModUtils.modifyName(effect) : ModUtils.modifyName(stack);
        }
        return ModUtils.modifyName(stack);
    }
}
