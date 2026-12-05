package com.magneticraft2.client.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Locale;

/**
 * Opt-in F3 diagnostic only. Three vertical screen samples (bottom/center/top)
 * distinguish missing density, depth-copy failure, absent shader writes and
 * composition failure. Never used with F3 closed.
 */
final class PollutionGpuProbe {
    private static final int COUNT = 3;
    private final int[] x = new int[COUNT], y = new int[COUNT];
    private final int[] vx = new int[COUNT], vy = new int[COUNT];
    private final float[] sourceDepth = new float[COUNT], copiedDepth = new float[COUNT];
    private final int[] before = new int[COUNT], after = new int[COUNT];
    private final int[] opacity = new int[COUNT], written = new int[COUNT], tone = new int[COUNT];
    private final float[] marchDistance = new float[COUNT];
    private final int cpuHeight, cpuDensity, gpuHeight, gpuDensity, gpuValid;
    private final double cameraHeight;

    PollutionGpuProbe(RenderTarget main, RenderTarget depth, RenderTarget volume,
                      DynamicTexture field, int side, int center,
                      int cpuHeight, int cpuDensity, double cameraHeight) {
        this.cpuHeight = cpuHeight;
        this.cpuDensity = cpuDensity;
        this.cameraHeight = cameraHeight;

        // Sample the actual GPU texture, not the NativeImage staging buffer.
        int tex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int red, height, valid;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer rgba = stack.malloc(side * side * 4);
            field.bind();
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
            int i = (center * side + center) * 4;
            red = rgba.get(i) & 255;
            height = (rgba.get(i + 1) & 255) | ((rgba.get(i + 2) & 255) << 8);
            valid = rgba.get(i + 3) & 255;
        } finally {
            RenderSystem.bindTexture(tex);
        }
        gpuDensity = red;
        gpuHeight = height;
        gpuValid = valid;

        for (int i = 0; i < COUNT; i++) {
            vx[i] = volume.width / 2;
            vy[i] = Math.min(volume.height - 1, volume.height * (i + 1) / 4);
            x[i] = Math.min(main.width - 1, (int) ((vx[i] + 0.5) * main.width / volume.width));
            y[i] = Math.min(main.height - 1, (int) ((vy[i] + 0.5) * main.height / volume.height));
        }
        readDepth(main, sourceDepth);
        readDepth(depth, copiedDepth);
        readColors(main, x, y, before);
    }

    private void readDepth(RenderTarget target, float[] out) {
        int previous = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
            FloatBuffer pixel = stack.mallocFloat(1);
            for (int i = 0; i < COUNT; i++) {
                GL11.glReadPixels(x[i], y[i], 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, pixel);
                out[i] = pixel.get(0);
            }
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previous);
        }
    }

    private static void readColors(RenderTarget target, int[] x, int[] y, int[] out) {
        int previous = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
            ByteBuffer pixel = stack.malloc(4);
            for (int i = 0; i < COUNT; i++) {
                GL11.glReadPixels(x[i], y[i], 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                out[i] = (pixel.get(0) & 255) | ((pixel.get(1) & 255) << 8)
                        | ((pixel.get(2) & 255) << 16) | ((pixel.get(3) & 255) << 24);
            }
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previous);
        }
    }

    void readMarch(RenderTarget volume) {
        int[] pixels = new int[COUNT];
        readColors(volume, vx, vy, pixels);
        for (int i = 0; i < COUNT; i++) {
            opacity[i] = pixels[i] & 255;
            int encoded = ((pixels[i] >>> 8) & 255) * 256 + ((pixels[i] >>> 16) & 255);
            marchDistance[i] = encoded / 65535f;
            int encodedTone = (pixels[i] >>> 24) & 255;
            // Preserve the F3 write indicator (255 valid, 0 unwritten).
            // A valid sample now also carries its seven-bit colour tone.
            written[i] = encodedTone >= 128 ? 255 : 0;
            tone[i] = encodedTone >= 128 ? encodedTone - 128 : -1;
        }
    }

    void readComposite(RenderTarget main) {
        readColors(main, x, y, after);
    }

    String fieldText() {
        return String.format(Locale.ROOT, "GPU cell R %d/%d H %d/%d A %d camH %.1f",
                gpuDensity, cpuDensity, gpuHeight, cpuHeight, gpuValid, cameraHeight);
    }

    String depthText() {
        return String.format(Locale.ROOT, "Depth %.5f/%.5f %.5f/%.5f %.5f/%.5f",
                sourceDepth[0], copiedDepth[0], sourceDepth[1], copiedDepth[1], sourceDepth[2], copiedDepth[2]);
    }

    String outputText(boolean marchProgram, boolean compositeProgram) {
        return String.format(Locale.ROOT, "R %d/%d/%d A %d/%d/%d D %.2f/%.2f/%.2f delta %d/%d/%d P %s/%s T %d/%d/%d",
                opacity[0], opacity[1], opacity[2], written[0], written[1], written[2],
                marchDistance[0], marchDistance[1], marchDistance[2],
                difference(0), difference(1), difference(2),
                marchProgram ? "OK" : "BAD", compositeProgram ? "OK" : "BAD",
                tone[0], tone[1], tone[2]);
    }

    private int difference(int i) {
        int max = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            max = Math.max(max, Math.abs(((before[i] >>> shift) & 255) - ((after[i] >>> shift) & 255)));
        }
        return max;
    }
}
