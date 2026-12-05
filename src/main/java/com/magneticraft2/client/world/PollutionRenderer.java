package com.magneticraft2.client.world;

import com.magneticraft2.common.systems.networking.PollutionPacket;
import com.magneticraft2.common.utils.Magneticraft2ConfigClient;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.slf4j.Logger;

import java.io.IOException;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/**
 * Two-pass, depth-aware atmospheric pollution. All density is derived from
 * the existing server snapshots; no fog distance/color overrides, particles,
 * billboards, or server simulation changes.
 */
@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SIDE = PollutionPacket.SIDE;
    private static final int RADIUS = PollutionPacket.RADIUS;
    private static final int SPAN = SIDE * 16;
    private static final int[] HEIGHTS = new int[SIDE * SIDE];
    private static final boolean[] LOADED = new boolean[SIDE * SIDE];
    private static final int[] DENSITY = new int[SIDE * SIDE];
    private static final Matrix4f INVERSE_VIEW_PROJECTION = new Matrix4f();
    private static final BufferBuilder QUAD = new BufferBuilder(256);

    private static ShaderInstance marchShader;
    private static ShaderInstance compositeShader;
    private static DynamicTexture field;
    private static TextureTarget depthCopy;
    private static TextureTarget volume;
    private static ClientLevel cachedLevel;
    private static int centerX, centerZ;
    private static long fieldTick = Long.MIN_VALUE;
    private static long heightTick = Long.MIN_VALUE;
    private static boolean hasPollution;
    private static boolean failed;
    private static float ambient = 0.7f;

    private PollutionRenderer() {}

    @Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        @SubscribeEvent
        public static void register(RegisterShadersEvent event) {
            marchShader = null;
            compositeShader = null;
            failed = false;
            ShaderInstance march = null;
            try {
                march = new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(MOD_ID, "pollution_march"), DefaultVertexFormat.POSITION_TEX);
                ShaderInstance composite = new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(MOD_ID, "pollution_composite"), DefaultVertexFormat.POSITION_TEX);
                event.registerShader(march, shader -> marchShader = shader);
                event.registerShader(composite, shader -> compositeShader = shader);
            } catch (IOException | RuntimeException exception) {
                if (march != null) march.close();
                failed = true;
                LOGGER.error("Unable to load atmospheric pollution shaders; effect disabled", exception);
            }
        }
    }

    private static int quality() {
        return Magneticraft2ConfigClient.GENERAL.pollutionGraphics.get();
    }

    private static boolean normalAir(Camera camera) {
        if (camera.getFluidInCamera() != FogType.NONE) return false;
        return !(camera.getEntity() instanceof LivingEntity entity)
                || (!entity.hasEffect(MobEffects.BLINDNESS) && !entity.hasEffect(MobEffects.DARKNESS));
    }

    // Read vanilla atmospheric luminance only; never change the event.
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (normalAir(event.getCamera())) {
            ambient = Mth.clamp(event.getRed() * 0.2126f + event.getGreen() * 0.7152f
                    + event.getBlue() * 0.0722f, 0f, 1f);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || quality() == 0 || (cachedLevel != null && cachedLevel != mc.level)) {
            releaseTargets();
            cachedLevel = null;
            fieldTick = Long.MIN_VALUE;
            heightTick = Long.MIN_VALUE;
            hasPollution = false;
            ambient = 0.7f;
        }
    }

    /**
     * Upload at most once per world tick. Chunk-center samples interpolate on
     * the GPU. Terrain heights are cached, never request unloaded chunks, and
     * are sampled away from the center to reduce roof anchoring.
     *
     * RGBA8 layout: R=normalized pollution, G/B=low/high terrain height bytes
     * relative to min build height, A=valid loaded cell. Linear filtering
     * reconstructs the interpolated height (including across byte carries).
     */
    private static boolean updateField(ClientLevel level, ChunkPos center) {
        long tick = level.getGameTime();
        boolean moved = cachedLevel != level || center.x != centerX || center.z != centerZ;
        if (!moved && tick == fieldTick) return hasPollution;
        if (cachedLevel != level) {
            releaseTargets();
            heightTick = Long.MIN_VALUE;
        }
        cachedLevel = level;
        centerX = center.x;
        centerZ = center.z;
        fieldTick = tick;

        float blend = ClientPollutionData.blend();
        hasPollution = false;
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int bx = (centerX - RADIUS + x) * 16 + 8;
                int bz = (centerZ - RADIUS + z) * 16 + 8;
                float value = ClientPollutionData.sample(bx, bz, blend);
                // Keep the 100-unit visual reference, not a simulation cap.
                int density = Math.round(Mth.clamp(value / 100f, 0f, 1f) * 255f);
                DENSITY[z * SIDE + x] = density;
                hasPollution |= density > 13;
            }
        }
        if (!hasPollution) {
            // Next nonempty grid must refresh terrain, even if the player
            // moved while the grid was clean.
            heightTick = Long.MIN_VALUE;
            return false;
        }

        if (moved || heightTick == Long.MIN_VALUE || tick < heightTick || tick - heightTick >= 10) {
            heightTick = tick;
            for (int z = 0; z < SIDE; z++) {
                for (int x = 0; x < SIDE; x++) {
                    int i = z * SIDE + x;
                    int cx = centerX - RADIUS + x, cz = centerZ - RADIUS + z;
                    LOADED[i] = level.hasChunk(cx, cz);
                    if (!LOADED[i]) {
                        HEIGHTS[i] = 0;
                        continue;
                    }
                    int bx = cx * 16, bz = cz * 16;
                    int h = Math.min(Math.min(surface(level, bx + 3, bz + 3), surface(level, bx + 12, bz + 3)),
                            Math.min(surface(level, bx + 3, bz + 12), surface(level, bx + 12, bz + 12)));
                    HEIGHTS[i] = Mth.clamp(h - level.getMinBuildHeight(), 0, 65535);
                }
            }
        }
        if (field == null) field = new DynamicTexture(SIDE, SIDE, false);
        NativeImage pixels = field.getPixels();
        boolean visible = false;
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int i = z * SIDE + x;
                int height = HEIGHTS[i];
                int density = DENSITY[i];
                // NativeImage#setPixelRGBA takes ABGR-packed integers.
                int abgr = LOADED[i] ? 0xff000000 | ((height >> 8) << 16)
                        | ((height & 255) << 8) | density : 0;
                pixels.setPixelRGBA(x, z, abgr);
                visible |= LOADED[i] && density > 13;
            }
        }
        hasPollution = visible;
        if (!visible) return false;
        field.upload();
        field.setFilter(true, false);
        return true;
    }

    private static int surface(ClientLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || failed
                || marchShader == null || compositeShader == null) return;
        Minecraft mc = Minecraft.getInstance();
        int quality = quality();
        if (quality == 0 || mc.level == null || mc.player == null
                || !normalAir(event.getCamera()) || !ClientPollutionData.isCurrentWorld()) return;

        RenderTarget main = mc.getMainRenderTarget();
        // This prototype uses ordinary texture-backed scene depth. Do not
        // blit a mismatched stencil format or unknown custom viewport.
        if (!main.useDepth || main.isStencilEnabled() || main.getDepthTextureId() <= 0
                || main.viewWidth <= 0 || main.viewHeight <= 0
                || main.width != main.viewWidth || main.height != main.viewHeight) return;

        int divisor = quality == 1 ? 4 : quality == 2 ? 3 : 2;
        int maxSteps = quality == 1 ? 16 : quality == 2 ? 28 : 40;
        float range = quality == 1 ? 64f : quality == 2 ? 96f : 112f;

        // AFTER_LEVEL is after the scene and before the hand/HUD. The supplied
        // projection and camera-relative pose are the world transform, including
        // view bobbing/roll; invert once, not separately for each ray sample.
        boolean restoreTarget = cachedLevel != null && cachedLevel != mc.level && depthCopy != null;
        try {
            if (!updateField(mc.level, mc.player.chunkPosition())) return;
            INVERSE_VIEW_PROJECTION.set(event.getProjectionMatrix())
                    .mul(event.getPoseStack().last().pose()).invert();
            if (!INVERSE_VIEW_PROJECTION.isFinite()) return;
            restoreTarget = true;
            ensureTargets(main.width, main.height, divisor);
            // Never sample the main framebuffer's attached depth while writing
            // to it. Copy depth once; both passes sample the independent copy.
            depthCopy.copyDepthFrom(main);

            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            volume.bindWrite(true);

            Vec3 camera = event.getCamera().getPosition();
            int originX = (centerX - RADIUS) * 16;
            int originZ = (centerZ - RADIUS) * 16;
            marchShader.setSampler("SceneDepth", depthCopy.getDepthTextureId());
            marchShader.setSampler("PollutionField", field.getId());
            marchShader.getUniform("InverseViewProjection").set(INVERSE_VIEW_PROJECTION);
            marchShader.getUniform("CameraInField").set((float) (camera.x - originX),
                    (float) (camera.y - mc.level.getMinBuildHeight()), (float) (camera.z - originZ));
            marchShader.getUniform("FieldSize").set((float) SPAN, (float) SIDE);
            marchShader.getUniform("WorldPhase").set((float) Math.floorMod(originX, 4096),
                    (float) Math.floorMod(originZ, 4096));
            marchShader.getUniform("TimeSeconds").set((mc.level.getGameTime() % 81920L
                    + event.getPartialTick()) / 20f);
            marchShader.getUniform("MaxDistance").set(range);
            marchShader.getUniform("StepCount").set(maxSteps);
            draw(marchShader);

            // Straight-alpha composite with depth-aware upsampling. Do not
            // change the scene depth or alpha channel; later hand/HUD renders
            // are not included in the atmosphere pass.
            main.bindWrite(true);
            RenderSystem.colorMask(true, true, true, false);
            compositeShader.setSampler("SceneDepth", depthCopy.getDepthTextureId());
            compositeShader.setSampler("VolumeResult", volume.getColorTextureId());
            compositeShader.getUniform("InverseViewProjection").set(INVERSE_VIEW_PROJECTION);
            compositeShader.getUniform("MaxDistance").set(range);
            float light = Math.max(0.035f, ambient);
            compositeShader.getUniform("SmogColor").set(light * 0.90f, light * 0.84f, light * 0.73f);
            draw(compositeShader);
        } catch (RuntimeException exception) {
            failed = true;
            LOGGER.error("Atmospheric pollution render pass failed; disabled until resource reload", exception);
        } finally {
            // Explicitly return to the vanilla world target and ordinary
            // render defaults even if a resize or shader operation failed.
            if (restoreTarget) {
                main.bindWrite(true);
                RenderSystem.colorMask(true, true, true, true);
                RenderSystem.depthMask(true);
                RenderSystem.enableDepthTest();
                RenderSystem.enableCull();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
            }
        }
    }

    private static void ensureTargets(int width, int height, int divisor) {
        if (depthCopy == null) depthCopy = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        else if (depthCopy.width != width || depthCopy.height != height) depthCopy.resize(width, height, Minecraft.ON_OSX);
        int w = Math.max(1, (width + divisor - 1) / divisor);
        int h = Math.max(1, (height + divisor - 1) / divisor);
        if (volume == null) volume = new TextureTarget(w, h, false, Minecraft.ON_OSX);
        else if (volume.width != w || volume.height != h) volume.resize(w, h, Minecraft.ON_OSX);
    }

    private static void draw(ShaderInstance shader) {
        // Use the explicit shader/samplers; BufferUploader.drawWithShader
        // would assign vanilla SamplerN and matrix uniforms automatically.
        QUAD.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        QUAD.vertex(-1, -1, 0).uv(0, 0).endVertex();
        QUAD.vertex( 3, -1, 0).uv(2, 0).endVertex();
        QUAD.vertex(-1,  3, 0).uv(0, 2).endVertex();
        BufferBuilder.RenderedBuffer mesh = QUAD.end();
        shader.apply();
        try {
            BufferUploader.draw(mesh);
        } finally {
            shader.clear();
        }
    }

    private static void releaseTargets() {
        if (field != null) { field.close(); field = null; }
        if (volume != null) { volume.destroyBuffers(); volume = null; }
        if (depthCopy != null) { depthCopy.destroyBuffers(); depthCopy = null; }
    }
}
