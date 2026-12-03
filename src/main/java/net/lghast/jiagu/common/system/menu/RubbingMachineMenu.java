package net.lghast.jiagu.common.system.menu;

import net.lghast.jiagu.common.content.blockentity.RubbingMachineBlockEntity;
import net.lghast.jiagu.register.system.ModMenus;
import net.lghast.jiagu.register.system.ModTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class RubbingMachineMenu extends AbstractDeviceMenu {
    public static final int SLOT_COUNT = 3;

    private static final int[] INK_SLOT_X = {52, 70};
    private static final int INK_SLOT_Y = 25;

    private static final int TEMPLATE_SLOT_X = 109;
    private static final int TEMPLATE_SLOT_Y = 25;

    public RubbingMachineMenu(int containerId, Inventory playerInventory, RubbingMachineBlockEntity blockEntity) {
        super(ModMenus.RUBBING_MACHINE_MENU.get(), containerId, blockEntity, SLOT_COUNT);
        checkContainerSize(blockEntity, SLOT_COUNT);

        for (int i = 0; i < RubbingMachineBlockEntity.INK_SLOTS; i++) {
            this.addSlot(new Slot(blockEntity, i, INK_SLOT_X[i], INK_SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModTags.RUBBING_INKS);
                }
            });
        }

        this.addSlot(new Slot(blockEntity, RubbingMachineBlockEntity.TEMPLATE_SLOT,
                TEMPLATE_SLOT_X, TEMPLATE_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !stack.is(ModTags.INVALID_TO_BE_RUBBED);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        addPlayerInventory(playerInventory);
    }
}
