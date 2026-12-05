package com.magneticraft2.common.systems.networking;

import com.magneticraft2.client.world.ClientPollutionData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Fixed-size, dimension-tagged local pollution snapshot. Values are VarInts. */
public record PollutionPacket(ResourceLocation dimension, ChunkPos center, int[] levels) {
    public static final int RADIUS = 8;
    public static final int SIDE = 2 * RADIUS + 1;
    public static final int CELL_COUNT = SIDE * SIDE;

    public PollutionPacket {
        if (levels.length != CELL_COUNT) throw new IllegalArgumentException("Invalid pollution snapshot size");
    }

    public static PollutionPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        ChunkPos center = buffer.readChunkPos();
        int[] values = new int[CELL_COUNT];
        for (int i = 0; i < CELL_COUNT; i++) values[i] = Math.max(0, buffer.readVarInt());
        return new PollutionPacket(dimension, center, values);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeChunkPos(center);
        for (int value : levels) buffer.writeVarInt(value);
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
