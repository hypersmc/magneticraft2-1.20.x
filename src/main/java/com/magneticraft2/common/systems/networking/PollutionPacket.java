package com.magneticraft2.common.systems.networking;

import com.magneticraft2.client.world.ClientPollutionData;
import com.magneticraft2.common.world.pollution.PollutionPlume;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Dimension-tagged regional grid and bounded transient outlet snapshot. */
public record PollutionPacket(ResourceLocation dimension, ChunkPos center, int[] levels,
                              List<PollutionPlume> plumes) {
    public static final int RADIUS = 8;
    public static final int SIDE = 2 * RADIUS + 1;
    public static final int CELL_COUNT = SIDE * SIDE;
    public static final int MAX_PLUMES = 128;

    public PollutionPacket(ResourceLocation dimension, ChunkPos center, int[] levels) {
        this(dimension, center, levels, List.of());
    }

    public PollutionPacket {
        if (levels.length != CELL_COUNT) throw new IllegalArgumentException("Invalid pollution snapshot size");
        if (plumes.size() > MAX_PLUMES) throw new IllegalArgumentException("Too many pollution plumes");
        plumes = List.copyOf(plumes);
    }

    public static PollutionPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        ChunkPos center = buffer.readChunkPos();
        int[] values = new int[CELL_COUNT];
        for (int i = 0; i < CELL_COUNT; i++) values[i] = Math.max(0, buffer.readVarInt());
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_PLUMES) throw new IllegalArgumentException("Invalid pollution plume count");
        List<PollutionPlume> plumes = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            plumes.add(new PollutionPlume(buffer.readBlockPos(), buffer.readUnsignedByte()));
        return new PollutionPacket(dimension, center, values, plumes);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeChunkPos(center);
        for (int value : levels) buffer.writeVarInt(value);
        buffer.writeVarInt(plumes.size());
        for (PollutionPlume plume : plumes) {
            buffer.writeBlockPos(plume.outlet());
            buffer.writeByte(plume.strength());
        }
    }

    public int levelAt(int x, int z) {
        int dx = x - center.x + RADIUS;
        int dz = z - center.z + RADIUS;
        if (dx < 0 || dz < 0 || dx >= SIDE || dz >= SIDE) return 0;
        return levels[dz * SIDE + dx];
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPollutionData.handlePollutionPacket(this)));
        ctx.get().setPacketHandled(true);
    }
}
