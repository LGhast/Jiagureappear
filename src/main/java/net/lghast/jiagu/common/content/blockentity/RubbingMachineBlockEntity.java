package net.lghast.jiagu.common.content.blockentity;

import net.lghast.jiagu.common.content.block.RubbingMachineBlock;
import net.lghast.jiagu.common.system.menu.RubbingMachineMenu;
import net.lghast.jiagu.register.content.ModBlockEntities;
import net.lghast.jiagu.register.system.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class RubbingMachineBlockEntity extends AbstractDeviceBlockEntity {
    public static final int INK_SLOTS = 2;
    public static final int TEMPLATE_SLOT = 2;
    public static final int SLOT_COUNT = 3;

    public RubbingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RUBBING_MACHINE.get(), pos, state, SLOT_COUNT);
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("container.rubbing_machine");
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new RubbingMachineMenu(containerId, inventory, this);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < INK_SLOTS) {
            return stack.is(ModTags.RUBBING_INKS);
        }
        return !stack.is(ModTags.INVALID_TO_BE_RUBBED);
    }

    @Override
    public int @NotNull [] getSlotsForFace(Direction side) {
        return new int[]{0, 1};
    }

    @Override
    protected void onProgressFinished() {
        if (level != null) {
            level.setBlock(worldPosition, getBlockState().setValue(RubbingMachineBlock.CRAFTING, false), 3);
        }
    }

    @Override
    protected String progressTagKey() {
        return "RubbingTicks";
    }
}
