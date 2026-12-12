package com.magneticraft2.common.blockentity.general;

import com.magneticraft2.common.registry.registers.BlockEntityRegistry;
import com.magneticraft2.common.world.pollution.PollutionData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Existing development-only pollution source. No machine gameplay changes. */
public class testpollutionblockentity extends BlockEntity {
    public testpollutionblockentity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.testpollutionblock.get(), pos, state);
    }

    public static <E extends BlockEntity> void serverTick(Level level, BlockPos pos, BlockState state, E entity) {
        if (!(level instanceof ServerLevel serverLevel) || level.getGameTime() % 20 != 0) return;
        PollutionData pollution = PollutionData.get(serverLevel);
        ChunkPos chunk = new ChunkPos(pos);
        if (pollution.getPollution(chunk) < 110) {
            pollution.addPollution(chunk, 40);
            pollution.refreshPlume(pos.above(), 40, level.getGameTime());
        }
    }
}
