package net.lghast.jiagu.client.cache;

import net.lghast.jiagu.JiaguReappear;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@OnlyIn(Dist.CLIENT)
@ParametersAreNonnullByDefault
@SuppressWarnings("unused")
@EventBusSubscriber(modid = JiaguReappear.MOD_ID, value = Dist.CLIENT)
public class IdiomDescriptionReloadListener extends SimplePreparableReloadListener<Void> {
    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new IdiomDescriptionReloadListener());
    }

    @Override
    protected @NotNull Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
        IdiomDescriptionCache.clear();
    }
}
