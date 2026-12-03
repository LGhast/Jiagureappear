package net.lghast.jiagu.common.content.block;

import com.mojang.serialization.MapCodec;
import net.lghast.jiagu.common.content.blockentity.AbstractDeviceBlockEntity;
import net.lghast.jiagu.common.content.blockentity.AutoDisassemblerBlockEntity;
import net.lghast.jiagu.common.content.item.CharacterItem;
import net.lghast.jiagu.register.content.ModBlockEntities;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.client.particle.ModParticles;
import net.lghast.jiagu.character.CharacterInfo;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

@ParametersAreNonnullByDefault
public class AutoDisassemblerBlock extends AbstractDeviceBlock {
    public static final MapCodec<AutoDisassemblerBlock> CODEC = simpleCodec(AutoDisassemblerBlock::new);

    public AutoDisassemblerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntityType<? extends AbstractDeviceBlockEntity> deviceType() {
        return ModBlockEntities.AUTO_DISASSEMBLER.get();
    }

    @Override
    protected int deviceSlotCount() {
        return AutoDisassemblerBlockEntity.SLOT_COUNT;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean hasSignal = level.hasNeighborSignal(pos);
        boolean isTriggered = state.getValue(TRIGGERED);

        if (hasSignal && !isTriggered) {
            level.scheduleTick(pos, this, 4);
            level.setBlock(pos, state.setValue(TRIGGERED, true), 2);
        } else if (!hasSignal && isTriggered) {
            level.setBlock(pos, state.setValue(TRIGGERED, false), 2);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(TRIGGERED)) {
            disassembleItem(state, level, pos);
        }
    }

    private void disassembleItem(BlockState state, ServerLevel level, BlockPos pos) {
        if (state.getValue(CRAFTING)) return;

        if (level.getBlockEntity(pos) instanceof AutoDisassemblerBlockEntity blockEntity) {
            for (int i = 0; i < AutoDisassemblerBlockEntity.SLOT_COUNT; i++) {
                ItemStack content = blockEntity.getItem(i).copy();
                if (content.isEmpty() || !content.is(ModItems.CHARACTER_ITEM)) continue;

                level.setBlock(pos, state.setValue(CRAFTING, true), 3);
                blockEntity.startProgress();

                int count = content.getCount();
                String inscription = CharacterItem.getInscription(content);
                List<String> components = CharacterInfo.getComponents(inscription);

                SoundEvent sound = CharacterInfo.getBreakSound(inscription);
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);

                Direction direction = state.getValue(ORIENTATION).front();
                Vec3 spawnPos = Vec3.atCenterOf(pos).relative(direction, 0.7);

                if(components != null && !components.isEmpty()) {
                    for (String c : components) {
                        ItemStack result = new ItemStack(ModItems.CHARACTER_ITEM.get());
                        result.setCount(count);
                        CharacterItem.setInscription(result, c);
                        DefaultDispenseItemBehavior.spawnItem(level, result, 6, direction, spawnPos);
                    }
                    ModUtils.spawnParticles(level, ModParticles.JIAGU_PARTICLES.get(),
                            pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                            0.3, 0.4, 0.3, 10, 0.2);
                }else{
                    DefaultDispenseItemBehavior.spawnItem(level, content, 6, direction, spawnPos);
                    ModUtils.spawnParticles(level, ParticleTypes.SMOKE,
                            pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                            0.2, 0.4, 0.2, 10, 0.01);
                }

                blockEntity.setItem(i, ItemStack.EMPTY);
                blockEntity.setChanged();
                return;
            }
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AutoDisassemblerBlockEntity blockEntity) {
            player.openMenu(blockEntity, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutoDisassemblerBlockEntity(pos, state);
    }
}
