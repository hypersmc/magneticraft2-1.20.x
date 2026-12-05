package com.magneticraft2.client.world;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/**
 * Low-cost atmospheric approximation: soft, world-anchored haze volumes.
 * Not particles, entities, a camera overlay, or a full volumetric shader.
 */
@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionHazeRenderer extends RenderType {
    private static final int SEGMENTS = 12;
    private static final int MAX_RADIUS = 7; // at most 225 candidates, one layer/batch
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];
    private static final List<Cell> CELLS = new ArrayList<>((2 * MAX_RADIUS + 1) * (2 * MAX_RADIUS + 1));
    private static final MultiBufferSource.BufferSource BUFFER =
            MultiBufferSource.immediate(new BufferBuilder(524288));
    private static final RenderType HAZE = RenderType.create(
            "magneticraft2:pollution_haze", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES, 524288, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(PARTICLES_TARGET)
                    .createCompositeState(false));
    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = 2.0 * Math.PI * i / SEGMENTS;
            COS[i] = (float) Math.cos(angle);
            SIN[i] = (float) Math.sin(angle);
        }
    }
    private static ClientLevel cachedLevel;
    private static long refreshedAt = Long.MIN_VALUE;
    private static int cachedQuality = -1;
    private static int cachedX, cachedZ;

    private record Cell(double x, double y, double z, int phase, double distanceSquared) {}

    private PollutionHazeRenderer(String name, VertexFormat format, VertexFormat.Mode mode,
                                  int bufferSize, boolean crumbling, boolean sort,
                                  Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, crumbling, sort, setup, clear);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        int quality = PollutionRenderer.graphicsQuality();
        if (level == null || mc.player == null || quality < 2 || !ClientPollutionData.isCurrentWorld()) {
            CELLS.clear();
            cachedLevel = null;
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPos = camera.getPosition();
        int cx = Mth.floor(cameraPos.x / 16.0), cz = Mth.floor(cameraPos.z / 16.0);
        long now = level.getGameTime();
        if (cachedLevel == level && cachedQuality == quality && cx == cachedX && cz == cachedZ
                && now >= refreshedAt && now - refreshedAt < 10) return;

        cachedLevel = level;
        cachedQuality = quality;
        cachedX = cx;
        cachedZ = cz;
        refreshedAt = now;
        CELLS.clear();
        int radius = quality == 2 ? 4 : MAX_RADIUS;
        float blend = ClientPollutionData.blend();
        // One terrain sample per contaminated cell, at most twice a second
        // while stationary; never request unloaded chunks.
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int x = cx + dx, z = cz + dz;
                int blockX = x * 16 + 8, blockZ = z * 16 + 8;
                if (ClientPollutionData.sample(blockX, blockZ, blend) <= 5f
                        && ClientPollutionData.sample(blockX, blockZ, 1f) <= 5f) continue;
                if (!level.hasChunk(x, z)) continue;
                double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ) + 6.0;
                int phase = (x * 73428767 ^ z * 912931) & 255;
                double ddx = blockX - cameraPos.x, ddy = y - cameraPos.y, ddz = blockZ - cameraPos.z;
                CELLS.add(new Cell(blockX, y, blockZ, phase, ddx * ddx + ddy * ddy + ddz * ddz));
            }
        }
        CELLS.sort(Comparator.comparingDouble(Cell::distanceSquared).reversed());
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || CELLS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        int quality = PollutionRenderer.graphicsQuality();
        if (mc.level == null || mc.level != cachedLevel || quality < 2
                || !ClientPollutionData.isCurrentWorld() || !PollutionRenderer.normalAir(event.getCamera())) return;
        Camera camera = event.getCamera();
        Vec3 position = camera.getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();
        Vector3f right = new Vector3f(1, 0, 0).rotate(camera.rotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(camera.rotation());
        float maxDistance = quality == 2 ? 64f : 112f;
        float blend = ClientPollutionData.blend();
        float light = PollutionRenderer.ambientLight();
        float red = light * 0.82f, green = light * 0.78f, blue = light * 0.70f;
        double time = (mc.level.getGameTime() % 24000L + event.getPartialTick()) * (2.0 * Math.PI / 2400.0);
        VertexConsumer vertices = null;
        for (Cell cell : CELLS) {
            float strength = PollutionRenderer.severity(ClientPollutionData.sample(cell.x, cell.z, blend));
            if (strength <= 0f) continue;
            double phase = cell.phase * (2.0 * Math.PI / 256.0);
            float x = (float) (cell.x - position.x + 2.5 * Math.sin(time + phase));
            float y = (float) (cell.y - position.y + 1.2 * Math.cos(time + phase));
            float z = (float) (cell.z - position.z + 2.5 * Math.cos(time + phase));
            float distance = Mth.sqrt(x*x + y*y + z*z);
            // Local fog handles the air immediately around the camera. Fade
            // both ends to avoid clipping through a billboard or a hard horizon.
            float near = Mth.clamp((distance - 10f) / 16f, 0f, 1f);
            float far = Mth.clamp((maxDistance - distance) / 24f, 0f, 1f);
            float alpha = strength * near * far * 0.32f;
            if (alpha < 0.005f) continue;
            if (vertices == null) vertices = BUFFER.getBuffer(HAZE);
            float width = 17f + 6f * strength;
            float height = 5f + 3f * strength;
            for (int i = 0; i < SEGMENTS; i++) {
                // A center fan and a feathered ring. Zero-opacity outer
                // vertices prevent hard rectangular cloud/texture borders.
                vertex(vertices, matrix, right, up, x, y, z, width, height, i, 0f, red, green, blue, alpha);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i, 0.48f, red, green, blue, alpha * 0.58f);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i+1, 0.48f, red, green, blue, alpha * 0.58f);

                vertex(vertices, matrix, right, up, x, y, z, width, height, i, 0.48f, red, green, blue, alpha * 0.58f);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i, 1f, red, green, blue, 0f);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i+1, 1f, red, green, blue, 0f);

                vertex(vertices, matrix, right, up, x, y, z, width, height, i, 0.48f, red, green, blue, alpha * 0.58f);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i+1, 1f, red, green, blue, 0f);
                vertex(vertices, matrix, right, up, x, y, z, width, height, i+1, 0.48f, red, green, blue, alpha * 0.58f);
            }
        }
        if (vertices != null) BUFFER.endBatch(HAZE);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vector3f right, Vector3f up,
                               float x, float y, float z, float width, float height, int index,
                               float radius, float r, float g, float b, float a) {
        float u = COS[index] * width * radius, v = SIN[index] * height * radius;
        out.vertex(matrix, x + right.x * u + up.x * v,
                        y + right.y * u + up.y * v, z + right.z * u + up.z * v)
                .color(r, g, b, a).endVertex();
    }
}
