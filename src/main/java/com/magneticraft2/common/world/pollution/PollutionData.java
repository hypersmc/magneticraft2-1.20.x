package com.magneticraft2.common.world.pollution;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Server-owned, sparse pollution storage. Each dimension has its own SavedData. */
public class PollutionData extends SavedData {
    public static final String DATA_NAME = "MGC2_PollutionData";
    private final Map<ChunkPos, Integer> pollutionMap = new HashMap<>();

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

    // Package-private: used only to compute a simultaneous diffusion step.
    // The handler applies changes AFTER iterating; never mutate during iteration.
    Map<ChunkPos, Integer> cells() {
        return pollutionMap;
    }
}
