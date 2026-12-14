package com.magneticraft2.common.systems.Multiblocking.core;

import com.magneticraft2.common.blockentity.general.BaseBlockEntityMagneticraft2;
import com.magneticraft2.common.blockentity.general.Multiblockfiller_tile;
import com.magneticraft2.common.utils.Magneticraft2ConfigCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Opt-in developer probe. Only the isolated fixture component can be toggled. */
public final class MultiblockInteractionProbe {
    private MultiblockInteractionProbe() {}
    private static final MultiblockInteractions FIXTURE = new MultiblockInteractions(List.of(
            new MultiblockInteractions.Definition("controller_probe", MultiblockInteractions.Action.TOGGLE_COMPONENT,
                    "test_door", List.of(new MultiblockInteractions.Region(BlockPos.ZERO,
                    new MultiblockInteractions.Bounds(0,0,0,16,16,16), Set.of(Direction.values()), Map.of()))),
            new MultiblockInteractions.Definition("chamber_probe", MultiblockInteractions.Action.ITEM_ACCESS,
                    "material_input", List.of(new MultiblockInteractions.Region(new BlockPos(0,1,0),
                    new MultiblockInteractions.Bounds(0,0,0,16,16,16), Set.of(Direction.values()), Map.of("test_door","open"))))
    ));
    public static boolean requested(net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        return Magneticraft2ConfigCommon.GENERAL.DevMode.get() && hand == InteractionHand.MAIN_HAND
                && player.isCreative() && player.getItemInHand(hand).is(Items.PAPER);
    }
    public static boolean inspect(BaseBlockEntityMagneticraft2 owner, Level level,
                                  net.minecraft.world.entity.player.Player player, InteractionHand hand,
                                  BlockHitResult hit, Direction facing, MultiblockInteractions configured,
                                  boolean useFixture, MultiblockComponentState fixtureState, Runnable sync) {
        if (!requested(player,hand) || !(level instanceof ServerLevel server)
                || !(player instanceof ServerPlayer viewer)) return false;
        MultiblockInteractions regions = configured.definitions().isEmpty() && useFixture ? FIXTURE : configured;
        if (regions.definitions().isEmpty()) return false;
        BlockPos master = owner.getBlockPos();
        MultiblockController ledger = owner.getMultiblockController();
        if (owner.isRemoved() || !level.hasChunkAt(master) || level.getBlockEntity(master)!=owner
                || ledger==null || !ledger.getFormed() || !ledger.getBlockMap().containsKey(master)) {
            viewer.displayClientMessage(Component.literal("V3 probe: invalid controller"),true);
            return true;
        }
        BlockPos target = hit.getBlockPos();
        if (!owned(level,master,target,ledger)) {
            viewer.displayClientMessage(Component.literal("V3 probe: invalid cell ownership"),true);
            return true;
        }
        // Only the explicit fixture owns a state in this milestone.
        boolean fixture = regions == FIXTURE;
        long tick = level.getGameTime();
        Function<String,String> states = key -> fixture && key.equals("test_door")
                ? fixtureState.accessState(tick) : null;
        var match = regions.resolve(master,facing,hit,states);
        BlockPos cell = MultiblockInteractions.canonicalCell(target.subtract(master),facing);
        String id = match.definition()==null ? "-" : match.definition().id();
        int invalid=0;
        for (BlockPos canonical : regions.cells()) {
            Vec3 center=MultiblockHitHelper.fromCanonicalWest(new Vec3(canonical.getX()+.5,
                    canonical.getY()+.5,canonical.getZ()+.5),facing);
            BlockPos world=BlockPos.containing(center.add(master.getX(),master.getY(),master.getZ()));
            if (!owned(level,master,world,ledger)) invalid++;
        }
        if (fixture && invalid == 0 && match.outcome() == MultiblockInteractions.Outcome.MATCHED
                && match.definition().action() == MultiblockInteractions.Action.TOGGLE_COMPONENT
                && match.definition().target().equals("test_door")) {
            if (fixtureState.toggle(tick, 10)) sync.run();
        }
        viewer.displayClientMessage(Component.literal("V3 "+match.outcome()+" | "+id+" | "+facing
                +" | cell "+cell.toShortString()+" | invalid cells "+invalid
                +(fixture?" | test door "+states.apply("test_door")+" | progress "+Math.round(fixtureState.fraction(tick,0)*100)+"%":" | component state unavailable")),true);
        for (var definition : regions.definitions()) {
            for (var region : definition.manual()) {
                if (!region.cell().equals(cell)) continue;
                outline(server,viewer,master,facing,region,region.accessible(states));
            }
        }
        return true;
    }
    private static boolean owned(Level level,BlockPos master,BlockPos cell,MultiblockController ledger) {
        if (!level.hasChunkAt(cell) || !ledger.getBlockMap().containsKey(cell)) return false;
        if (cell.equals(master)) return true;
        return level.getBlockEntity(cell) instanceof Multiblockfiller_tile filler
                && !filler.isRemoved() && master.equals(filler.getControllerPos());
    }
    private static void outline(ServerLevel level,ServerPlayer viewer,BlockPos master,Direction facing,
                                MultiblockInteractions.Region region,boolean accessible) {
        var b=region.bounds();
        var c=region.cell();
        double[] x={b.x0(),b.x1()}, y={b.y0(),b.y1()}, z={b.z0(),b.z1()};
        for(int axis=0;axis<3;axis++) for(int a=0;a<2;a++) for(int d=0;d<2;d++) {
            for(int step=0;step<=4;step++) {
                double t=step/4.0;
                double px=axis==0?x[0]+(x[1]-x[0])*t:x[a];
                double py=axis==1?y[0]+(y[1]-y[0])*t:y[axis==0?a:d];
                double pz=axis==2?z[0]+(z[1]-z[0])*t:z[d];
                Vec3 p=MultiblockHitHelper.fromCanonicalWest(new Vec3(c.getX()+px/16,
                        c.getY()+py/16,c.getZ()+pz/16),facing).add(master.getX(),master.getY(),master.getZ());
                level.sendParticles(viewer,accessible?ParticleTypes.HAPPY_VILLAGER:ParticleTypes.SMOKE,
                        false,p.x,p.y,p.z,1,0,0,0,0);
            }
        }
    }
}
