package com.magneticraft2.common.block.stage.steam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Visual state only. The existing installation and recovery code owns the stack. */
public final class BoilerChimneyBlock extends BoilerServiceFittingBlock {
    // Zero retains the legacy post model and is also the default for pre-redesign saves.
    public static final IntegerProperty SECTION = IntegerProperty.create("section", 0, 3);
    public static final BooleanProperty EXPOSED = BooleanProperty.create("exposed");

    public BoilerChimneyBlock() {
        super(Role.CHIMNEY);
        registerDefaultState(defaultBlockState().setValue(SECTION, 0).setValue(EXPOSED, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SECTION, EXPOSED);
    }

    /** Called with an authoritative section index from the existing V2 placement logic. */
    public static BlockState forSection(BlockState state, int section, BlockState above) {
        if (section < 1 || section > 3) throw new IllegalArgumentException("Invalid V2 chimney section");
        BlockState part = state.setValue(SECTION, section);
        return part.setValue(EXPOSED, !hasConnectedUpper(part, above));
    }

    private static boolean hasConnectedUpper(BlockState state, BlockState above) {
        int section = state.getValue(SECTION);
        return section >= 1 && section < 3 && above.getBlock() == state.getBlock()
                && above.getValue(FACING) == state.getValue(FACING)
                && above.getValue(SECTION) == section + 1;
    }

    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP && state.getValue(SECTION) != 0) {
            // Return a state to vanilla's neighbor-update pipeline; never setBlock recursively.
            return state.setValue(EXPOSED, !hasConnectedUpper(state, neighbor));
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
}
