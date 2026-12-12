package com.magneticraft2.common.world.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;

/** Server-owned, sparse pollution storage. Each dimension has its own SavedData. */
public class PollutionData extends SavedData {
    public static final String DATA_NAME = "MGC2_PollutionData";
    private final Map<ChunkPos, Integer> pollutionMap = new HashMap<>();
    // Transient outlet concentrations, indexed by outlet chunk. Not serialized.
    private final Map<ChunkPos, Map<BlockPos, LivePlume>> plumes = new HashMap<>();
    private record LivePlume(int strength, long refreshedAt) {
        int strengthAt(long tick) {
            return PollutionPlume.strengthAtAge(strength, Math.max(0L, tick - refreshedAt));
        }
    }

    public static PollutionData get(Level world) {
        if (!(world instanceof ServerLevel serverLevel)) {
            throw new IllegalArgumentException("PollutionData requires a server level");
        }
        // The Overworld keeps the original file and NBT schema. Other dimensions
        // now use their own data directory rather than sharing Overworld coordinates.
        return serverLevel.getDataStorage().computeIfAbsent(PollutionData::new, PollutionData::new, DATA_NAME);
    }

    public PollutionData() {}

    public PollutionData(CompoundTag nbt) {
        ListTag list = nbt.getList("pollutionMap", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            int level = tag.getInt("level");
            if (level > 0) pollutionMap.put(new ChunkPos(tag.getInt("x"), tag.getInt("z")), level);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<ChunkPos, Integer> entry : pollutionMap.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putInt("x", entry.getKey().x);
            cell.putInt("z", entry.getKey().z);
            cell.putInt("level", entry.getValue());
            list.add(cell);
        }
        tag.put("pollutionMap", list);
        return tag;
    }

    public int getPollution(ChunkPos pos) {
        return pollutionMap.getOrDefault(pos, 0);
    }

    public void setPollution(ChunkPos pos, int level) {
        int next = Math.max(0, level);
        if (next == getPollution(pos)) return;
        if (next == 0) pollutionMap.remove(pos);
        else pollutionMap.put(pos, next);
        setDirty();
    }

    public void addPollution(ChunkPos pos, int amount) {
        if (amount <= 0) return;
        setPollution(pos, (int) Math.min(Integer.MAX_VALUE, (long) getPollution(pos) + amount));
    }

    /** Remove only pollution which is actually present; returns units captured. */
    public int removePollution(ChunkPos pos, int amount) {
        if (amount <= 0) return 0;
        int previous = getPollution(pos);
        int removed = Math.min(previous, amount);
        if (removed > 0) setPollution(pos, previous - removed);
        return removed;
    }

    public void refreshPlume(BlockPos outlet, int emittedUnits, long gameTime) {
        int strength = PollutionPlume.strengthForEmission(emittedUnits);
        if (strength == 0) return;
        BlockPos key = outlet.immutable();
        plumes.computeIfAbsent(new ChunkPos(key), ignored -> new HashMap<>())
                .put(key, new LivePlume(strength, gameTime));
    }

    void prunePlumes(ServerLevel level) {
        long now = level.getGameTime();
        plumes.entrySet().removeIf(entry -> {
            ChunkPos chunk = entry.getKey();
            if (!level.hasChunk(chunk.x, chunk.z)) return true;
            entry.getValue().values().removeIf(plume -> plume.strengthAt(now) <= 0);
            return entry.getValue().isEmpty();
        });
    }

    /** A bounded nearby list. Distant sources outside the snapshot never travel to a player. */
    List<PollutionPlume> plumeSnapshot(ServerLevel level, ChunkPos center, int radius, int limit) {
        if (plumes.isEmpty()) return List.of();
        long now = level.getGameTime();
        List<PollutionPlume> result = new ArrayList<>();
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                Map<BlockPos, LivePlume> bucket = plumes.get(new ChunkPos(center.x + dx, center.z + dz));
                if (bucket == null) continue;
                for (Map.Entry<BlockPos, LivePlume> entry : bucket.entrySet()) {
                    int strength = entry.getValue().strengthAt(now);
                    if (strength > 0) result.add(new PollutionPlume(entry.getKey(), strength));
                }
            }
        }
        if (result.size() > limit) {
            // Stable horizontal prioritization: flying above a factory should
            // not remove all its outlet plumes just because the camera is high.
            int x = center.getMiddleBlockX(), z = center.getMiddleBlockZ();
            result.sort(Comparator.comparingLong((PollutionPlume plume) -> {
                long dx = (long) plume.outlet().getX() - x;
                long dz = (long) plume.outlet().getZ() - z;
                return dx * dx + dz * dz;
            }).thenComparingLong(plume -> plume.outlet().asLong()));
            return List.copyOf(result.subList(0, limit));
        }
        return result;
    }

    /** Nearby server-authoritative concentration; no chunk loads or global scan. */
    float samplePlumes(ServerLevel level, double x, double y, double z) {
        if (plumes.isEmpty()) return 0f;
        int cx = Mth.floor(x / 16.0), cz = Mth.floor(z / 16.0);
        long now = level.getGameTime();
        float result = 0f;
        // A plume has less than one chunk of horizontal reach.
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                Map<BlockPos, LivePlume> bucket = plumes.get(new ChunkPos(cx + dx, cz + dz));
                if (bucket == null || !level.hasChunk(cx + dx, cz + dz)) continue;
                for (Map.Entry<BlockPos, LivePlume> entry : bucket.entrySet()) {
                    int strength = entry.getValue().strengthAt(now);
                    result = Math.max(result, PollutionPlume.concentration(
                            entry.getKey(), strength, x, y, z));
                }
            }
        }
        return result;
    }

    // Package-private: used only to compute a simultaneous diffusion step.
    // The handler applies changes AFTER iterating; never mutate during iteration.
    Map<ChunkPos, Integer> cells() {
        return pollutionMap;
    }
}
