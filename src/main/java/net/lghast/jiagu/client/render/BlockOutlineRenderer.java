package net.lghast.jiagu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class BlockOutlineRenderer {
    public static final BlockOutlineRenderer INSTANCE = new BlockOutlineRenderer();

    private static final float LINE_WIDTH = 1f / 32f;
    private static final int FADE_TICKS = 5;

    private static final RenderType OUTLINE = RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));

    private final Map<Object, BoxEntry> boxes = new HashMap<>();

    public void submitBox(Object slot, AABB aabb, int color) {
        boxes.computeIfAbsent(slot, ignored -> new BoxEntry()).set(List.of(aabb), color);
    }

    public void tick() {
        Iterator<BoxEntry> iterator = boxes.values().iterator();
        while (iterator.hasNext()) {
            BoxEntry entry = iterator.next();
            entry.ticksTillRemoval--;
            if (entry.ticksTillRemoval < -FADE_TICKS) {
                iterator.remove();
            }
        }
    }

    public void render(PoseStack pose, MultiBufferSource buffer, Camera camera) {
        if (boxes.isEmpty()) return;

        for (BoxEntry entry : boxes.values()) {
            renderBox(pose, buffer.getBuffer(OUTLINE), entry, camera);
        }
    }

    private void renderBox(PoseStack pose, VertexConsumer consumer, BoxEntry entry, Camera camera) {
        float alpha = computeAlpha(entry.ticksTillRemoval);
        if (alpha <= 1f / 8f) return;

        Vec3 cameraPosition = camera.getPosition();
        float red = srgbToLinear(((entry.color >> 16) & 0xFF) / 255f);
        float green = srgbToLinear(((entry.color >> 8) & 0xFF) / 255f);
        float blue = srgbToLinear((entry.color & 0xFF) / 255f);

        Matrix4f matrix = pose.last().pose();
        float halfWidth = LINE_WIDTH / 2f;
        float inflate = 1f / 128f;

        for (AABB box : entry.aabbs) {
            float x0 = (float) (box.minX - cameraPosition.x) - inflate;
            float y0 = (float) (box.minY - cameraPosition.y) - inflate;
            float z0 = (float) (box.minZ - cameraPosition.z) - inflate;
            float x1 = (float) (box.maxX - cameraPosition.x) + inflate;
            float y1 = (float) (box.maxY - cameraPosition.y) + inflate;
            float z1 = (float) (box.maxZ - cameraPosition.z) + inflate;

            drawCuboid(consumer, matrix, x0 - halfWidth, y0 - halfWidth, z0 - halfWidth, x1 + halfWidth, y0 + halfWidth, z0 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x0 - halfWidth, y1 - halfWidth, z0 - halfWidth, x1 + halfWidth, y1 + halfWidth, z0 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x0 - halfWidth, y0 - halfWidth, z1 - halfWidth, x1 + halfWidth, y0 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x0 - halfWidth, y1 - halfWidth, z1 - halfWidth, x1 + halfWidth, y1 + halfWidth, z1 + halfWidth, red, green, blue, alpha);

            drawCuboid(consumer, matrix, x0 - halfWidth, y0 - halfWidth, z0 - halfWidth, x0 + halfWidth, y1 + halfWidth, z0 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x1 - halfWidth, y0 - halfWidth, z0 - halfWidth, x1 + halfWidth, y1 + halfWidth, z0 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x0 - halfWidth, y0 - halfWidth, z1 - halfWidth, x0 + halfWidth, y1 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x1 - halfWidth, y0 - halfWidth, z1 - halfWidth, x1 + halfWidth, y1 + halfWidth, z1 + halfWidth, red, green, blue, alpha);

            drawCuboid(consumer, matrix, x0 - halfWidth, y0 - halfWidth, z0 - halfWidth, x0 + halfWidth, y0 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x1 - halfWidth, y0 - halfWidth, z0 - halfWidth, x1 + halfWidth, y0 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x0 - halfWidth, y1 - halfWidth, z0 - halfWidth, x0 + halfWidth, y1 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
            drawCuboid(consumer, matrix, x1 - halfWidth, y1 - halfWidth, z0 - halfWidth, x1 + halfWidth, y1 + halfWidth, z1 + halfWidth, red, green, blue, alpha);
        }
    }

    private void drawCuboid(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float z0, float x1, float y1, float z1,
                            float red, float green, float blue, float alpha) {
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        vertex(consumer, matrix, x0, y0, z0, 0, -1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z0, 0, -1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z1, 0, -1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y0, z1, 0, -1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z1, 0, 1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z1, 0, 1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z0, 0, 1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z0, 0, 1, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z0, 0, 0, -1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z0, 0, 0, -1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z0, 0, 0, -1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y0, z0, 0, 0, -1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y0, z1, 0, 0, 1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z1, 0, 0, 1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z1, 0, 0, 1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z1, 0, 0, 1, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y0, z0, -1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y0, z1, -1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z1, -1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x0, y1, z0, -1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z0, 1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y1, z1, 1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z1, 1, 0, 0, red, green, blue, alpha, light, overlay);
        vertex(consumer, matrix, x1, y0, z0, 1, 0, 0, red, green, blue, alpha, light, overlay);
    }

    private void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
                        float nx, float ny, float nz, float red, float green, float blue, float alpha,
                        int light, int overlay) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(0, 0)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(nx, ny, nz);
    }

    private static float computeAlpha(int ticksTillRemoval) {
        if (ticksTillRemoval >= 0) return 1f;
        float progress = 1f + (float) ticksTillRemoval / FADE_TICKS;
        return Math.max(0f, progress * progress * progress);
    }

    private static float srgbToLinear(float color) {
        return color <= 0.04045f ? color / 12.92f : (float) Math.pow((color + 0.055f) / 1.055f, 2.4f);
    }

    private static class BoxEntry {
        List<AABB> aabbs = List.of();
        int color;
        int ticksTillRemoval = 1;

        void set(List<AABB> aabbs, int color) {
            this.aabbs = aabbs;
            this.color = color;
            this.ticksTillRemoval = 1;
        }
    }
}
