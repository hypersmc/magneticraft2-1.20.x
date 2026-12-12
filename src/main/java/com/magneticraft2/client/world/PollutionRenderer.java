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
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Locale;
import java.util.List;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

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
    private static final PollutionPlumeTexture PLUMES = new PollutionPlumeTexture();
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
    // Forge 1.20.1 GameRenderer dispatches AFTER_LEVEL with its local
    // projection-building PoseStack, NOT the view PoseStack passed to
    // LevelRenderer.renderLevel. Capture the latter during the world pass.
    private static Camera capturedCamera;
    private static ClientLevel capturedLevel;
    private static boolean capturedView;
    private static String diagnostic = "Waiting for world render";
    private static int maxDensity;
    private static int loadedPollutedCells;
    private static float centerRayAgreement;
    private static long lastProbeNanos = Long.MIN_VALUE;
    private static String gpuField = "GPU probe pending";
    private static String gpuDepth = "";
    private static String gpuOutput = "";

    private PollutionRenderer() {}

    @Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        @SubscribeEvent
        public static void register(RegisterShadersEvent event) {
            marchShader = null;
            compositeShader = null;
            failed = false;
            lastProbeNanos = Long.MIN_VALUE;
            gpuField = "GPU probe pending";
            gpuDepth = "";
            gpuOutput = "";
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
        if (!mc.options.renderDebug) lastProbeNanos = Long.MIN_VALUE;
        if (mc.level == null || quality() == 0 || (cachedLevel != null && cachedLevel != mc.level)) {
            releaseTargets();
            cachedLevel = null;
            fieldTick = Long.MIN_VALUE;
            heightTick = Long.MIN_VALUE;
            hasPollution = false;
            ambient = 0.7f;
            capturedCamera = null;
            capturedLevel = null;
            capturedView = false;
            maxDensity = 0;
            loadedPollutedCells = 0;
            lastProbeNanos = Long.MIN_VALUE;
            gpuField = "GPU probe pending";
            gpuDepth = "";
            gpuOutput = "";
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
        boolean plumeVisible = PLUMES.update(level, center, blend);
        hasPollution = false;
        maxDensity = 0;
        loadedPollutedCells = 0;
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int bx = (centerX - RADIUS + x) * 16 + 8;
                int bz = (centerZ - RADIUS + z) * 16 + 8;
                float value = ClientPollutionData.sample(bx, bz, blend);
                // Keep the 100-unit visual reference, not a simulation cap.
                int density = Math.round(Mth.clamp(value / 100f, 0f, 1f) * 255f);
                DENSITY[z * SIDE + x] = density;
                maxDensity = Math.max(maxDensity, density);
                hasPollution |= density > 13;
            }
        }
        if (!hasPollution && !plumeVisible) {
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
                if (LOADED[i] && density > 13) {
                    visible = true;
                    loadedPollutedCells++;
                }
            }
        }
        hasPollution = visible || plumeVisible;
        if (!hasPollution) return false;
        field.upload();
        field.setFilter(true, false);
        return true;
    }

    private static int surface(ClientLevel level, int x, int z) {
        // Only WORLD_SURFACE and MOTION_BLOCKING are sent in the chunk
        // packet. MOTION_BLOCKING_NO_LEAVES is server-side; on the client
        // its uninitialized heightmap may return the minimum build height.
        // Use the synchronized terrain height rather than moving the volume
        // to an arbitrary Y or performing expensive column scans.
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        // This stage is dispatched inside LevelRenderer with the actual
        // camera-relative world view and the projection used by terrain.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            capturedView = false;
            if (quality() != 0 && mc.level != null && !failed
                    && marchShader != null && compositeShader != null
                    && ClientPollutionData.isCurrentWorld() && normalAir(event.getCamera())) {
                INVERSE_VIEW_PROJECTION.set(event.getProjectionMatrix())
                        .mul(event.getPoseStack().last().pose()).invert();
                capturedView = INVERSE_VIEW_PROJECTION.isFinite();
                capturedCamera = event.getCamera();
                capturedLevel = mc.level;
            }
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        boolean viewReady = capturedView && capturedCamera == event.getCamera() && capturedLevel == mc.level;
        // A capture is consumed once. Never reuse a previous frame's matrix.
        capturedView = false;
        int quality = quality();
        if (quality == 0) { diagnostic = "Disabled by config"; return; }
        if (failed) { diagnostic = "Shader/render failed; see latest.log"; return; }
        if (marchShader == null || compositeShader == null) { diagnostic = "Shaders not registered"; return; }
        if (mc.level == null || mc.player == null) { diagnostic = "No client world"; return; }
        if (!normalAir(event.getCamera())) { diagnostic = "Special fog / submerged"; return; }
        if (!ClientPollutionData.isCurrentWorld()) { diagnostic = "Waiting for pollution snapshot"; return; }
        if (!viewReady) { diagnostic = "Missing world view capture"; return; }

        RenderTarget main = mc.getMainRenderTarget();
        // This prototype uses ordinary texture-backed scene depth. Do not
        // blit a mismatched stencil format or unknown custom viewport.
        if (!main.useDepth || main.isStencilEnabled() || main.getDepthTextureId() <= 0
                || main.viewWidth <= 0 || main.viewHeight <= 0
                || main.width != main.viewWidth || main.height != main.viewHeight) {
            diagnostic = "Unsupported scene depth / stencil / viewport";
            return;
        }

        int divisor = quality == 1 ? 4 : quality == 2 ? 3 : 2;
        int maxSteps = quality == 1 ? 16 : quality == 2 ? 28 : 40;
        float range = quality == 1 ? 64f : quality == 2 ? 96f : 112f;

        // AFTER_LEVEL is after the scene and before the hand/HUD. Use the
        // actual world transform captured earlier, not this event's pose.
        // Matrix inversion is performed once per captured world render.
        boolean restoreTarget = cachedLevel != null && cachedLevel != mc.level && depthCopy != null;
        try {
            if (!updateField(mc.level, mc.player.chunkPosition())) {
                diagnostic = maxDensity > 13 ? "Polluted cells not loaded" : "No visible pollution in snapshot";
                return;
            }
            restoreTarget = true;
            ensureTargets(main.width, main.height, divisor);
            // Never sample the main framebuffer's attached depth while writing
            // to it. Copy depth once; both passes sample the independent copy.
            depthCopy.copyDepthFrom(main);

            // Read only a few pixels on demand while F3 is open. Never
            // synchronize the GPU during normal gameplay or on every frame.
            long now = System.nanoTime();
            boolean inspect = mc.options.renderDebug && (lastProbeNanos == Long.MIN_VALUE
                    || now - lastProbeNanos >= 2_000_000_000L);
            PollutionGpuProbe probe = null;
            if (inspect) {
                lastProbeNanos = now;
                try {
                    probe = new PollutionGpuProbe(main, depthCopy, volume, field,
                            SIDE, RADIUS, HEIGHTS[RADIUS * SIDE + RADIUS],
                            DENSITY[RADIUS * SIDE + RADIUS],
                            event.getCamera().getPosition().y - mc.level.getMinBuildHeight());
                    gpuField = probe.fieldText();
                    gpuDepth = probe.depthText();
                } catch (RuntimeException exception) {
                    probe = null;
                    gpuField = "GPU probe failed; see latest.log";
                    gpuDepth = "";
                    gpuOutput = "";
                    LOGGER.warn("Pollution input probe failed", exception);
                }
            }

            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            // A=0 is an invalid sample sentinel every frame. A>=128/255
            // marks a valid march sample and encodes its tone. Never reuse
            // stale offscreen samples after a resize or partial draw.
            volume.setClearColor(0f, 0f, 0f, 0f);
            volume.clear(Minecraft.ON_OSX);
            volume.bindWrite(true);

            Vec3 camera = event.getCamera().getPosition();
            int originX = (centerX - RADIUS) * 16;
            int originZ = (centerZ - RADIUS) * 16;
            float timeSeconds = (mc.level.getGameTime() % 81920L + event.getPartialTick()) / 20f;
            bindRayInputs(marchShader, camera, mc.level, originX, originZ, timeSeconds, range, maxSteps);
            boolean marchProgram = draw(marchShader, false, probe != null);
            if (probe != null) {
                try {
                    probe.readMarch(volume);
                } catch (RuntimeException exception) {
                    gpuOutput = "GPU march probe failed";
                    probe = null;
                    LOGGER.warn("Pollution march probe failed", exception);
                }
            }

            // Straight-alpha composite with depth-aware upsampling. Do not
            // change the scene depth or alpha channel; later hand/HUD renders
            // are not included in the atmosphere pass.
            main.bindWrite(true);
            RenderSystem.colorMask(true, true, true, false);
            bindRayInputs(compositeShader, camera, mc.level, originX, originZ, timeSeconds, range, maxSteps);
            compositeShader.setSampler("VolumeResult", volume.getColorTextureId());
            float light = Math.max(0.035f, ambient);
            // Both palette endpoints follow vanilla ambient luminance;
            // the world-space ray-integrated tone selects between them.
            compositeShader.getUniform("SootColor").set(light * 0.48f, light * 0.49f, light * 0.48f);
            compositeShader.getUniform("AshColor").set(light * 0.89f, light * 0.86f, light * 0.81f);
            boolean compositeProgram = draw(compositeShader, true, probe != null);
            if (probe != null) {
                try {
                    probe.readComposite(main);
                    gpuOutput = probe.outputText(marchProgram, compositeProgram);
                } catch (RuntimeException exception) {
                    gpuOutput = "GPU composite probe failed";
                    LOGGER.warn("Pollution composite probe failed", exception);
                }
            }
            diagnostic = "Both passes submitted";
        } catch (RuntimeException exception) {
            failed = true;
            diagnostic = "Shader/render failed; see latest.log";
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

    /** F3-only diagnostics. GPU probes run at most once per two seconds while F3 is visible. */
    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.renderDebug || mc.level == null || mc.player == null) return;
        Vec3 pos = mc.gameRenderer.getMainCamera().getPosition();
        float local = ClientPollutionData.sample(pos.x, pos.z, ClientPollutionData.blend());
        // Diagnostic sanity check: the reconstructed center ray should point
        // in approximately the same direction as the actual camera.
        if (capturedLevel == mc.level && capturedCamera != null && INVERSE_VIEW_PROJECTION.isFinite()) {
            Vector4f a = INVERSE_VIEW_PROJECTION.transform(new Vector4f(0, 0, -1, 1));
            Vector4f b = INVERSE_VIEW_PROJECTION.transform(new Vector4f(0, 0, 0, 1));
            if (Math.abs(a.w) > 0.000001f && Math.abs(b.w) > 0.000001f) {
                float dx = b.x / b.w - a.x / a.w;
                float dy = b.y / b.w - a.y / a.w;
                float dz = b.z / b.w - a.z / a.w;
                float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
                if (length > 0.000001f) {
                    var forward = capturedCamera.getLookVector();
                    centerRayAgreement = (dx * forward.x + dy * forward.y + dz * forward.z) / length;
                }
            }
        }
        event.getLeft().addAll(0, List.of(
                String.format(Locale.ROOT, "MGC2 pollution: Q%d | %s", quality(), diagnostic),
                String.format(Locale.ROOT, "  Local %.1f | peak %.0f/100 | cells %d",
                        local, maxDensity * 100f / 255f, loadedPollutedCells),
                String.format(Locale.ROOT, "  View ray %.3f | shaders %s | snapshot %s",
                        centerRayAgreement, marchShader != null && compositeShader != null ? "OK" : "missing",
                        ClientPollutionData.isCurrentWorld() ? "OK" : "missing"),
                "  Plumes " + PLUMES.sourceCount() + " | dropped sources " + PLUMES.droppedSources(),
                "  " + gpuField, "  " + gpuDepth, "  " + gpuOutput));
    }

    /** The coarse march and exact edge resolve must use identical ray inputs. */
    private static void bindRayInputs(ShaderInstance shader, Vec3 camera, ClientLevel level,
                                      int originX, int originZ, float timeSeconds, float range, int maxSteps) {
        shader.setSampler("SceneDepth", depthCopy.getDepthTextureId());
        shader.setSampler("PollutionField", field.getId());
        shader.setSampler("PlumeField", PLUMES.textureIdOr(field.getId()));
        shader.getUniform("HasPlumes").set(PLUMES.hasPlumes() ? 1 : 0);
        shader.getUniform("InverseViewProjection").set(INVERSE_VIEW_PROJECTION);
        shader.getUniform("CameraInField").set((float) (camera.x - originX),
                (float) (camera.y - level.getMinBuildHeight()), (float) (camera.z - originZ));
        shader.getUniform("FieldSize").set((float) SPAN, (float) SIDE);
        shader.getUniform("WorldPhase").set((float) Math.floorMod(originX, 4096),
                (float) Math.floorMod(originZ, 4096));
        shader.getUniform("TimeSeconds").set(timeSeconds);
        shader.getUniform("MaxDistance").set(range);
        shader.getUniform("StepCount").set(maxSteps);
    }

    private static void ensureTargets(int width, int height, int divisor) {
        if (depthCopy == null) depthCopy = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        else if (depthCopy.width != width || depthCopy.height != height) depthCopy.resize(width, height, Minecraft.ON_OSX);
        int w = Math.max(1, (width + divisor - 1) / divisor);
        int h = Math.max(1, (height + divisor - 1) / divisor);
        if (volume == null) volume = new TextureTarget(w, h, false, Minecraft.ON_OSX);
        else if (volume.width != w || volume.height != h) volume.resize(w, h, Minecraft.ON_OSX);
    }

    private static boolean draw(ShaderInstance shader, boolean composite, boolean inspect) {
        // Use the explicit shader/samplers; BufferUploader.drawWithShader
        // would assign vanilla SamplerN and matrix uniforms automatically.
        QUAD.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        QUAD.vertex(-1, -1, 0).uv(0, 0).endVertex();
        QUAD.vertex( 3, -1, 0).uv(2, 0).endVertex();
        QUAD.vertex(-1,  3, 0).uv(0, 2).endVertex();
        BufferBuilder.RenderedBuffer mesh = QUAD.end();
        shader.apply();
        try {
            // ShaderInstance's BlendMode caches its last value, but vanilla
            // RenderTypes also change blending independently. Set the required
            // state AFTER apply, so it cannot silently inherit another pass.
            if (composite) {
                RenderSystem.enableBlend();
                RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
                RenderSystem.defaultBlendFunc();
            } else {
                RenderSystem.disableBlend();
            }
            boolean correctState = !inspect || (GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == shader.getId()
                    && GL11.glIsEnabled(GL11.GL_BLEND) == composite);
            BufferUploader.draw(mesh);
            return correctState;
        } finally {
            shader.clear();
        }
    }

    private static void releaseTargets() {
        PLUMES.close();
        if (field != null) { field.close(); field = null; }
        if (volume != null) { volume.destroyBuffers(); volume = null; }
        if (depthCopy != null) { depthCopy.destroyBuffers(); depthCopy = null; }
    }
}
