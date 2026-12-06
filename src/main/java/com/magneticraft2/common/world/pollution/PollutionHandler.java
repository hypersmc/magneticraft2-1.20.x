package com.magneticraft2.common.world.pollution;

import com.magneticraft2.common.systems.networking.PollutionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

import static com.magneticraft2.common.magneticraft2.MOD_ID;
import static com.magneticraft2.common.systems.mgc2Network.CHANNEL;

/** Slow, server-authoritative diffusion and bounded nearby snapshots. */
@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PollutionHandler {
    private static final int SPREAD_THRESHOLD = 100;
    private static final int UPDATE_TICKS = 20;
    private static final int DECAY_TICKS = 200;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 1, -1};

    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        long time = level.getGameTime();
        if (time % UPDATE_TICKS != 0) return;
        PollutionData data = PollutionData.get(level);
        data.prunePlumes(level);
        spreadAndDecay(level, data, time % DECAY_TICKS == 0);

        // A complete, small replacement grid per player also handles login,
        // teleportation, previously saved pollution, and zero/cleared cells.
        // No global broadcasts or per-cell packets.
        for (ServerPlayer player : level.players()) {
            PollutionGameplay.tickPlayer(level, player, data);
            ChunkPos center = player.chunkPosition();
            int[] values = new int[PollutionPacket.CELL_COUNT];
            int i = 0;
            for (int dz = -PollutionPacket.RADIUS; dz <= PollutionPacket.RADIUS; dz++) {
                for (int dx = -PollutionPacket.RADIUS; dx <= PollutionPacket.RADIUS; dx++) {
                    values[i++] = data.getPollution(new ChunkPos(center.x + dx, center.z + dz));
                }
            }
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new PollutionPacket(level.dimension().location(), center, values,
                            data.plumeSnapshot(level, center, PollutionPacket.RADIUS, PollutionPacket.MAX_PLUMES)));
        }
    }

    private static void spreadAndDecay(ServerLevel level, PollutionData data, boolean decay) {
        if (data.cells().isEmpty()) return;
        Map<ChunkPos, Long> changes = new HashMap<>();
        for (Map.Entry<ChunkPos, Integer> entry : data.cells().entrySet()) {
            ChunkPos pos = entry.getKey();
            int value = entry.getValue();
            if (!level.hasChunk(pos.x, pos.z)) continue; // Never load chunks to simulate pollution.

            if (value > SPREAD_THRESHOLD) {
                for (int i = 0; i < DX.length; i++) {
                    int x = pos.x + DX[i], z = pos.z + DZ[i];
                    if (!level.hasChunk(x, z)) continue;
                    ChunkPos neighbor = new ChunkPos(x, z);
                    int other = data.getPollution(neighbor);
                    // Preserve the original 10% upper transfer bound, but only
                    // diffuse toward cleaner air and debit actual transfers.
                    int amount = Math.min(value / 10, (value - other) / 2);
                    if (amount <= 0) continue;
                    changes.merge(pos, -(long) amount, Long::sum);
                    changes.merge(neighbor, (long) amount, Long::sum);
                }
            }
            if (decay) changes.merge(pos, -1L, Long::sum);
        }
        for (Map.Entry<ChunkPos, Long> change : changes.entrySet()) {
            long next = (long) data.getPollution(change.getKey()) + change.getValue();
            data.setPollution(change.getKey(), (int) Math.max(0, Math.min(Integer.MAX_VALUE, next)));
        }
    }
}
