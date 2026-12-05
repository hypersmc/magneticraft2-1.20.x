package com.magneticraft2.client.world;

import com.magneticraft2.common.systems.networking.PollutionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/** Client-thread-only replacement snapshots; never a persistent world simulation. */
@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientPollutionData {
    private static final long FADE_NANOS = 800_000_000L;
    private static ClientLevel owner;
    private static PollutionPacket previous;
    private static PollutionPacket current;
    private static long receivedAt;

    public static void handlePollutionPacket(PollutionPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (owner != level) clear();
        owner = level;
        previous = current;
        current = packet;
        receivedAt = System.nanoTime();
    }

    public static int getPollutionLevel(ChunkPos pos) {
        return isCurrentWorld() ? current.levelAt(pos.x, pos.z) : 0;
    }

    public static int getPollutionLevel(BlockPos pos) {
        return getPollutionLevel(new ChunkPos(pos));
    }

    public static boolean isCurrentWorld() {
        return current != null && owner == Minecraft.getInstance().level;
    }

    public static float blend() {
        return Math.max(0f, Math.min(1f, (float) (System.nanoTime() - receivedAt) / FADE_NANOS));
    }

    // Interpolate around chunk CENTERS, not their corners. This also handles
    // negative coordinates and avoids hard 16-block borders.
    public static float sample(double x, double z, float blend) {
        if (!isCurrentWorld()) return 0f;
        float next = sampleGrid(current, x, z);
        if (blend >= 1f) return next;
        return sampleGrid(previous, x, z) * (1f - blend) + next * blend;
    }

    private static float sampleGrid(PollutionPacket grid, double x, double z) {
        if (grid == null) return 0f;
        double gx = (x - 8.0) / 16.0;
        double gz = (z - 8.0) / 16.0;
        int cx = (int) Math.floor(gx);
        int cz = (int) Math.floor(gz);
        float tx = (float) (gx - cx);
        float tz = (float) (gz - cz);
        float a = lerp(tx, grid.levelAt(cx, cz), grid.levelAt(cx + 1, cz));
        float b = lerp(tx, grid.levelAt(cx, cz + 1), grid.levelAt(cx + 1, cz + 1));
        return lerp(tz, a, b);
    }

    private static float lerp(float t, float a, float b) {
        return a + t * (b - a);
    }

    public static void clear() {
        owner = null;
        previous = null;
        current = null;
        receivedAt = 0L;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == owner) clear();
    }
}
