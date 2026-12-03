package net.lghast.jiagu.common.system.menu;

import net.lghast.jiagu.common.content.blockentity.CangjieMorpherBlockEntity;
import net.lghast.jiagu.register.system.ModMenus;
import net.lghast.jiagu.register.system.ModTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class CangjieMorpherMenu extends AbstractDeviceMenu {
    public static final int SLOT_COUNT = 4;

    private static final int[] MATERIAL_SLOT_X = {43, 61};
    private static final int MATERIAL_SLOT_Y = 25;

    private static final int[] CONTENT_SLOT_X = {100, 118};
    private static final int CONTENT_SLOT_Y = 25;

    public CangjieMorpherMenu(int containerId, Inventory playerInventory, CangjieMorpherBlockEntity blockEntity) {
        super(ModMenus.CANGJIE_MORPHER_MENU.get(), containerId, blockEntity, SLOT_COUNT);
        checkContainerSize(blockEntity, SLOT_COUNT);

        for (int i = 0; i < CangjieMorpherBlockEntity.MATERIAL_SLOTS; i++) {
            this.addSlot(new Slot(blockEntity, i, MATERIAL_SLOT_X[i], MATERIAL_SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModTags.JIAGU_MATERIALS);
                }
            });
        }

        for (int i = 0; i < CangjieMorpherBlockEntity.CONTENT_SLOTS; i++) {
            int slotIndex = CangjieMorpherBlockEntity.CONTENT_SLOT_OFFSET + i;
            this.addSlot(new Slot(blockEntity, slotIndex, CONTENT_SLOT_X[i], CONTENT_SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !stack.is(ModTags.INVALID_TO_CHARACTERS) && !stack.is(ModTags.JIAGU_MATERIALS);
                }
            });
        }

        addPlayerInventory(playerInventory);
    }
}
