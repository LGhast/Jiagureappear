package net.lghast.jiagu.common.system.menu;

import net.lghast.jiagu.common.content.blockentity.AutoDisassemblerBlockEntity;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.register.system.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class AutoDisassemblerMenu extends AbstractDeviceMenu {
    public static final int SLOT_COUNT = 3;

    private static final int[] SLOT_X = {62, 80, 98};
    private static final int SLOT_Y = 24;

    public AutoDisassemblerMenu(int containerId, Inventory playerInventory, AutoDisassemblerBlockEntity blockEntity) {
        super(ModMenus.AUTO_DISASSEMBLER_MENU.get(), containerId, blockEntity, SLOT_COUNT);
        checkContainerSize(blockEntity, SLOT_COUNT);

        for (int i = 0; i < SLOT_COUNT; i++) {
            this.addSlot(new Slot(blockEntity, i, SLOT_X[i], SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.CHARACTER_ITEM);
                }
            });
        }

        addPlayerInventory(playerInventory);
    }
}
