package net.lghast.jiagu.utils;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

public class SidedInvHandler implements IItemHandler {
    private final WorldlyContainer container;
    @Nullable
    private final Direction side;

    public SidedInvHandler(WorldlyContainer container, @Nullable Direction side) {
        this.container = container;
        this.side = side;
    }

    @Override
    public int getSlots() {
        return container.getContainerSize();
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return isExposed(slot) ? container.getItem(slot) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !canInsert(slot, stack)) {
            return stack;
        }

        ItemStack existing = container.getItem(slot);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) {
            return stack;
        }

        int room = Math.min(getSlotLimit(slot), stack.getMaxStackSize()) - existing.getCount();
        if (room <= 0) {
            return stack;
        }

        int toInsert = Math.min(room, stack.getCount());
        if (!simulate) {
            if (existing.isEmpty()) {
                container.setItem(slot, stack.copyWithCount(toInsert));
            } else {
                existing.grow(toInsert);
            }
            container.setChanged();
        }

        return stack.copyWithCount(stack.getCount() - toInsert);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0 || !canExtract(slot)) {
            return ItemStack.EMPTY;
        }

        ItemStack existing = container.getItem(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int toExtract = Math.min(amount, existing.getCount());
        ItemStack result = existing.copyWithCount(toExtract);
        if (!simulate) {
            if (toExtract == existing.getCount()) {
                container.setItem(slot, ItemStack.EMPTY);
            } else {
                existing.shrink(toExtract);
            }
            container.setChanged();
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        ItemStack existing = container.getItem(slot);
        if (existing.isEmpty()) {
            return container.getMaxStackSize();
        }
        return Math.min(container.getMaxStackSize(), existing.getMaxStackSize());
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return !stack.isEmpty() && canInsert(slot, stack);
    }

    private boolean canInsert(int slot, ItemStack stack) {
        if (!isExposed(slot) || !container.canPlaceItem(slot, stack)) {
            return false;
        }
        if (side != null) {
            return container.canPlaceItemThroughFace(slot, stack, side);
        }
        for (Direction direction : Direction.values()) {
            if (isSlotForFace(slot, direction) && container.canPlaceItemThroughFace(slot, stack, direction)) {
                return true;
            }
        }
        return false;
    }

    private boolean canExtract(int slot) {
        if (!isExposed(slot)) {
            return false;
        }
        ItemStack existing = container.getItem(slot);
        if (existing.isEmpty()) {
            return false;
        }
        if (side != null) {
            return container.canTakeItemThroughFace(slot, existing, side);
        }
        for (Direction direction : Direction.values()) {
            if (isSlotForFace(slot, direction) && container.canTakeItemThroughFace(slot, existing, direction)) {
                return true;
            }
        }
        return false;
    }

    private boolean isExposed(int slot) {
        if (slot < 0 || slot >= getSlots()) {
            return false;
        }
        if (side != null) {
            return isSlotForFace(slot, side);
        }
        for (Direction direction : Direction.values()) {
            if (isSlotForFace(slot, direction)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSlotForFace(int slot, Direction direction) {
        for (int exposed : container.getSlotsForFace(direction)) {
            if (exposed == slot) {
                return true;
            }
        }
        return false;
    }
}
