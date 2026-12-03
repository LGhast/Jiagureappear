package net.lghast.jiagu.common.system.menu;

import net.lghast.jiagu.common.content.item.PrescriptionItem;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.register.system.ModMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;

@ParametersAreNonnullByDefault
public class PrescriptionMenu extends AbstractContainerMenu {
    private static final int SLOT_COUNT = 3;
    private final Container prescriptionContainer;
    private final ItemStack userStack;

    public PrescriptionMenu(int containerId, Inventory playerInventory, ItemStack userStack) {
        this(containerId, playerInventory, new SimpleContainer(SLOT_COUNT), new SimpleContainerData(2), userStack);
    }

    public PrescriptionMenu(int containerId, Inventory playerInventory, Container prescriptionContainer, ContainerData data, ItemStack userStack) {
        super(ModMenus.PRESCRIPTION_MENU.get(), containerId);
        this.prescriptionContainer = prescriptionContainer;
        this.userStack = userStack;

        loadFromItemStack();

        checkContainerSize(prescriptionContainer, SLOT_COUNT);
        checkContainerDataCount(data, 2);

        for (int i = 0; i < SLOT_COUNT; i++) {
            this.addSlot(new Slot(prescriptionContainer, i, 62 + i * 18, 32) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.PRESCRIPTION);
                }
            });
        }

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 80 + i * 18));
            }
        }

        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 138));
        }

        this.addDataSlots(data);
    }

    private void loadFromItemStack() {
        if (userStack.isEmpty()) {
            return;
        }
        ItemContainerContents containerContents = userStack.get(DataComponents.CONTAINER);
        if (containerContents == null) {
            return;
        }
        for (int i = 0; i < Math.min(containerContents.getSlots(), SLOT_COUNT); i++) {
            prescriptionContainer.setItem(i, containerContents.getStackInSlot(i).copy());
        }
        userStack.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }

    public void saveToItemStack(ItemStack target) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < SLOT_COUNT; i++) {
            items.add(prescriptionContainer.getItem(i).copy());
        }
        target.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    @Nullable
    private ItemStack findHolder(Player player) {
        if (userStack.isEmpty()) {
            return null;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == userStack) {
                return userStack;
            }
        }
        return null;
    }

    private void returnContentsToPlayer(Player player) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = prescriptionContainer.removeItemNoUpdate(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (player.isAlive()) {
                player.getInventory().placeItemBackInInventory(stack);
            } else {
                player.drop(stack, false);
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack stack1 = slot.getItem();
            stack = stack1.copy();

            if (index < SLOT_COUNT) {
                if (!this.moveItemStackTo(stack1, SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            }
            else if (stack1.getItem() instanceof PrescriptionItem) {
                if (!this.moveItemStackTo(stack1, 0, SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }
            else {
                return ItemStack.EMPTY;
            }

            if (stack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return stack;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) {
            return;
        }

        ItemStack holder = findHolder(player);
        if (holder != null) {
            saveToItemStack(holder);
            player.getInventory().setChanged();
        } else {
            returnContentsToPlayer(player);
        }
    }
}
