package net.lghast.jiagu.common.system.data;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class JiaguDataReloadListener extends SimplePreparableReloadListener<Void> {
    @Override
    protected @NotNull Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
        JiaguDataSource.setServerResourceManager(resourceManager);
        JiaguDataSource.invalidate();
        JiaguDataReloader.reloadFromSource();
    }
}
