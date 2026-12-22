package net.lghast.jiagu.common.content.block;

import com.mojang.serialization.MapCodec;
import net.lghast.jiagu.common.content.blockentity.AbstractDeviceBlockEntity;
import net.lghast.jiagu.common.content.blockentity.RubbingMachineBlockEntity;
import net.lghast.jiagu.common.content.item.CharacterItem;
import net.lghast.jiagu.register.content.ModBlockEntities;
import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.client.particle.ModParticles;
import net.lghast.jiagu.register.system.ModTags;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.*;

@ParametersAreNonnullByDefault
public class RubbingMachineBlock extends AbstractDeviceBlock {
    public static final MapCodec<RubbingMachineBlock> CODEC = simpleCodec(RubbingMachineBlock::new);

    public RubbingMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntityType<? extends AbstractDeviceBlockEntity> deviceType() {
        return ModBlockEntities.RUBBING_MACHINE.get();
    }

    @Override
    protected int deviceSlotCount() {
        return RubbingMachineBlockEntity.SLOT_COUNT;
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
            rubbing(state, level, pos);
        }
    }

    private void rubbing(BlockState state, ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RubbingMachineBlockEntity blockEntity) {
            ItemStack reference = blockEntity.getItem(RubbingMachineBlockEntity.TEMPLATE_SLOT);
            ItemStack ink0 = blockEntity.getItem(0);
            ItemStack ink1 = blockEntity.getItem(1);

            if (reference.isEmpty() || reference.is(ModTags.INVALID_TO_BE_RUBBED)) return;
            if (isInkInvalid(ink0) || isInkInvalid(ink1)) return;

            int totalInk = ink0.getCount() + ink1.getCount();
            if (totalInk <= 0 || state.getValue(CRAFTING)) return;

            level.setBlock(pos, state.setValue(CRAFTING, true), 3);
            blockEntity.startProgress();
            Direction direction = state.getValue(ORIENTATION).front();

            BlockEntity backEntity = getBackBlockEntity(level, pos, direction);
            if(!(backEntity instanceof RandomizableContainerBlockEntity chestEntity)){
                rubbingFailure(level, pos);
                return;
            }

            String rubbingName = ModUtils.modifyName(reference);
            if(rubbingName == null || rubbingName.isEmpty()){
                rubbingFailure(level, pos);
                return;
            }

            Map<Character, Integer> requiredChars = countCharacters(rubbingName);
            if (requiredChars.isEmpty()) {
                rubbingFailure(level, pos);
                return;
            }

            Map<Character, Integer> availableChars = findAvailableCharacters(chestEntity, requiredChars.keySet());
            int maxCount = getMaxCount(requiredChars, availableChars, totalInk);

            if (maxCount > 0) {
                Vec3 spawnPos = Vec3.atCenterOf(pos).relative(direction, 0.7);
                spawnResults(level, reference.getItem(), maxCount, direction, spawnPos);
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 1.0F, 1.0F);
                spawnParticles(level, pos);

                consumeInk(blockEntity, maxCount);
                consumeCharacters(chestEntity, requiredChars, maxCount);
                chestEntity.setChanged();
            } else {
                rubbingFailure(level, pos);
            }
        }
    }

    private void spawnResults(ServerLevel level, ItemLike item, int count,
                              Direction direction, Vec3 spawnPos) {
        int maxStackSize = new ItemStack(item).getMaxStackSize();
        int remaining = count;
        while (remaining > 0) {
            int stackSize = Math.min(remaining, maxStackSize);
            DefaultDispenseItemBehavior.spawnItem(level, new ItemStack(item, stackSize), 6, direction, spawnPos);
            remaining -= stackSize;
        }
    }

    private BlockEntity getBackBlockEntity(ServerLevel level, BlockPos pos, Direction direction) {
        return switch (direction) {
            case DOWN -> level.getBlockEntity(pos.above());
            case UP -> level.getBlockEntity(pos.below());
            case EAST -> level.getBlockEntity(pos.west());
            case WEST -> level.getBlockEntity(pos.east());
            case SOUTH -> level.getBlockEntity(pos.north());
            case NORTH -> level.getBlockEntity(pos.south());
        };
    }

    private void rubbingFailure(ServerLevel level, BlockPos pos){
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS);
        ModUtils.spawnParticles(level, ParticleTypes.SMOKE,
                pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                0.3, 0.4, 0.3, 10, 0.05);
    }

    private Map<Character, Integer> countCharacters(String text) {
        Map<Character, Integer> charCount = new HashMap<>();
        for (char c : text.toCharArray()) {
            charCount.put(c, charCount.getOrDefault(c, 0) + 1);
        }
        return charCount;
    }

    private Map<Character, Integer> findAvailableCharacters(RandomizableContainerBlockEntity chest, Set<Character> requiredChars) {
        Map<Character, Integer> availableChars = new HashMap<>();

        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack item = chest.getItem(i);
            if (item.is(ModItems.CHARACTER_ITEM)) {
                String inscription = CharacterItem.getInscription(item);
                if (inscription.length() == 1) {
                    char c = inscription.charAt(0);
                    if (requiredChars.contains(c)) {
                        availableChars.put(c, availableChars.getOrDefault(c, 0) + item.getCount());
                    }
                }
            }
        }

        return availableChars;
    }

    private int getMaxCount(Map<Character, Integer> required, Map<Character, Integer> available, int inkCount) {
        if (required.isEmpty() || available.isEmpty()) {
            return 0;
        }
        int finalCount = inkCount;
        for (Map.Entry<Character, Integer> entry : required.entrySet()) {
            char c = entry.getKey();
            int requiredCountPerItem = entry.getValue();
            int availableCount = available.getOrDefault(c, 0);
            int maxCount = availableCount / requiredCountPerItem;
            finalCount = Math.min(finalCount, maxCount);
        }
        return finalCount;
    }

    private boolean isInkInvalid(ItemStack ink) {
        return !ink.isEmpty() && !ink.is(ModTags.RUBBING_INKS);
    }

    private void consumeInk(RubbingMachineBlockEntity blockEntity, int count) {
        for (int i = 0; i < RubbingMachineBlockEntity.INK_SLOTS && count > 0; i++) {
            ItemStack ink = blockEntity.getItem(i);
            if (ink.isEmpty()) continue;
            int take = Math.min(count, ink.getCount());
            ink.shrink(take);
            count -= take;
        }
    }

    private void consumeCharacters(RandomizableContainerBlockEntity chest, Map<Character, Integer> requiredChars, int count) {
        for (Map.Entry<Character, Integer> entry : requiredChars.entrySet()) {
            char c = entry.getKey();
            int consumption = entry.getValue() * count;
            for (int i = 0; i < chest.getContainerSize() && consumption > 0; i++) {
                ItemStack item = chest.getItem(i);
                if (item.is(ModItems.CHARACTER_ITEM)) {
                    String inscription = CharacterItem.getInscription(item);
                    if (inscription.length() == 1 && inscription.charAt(0) == c) {
                        int consumeAmount = Math.min(consumption, item.getCount());
                        item.shrink(consumeAmount);
                        consumption -= consumeAmount;
                    }
                }
            }
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RubbingMachineBlockEntity blockEntity) {
            player.openMenu(blockEntity, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    private void spawnParticles(ServerLevel serverLevel,BlockPos pos){
        ModUtils.spawnParticles(serverLevel, ParticleTypes.SQUID_INK,
                pos.getX()+0.5, pos.getY()+1, pos.getZ()+0.5, 0.3, 0.3, 0.3, 3, 0.1);
        ModUtils.spawnParticles(serverLevel, ModParticles.JIAGU_FLOATING_PARTICLES.get(),
                pos.getX()+0.5, pos.getY()+1, pos.getZ()+0.5, 0.3, 0.3, 0.3, 5, 0.2);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RubbingMachineBlockEntity(pos, state);
    }
}
