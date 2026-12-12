package com.magneticraft2.common.systems.Multiblocking.core;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Precomputed conservative port-local collision/selection from the shipped
 * industrial V2 profile; legacy module shapes are unchanged. */
public final class IndustrialSteamPortShapes {
    private IndustrialSteamPortShapes() {}
    private static final VoxelShape INLET_NORTH = shape(new double[][]{{4,4,0,5,12,4},{5,4,0,12,5,4},{5,11,0,12,12,4},{11,5,0,12,11,4},{5,5,2,6,11,4},{6,5,2,11,8,4},{6,10,2,11,11,4},{8,8,2,11,10,4},{1,6,4,10,14,8},{0,4,7,1,7,10},{1,4,7,16,6,16},{14,6,7,16,7,10},{0,0,8,16,4,16},{1,6,8,7,14,12},{7,6,8,8,7,16},{0,4,10,1,6,16},{0,6,10,1,7,16},{0,7,11,1,8,13},{7,7,11,8,8,13},{1,6,12,7,13,14},{1,6,14,7,11,15},{1,6,15,7,7,16},{3,7,15,5,8,16}});
    private static final VoxelShape INLET_WEST = shape(new double[][]{{0,4,11,4,12,12},{0,4,4,4,5,11},{0,11,4,4,12,11},{0,5,4,4,11,5},{2,5,10,4,11,11},{2,5,5,4,8,10},{2,10,5,4,11,10},{2,8,5,4,10,8},{4,6,6,8,14,15},{7,4,15,10,7,16},{7,4,0,16,6,15},{7,6,0,10,7,2},{8,0,0,16,4,16},{8,6,9,12,14,15},{8,6,8,16,7,9},{10,4,15,16,6,16},{10,6,15,16,7,16},{11,7,15,13,8,16},{11,7,8,13,8,9},{12,6,9,14,13,15},{14,6,9,15,11,15},{15,6,9,16,7,15},{15,7,11,16,8,13}});
    private static final VoxelShape INLET_SOUTH = shape(new double[][]{{11,4,12,12,12,16},{4,4,12,11,5,16},{4,11,12,11,12,16},{4,5,12,5,11,16},{10,5,12,11,11,14},{5,5,12,10,8,14},{5,10,12,10,11,14},{5,8,12,8,10,14},{6,6,8,15,14,12},{15,4,6,16,7,9},{0,4,0,15,6,9},{0,6,6,2,7,9},{0,0,0,16,4,8},{9,6,4,15,14,8},{8,6,0,9,7,8},{15,4,0,16,6,6},{15,6,0,16,7,6},{15,7,3,16,8,5},{8,7,3,9,8,5},{9,6,2,15,13,4},{9,6,1,15,11,2},{9,6,0,15,7,1},{11,7,0,13,8,1}});
    private static final VoxelShape INLET_EAST = shape(new double[][]{{12,4,4,16,12,5},{12,4,5,16,5,12},{12,11,5,16,12,12},{12,5,11,16,11,12},{12,5,5,14,11,6},{12,5,6,14,8,11},{12,10,6,14,11,11},{12,8,8,14,10,11},{8,6,1,12,14,10},{6,4,0,9,7,1},{0,4,1,9,6,16},{6,6,14,9,7,16},{0,0,0,8,4,16},{4,6,1,8,14,7},{0,6,7,8,7,8},{0,4,0,6,6,1},{0,6,0,6,7,1},{3,7,0,5,8,1},{3,7,7,5,8,8},{2,6,1,4,13,7},{1,6,1,2,11,7},{0,6,1,1,7,7},{0,7,3,1,8,5}});
    private static final VoxelShape OUTPUT_EAST = shape(new double[][]{{4,0,0,12,8,10},{0,0,0,4,7,9},{12,4,0,13,8,10},{4,8,1,7,9,3},{9,8,1,12,9,3},{12,0,1,13,4,7},{0,7,3,4,13,13},{4,8,5,7,9,9},{8,8,5,13,9,9},{11,9,5,13,11,11},{15,6,6,16,10,10},{7,8,7,8,9,9},{13,7,7,15,9,9},{12,0,8,13,4,10},{0,3,9,4,7,13},{11,8,9,13,9,11},{11,5,10,13,8,11}});
    private static final VoxelShape OUTPUT_NORTH = shape(new double[][]{{0,0,4,10,8,12},{0,0,12,9,7,16},{0,4,3,10,8,4},{1,8,9,3,9,12},{1,8,4,3,9,7},{1,0,3,7,4,4},{3,7,12,13,13,16},{5,8,9,9,9,12},{5,8,3,9,9,8},{5,9,3,11,11,5},{6,6,0,10,10,1},{7,8,8,9,9,9},{7,7,1,9,9,3},{8,0,3,10,4,4},{9,3,12,13,7,16},{9,8,3,11,9,5},{10,5,3,11,8,5}});
    private static final VoxelShape OUTPUT_WEST = shape(new double[][]{{4,0,6,12,8,16},{12,0,7,16,7,16},{3,4,6,4,8,16},{9,8,13,12,9,15},{4,8,13,7,9,15},{3,0,9,4,4,15},{12,7,3,16,13,13},{9,8,7,12,9,11},{3,8,7,8,9,11},{3,9,5,5,11,11},{0,6,6,1,10,10},{8,8,7,9,9,9},{1,7,7,3,9,9},{3,0,6,4,4,8},{12,3,3,16,7,7},{3,8,5,5,9,7},{3,5,5,5,8,6}});
    private static final VoxelShape OUTPUT_SOUTH = shape(new double[][]{{6,0,4,16,8,12},{7,0,0,16,7,4},{6,4,12,16,8,13},{13,8,4,15,9,7},{13,8,9,15,9,12},{9,0,12,15,4,13},{3,7,0,13,13,4},{7,8,4,11,9,7},{7,8,8,11,9,13},{5,9,11,11,11,13},{6,6,15,10,10,16},{7,8,7,9,9,8},{7,7,13,9,9,15},{6,0,12,8,4,13},{3,3,0,7,7,4},{5,8,11,7,9,13},{5,5,11,6,8,13}});
    private static VoxelShape shape(double[][] boxes){
        VoxelShape result=Shapes.empty();
        for(double[] b:boxes)result=Shapes.or(result,Block.box(b[0],b[1],b[2],b[3],b[4],b[5]));
        return result.optimize();
    }
    public static VoxelShape inlet(Direction facing){
        return switch(facing){
            case SOUTH->INLET_SOUTH;
            case EAST->INLET_EAST;
            case NORTH->INLET_NORTH;
            case WEST->INLET_WEST;
            default->Shapes.block();
        };
    }
    public static VoxelShape output(Direction facing){
        return switch(facing){
            case SOUTH->OUTPUT_SOUTH;
            case EAST->OUTPUT_EAST;
            case NORTH->OUTPUT_NORTH;
            case WEST->OUTPUT_WEST;
            default->Shapes.block();
        };
    }
}
