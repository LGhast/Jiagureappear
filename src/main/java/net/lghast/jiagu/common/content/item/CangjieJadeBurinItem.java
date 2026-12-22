package net.lghast.jiagu.common.content.item;

import net.lghast.jiagu.register.content.ModItems;
import net.lghast.jiagu.client.particle.ModParticles;
import net.lghast.jiagu.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class CangjieJadeBurinItem extends Item {

    public CangjieJadeBurinItem(Properties properties) {
        super(properties.rarity(Rarity.EPIC).stacksTo(1));
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        if(level instanceof ServerLevel serverLevel){
            BlockState state = level.getBlockState(pos);
            if(state.isAir()){
                return InteractionResult.FAIL;
            }

            String blockName = getObtainableCharacters(state);
            if(blockName == null){
                return InteractionResult.PASS;
            }

            char[] chars = blockName.toCharArray();
            for(char inscription : chars){
                ItemStack stack = new ItemStack(ModItems.CHARACTER_ITEM.get());
                CharacterItem.setInscription(stack, inscription);
                ModUtils.spawnItemWithMotion(serverLevel, pos.getX()+0.5, pos.getY()+0.2, pos.getZ()+0.5, stack, true);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            ModUtils.spawnParticles(serverLevel, ModParticles.JIAGU_FLOATING_PARTICLES.get(),
                    pos.getX()+0.5, pos.getY()+0.2, pos.getZ()+0.5, 0.4, 0.3, 0.4, 12, 0.03);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static boolean canObtainCharacters(BlockState state) {
        return getObtainableCharacters(state) != null;
    }

    @Nullable
    public static String getObtainableCharacters(BlockState state) {
        if(state.isAir()){
            return null;
        }
        Item blockItem = state.getBlock().asItem();
        if(blockItem == Items.AIR){
            return null;
        }
        String blockName = ModUtils.modifyName(new ItemStack(blockItem));
        return blockName == null || blockName.isEmpty() ? null : blockName;
    }
}
