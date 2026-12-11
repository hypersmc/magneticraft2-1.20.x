package com.magneticraft2.common.world.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * A short-lived concentration of freshly emitted pollution at an actual
 * outlet, not additional saved pollution mass. The outlet is the center
 * of the block's bottom face (x+.5, y, z+.5).
 */
public record PollutionPlume(BlockPos outlet, int strength) {
    public static final int MAX_STRENGTH = 255;
    public static final int HORIZONTAL_REACH = 8;
    public static final int FULL_TICKS = 20;
    public static final int LIFETIME_TICKS = 60;

    public PollutionPlume {
        outlet = outlet.immutable();
        if (strength < 0 || strength > MAX_STRENGTH)
            throw new IllegalArgumentException("Invalid pollution plume strength");
    }

    /** Local peak in the existing exposure units, not an emission quantity. */
    public static int strengthForEmission(int units) {
        return units <= 0 ? 0 : Math.min(MAX_STRENGTH, 120 + 30 * Math.min(units, 5));
    }

    public static int strengthAtAge(int strength, long age) {
        if (age <= FULL_TICKS) return strength;
        if (age >= LIFETIME_TICKS) return 0;
        return Math.round(strength * (LIFETIME_TICKS - age)
                / (float) (LIFETIME_TICKS - FULL_TICKS));
    }

    /**
     * Match pollution_raymarch.glsl. Finite, smooth support, rising and
     * widening from the outlet. No additional noise in exposure gameplay.
     */
    public static float concentration(BlockPos outlet, int strength,
                                      double x, double y, double z) {
        float h = (float) (y - outlet.getY());
        if (strength <= 0 || h <= -2f || h >= 12f) return 0f;
        double dx = x - (outlet.getX() + 0.5);
        double dz = z - (outlet.getZ() + 0.5);
        float radius = 3f + 0.35f * Math.max(0f, h);
        float distanceSquared = (float) (dx * dx + dz * dz);
        if (distanceSquared >= radius * radius) return 0f;
        float lateral = 1f - smooth(0f, radius * radius, distanceSquared);
        float vertical = smooth(-2f, 0f, h) * (1f - smooth(1f, 12f, h));
        return strength * lateral * vertical;
    }

    private static float smooth(float low, float high, float value) {
        float t = Mth.clamp((value - low) / (high - low), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
