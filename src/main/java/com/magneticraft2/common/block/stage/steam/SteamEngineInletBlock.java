package com.magneticraft2.common.block.stage.steam;

import com.magneticraft2.common.blockentity.general.BaseBlockEntityMagneticraft2;
import com.magneticraft2.common.blockentity.stage.steam.SteamEngineInletBlockEntity;
import com.magneticraft2.common.registry.registers.BlockEntityRegistry;
import com.magneticraft2.common.systems.Multiblocking.core.IndustrialSteamPortShapes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

public final class SteamEngineInletBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING =
            net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public SteamEngineInletBlock() {
        super(BlockBehaviour.Properties.of().strength(5F,8F)
                .requiresCorrectToolForDrops().noOcclusion());
        registerDefaultState(stateDefinition.any()
                .setValue(FACING,Direction.WEST).setValue(FORMED,false).setValue(SteamEngineBlock.INDUSTRIAL,false));
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING,ctx.getHorizontalDirection().getOpposite())
                .setValue(FORMED,false).setValue(SteamEngineBlock.INDUSTRIAL,false);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(FACING,FORMED,SteamEngineBlock.INDUSTRIAL);
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return state.getValue(SteamEngineBlock.INDUSTRIAL)
                ?IndustrialSteamPortShapes.inlet(state.getValue(FACING)):super.getShape(state,level,pos,ctx);
    }
    @Override public VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return state.getValue(SteamEngineBlock.INDUSTRIAL)
                ?IndustrialSteamPortShapes.inlet(state.getValue(FACING)):super.getCollisionShape(state,level,pos,ctx);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos,BlockState state) {
        return new SteamEngineInletBlockEntity(pos,state);
    }
    @Override public boolean onDestroyedByPlayer(BlockState state,Level level,BlockPos pos,
            Player player,boolean harvest,FluidState fluid) {
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof SteamEngineInletBlockEntity inlet) {
            BlockPos controllerPos=inlet.getLinkedControllerPosition();
            if(controllerPos!=null && level.getBlockEntity(controllerPos) instanceof BaseBlockEntityMagneticraft2 controller){
                // Preserve the inlet itself for vanilla break/drop; teardown owns
                // every other paid engine cell.
                controller.onDestroy(level,pos);
            }
        }
        return super.onDestroyedByPlayer(state,level,pos,player,harvest,fluid);
    }
    public static BlockPos externalPipePosition(BlockPos inlet,BlockState state) {
        return inlet.relative(state.getValue(FACING));
    }
}
