package net.lghast.jiagu.client.misc;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.client.render.BlockOutlineRenderer;
import net.lghast.jiagu.common.content.item.CangjieJadeBurinItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@OnlyIn(Dist.CLIENT)
@SuppressWarnings("unused")
@EventBusSubscriber(modid = JiaguReappear.MOD_ID, value = Dist.CLIENT)
public class CangjieJadeBurinClientEvents {
    private static final Object OUTLINE_SLOT = new Object();
    private static final int SUCCESS_COLOR = 0xFF8CBE79;
    private static final int FAILURE_COLOR = 0xFFFF5555;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        BlockOutlineRenderer.INSTANCE.tick();

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        ItemStack mainHand = minecraft.player.getMainHandItem();
        if (!(mainHand.getItem() instanceof CangjieJadeBurinItem)) return;

        HitResult hitResult = minecraft.hitResult;
        if (!(hitResult instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        Level level = minecraft.level;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        VoxelShape shape = state.getShape(level, pos);
        if (shape.isEmpty()) return;

        int color = CangjieJadeBurinItem.canObtainCharacters(state) ? SUCCESS_COLOR : FAILURE_COLOR;
        BlockOutlineRenderer.INSTANCE.submitBox(OUTLINE_SLOT,
                shape.bounds().move(pos.getX(), pos.getY(), pos.getZ()), color);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        BlockOutlineRenderer.INSTANCE.render(event.getPoseStack(), bufferSource, event.getCamera());
        bufferSource.endBatch();
    }
}
