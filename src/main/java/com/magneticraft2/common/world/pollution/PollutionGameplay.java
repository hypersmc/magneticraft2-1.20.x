package com.magneticraft2.common.world.pollution;

import com.magneticraft2.common.item.stage.bronze.CharcoalRespiratorItem;
import com.magneticraft2.common.utils.Magneticraft2ConfigServer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/** Server-only emissions, approximate surface-air exposure and maintenance hooks. */
@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionGameplay {
    private static final String EXPOSURE = "magneticraft2.PollutionExposure";
    private PollutionGameplay() {}

    public static void emit(Level level, BlockPos pos, int units) {
        emit(level, pos, null, units);
    }

    /** One persistent emission, plus its temporary local concentration. */
    public static void emit(Level level, BlockPos pos, BlockPos outlet, int units) {
        if (units <= 0 || !(level instanceof ServerLevel server)
                || !Magneticraft2ConfigServer.GENERAL.PollutionEmissions.get()) return;
        PollutionData data = PollutionData.get(server);
        data.addPollution(new ChunkPos(pos), units);
        if (outlet != null && server.hasChunkAt(outlet))
            data.refreshPlume(outlet, units, server.getGameTime());
    }

    /**
     * Called AFTER a real fuel tick is consumed. Countdown-based intervals
     * survive chunk unload and do not depend on world tick phase. A final
     * partial second rounds up, so short fuels cannot evade emissions.
     */
    public static void emitBurnTick(Level level, BlockPos pos, int remaining, int units) {
        emitBurnTick(level, pos, null, remaining, units);
    }

    public static void emitBurnTick(Level level, BlockPos pos, BlockPos outlet, int remaining, int units) {
        if (remaining >= 0 && remaining % 20 == 0) emit(level, pos, outlet, units);
    }

    /**
     * Approximate the existing renderer's surface-relative atmosphere using
     * four chunk centers, synchronized MOTION_BLOCKING heightmaps, and the
     * same four-point terrain estimate. No new vertical storage or room/
     * ventilation simulation. Noise is omitted for predictable gameplay.
     */
    public static float sampleAir(ServerLevel level, PollutionData data, double x, double y, double z) {
        // A near-source concentration is part of the accumulated pollution,
        // not an independently emitted second quantity. Take the stronger field.
        return Math.max(sampleRegionalAir(level, data, x, y, z),
                data.samplePlumes(level, x, y, z));
    }

    private static float sampleRegionalAir(ServerLevel level, PollutionData data, double x, double y, double z) {
        double gridX = (x - 8.0) / 16.0;
        double gridZ = (z - 8.0) / 16.0;
        int cx = Mth.floor(gridX), cz = Mth.floor(gridZ);
        float tx = (float) (gridX - cx), tz = (float) (gridZ - cz);
        float pollution = 0f;
        for (int dz = 0; dz < 2; dz++) {
            for (int dx = 0; dx < 2; dx++) {
                float weight = (dx == 0 ? 1f - tx : tx) * (dz == 0 ? 1f - tz : tz);
                if (weight <= 0f || !level.hasChunk(cx + dx, cz + dz)) continue;
                pollution += weight * data.getPollution(new ChunkPos(cx + dx, cz + dz));
            }
        }
        // Clean-air fast path: no terrain height lookups.
        if (pollution <= 0f) return 0f;
        float terrain = 0f, valid = 0f;
        for (int dz = 0; dz < 2; dz++) {
            for (int dx = 0; dx < 2; dx++) {
                float weight = (dx == 0 ? 1f - tx : tx) * (dz == 0 ? 1f - tz : tz);
                if (weight <= 0f || !level.hasChunk(cx + dx, cz + dz)) continue;
                int bx = (cx + dx) * 16, bz = (cz + dz) * 16;
                int h = Math.min(Math.min(surface(level, bx + 3, bz + 3), surface(level, bx + 12, bz + 3)),
                        Math.min(surface(level, bx + 3, bz + 12), surface(level, bx + 12, bz + 12)));
                terrain += weight * h;
                valid += weight;
            }
        }
        if (valid <= 0f) return 0f;
        float h = (float) (y - terrain / valid);
        if (h < -4f || h > 36f) return 0f;
        float strength = smooth(0.05f, 1f, Mth.clamp(pollution / 100f, 0f, 1f));
        float top = 12f + 15f * strength + 3.5f;
        float vertical = smooth(-4f, 1f, h) * (1f - smooth(top * 0.28f, top, h));
        return pollution * vertical;
    }

    private static int surface(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    private static float smooth(float a, float b, float value) {
        float t = Mth.clamp((value - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    public static boolean isAbrasive(Level level, BlockPos pos) {
        return level instanceof ServerLevel server
                && Magneticraft2ConfigServer.GENERAL.PollutionWear.get()
                && sampleAir(server, PollutionData.get(server), pos.getX() + 0.5,
                        pos.getY() + 0.5, pos.getZ() + 0.5) >= 75f;
    }

    private static float exposure(CompoundTag tag) {
        float amount = tag.getFloat(EXPOSURE);
        return Float.isFinite(amount) ? Mth.clamp(amount, 0f, 100f) : 0f;
    }

    private static int stage(float value) {
        return value >= 75f ? 3 : value >= 50f ? 2 : value >= 25f ? 1 : 0;
    }

    /** Called once per second from the existing per-level pollution tick. */
    static void tickPlayer(ServerLevel level, ServerPlayer player, PollutionData data) {
        CompoundTag tag = player.getPersistentData();
        if (!Magneticraft2ConfigServer.GENERAL.PollutionExposure.get()
                || player.isCreative() || player.isSpectator() || !player.isAlive()) {
            tag.remove(EXPOSURE);
            return;
        }
        float old = exposure(tag);
        float air = player.isEyeInFluid(FluidTags.WATER) || player.isEyeInFluid(FluidTags.LAVA)
                ? 0f : sampleAir(level, data, player.getX(), player.getEyeY(), player.getZ());
        if (air > 20f) {
            ItemStack mask = player.getItemBySlot(EquipmentSlot.HEAD);
            if (mask.getItem() instanceof CharcoalRespiratorItem
                    && CharcoalRespiratorItem.consumeFilter(player, mask)) air *= 0.10f;
        }
        float next = Mth.clamp(old + (air > 20f
                ? Math.min(1f, (air - 20f) * 0.0075f) : -0.75f), 0f, 100f);
        if (next == 0f) tag.remove(EXPOSURE);
        else if (next != old) tag.putFloat(EXPOSURE, next);
        int severity = stage(next);
        if (severity != stage(old)) {
            player.displayClientMessage(Component.translatable(
                    "message.magneticraft2.pollution.exposure." + severity), false);
        }
        if (severity >= 1 && air > 20f) player.causeFoodExhaustion(0.06f);
        if (severity >= 2) refresh(player, MobEffects.DIG_SLOWDOWN);
        if (severity >= 3) refresh(player, MobEffects.WEAKNESS);
        // No direct damage and no removal of effects supplied by other mods.
        // Our short effects expire naturally as exposure recovers.
    }

    private static void refresh(ServerPlayer player, MobEffect effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || (current.getAmplifier() == 0 && current.getDuration() <= 40
                && !current.isInfiniteDuration())) {
            player.addEffect(new MobEffectInstance(effect, 60, 0, true, false, true));
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity().level().isClientSide) return;
        CompoundTag tag = event.getEntity().getPersistentData();
        float value = event.isWasDeath() ? 0f : exposure(event.getOriginal().getPersistentData());
        if (value > 0f) tag.putFloat(EXPOSURE, value);
        else tag.remove(EXPOSURE);
    }
}
