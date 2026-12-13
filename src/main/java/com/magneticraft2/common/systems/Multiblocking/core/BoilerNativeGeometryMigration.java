package com.magneticraft2.common.systems.Multiblocking.core;

import com.magneticraft2.common.block.stage.steam.BoilerChimneyBlock;
import com.magneticraft2.common.block.stage.steam.BoilerFireboxFrontBlock;
import com.magneticraft2.common.block.stage.steam.BoilerServiceFittingBlock;
import com.magneticraft2.common.block.stage.steel.SteelBoilerVesselBlock;
import com.magneticraft2.common.blockentity.general.Multiblockfiller_tile;
import com.magneticraft2.common.blockentity.stage.steam.BoilerFireboxBlockEntity;
import com.magneticraft2.common.blockentity.stage.steel.SteelBoilerVesselBlockEntity;
import com.magneticraft2.common.magneticraft2;
import com.magneticraft2.common.systems.steam.BoilerAssemblyHost;
import com.magneticraft2.common.systems.steam.BoilerAssemblyRecovery;
import com.magneticraft2.common.systems.steam.BoilerFireboxInstallation;
import com.magneticraft2.common.systems.steam.BoilerFireboxLayout;
import com.magneticraft2.common.systems.steam.BoilerFireboxPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Refreshes only the geometry snapshots of an already formed boiler. Never
 * reforms a structure, loads a chunk, or claims/edits its construction ledger.
 * Work is queued by controller/filler load and retried on chunk-load events.
 * No persisted completion flag: an interrupted cross-chunk save is reconciled
 * against the actual per-cell snapshots on subsequent loads.
 */
@Mod.EventBusSubscriber(modid = magneticraft2.MOD_ID)
public final class BoilerNativeGeometryMigration {
    private static final Logger LOGGER = LogManager.getLogger("Magneticraft2BoilerGeometry");
    private static final Map<ServerLevel, Set<BlockPos>> PENDING = new WeakHashMap<>();
    private static final Set<ServerLevel> READY = Collections.newSetFromMap(new WeakHashMap<>());
    private static final String VESSEL = "steel_boiler_vessel";
    private static final String FIREBOX = "boiler_firebox";
    private static final String VESSEL_PROFILE = "magneticraft2:steel_boiler_vessel";
    private static final String FIREBOX_PROFILE = "magneticraft2:boiler_firebox_v2";

    private BoilerNativeGeometryMigration() { }

    private record Part(BlockPos pos, String model, VoxelShape collision, VoxelShape selection) { }
    private record Rim(BlockPos pos, BlockState state) { }
    private enum Result { DONE, WAIT, INVALID }

    public static void queue(ServerLevel server, BlockPos master) {
        BlockPos immutable = master.immutable();
        server.getServer().execute(() -> {
            PENDING.computeIfAbsent(server, unused -> new HashSet<>()).add(immutable);
            READY.add(server);
        });
    }

    @SubscribeEvent public static void chunkLoaded(ChunkEvent.Load event) {
        // Like boiler recovery, wait until the chunk can actually be accessed.
        if (event.getLevel() instanceof ServerLevel server)
            server.getServer().execute(() -> { if (PENDING.containsKey(server)) READY.add(server); });
    }

    @SubscribeEvent public static void endTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel server)
                || !READY.remove(server)) return;
        Set<BlockPos> pending = PENDING.get(server);
        if (pending == null) return;
        for (BlockPos master : List.copyOf(pending)) {
            Result result = migrate(server, master);
            if (result != Result.WAIT) pending.remove(master);
            if (result == Result.INVALID)
                LOGGER.warn("Boiler geometry migration skipped at {}: incompatible footprint, profile or ownership", master);
        }
        if (pending.isEmpty()) PENDING.remove(server);
    }

    /** Exact canonical paid and required-air cell set. No custom footprint
     * is permitted to reach the native routing code after world mutation. */
    static boolean footprint(Map<BlockPos, BlockState> originals, BlockPos master,
                             String machine, Direction facing) {
        boolean vessel = VESSEL.equals(machine);
        if ((!vessel && !FIREBOX.equals(machine)) || !facing.getAxis().isHorizontal()
                || originals.size() != (vessel ? 60 : 18)) return false;
        for (int y = vessel ? 0 : -1; y <= (vessel ? 3 : 1); y++) {
            for (int z = vessel ? -4 : -1; z <= 0; z++) {
                for (int x = -1; x <= 1; x++) {
                    boolean air = vessel && x == 0 && ((y == 0 && z < 0)
                            || (y == 2 && z > -4 && z < 0));
                    BlockPos offset = BoilerFireboxLayout.offset(new BoilerFireboxPlan.Cell(x,y,z), facing);
                    BlockState original = originals.get(master.offset(offset));
                    if (original == null || original.isAir() != air) return false;
                }
            }
        }
        return true;
    }

    private static boolean profileMatches(String machine, String profile) {
        return (VESSEL.equals(machine) && VESSEL_PROFILE.equals(profile))
                || (FIREBOX.equals(machine) && FIREBOX_PROFILE.equals(profile));
    }

    private static List<Part> plan(Map<BlockPos, BlockState> originals, BlockPos master,
                                   String machine, Direction facing, String profile) {
        if (!footprint(originals, master, machine, facing) || !profileMatches(machine, profile)) return null;
        VoxelShape collision = MultiblockVoxelProfiles.collision(profile, facing);
        VoxelShape selection = MultiblockVoxelProfiles.selection(profile, facing);
        if (collision == null || selection == null) return null;
        List<Part> parts = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> entry : originals.entrySet()) {
            if (entry.getValue().isAir()) continue;
            BlockPos pos = entry.getKey();
            BlockPos offset = pos.subtract(master);
            String key = BoilerNativeModelParts.key(machine, facing.getName(), offset.getX(), offset.getY(), offset.getZ());
            VoxelShape c = MultiblockRenderParts.clip(collision, offset, Shapes.block());
            VoxelShape s = MultiblockRenderParts.clip(selection, offset, Shapes.block());
            // Same limit as the existing snapshot serializer, before any mutation.
            if (c.toAabbs().size() > 512 || s.toAabbs().size() > 512) return null;
            parts.add(new Part(pos, key, c, s));
        }
        return parts;
    }

    /** Formation preflight after the original-block map is populated but
     * before createStructure can replace any construction blocks. */
    public static boolean validFormation(Level level, BlockPos master, Map<BlockPos, BlockState> originals,
                                         String machine, Direction facing, String profile, List<BlockPos> anchors) {
        if (!anchors.isEmpty() || !footprint(originals, master, machine, facing)
                || !profileMatches(machine, profile) || !BoilerFireboxLayout.loaded(level, originals.keySet())) return false;
        for (Map.Entry<BlockPos, BlockState> entry : originals.entrySet()) {
            if (!entry.getKey().equals(master) && !entry.getValue().isAir()
                    && level.getBlockEntity(entry.getKey()) != null) return false;
        }
        return plan(originals, master, machine, facing, profile) != null;
    }

    private static boolean sameShape(VoxelShape oldShape, VoxelShape newShape) {
        return oldShape != null && !Shapes.joinIsNotEmpty(oldShape, newShape, BooleanOp.NOT_SAME);
    }

    /** Validate every ownership and chunk condition before changing a single cell. */
    private static Result migrate(ServerLevel level, BlockPos master) {
        if (!level.hasChunkAt(master)) return Result.DONE; // host will queue when loaded
        BlockEntity entity = level.getBlockEntity(master);
        if (!(entity instanceof BoilerAssemblyHost host) || !host.boilerAssemblyFormed() || entity.isRemoved())
            return Result.DONE;
        BlockState state = level.getBlockState(master);
        String machine, profile;
        Direction facing;
        VoxelShape oldCollision, oldSelection;
        boolean nativeModel;
        BoilerFireboxBlockEntity firebox = null;
        if (entity instanceof SteelBoilerVesselBlockEntity vessel && state.getBlock() instanceof SteelBoilerVesselBlock
                && state.getValue(SteelBoilerVesselBlock.IS_FORMED)) {
            machine = VESSEL;
            profile = vessel.boilerGeometryProfile();
            facing = state.getValue(SteelBoilerVesselBlock.FACING);
            if (facing != vessel.boilerGeometryFacing()) return Result.INVALID;
            nativeModel = state.getValue(SteelBoilerVesselBlock.NATIVE_MODEL);
            oldCollision = vessel.localCollision(); oldSelection = vessel.localSelection();
        } else if (entity instanceof BoilerFireboxBlockEntity front && state.getBlock() instanceof BoilerFireboxFrontBlock
                && state.getValue(BoilerFireboxFrontBlock.IS_FORMED)) {
            machine = FIREBOX;
            profile = front.boilerGeometryProfile();
            facing = state.getValue(BoilerFireboxFrontBlock.FACING);
            if (facing != front.assemblyFacing()) return Result.INVALID;
            nativeModel = state.getValue(BoilerFireboxFrontBlock.NATIVE_MODEL);
            oldCollision = front.localCollision(); oldSelection = front.localSelection();
            firebox = front;
        } else return Result.INVALID;

        Map<BlockPos, BlockState> originals = host.boilerOriginalBlocks();
        if (!master.equals(host.boilerAssemblyPosition()) || !footprint(originals, master, machine, facing)
                || !profileMatches(machine, profile) || originals.get(master).getBlock() != state.getBlock()) return Result.INVALID;
        if (!BoilerFireboxLayout.loaded(level, originals.keySet())) return Result.WAIT;
        if (!MultiblockVoxelProfiles.exists(profile)) return Result.WAIT;
        for (Map.Entry<BlockPos, BlockState> entry : originals.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.equals(master)) continue;
            if (entry.getValue().isAir()) {
                if (!level.getBlockState(pos).isAir()) return Result.INVALID;
            } else if (!(level.getBlockEntity(pos) instanceof Multiblockfiller_tile filler)
                    || !master.equals(filler.getControllerPos()) || filler.isRemoved()
                    || !Objects.equals(filler.getBoilerAssemblyIdentity(), host.boilerAssemblyTracked()
                            ? host.boilerAssemblyId() : null)) return Result.INVALID;
        }

        List<Rim> rims = List.of();
        if (firebox != null) {
            BlockPos vesselPos = firebox.vesselPosition();
            if (vesselPos == null || !BoilerFireboxLayout.front(vesselPos, facing).equals(master)) return Result.INVALID;
            if (!level.hasChunkAt(vesselPos)) return Result.WAIT;
            if (!(level.getBlockEntity(vesselPos) instanceof SteelBoilerVesselBlockEntity vessel)
                    || !vessel.isFormed() || BoilerFireboxInstallation.linkedFirebox(level, vessel) != firebox)
                return Result.INVALID;
            List<BlockPos> stack = new ArrayList<>(BoilerFireboxPlan.STACK_HEIGHT);
            for (int i=0; i<BoilerFireboxPlan.STACK_HEIGHT; i++) stack.add(BoilerFireboxLayout.stack(vesselPos, facing, i));
            if (!BoilerFireboxLayout.loaded(level, stack)) return Result.WAIT;
            rims = planRims(level, host, stack, facing);
            if (rims == null) return Result.INVALID;
        }

        List<Part> parts = plan(originals, master, machine, facing, profile);
        if (parts == null) return Result.INVALID;
        // Nothing above this line writes world state, ownership or NBT.
        for (Part part : parts) {
            if (part.pos.equals(master)) {
                if (!sameShape(oldCollision, part.collision) || !sameShape(oldSelection, part.selection)) {
                    ((MultiblockVoxelHost) entity).setMultiblockVoxelShapes(part.collision, part.selection);
                }
            } else {
                Multiblockfiller_tile filler = (Multiblockfiller_tile) level.getBlockEntity(part.pos);
                if (!part.model.equals(filler.getV2ModelPartName())
                        || !sameShape(filler.getCachedLocalShape(), part.collision)
                        || !sameShape(filler.getCachedLocalSelectionShape(), part.selection)) {
                    filler.setV2ModelPart(master, part.model, part.collision, part.selection);
                }
            }
        }
        // Top-down planned rim states; no ownership re-stamping or neighbor recursion.
        for (Rim rim : rims) {
            if (!rim.state.equals(level.getBlockState(rim.pos)))
                level.setBlock(rim.pos, rim.state, Block.UPDATE_CLIENTS);
        }
        if (!nativeModel) {
            BlockState current = level.getBlockState(master);
            level.setBlock(master, VESSEL.equals(machine)
                    ? current.setValue(SteelBoilerVesselBlock.NATIVE_MODEL, true)
                    : current.setValue(BoilerFireboxFrontBlock.NATIVE_MODEL, true), Block.UPDATE_CLIENTS);
        }
        return Result.DONE;
    }

    private static List<Rim> planRims(ServerLevel level, BoilerAssemblyHost host, List<BlockPos> stack, Direction facing) {
        int height = 0;
        boolean gap = false;
        for (BlockPos pos : stack) {
            BlockState state = level.getBlockState(pos);
            BoilerAssemblyRecovery.Attachment stamp = BoilerAssemblyRecovery.attachment(level, pos);
            if (!(state.getBlock() instanceof BoilerChimneyBlock)) {
                if (stamp != null) return null;
                gap = true;
                continue;
            }
            if (gap || state.getValue(BoilerServiceFittingBlock.FACING) != facing || stamp == null
                    || !host.boilerAssemblyId().equals(stamp.owner()) || !host.boilerAssemblyPosition().equals(stamp.ownerPosition())
                    || !pos.equals(stamp.position()) || stamp.token() == null || stamp.state().getBlock() != state.getBlock()
                    || stamp.state().getValue(BoilerServiceFittingBlock.FACING) != facing) return null;
            height++;
        }
        List<Rim> rims = new ArrayList<>(height);
        for (int i=height-1; i>=0; i--) {
            BlockPos pos = stack.get(i);
            BlockState above = rims.isEmpty() ? level.getBlockState(pos.above()) : rims.get(rims.size()-1).state;
            rims.add(new Rim(pos, BoilerChimneyBlock.forSection(level.getBlockState(pos), i+1, above)));
        }
        return rims;
    }
}
