package com.magneticraft2.common.systems.Multiblocking.core;

/** Formed boiler models are already oriented and cell-local in the accepted 02-B export.
 * Offsets are world-axis offsets from the respective machine's own controller. */
public final class BoilerNativeModelParts {
    private BoilerNativeModelParts() {}

    public static String key(String machineId, String facing, int dx, int dy, int dz) {
        String group = switch (machineId) {
            case "steel_boiler_vessel" -> "vessel";
            case "boiler_firebox" -> "firebox";
            default -> throw new IllegalArgumentException("Not a boiler structure: " + machineId);
        };
        int x, z;
        switch (facing) {
            case "south" -> { x = dx; z = dz; }
            case "west" -> { x = dz; z = -dx; }
            case "north" -> { x = -dx; z = -dz; }
            case "east" -> { x = -dz; z = dx; }
            default -> throw new IllegalArgumentException("Horizontal boiler facing required");
        }
        boolean valid = group.equals("vessel")
                ? x >= -1 && x <= 1 && dy >= 0 && dy <= 3 && z >= -4 && z <= 0
                    && !(x == 0 && ((dy == 0 && z < 0) || (dy == 2 && z > -4 && z < 0)))
                : x >= -1 && x <= 1 && dy >= -1 && dy <= 1 && z >= -1 && z <= 0;
        if (!valid) throw new IllegalArgumentException("No paid boiler cell at " + dx + "," + dy + "," + dz);
        return "boiler_redesign_02b/" + group + "/" + facing + "/part_" + dx + "_" + dy + "_" + dz;
    }
}
