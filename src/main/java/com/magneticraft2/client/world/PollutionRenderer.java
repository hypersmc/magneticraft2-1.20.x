package com.magneticraft2.client.world;

import com.magneticraft2.common.utils.Magneticraft2ConfigClient;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/** Blend industrial air into vanilla fog; regional haze is rendered separately. */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PollutionRenderer {
    private static float ambientLight = 0.7f;

    static int graphicsQuality() {
        return Magneticraft2ConfigClient.GENERAL.pollutionGraphics.get();
    }

    static boolean normalAir(Camera camera) {
        if (camera.getFluidInCamera() != FogType.NONE) return false;
        return !(camera.getEntity() instanceof LivingEntity entity)
                || (!entity.hasEffect(MobEffects.BLINDNESS) && !entity.hasEffect(MobEffects.DARKNESS));
    }

    static float severity(float pollution) {
        // Keep trace contamination visually insignificant; saturate the visual
        // response, NOT the saved simulation, at the existing 100 reference.
        float t = Mth.clamp((pollution - 5f) / 95f, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    static float ambientLight() {
        return ambientLight;
    }

    private static float localSeverity(Camera camera) {
        if (graphicsQuality() == 0 || !normalAir(camera)) return 0f;
        Vec3 pos = camera.getPosition();
        return severity(ClientPollutionData.sample(pos.x, pos.z, ClientPollutionData.blend()));
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!normalAir(event.getCamera())) return;
        // Respect lighting, time of day, weather and biome instead of forcing
        // a fixed RGB value. Save the original luminance for the haze material.
        float light = Mth.clamp(event.getRed() * 0.2126f + event.getGreen() * 0.7152f
                + event.getBlue() * 0.0722f, 0f, 1f);
        ambientLight = light;
        float strength = localSeverity(event.getCamera()) * 0.65f;
        if (strength <= 0f) return;
        event.setRed(Mth.lerp(strength, event.getRed(), light * 0.99f));
        event.setGreen(Mth.lerp(strength, event.getGreen(), light * 0.93f));
        event.setBlue(Mth.lerp(strength, event.getBlue(), light * 0.82f));
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float strength = localSeverity(event.getCamera());
        if (strength <= 0f) return;
        float oldFar = event.getFarPlaneDistance();
        float oldNear = event.getNearPlaneDistance();
        if (oldFar <= 16f || oldFar <= oldNear) return; // Do not undo existing strong fog.
        float far = Mth.lerp(strength, oldFar, Math.min(oldFar, 32f));
        float near = Mth.lerp(strength, oldNear, Math.min(oldNear, far * 0.18f));
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(Math.min(near, far - 1f));
        event.setCanceled(true); // Forge applies the event distances, not raw GL state.
    }
}
