package com.magneticraft2.client.world;

import com.magneticraft2.common.systems.networking.PollutionPacket;
import com.magneticraft2.common.world.pollution.PollutionPlume;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Small, nearest-filtered RGBA8 outlet index. Each chunk bin contains at
 * most eight nearby analytic plumes. Each plume is assigned to EVERY bin
 * its finite support overlaps, not just its owning chunk.
 *
 * Two texels per entry: first R/G = outlet X/Z relative to the bin +16,
 * B = strength in exposure units, first A = bin count. Second R/G =
 * low/high bytes of outlet Y relative to minimum build height.
 */
final class PollutionPlumeTexture implements AutoCloseable {
    private static final int SIDE = PollutionPacket.SIDE;
    private static final int PER_CELL = 8;
    private static final int TEXELS_PER_CELL = 2 * PER_CELL;
    private final int[] counts = new int[SIDE * SIDE];
    private final int[] positionAndStrength = new int[SIDE * SIDE * PER_CELL];
    private final int[] height = new int[SIDE * SIDE * PER_CELL];
    private static final Comparator<PollutionPlume> PRIORITY =
            Comparator.comparingInt(PollutionPlume::strength).reversed()
                    .thenComparingLong(plume -> plume.outlet().asLong());
    private DynamicTexture texture;
    private int sourceCount;
    private int droppedSources;

    boolean update(ClientLevel level, ChunkPos center, float blend) {
        sourceCount = 0;
        droppedSources = 0;
        List<PollutionPlume> snapshot = ClientPollutionData.samplePlumes(blend);
        if (snapshot.isEmpty()) return false;
        List<PollutionPlume> sorted = new ArrayList<>(snapshot);
        sorted.sort(PRIORITY);
        Arrays.fill(counts, 0);
        int startX = center.x - PollutionPacket.RADIUS;
        int startZ = center.z - PollutionPacket.RADIUS;
        int reach = PollutionPlume.HORIZONTAL_REACH;
        for (PollutionPlume plume : sorted) {
            BlockPos outlet = plume.outlet();
            int strength = plume.strength();
            if (strength <= 0 || !level.hasChunk(outlet.getX() >> 4, outlet.getZ() >> 4)) continue;
            int y = outlet.getY() - level.getMinBuildHeight();
            if (y < 0 || y > 65535) continue;
            int minX = Math.max(0, Math.floorDiv(outlet.getX() - reach, 16) - startX);
            int maxX = Math.min(SIDE - 1, Math.floorDiv(outlet.getX() + reach, 16) - startX);
            int minZ = Math.max(0, Math.floorDiv(outlet.getZ() - reach, 16) - startZ);
            int maxZ = Math.min(SIDE - 1, Math.floorDiv(outlet.getZ() + reach, 16) - startZ);
            if (minX > maxX || minZ > maxZ) continue;
            // Accept or reject the WHOLE plume. Clipping it in just one
            // saturated bin would create a visible chunk-edge discontinuity.
            boolean fits = true;
            for (int z = minZ; z <= maxZ && fits; z++) {
                for (int x = minX; x <= maxX; x++) {
                    if (counts[z * SIDE + x] >= PER_CELL) {
                        fits = false;
                        break;
                    }
                }
            }
            if (!fits) {
                droppedSources++;
                continue;
            }
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    int cell = z * SIDE + x;
                    int slot = counts[cell]++;
                    // These relative coordinates are in [8,39] because
                    // only bins within eight blocks of the outlet are used.
                    int ox = outlet.getX() - (startX + x) * 16 + 16;
                    int oz = outlet.getZ() - (startZ + z) * 16 + 16;
                    int index = cell * PER_CELL + slot;
                    positionAndStrength[index] = ox | (oz << 8) | (strength << 16);
                    height[index] = y;
                }
            }
            sourceCount++;
        }
        if (sourceCount == 0) return false;
        if (texture == null) texture = new DynamicTexture(SIDE * TEXELS_PER_CELL, SIDE, false);
        NativeImage pixels = texture.getPixels();
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int cell = z * SIDE + x;
                int count = counts[cell];
                int base = x * TEXELS_PER_CELL;
                if (count == 0) {
                    pixels.setPixelRGBA(base, z, 0); // A=0 invalidates old bin entries.
                    continue;
                }
                for (int slot = 0; slot < count; slot++) {
                    int i = cell * PER_CELL + slot;
                    int rgba = positionAndStrength[i] | (slot == 0 ? count << 24 : 0);
                    pixels.setPixelRGBA(base + 2 * slot, z, rgba);
                    pixels.setPixelRGBA(base + 2 * slot + 1, z, height[i]);
                }
            }
        }
        texture.upload();
        texture.setFilter(false, false);
        return true;
    }

    boolean hasPlumes() { return sourceCount > 0; }
    int sourceCount() { return sourceCount; }
    int droppedSources() { return droppedSources; }
    int textureIdOr(int fallback) { return hasPlumes() && texture != null ? texture.getId() : fallback; }

    @Override public void close() {
        if (texture != null) {
            texture.close();
            texture = null;
        }
        sourceCount = 0;
        droppedSources = 0;
    }
}
