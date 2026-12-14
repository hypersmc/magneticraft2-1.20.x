package com.magneticraft2.common.systems.Multiblocking.json;

import java.util.List;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractions;
import net.minecraft.core.BlockPos;

/**
 * @author JumpWatch on 10-06-2023
 * @Project mgc2-1.20
* @version 1.0.0
 */
public class MultiblockSettings {
    private final String replaceWhenFormed;
    private final boolean hasInventory;
    private final boolean hasPower;
    private final boolean hasFuel;
    private final boolean hasFluid;
    private final List<MultiblockInput> inputs;
    private final List<MultiblockOutput> outputs;
    /** Controller-relative, opt-in air positions which become V2 proxies after formation. */
    private final List<BlockPos> renderAirAnchors;
    /** Empty disables Voxel V2 and preserves the legacy controller/filler shapes. */
    private final String voxelProfile;
    private final MultiblockInteractions interactions;

    public MultiblockSettings(String replaceWhenFormed, boolean hasInventory, boolean hasPower, boolean hasFuel, boolean hasFluid, List<MultiblockInput> inputs, List<MultiblockOutput> outputs) {
        this(replaceWhenFormed, hasInventory, hasPower, hasFuel, hasFluid, inputs, outputs, List.of(), "");
    }

    public MultiblockSettings(String replaceWhenFormed, boolean hasInventory, boolean hasPower, boolean hasFuel, boolean hasFluid,
                              List<MultiblockInput> inputs, List<MultiblockOutput> outputs, List<BlockPos> renderAirAnchors) {
        this(replaceWhenFormed, hasInventory, hasPower, hasFuel, hasFluid,
                inputs, outputs, renderAirAnchors, "");
    }

    public MultiblockSettings(String replaceWhenFormed, boolean hasInventory, boolean hasPower, boolean hasFuel, boolean hasFluid,
                              List<MultiblockInput> inputs, List<MultiblockOutput> outputs,
                              List<BlockPos> renderAirAnchors, String voxelProfile) {
        this(replaceWhenFormed, hasInventory, hasPower, hasFuel, hasFluid, inputs, outputs,
                renderAirAnchors, voxelProfile, MultiblockInteractions.EMPTY);
    }

    public MultiblockSettings(String replaceWhenFormed, boolean hasInventory, boolean hasPower, boolean hasFuel, boolean hasFluid,
                              List<MultiblockInput> inputs, List<MultiblockOutput> outputs,
                              List<BlockPos> renderAirAnchors, String voxelProfile, MultiblockInteractions interactions) {
        this.interactions = java.util.Objects.requireNonNull(interactions);
        this.voxelProfile = voxelProfile;
        this.renderAirAnchors = List.copyOf(renderAirAnchors);
        this.replaceWhenFormed = replaceWhenFormed;
        this.hasInventory = hasInventory;
        this.hasPower = hasPower;
        this.hasFuel = hasFuel;
        this.hasFluid = hasFluid;
        this.inputs = inputs;
        this.outputs = outputs;
    }

    public String getReplaceWhenFormed() {
        return replaceWhenFormed;
    }

    public boolean hasInventory() {
        return hasInventory;
    }

    public boolean hasPower() {
        return hasPower;
    }

    public boolean hasFuel() {
        return hasFuel;
    }

    public boolean hasFluid() {
        return hasFluid;
    }

    public List<MultiblockInput> getInputs() {
        return inputs;
    }

    public List<MultiblockOutput> getOutputs() {
        return outputs;
    }

    public List<BlockPos> getRenderAirAnchors() {
        return renderAirAnchors;
    }

    public MultiblockInteractions getInteractions() {
        return interactions;
    }

    public String getVoxelProfile() {
        return voxelProfile;
    }
}