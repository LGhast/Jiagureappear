package net.lghast.jiagu.common.content.blockentity;

import net.lghast.jiagu.common.content.block.AutoDisassemblerBlock;
import net.lghast.jiagu.common.system.menu.AutoDisassemblerMenu;
import net.lghast.jiagu.register.content.ModBlockEntities;
import net.lghast.jiagu.register.content.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class AutoDisassemblerBlockEntity extends AbstractDeviceBlockEntity {
    public static final int SLOT_COUNT = 3;

    public AutoDisassemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AUTO_DISASSEMBLER.get(), pos, state, SLOT_COUNT);
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("container.auto_disassembler");
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new AutoDisassemblerMenu(containerId, inventory, this);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ModItems.CHARACTER_ITEM);
    }

    @Override
    protected void onProgressFinished() {
        if (level != null) {
            level.setBlock(worldPosition, getBlockState().setValue(AutoDisassemblerBlock.CRAFTING, false), 3);
        }
    }

    @Override
    protected String progressTagKey() {
        return "DisassemblingTicks";
    }
}
