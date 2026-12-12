package com.magneticraft2.common.systems.Multiblocking.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;

/** Legacy saved filler keys stay empty. New industrial static parts are
 * selected at formation from the generated canonical SOUTH cell inventory. */
public final class SteamEngineModelParts {
    private SteamEngineModelParts() {}
    private static final Set<BlockPos> INTEGRATED = Set.of(
            new BlockPos(-2,0,0),
            new BlockPos(-2,0,1),
            new BlockPos(-2,0,2),
            new BlockPos(-2,0,3),
            new BlockPos(-2,0,4),
            new BlockPos(-2,0,5),
            new BlockPos(-2,0,6),
            new BlockPos(-2,1,0),
            new BlockPos(-2,1,1),
            new BlockPos(-2,1,2),
            new BlockPos(-2,1,3),
            new BlockPos(-2,1,4),
            new BlockPos(-2,1,5),
            new BlockPos(-2,1,6),
            new BlockPos(-2,2,0),
            new BlockPos(-2,2,1),
            new BlockPos(-2,2,2),
            new BlockPos(-2,2,4),
            new BlockPos(-2,2,5),
            new BlockPos(-2,3,0),
            new BlockPos(-2,3,1),
            new BlockPos(-1,0,0),
            new BlockPos(-1,0,1),
            new BlockPos(-1,0,2),
            new BlockPos(-1,0,3),
            new BlockPos(-1,0,4),
            new BlockPos(-1,0,5),
            new BlockPos(-1,0,6),
            new BlockPos(-1,1,0),
            new BlockPos(-1,1,1),
            new BlockPos(-1,1,2),
            new BlockPos(-1,1,3),
            new BlockPos(-1,2,0),
            new BlockPos(-1,2,1),
            new BlockPos(-1,2,2),
            new BlockPos(-1,2,3),
            new BlockPos(-1,3,0),
            new BlockPos(-1,3,1),
            new BlockPos(0,0,0),
            new BlockPos(0,0,1),
            new BlockPos(0,0,2),
            new BlockPos(0,0,3),
            new BlockPos(0,0,4),
            new BlockPos(0,0,5),
            new BlockPos(0,0,6),
            new BlockPos(0,1,0),
            new BlockPos(0,1,1),
            new BlockPos(0,1,2),
            new BlockPos(0,1,3),
            new BlockPos(0,1,4),
            new BlockPos(0,1,5),
            new BlockPos(0,1,6),
            new BlockPos(0,2,0),
            new BlockPos(0,2,1),
            new BlockPos(0,2,2),
            new BlockPos(0,2,4),
            new BlockPos(0,2,5),
            new BlockPos(0,3,0),
            new BlockPos(0,3,1),
            new BlockPos(1,0,0),
            new BlockPos(1,0,1),
            new BlockPos(1,0,2),
            new BlockPos(1,0,3),
            new BlockPos(1,0,4),
            new BlockPos(1,0,5),
            new BlockPos(1,0,6),
            new BlockPos(1,1,5),
            new BlockPos(1,2,5),
            new BlockPos(2,0,0),
            new BlockPos(2,0,1),
            new BlockPos(2,0,2),
            new BlockPos(2,0,3),
            new BlockPos(2,0,4),
            new BlockPos(2,0,5),
            new BlockPos(2,0,6),
            new BlockPos(2,1,4),
            new BlockPos(2,1,5),
            new BlockPos(2,2,4),
            new BlockPos(2,2,5));
    public static String key(Direction facing,int dx,int dy,int dz,BlockState original){
        if(!facing.getAxis().isHorizontal())
            throw new IllegalArgumentException("Steam Engine facing must be horizontal");
        return "steam_engine/empty";
    }
    public static String integratedKey(Direction facing,int dx,int dy,int dz){
        BlockPos south=switch(facing){
            case SOUTH->new BlockPos(dx,dy,dz);
            case EAST->new BlockPos(-dz,dy,dx);
            case NORTH->new BlockPos(-dx,dy,-dz);
            case WEST->new BlockPos(dz,dy,-dx);
            default->throw new IllegalArgumentException("Steam Engine facing must be horizontal");
        };
        return INTEGRATED.contains(south)?"steam_engine_integrated/"+facing.getName()+"/part_"+dx+"_"+dy+"_"+dz
                :"steam_engine/empty";
    }
}
