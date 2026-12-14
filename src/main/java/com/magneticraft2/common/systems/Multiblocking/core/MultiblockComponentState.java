package com.magneticraft2.common.systems.Multiblocking.core;

import net.minecraft.nbt.CompoundTag;

/**
 * Controller-owned state of one two-position component. World time is supplied
 * by the caller; no independent ticker or client permission decisions.
 */
public final class MultiblockComponentState {
    private boolean targetOpen;
    private long startedAt;
    private int duration = 1;
    private float startFraction;

    public float fraction(long tick, float partialTick) {
        double elapsed = (double) tick - startedAt + partialTick;
        float t = (float) Math.max(0, Math.min(1, elapsed / duration));
        return startFraction + ((targetOpen ? 1F : 0F) - startFraction) * t;
    }

    public String accessState(long tick) {
        if (fraction(tick, 0) == 1F && targetOpen && !transitioning(tick)) return "open";
        if (fraction(tick, 0) == 0F && !targetOpen && !transitioning(tick)) return "closed";
        return "transitioning";
    }

    public boolean transitioning(long tick) {
        return startFraction != (targetOpen ? 1F : 0F)
                && (double) tick - startedAt < duration;
    }

    /** Caller validates ownership, clearance and gameplay policy before toggling. */
    public boolean toggle(long tick, int ticks) {
        if (ticks < 1 || ticks > 1200) throw new IllegalArgumentException("Invalid component duration");
        if (transitioning(tick)) return false;
        startFraction = fraction(tick, 0);
        targetOpen = !targetOpen;
        startedAt = tick;
        duration = ticks;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("target_open", targetOpen);
        tag.putLong("started_at", startedAt);
        tag.putInt("duration", duration);
        tag.putFloat("start_fraction", startFraction);
        return tag;
    }

    public void load(CompoundTag tag) {
        targetOpen = false;
        startedAt = 0;
        duration = 1;
        startFraction = 0;
        if (!tag.contains("target_open") || !tag.contains("started_at")
                || !tag.contains("duration") || !tag.contains("start_fraction")) return;
        int ticks = tag.getInt("duration");
        float start = tag.getFloat("start_fraction");
        if (ticks < 1 || ticks > 1200 || !Float.isFinite(start) || start < 0 || start > 1) return;
        targetOpen = tag.getBoolean("target_open");
        startedAt = tag.getLong("started_at");
        duration = ticks;
        startFraction = start;
    }
}
