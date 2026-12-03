package net.lghast.jiagu.common.content.blockentity;

import net.lghast.jiagu.common.content.block.CangjieMorpherBlock;
import net.lghast.jiagu.common.system.menu.CangjieMorpherMenu;
import net.lghast.jiagu.register.content.ModBlockEntities;
import net.lghast.jiagu.register.system.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class CangjieMorpherBlockEntity extends AbstractDeviceBlockEntity {
    public static final int MATERIAL_SLOTS = 2;
    public static final int CONTENT_SLOT_OFFSET = 2;
    public static final int CONTENT_SLOTS = 2;
    public static final int SLOT_COUNT = 4;

    public CangjieMorpherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CANGJIE_MORPHER.get(), pos, state, SLOT_COUNT);
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("container.cangjie_morpher");
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new CangjieMorpherMenu(containerId, inventory, this);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < MATERIAL_SLOTS) {
            return stack.is(ModTags.JIAGU_MATERIALS);
        }
        return !stack.is(ModTags.INVALID_TO_CHARACTERS) && !stack.is(ModTags.JIAGU_MATERIALS);
    }

    @Override
    protected void onProgressFinished() {
        if (level != null) {
            level.setBlock(worldPosition, getBlockState().setValue(CangjieMorpherBlock.CRAFTING, false), 3);
        }
    }

    @Override
    protected String progressTagKey() {
        return "MorphingTicks";
    }
}
