package com.magneticraft2.client;

import com.magneticraft2.client.model.MultiBlockModelLoader;
import com.magneticraft2.client.animation.AnimationResourceLoader;
import com.magneticraft2.client.hologram.HologramRecordingResourceLoader;
import com.magneticraft2.client.hologram.AncientProjectorRenderer;
import com.magneticraft2.client.hologram.HologramRenderType;
import net.minecraftforge.client.event.RegisterShadersEvent;
import java.io.IOException;
import com.magneticraft2.client.animation.MachineVisualResourceLoader;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import com.magneticraft2.client.render.blocks.*;
import com.magneticraft2.client.render.blocks.stage.copper.LargeGearBlock_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.LargeGearWithHandleBlock_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.ClutchBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.ConveyorRollerBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.GearboxBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.CustomGearboxBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MediumGearBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.WroughtIronMediumGearRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.WroughtIronLargeGearRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.WroughtIronShaftRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.WroughtIronGearboxRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.PulleyBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.OverloadDisconnectBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalBrakeBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalBellowsBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.FlywheelBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.WroughtIronFlywheelRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalOreWasherBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalWaterPumpBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalTransferArmBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.CopperFluidTankBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalInputModuleBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.MechanicalSifterBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.steam.SteamEngineBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeMoldTableRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeFoundryRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeMechanicalLatheRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeStampMillRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeForgeHammerRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeRollingMillRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeMechanicalPressRenderer;
import com.magneticraft2.client.render.blocks.stage.iron.IronStockShearRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzePrecisionBoringMachineRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeMechanicalSawmillRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeFoundrySandMixerRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeIndustrialAirBlowerRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.RotaryOreClassifierRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.WaterSettlingTankRenderer;
import com.magneticraft2.client.render.blocks.stage.bronze.BronzeCastingBasinRenderer;
import com.magneticraft2.common.item.stage.bronze.BronzePouringLadleItem;
import com.magneticraft2.common.registry.registers.ItemRegistry;
import net.minecraft.client.renderer.item.ItemProperties;
import com.magneticraft2.client.render.blocks.stage.copper.CrankBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.ShaftBlockEntity_woodRenderer;
import com.magneticraft2.client.render.blocks.stage.copper.WaterWheelBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PitKilnBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PrimitiveAnvilBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PrimitiveFurnaceBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PrimitiveFurnaceNoGUIBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PrimitiveGrinderBlockEntityRenderer;
import com.magneticraft2.client.render.blocks.stage.stone.PrimitiveStorageCellarBlockRenderer;
import com.magneticraft2.common.registry.registers.BlockEntityRegistry;
import com.magneticraft2.common.registry.registers.EntitiesRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static com.magneticraft2.common.magneticraft2.MOD_ID;

/**
 *
 * @author JumpWatch on 30-06-2023
 * @Project mgc2-1.20
 * @version 1.0.0
 * Clientsetup is responsible for registering client-specific configurations, renderers,
 * models, and geometry loaders for the mod.
 *
 * This class subscribes to relevant Forge events to handle the following tasks:
 *
 * - Initializing client-specific settings during the client setup phase.
 * - Registering block entity renderers for visual representation of block entities.
 * - Registering layer definitions required for models with custom rendering layers.
 * - Registering additional models from the mod's resource folder.
 * - Registering custom geometry loaders to enhance or extend rendering functionality.
 *
 * The event handlers implemented in this class are automatically invoked during the
 * mod loading process on the client side.
 */
@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Clientsetup {
    private static final Logger LOGGER = LogManager.getLogger("magneticraft2_clientsetup");
    public static void init(FMLClientSetupEvent e){
        // Built-in item predicate: empty and filled ladles use different
        // baked models. The server-synced held ItemStack NBT drives the state.
        e.enqueueWork(() -> ItemProperties.register(
                ItemRegistry.ITEM_BRONZE_POURING_LADLE.get(),
                new ResourceLocation(MOD_ID, "filled"),
                (stack, world, entity, seed) ->
                        BronzePouringLadleItem.hasMetal(stack) ? 1F : 0F));
    }
    @SubscribeEvent
    public static void onRegisterRenderer(EntityRenderersEvent.RegisterRenderers event) {
        LOGGER.info("Renders are being registered!");
        event.registerBlockEntityRenderer(BlockEntityRegistry.PitKilnblockEntity.get(), PitKilnBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.ANCIENT_PROJECTOR_BE.get(), AncientProjectorRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.projectortestBlockEntity.get(), ProjectorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.blueprintmultiblockentity.get(), BlueprintMultiblockRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.primitivefurnacemultiblockentity.get(), PrimitiveFurnaceBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.primitivefurnacemultiblockentity_nogui.get(), PrimitiveFurnaceNoGUIBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.storagecellarblockentity.get(), PrimitiveStorageCellarBlockRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.Primitive_anvilEntity.get(), PrimitiveAnvilBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.primitivegrinderbmultiblockentity.get(), PrimitiveGrinderBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEAR_LARGE_WITH_HANDLE_BE_WOOD.get(), LargeGearWithHandleBlock_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEAR_LARGE_BE_WOOD.get(), LargeGearBlock_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEAR_MEDIUM_BE_WOOD.get(), MediumGearBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEAR_MEDIUM_BE_IRON.get(), WroughtIronMediumGearRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEAR_LARGE_BE_IRON.get(), WroughtIronLargeGearRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.SHAFT_BE_IRON.get(), WroughtIronShaftRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEARBOX_BE_IRON.get(), WroughtIronGearboxRenderer::new);
        // Steel variants share the existing Gear V2 render path; no duplicate mesh.
        var steelIron = new ResourceLocation("magneticraft2", "textures/block/material/dark_work_iron.png");
        var steelBronze = new ResourceLocation("magneticraft2", "textures/block/material/bronze_machined.png");
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEEL_GEAR_MEDIUM_BE.get(), ctx -> {
            var shared = new MediumGearBlockEntity_woodRenderer(ctx);
            return (entity, partial, pose, buffer, light, overlay) ->
                    shared.render(entity, partial, pose, buffer, light, overlay);
        });
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEEL_GEAR_LARGE_BE.get(), ctx -> {
            var shared = new LargeGearBlock_woodRenderer(ctx);
            return (entity, partial, pose, buffer, light, overlay) ->
                    shared.render(entity, partial, pose, buffer, light, overlay);
        });
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEEL_SHAFT_BE.get(), ctx -> {
            var shared = new ShaftBlockEntity_woodRenderer(ctx);
            return (entity, partial, pose, buffer, light, overlay) ->
                    shared.render(entity, partial, pose, buffer, light, overlay);
        });
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEEL_GEARBOX_BE.get(), ctx -> {
            var shared = new GearboxBlockEntity_woodRenderer(ctx, steelIron, steelIron, steelBronze, 0.125D, 0.125D);
            return (entity, partial, pose, buffer, light, overlay) ->
                    shared.render(entity, partial, pose, buffer, light, overlay);
        });
        event.registerBlockEntityRenderer(BlockEntityRegistry.SHAFT_BE_WOOD.get(), ShaftBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.CLUTCH_BE_WOOD.get(), ClutchBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.OVERLOAD_DISCONNECT_BE_WOOD.get(), OverloadDisconnectBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_BRAKE_BE_WOOD.get(), MechanicalBrakeBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.CRANK_BE_WOOD.get(), CrankBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_BELLOWS_BE.get(), MechanicalBellowsBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.FLYWHEEL_BE_WOOD.get(), FlywheelBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.IRON_FLYWHEEL_BE.get(), WroughtIronFlywheelRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_ORE_WASHER_BE.get(), MechanicalOreWasherBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_WATER_PUMP_BE.get(), MechanicalWaterPumpBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_TRANSFER_ARM_BE.get(), MechanicalTransferArmBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.COPPER_FLUID_TANK_BE.get(), CopperFluidTankBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_INPUT_MODULE_BE.get(), MechanicalInputModuleBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.MECHANICAL_SIFTER_BE.get(), MechanicalSifterBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEAM_ENGINE_BE.get(), SteamEngineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.STEEL_PROCESS_BE.get(),
                com.magneticraft2.client.render.blocks.stage.steel.CokeOvenHeatingRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_MOLD_TABLE_BE.get(), BronzeMoldTableRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_FOUNDRY_BE.get(), BronzeFoundryRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_MECHANICAL_LATHE_BE.get(), BronzeMechanicalLatheRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_STAMP_MILL_BE.get(), BronzeStampMillRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_FORGE_HAMMER_BE.get(), BronzeForgeHammerRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_ROLLING_MILL_BE.get(), BronzeRollingMillRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_MECHANICAL_PRESS_BE.get(), BronzeMechanicalPressRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.IRON_STOCK_SHEAR_BE.get(), IronStockShearRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_PRECISION_BORING_MACHINE_BE.get(), BronzePrecisionBoringMachineRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_MECHANICAL_SAWMILL_BE.get(), BronzeMechanicalSawmillRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_FOUNDRY_SAND_MIXER_BE.get(), BronzeFoundrySandMixerRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_INDUSTRIAL_AIR_BLOWER_BE.get(), BronzeIndustrialAirBlowerRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.ROTARY_ORE_CLASSIFIER_BE.get(), RotaryOreClassifierRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.WATER_SETTLING_TANK_BE.get(), WaterSettlingTankRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.BRONZE_CASTING_BASIN_BE.get(), BronzeCastingBasinRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.PULLEY_BE_WOOD.get(), PulleyBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.CONVEYOR_ROLLER_BE.get(), ConveyorRollerBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEARBOX_BE_WOOD.get(), GearboxBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.CUSTOM_GEARBOX_BE_WOOD.get(), CustomGearboxBlockEntity_woodRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.WATER_WHEEL_BE.get(), WaterWheelBlockEntityRenderer::new);
        event.registerEntityRenderer(EntitiesRegistry.BELT_COLLISION.get(), NoopRenderer::new);
    }
    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LOGGER.info("Models are being registered!");

    }
    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        LOGGER.info("Models are being registered!");

        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        // Register every model referenced by a validated animation JSON from
        // the CURRENT resource-pack stack before Forge bakes the models.
        // This allows packs to select new model ids, not just retexture the
        // models hardcoded by Java. Never use the previous reload's definitions.
        AnimationResourceLoader.registerModels(event, resourceManager);
        // Hologram BERs request these same real Copper Age block models by
        // their standalone model IDs. Normal blockstate baking alone does not
        // guarantee the bare ModelManager key exists for a scene renderer.
        // Keep the data-driven scan above for packs adding their own scenes;
        // these explicit registrations protect the shipped example archives
        // on first load and after F3+T.
        for (String model : new String[]{
                "block/gear_large_wood",
                "block/mechanical_input_module",
                "block/mechanical_brake_wood_frame_y",
                "block/flywheel_wood_frame_y",
                "block/overload_disconnect_wood_open_y",
                "block/overload_disconnect_wood_closed_y",
                "hologram/gear_medium_damaged",
                "hologram/empty_projection"
        }) {
            event.register(new ResourceLocation(MOD_ID, model));
        }
        String folderPath = "models/multiblock";

        // Get all resources in the multiblock folder
        // BER-only block models are requested directly from ModelManager by
        // ResourceLocation. Register them as top-level models so the baked model
        // lookup cannot fall back to an empty/missing entry.

        // V3 Retort formed-state models are owned by the real port BEs.
        // Register all facings so ModelManager never falls back to a missing cube.
        for (String direction : new String[]{"south", "west", "north", "east"}) {
            for (String role : new String[]{"input", "primary", "byproduct"}) {
                event.register(new ResourceLocation(MOD_ID,
                        "multiblock/charcoal_retort_" + direction + "/port_" + role));
            }
        }
        event.register(new ResourceLocation(MOD_ID, "block/shaft_wood"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_input_module_housing"));
        // Both are looked up directly by the Mechanical Input BER when
        // linked to an Iron machine controller; register even on first bake.
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_input_module_housing_iron"));
        event.register(new ResourceLocation(MOD_ID, "block/wrought_iron_shaft"));
        event.register(new ResourceLocation(MOD_ID, "block/pulley_small_wood"));
        event.register(new ResourceLocation(MOD_ID, "block/pulley_large_wood"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_water_pump_drive"));
        event.register(new ResourceLocation(MOD_ID, "block/gear_medium_wood"));
        // Tank-only port wall inserts are BER-rendered inside the REAL
        // fluid module cells. Explicit registration prevents a missing-model
        // cube after resource reload; shared module blockstates are unchanged.
        event.register(new ResourceLocation(MOD_ID,
                "multiblock/water_settling_tank_input_port_insert"));
        event.register(new ResourceLocation(MOD_ID,
                "multiblock/water_settling_tank_output_port_insert"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_carriage"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_cross_slide"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_input_frame"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_input_rotor"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_input_output_rotor"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_arbor"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_spindle"));
        // Register all six cutout models explicitly: relying solely on
        // the dynamic models folder scan can show missing-model cubes.
        for (String section : new String[]{"rear", "middle", "front"}) {
            event.register(new ResourceLocation(MOD_ID,
                    "multiblock/rotary_ore_classifier_drum_" + section));
            event.register(new ResourceLocation(MOD_ID,
                    "multiblock/rotary_ore_classifier_drum_" + section + "_worn"));
        }
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_hammer"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_forge_hammer_ram"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_rolling_mill_roller"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_press_ram"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/iron_stock_shear_blade"));
        IronStockShearRenderer.registerModels(event);
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_precision_boring_machine_coupling"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_precision_boring_machine_spindle"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_sawmill_blade"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_sawmill_coupling"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_foundry_sand_mixer_paddles"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_foundry_sand_mixer_coupling"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_industrial_air_blower_rotor"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_industrial_air_blower_coupling"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_strike_plate"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_hammer_worn"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_input_frame"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_input_frame_detail"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_cam"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_shaft"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_shaft_start"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_input_shaft"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_bevel_x"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_input_spindle"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_input_coupler"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_lower_spindle"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_gearbox_frame"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_cross_bearing"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_side_lower_mount"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_belt_upper"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_shaft_tip"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_bevel"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_pulley"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_belt_straight"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_stamp_mill_drive_belt_wrap"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_drive_coupling"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/bronze_mechanical_lathe_chuck"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/mechanical_sifter_crank_arm"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/mechanical_sifter_connecting_rod"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/mechanical_sifter_follower"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/mechanical_sifter_guide_rails"));
        event.register(new ResourceLocation(MOD_ID, "multiblock/mechanical_sifter_slide_shoes"));
        // Render-only damage variants must be baked before block entity rendering.
        // Do not rely solely on the folder scan: otherwise client reloads can
        // display the black/magenta missing-model cube.
        for (int stage = 1; stage <= 5; stage++) {
            event.register(new ResourceLocation(
                    MOD_ID, "multiblock/mechanical_sifter_upper_tray_wear_" + stage));
        }
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_drive_gear"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_drive_shaft"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_turret"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_lower_arm"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_forearm"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_claw_body"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_claw_left"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_claw_right"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_button_orange"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_button_blue"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_filter_allow"));
        event.register(new ResourceLocation(MOD_ID, "block/mechanical_transfer_arm_filter_deny"));

        for (ResourceLocation resourceLocation : resourceManager.listResources(folderPath, path -> path.toString().endsWith(".json")).keySet()) {
            // Remove the "models/" prefix and ".json" suffix for registering the model
            String modelPath = resourceLocation.getPath().substring("models/".length(), resourceLocation.getPath().length() - ".json".length());
            ResourceLocation modelResourceLocation = new ResourceLocation(resourceLocation.getNamespace(), modelPath);

            // Register the model
            event.register(modelResourceLocation);
            LOGGER.info("Registered model: " + modelResourceLocation);
        }
    }

    @SubscribeEvent
    public static void onRegisterHologramShaders(RegisterShadersEvent event) throws IOException {
        // Only the ancient hologram renderer opts into this shader.
        // Real machines continue using their original vanilla render states.
        HologramRenderType.registerShaders(event);
    }

    @SubscribeEvent
    public static void onRegisterAnimationReloaders(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new AnimationResourceLoader());
        // Load machine -> scene input bindings from the same active client
        // resource-pack stack, independently of the animation definition.
        event.registerReloadListener(new MachineVisualResourceLoader());
        event.registerReloadListener(new HologramRecordingResourceLoader());
    }

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        LOGGER.info("Registering custom geometry loaders!");
        event.register("multiblock", new MultiBlockModelLoader());
        event.register("mesh", new com.magneticraft2.client.model.JsonMeshLoader());
    }
}
