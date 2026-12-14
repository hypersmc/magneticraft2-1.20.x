package com.magneticraft2.common.block.general;

import com.magneticraft2.common.blockentity.general.BaseBlockEntityMagneticraft2;
import com.magneticraft2.common.blockentity.general.Multiblockfiller_tile;
import com.magneticraft2.common.systems.steam.BoilerAssemblyRecovery;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractionProbe;
import net.minecraft.network.chat.Component;
import com.magneticraft2.common.item.stage.steam.BoilerServiceFittingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import static com.magneticraft2.common.block.general.BaseBlockMagneticraft2.FACING;

/**
 * @author JumpWatch on 01-07-2024
 * @Project mgc2-1.20
* @version 1.0.0
 */
public class Multiblockfiller extends BaseEntityBlock {
    private static final Logger LOGGER = LogManager.getLogger("MGC2MultiblockFiller");

    public Multiblockfiller() {
        super(BlockBehaviour.Properties.of()
                .noOcclusion()
                .strength(3.5F)
                .dynamicShape()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)
                .requiresCorrectToolForDrops());
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        // Let boiler fitting BlockItems handle this click and install their
        // hardware at the appropriate external cell of the formed vessel.
        // Other machines retain their normal filler interactions.
        if (pPlayer.getItemInHand(pHand).getItem() instanceof BoilerServiceFittingItem)
            return InteractionResult.PASS;
        if (pLevel.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!pLevel.isClientSide) {
            BlockEntity blockEntity =
                    pLevel.getBlockEntity(pPos);

            if (blockEntity
                    instanceof Multiblockfiller_tile filler) {
                BlockPos controllerPos =
                        filler.getControllerPos();
                if (MultiblockInteractionProbe.requested(pPlayer,pHand)
                        && !pLevel.hasChunkAt(controllerPos)) {
                    pPlayer.displayClientMessage(Component.literal("V3 probe: controller chunk unloaded"),true);
                    return InteractionResult.CONSUME;
                }
                BlockEntity controllerEntity =
                        pLevel.getBlockEntity(
                                controllerPos
                        );
                Block bl = pLevel.getBlockState(controllerPos).getBlock();
                // Check if the BlockEntity at the controller position is an instance of BaseBlockEntityMagneticraft2
                if (controllerEntity instanceof BaseBlockEntityMagneticraft2 multiblockController) {
                    if ((multiblockController).menuProvider != null) {
                        NetworkHooks.openScreen((ServerPlayer) pPlayer, (multiblockController).menuProvider, controllerPos);
                    }
                }
                if (bl instanceof BaseBlockMagneticraft2 multiblockControllerblock) {
                    BlockState controllerState = pLevel.getBlockState(controllerPos);
                    multiblockControllerblock.interactableNoGui(controllerState, pLevel, controllerPos, pPlayer, pHand, pHit);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return super.use(pState, pLevel, pPos, pPlayer, pHand, pHit);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (BoilerAssemblyRecovery.handles(level, pos)) {
            BoilerAssemblyRecovery.playerBreak(level, pos, player);
            return false;
        }
        if (!level.isClientSide) {
            BlockEntity blockEntity =
                    level.getBlockEntity(pos);

            if (blockEntity
                    instanceof Multiblockfiller_tile filler) {
                BlockPos controllerPos =
                        filler.getControllerPos();
                BlockEntity controllerEntity =
                        level.getBlockEntity(
                                controllerPos
                        );

                // Check if the BlockEntity at the controller position is an instance of BaseBlockEntityMagneticraft2
                if (controllerEntity instanceof BaseBlockEntityMagneticraft2 multiblockController) {
                    multiblockController.onDestroy(level); // Call onDestroy on the controller
                }
                // Iron Flywheel is a Gear V2 BE, not BaseBlockEntityMagneticraft2.
                // Use its existing multiblock teardown when any part is broken.
                if (controllerEntity instanceof
                        com.magneticraft2.common.blockentity.stage.iron.WroughtIronFlywheelBlockEntity flywheel) {
                    flywheel.dismantleWheel();
                }
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (oldState.getBlock() != newState.getBlock())
            BoilerAssemblyRecovery.unexpectedRemoval(level, pos);
        super.onRemove(oldState, level, pos, newState, moving);
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        if (pPlacer instanceof Player){
            pLevel.setBlock(pPos, Blocks.AIR.defaultBlockState(), 2);
        }
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter level, BlockPos pos, CollisionContext pContext) {
        VoxelShape localShape = getLocalSelectionShape(level, pos, pContext);
        return localShape != null ? localShape : super.getShape(pState, level, pos, pContext);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState pState, BlockGetter level, BlockPos pos, CollisionContext pContext) {
        VoxelShape localShape = getLocalMultiblockShape(level, pos, pContext);
        return localShape != null ? localShape : super.getCollisionShape(pState, level, pos, pContext);
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        VoxelShape localShape = getLocalSelectionShape(level, pos, CollisionContext.empty());
        return localShape != null ? localShape : super.getInteractionShape(state, level, pos);
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos,
                                     CollisionContext context) {
        VoxelShape localShape = getLocalMultiblockShape(level, pos, context);
        return localShape != null ? localShape : super.getVisualShape(state, level, pos, context);
    }

    /** The selection outline may include a tap/handle without making it solid. */
    @Nullable
    private VoxelShape getLocalSelectionShape(BlockGetter level, BlockPos pos,
                                              CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof Multiblockfiller_tile filler) {
            VoxelShape selection = filler.getCachedLocalSelectionShape();
            if (selection != null) return selection;
        }
        return getLocalMultiblockShape(level, pos, context);
    }

    @Nullable
    private VoxelShape getLocalMultiblockShape(
            BlockGetter level,
            BlockPos pos,
            CollisionContext context) {
        BlockEntity blockEntity =
                level.getBlockEntity(pos);

        if (!(blockEntity
                instanceof Multiblockfiller_tile filler)) {
            return null;
        }

        VoxelShape cached =
                filler.getCachedLocalShape();

        if (cached != null) {
            return cached;
        }

        BlockPos controllerPos =
                filler.getControllerPos();
        BlockEntity controllerEntity =
                level.getBlockEntity(controllerPos);

        if (!(controllerEntity
                instanceof BaseBlockEntityMagneticraft2)) {
            return null;
        }

        BlockState controllerState =
                level.getBlockState(controllerPos);

        if (!isControllerFormed(controllerState)) {
            return null;
        }

        Block controllerBlock =
                controllerState.getBlock();
        VoxelShape controllerShape =
                controllerBlock.getVisualShape(
                        controllerState,
                        level,
                        controllerPos,
                        context
                );

        double dx =
                controllerPos.getX()
                        - pos.getX();
        double dy =
                controllerPos.getY()
                        - pos.getY();
        double dz =
                controllerPos.getZ()
                        - pos.getZ();

        VoxelShape local =
                Shapes.join(
                        controllerShape.move(
                                dx,
                                dy,
                                dz
                        ),
                        Shapes.block(),
                        BooleanOp.AND
                ).optimize();

        filler.setCachedLocalShape(local);
        return local;
    }

    private boolean isControllerFormed(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty formedProperty
                    && "is_formed".equals(property.getName())) {
                return state.getValue(formedProperty);
            }
        }
        return false;
    }

    @Override
    public BlockState updateShape(BlockState pState, Direction pDirection, BlockState pNeighborState, LevelAccessor pLevel, BlockPos pPos, BlockPos pNeighborPos) {
        return super.updateShape(pState, pDirection, pNeighborState, pLevel, pPos, pNeighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new Multiblockfiller_tile(blockPos, blockState);
    }
    @Override
    public RenderShape getRenderShape(BlockState pState) {
        // Legacy fillers still have no model key, so remain visually empty.
        // V2 fillers provide a baked static model per chunk via ModelData.
        return RenderShape.MODEL;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return 1.0F;
    }
}
