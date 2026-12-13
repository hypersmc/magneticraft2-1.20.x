package com.magneticraft2.client.render.blocks.stage.steel;

import com.magneticraft2.common.blockentity.stage.steel.SteelProcessBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

/** Only the burning overlay is dynamic; all static oven geometry is cell-baked. */
public final class CokeOvenHeatingRenderer implements BlockEntityRenderer<SteelProcessBlockEntity> {
    private static final ResourceLocation[] FIRE = {
            fire("r05", "south"), fire("r05", "west"), fire("r05", "north"), fire("r05", "east")
    };
    private static final ResourceLocation[] FIRE_R06 = {
            fire("r06", "south"), fire("r06", "west"), fire("r06", "north"), fire("r06", "east")
    };
    private static ResourceLocation fire(String revision, String facing) {
        return new ResourceLocation("magneticraft2", "multiblock/steel_coke_oven_" + revision + "/" + facing + "/fire");
    }
    public CokeOvenHeatingRenderer(BlockEntityRendererProvider.Context context) {}
    @Override
    public void render(SteelProcessBlockEntity oven, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (!oven.isCokeOvenHeatingVisual()) return;
        var mc = Minecraft.getInstance();
        var manager = mc.getModelManager();
        BakedModel model = manager.getModel((oven.usesCokeOvenR06() ? FIRE_R06 : FIRE)[oven.cokeOvenVisualFacing().get2DDataValue()]);
        if (model == manager.getMissingModel()) return;
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                oven.getBlockState(), model, 1F, 1F, 1F, LightTexture.FULL_BRIGHT, overlay);
    }
}
