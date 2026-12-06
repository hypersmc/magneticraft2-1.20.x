package com.magneticraft2.common.registry.registers;

import com.magneticraft2.common.magneticraft2;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * @author JumpWatch on 01-07-2023
 * @Project mgc2-1.20
* @version 1.0.0
 */
@Mod.EventBusSubscriber(modid = magneticraft2.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CreativeTabRegistry {
    private static final Logger LOGGER = LogManager.getLogger("MGC2-CreatuveTabRegistry");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, magneticraft2.MOD_ID);

    public static void init(IEventBus eventBus) {
        TABS.register(eventBus);
    }
    //Tabs after this line
    public static final RegistryObject<CreativeModeTab> MGC2Blocks = TABS.register("magneticraft2_blocks", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.Magneticraft2.Blocks"))
                    .icon(() -> new ItemStack(ItemRegistry.item_blueprintmakermultiblock.get()))
                    .displayItems((enabledFeatures, entries) -> {
                        entries.accept(ItemRegistry.item_mbdebugger.get());
                        entries.accept(ItemRegistry.item_pitkiln.get());
                        entries.accept(ItemRegistry.item_projector.get());
                        entries.accept(ItemRegistry.item_testpowermoduleblock.get());
                        entries.accept(ItemRegistry.item_testpollutionblock.get());
                        entries.accept(ItemRegistry.item_blueprintmakermultiblock.get());
                        entries.accept(ItemRegistry.item_primitivestoragecellarmultiblock.get());
                        entries.accept(ItemRegistry.item_primitivefurnacemultiblock_nogui.get());
                        entries.accept(ItemRegistry.item_bellowsmultiblockmodule.get());
                        entries.accept(ItemRegistry.ITEM_IRON_STRUCTURAL_BEAM.get());
                        entries.accept(ItemRegistry.ITEM_IRON_PLATE_PANEL.get());
                        entries.accept(ItemRegistry.ITEM_IRON_MACHINE_FOUNDATION.get());
                        entries.accept(ItemRegistry.ITEM_IRON_FLOOR_GRATING.get());
                        entries.accept(ItemRegistry.ITEM_IRON_CATWALK_RAILING.get());
                        entries.accept(ItemRegistry.ITEM_IRON_SERVICE_HATCH.get());
                    })
                    .build());
    public static final RegistryObject<CreativeModeTab> MGC2Items = TABS.register("magneticraft2_items", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.Magneticraft2.Items"))
                    .icon(() -> new ItemStack(ItemRegistry.item_clay_pot.get()))
                    .displayItems((enabledFeatures, entries) -> {
                        entries.accept(ItemRegistry.item_ceramic_pot.get());
                        entries.accept(ItemRegistry.item_clay_pot.get());
                        entries.accept(ItemRegistry.item_fire_starter.get());
                        entries.accept(ItemRegistry.item_stone_hammer.get());
                        entries.accept(ItemRegistry.item_stone_knife.get());
                        entries.accept(ItemRegistry.item_pebble.get());
                        entries.accept(ItemRegistry.item_blueprintmarker.get());
                        entries.accept(ItemRegistry.item_multiblock_filler.get());
                        entries.accept(ItemRegistry.item_slag.get());
                        entries.accept(ItemRegistry.ITEM_COPPER_PLATE.get());
                        entries.accept(ItemRegistry.ITEM_CRUSHED_CHALCOCITE.get());
                        entries.accept(ItemRegistry.ITEM_PRIMITIVE_GRINDER_BASE.get());
                        entries.accept(ItemRegistry.ITEM_PRIMITIVE_GRINDER_TOP.get());
                        entries.accept(ItemRegistry.ITEM_GEAR_MEDIUM_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_GEAR_LARGE_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_GEAR_LARGE_WITH_HANDLE_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_SHAFT_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_CLUTCH_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_OVERLOAD_DISCONNECT_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_BRAKE_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_CRANK_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_BELLOWS.get());
                        entries.accept(ItemRegistry.ITEM_FLYWHEEL_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_IRON_FLYWHEEL.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_ORE_WASHER.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_SIFTER.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_INPUT_MODULE.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_ITEM_INPUT.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_ITEM_OUTPUT.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_ITEM_PRIMARY_OUTPUT.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_ITEM_BYPRODUCT_OUTPUT.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_FLUID_INPUT.get());
                        entries.accept(ItemRegistry.ITEM_MULTIBLOCK_FLUID_OUTPUT.get());
                        entries.accept(FluidRegistry.DIRTY_WATER_BUCKET.get());
                        entries.accept(FluidRegistry.WOOD_TAR_BUCKET.get());
                        entries.accept(ItemRegistry.ITEM_WATER_PIPE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_AIR_DUCT.get());
                        entries.accept(ItemRegistry.ITEM_STEAM_PIPE.get());
                        entries.accept(ItemRegistry.ITEM_STEAM_ENGINE.get());
                        entries.accept(ItemRegistry.ITEM_STEAM_ENGINE_INLET.get());
                        entries.accept(ItemRegistry.ITEM_STEAM_ENGINE_OUTPUT.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_WATER_PUMP.get());
                        entries.accept(ItemRegistry.ITEM_MECHANICAL_TRANSFER_ARM.get());
                        entries.accept(ItemRegistry.ITEM_COPPER_FLUID_TANK.get());
                        entries.accept(ItemRegistry.ITEM_CRUSHED_CASSITERITE.get());
                        entries.accept(ItemRegistry.ITEM_WASHED_CASSITERITE.get());
                        entries.accept(ItemRegistry.ITEM_WASHED_CHALCOCITE.get());
                        entries.accept(ItemRegistry.ITEM_COPPER_CONCENTRATE.get());
                        entries.accept(ItemRegistry.ITEM_ROASTED_COPPER_CONCENTRATE.get());
                        entries.accept(ItemRegistry.ITEM_SIFTER_MESH.get());
                        entries.accept(ItemRegistry.ITEM_CRUSHED_QUARTZ.get());
                        entries.accept(ItemRegistry.ITEM_WASHED_QUARTZ.get());
                        entries.accept(ItemRegistry.ITEM_TIN_CONCENTRATE.get());
                        entries.accept(ItemRegistry.ITEM_TIN_INGOT.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_CHARGE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_INGOT.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_PATTERN_MAKER.get());
                        entries.accept(ItemRegistry.ITEM_WOODEN_GEAR_PATTERN.get());
                        entries.accept(ItemRegistry.ITEM_WOODEN_BEARING_PATTERN.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MOLD_TABLE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_FOUNDRY.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MECHANICAL_LATHE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_STAMP_MILL.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_FORGE_HAMMER.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_FORGE_DIE.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_FORGE_DIE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_ROLLING_MILL.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_ROLLER_SLEEVES.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_ROLLER_SLEEVES.get());
                        entries.accept(ItemRegistry.ITEM_COPPER_SHEET.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MECHANICAL_PRESS.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_PRESS_DIE.get());
                        entries.accept(ItemRegistry.ITEM_COPPER_PANEL.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_PRECISION_BORING_MACHINE.get());
                        entries.accept(ItemRegistry.ITEM_ABRASIVE_BORING_BIT.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_BUSHING.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MECHANICAL_SAWMILL.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MECHANICAL_ASSEMBLY_STATION.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_SAW_BLADE.get());
                        entries.accept(ItemRegistry.ITEM_SAWN_PATTERN_STOCK.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_FOUNDRY_SAND_MIXER.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_INDUSTRIAL_AIR_BLOWER.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_MIXER_PADDLES.get());
                        entries.accept(ItemRegistry.ITEM_SPENT_MOLDING_SAND.get());
                        entries.accept(ItemRegistry.ITEM_SAND_RECLAMATION_BLEND.get());
                        entries.accept(ItemRegistry.ITEM_RECLAIMED_MOLDING_SAND.get());
                        entries.accept(ItemRegistry.ITEM_ROTARY_ORE_CLASSIFIER.get());
                        entries.accept(ItemRegistry.ITEM_WATER_SETTLING_TANK.get());
                        entries.accept(ItemRegistry.ITEM_CHARCOAL_RETORT.get());
                        entries.accept(ItemRegistry.ITEM_REFRACTORY_KILN.get());
                        entries.accept(ItemRegistry.ITEM_BLOOMERY_FURNACE.get());
                        entries.accept(ItemRegistry.ITEM_CRUSHED_MAGNETITE.get());
                        entries.accept(ItemRegistry.ITEM_WASHED_MAGNETITE.get());
                        entries.accept(ItemRegistry.ITEM_MAGNETITE_CONCENTRATE.get());
                        entries.accept(ItemRegistry.ITEM_IRON_BLOOM.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_INGOT.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_PLATE.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_SHEET.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_BAR.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_ROD.get());
                        entries.accept(ItemRegistry.ITEM_PRECISION_IRON_TOOLHOLDER.get());
                        entries.accept(ItemRegistry.ITEM_IRON_LATHE_CUTTER.get());
                        entries.accept(ItemRegistry.ITEM_IRON_GEAR_BLANK_MEDIUM.get());
                        entries.accept(ItemRegistry.ITEM_PRECISION_IRON_GEAR_MEDIUM.get());
                        entries.accept(ItemRegistry.ITEM_IRON_BEARING_HOUSING.get());
                        entries.accept(ItemRegistry.ITEM_IRON_GEAR_BLANK_LARGE.get());
                        entries.accept(ItemRegistry.ITEM_PRECISION_IRON_GEAR_LARGE.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_GEAR_MEDIUM.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_GEAR_LARGE.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_SHAFT.get());
                        entries.accept(ItemRegistry.ITEM_WROUGHT_IRON_GEARBOX.get());
                        entries.accept(ItemRegistry.ITEM_IRON_SHEAR_BLADE.get());
                        entries.accept(ItemRegistry.ITEM_IRON_RIVET_BLANK.get());
                        entries.accept(ItemRegistry.ITEM_IRON_RIVET.get());
                        entries.accept(ItemRegistry.ITEM_RIVETED_IRON_FRAME.get());
                        entries.accept(ItemRegistry.ITEM_RIVETED_IRON_CASING.get());
                        entries.accept(ItemRegistry.ITEM_IRON_STOCK_SHEAR.get());
                        entries.accept(ItemRegistry.ITEM_IRON_FORGE_HEARTH.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_COKE_OVEN.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_BLAST_FURNACE.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_REFINING_FURNACE.get());
                        entries.accept(ItemRegistry.ITEM_METALLURGICAL_COKE.get());
                        entries.accept(ItemRegistry.ITEM_PIG_IRON.get());
                        entries.accept(ItemRegistry.ITEM_REFINED_STEEL_INGOT.get());
                        entries.accept(ItemRegistry.ITEM_REFINED_STEEL_PLATE.get());
                        entries.accept(ItemRegistry.ITEM_REFINED_STEEL_BAR.get());
                        entries.accept(ItemRegistry.ITEM_REFINED_STEEL_ROD.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_FORGE_DIE.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_ROLLER_SLEEVES.get());
                        entries.accept(ItemRegistry.ITEM_HEAVY_STEEL_PLATE.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_PRESS_DIE.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_SHELL_SECTION.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_END_PLATE.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_REINFORCEMENT_FLANGE.get());
                        entries.accept(ItemRegistry.ITEM_PRESSURE_PIPE_COUPLING.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_BORING_BIT.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_SHELL_PANEL.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_END_JOINT.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_BOILER_VESSEL.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_WATER_INLET.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_STEAM_OUTLET.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_FIREBOX_MOUNT.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_SAFETY_MOUNT.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_FLUE_CHIMNEY.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_FIREBOX_LINING.get());
                        entries.accept(ItemRegistry.ITEM_BOILER_FIREBOX_FRONT.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_SHAFT.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_GEAR_MEDIUM.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_GEAR_LARGE.get());
                        entries.accept(ItemRegistry.ITEM_STEEL_GEARBOX.get());
                        entries.accept(ItemRegistry.ITEM_ORE_ROASTING_KILN.get());
                        entries.accept(ItemRegistry.ITEM_UNFIRED_REFRACTORY_BATCH.get());
                        entries.accept(ItemRegistry.ITEM_FIRED_REFRACTORY_CERAMIC.get());
                        entries.accept(ItemRegistry.ITEM_WOOD_TAR.get());
                        entries.accept(ItemRegistry.ITEM_SETTLED_SEDIMENT.get());
                        entries.accept(ItemRegistry.ITEM_CLASSIFIER_SCREEN.get());
                        entries.accept(ItemRegistry.ITEM_CLASSIFIED_CHALCOCITE.get());
                        entries.accept(ItemRegistry.ITEM_CLASSIFIED_CASSITERITE.get());
                        entries.accept(ItemRegistry.ITEM_CLASSIFIED_QUARTZ.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_STAMP_SHOE.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_CASTING_BASIN.get());
                        entries.accept(ItemRegistry.ITEM_BRONZE_POURING_LADLE.get());
                        entries.accept(ItemRegistry.ITEM_ROUGH_BRONZE_GEAR.get());
                        entries.accept(ItemRegistry.ITEM_LATHE_CUTTER.get());
                        entries.accept(ItemRegistry.ITEM_PRECISION_BRONZE_GEAR.get());
                        entries.accept(ItemRegistry.ITEM_PRECISION_BRONZE_BEARING.get());
                        entries.accept(ItemRegistry.ITEM_ROUGH_BRONZE_BEARING.get());
                        entries.accept(ItemRegistry.ITEM_GEAR_SAND_MOLD.get());
                        entries.accept(ItemRegistry.ITEM_BEARING_SAND_MOLD.get());
                        entries.accept(ItemRegistry.ITEM_PULLEY_SMALL_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_PULLEY_LARGE_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_CONVEYOR_ROLLER.get());
                        entries.accept(ItemRegistry.ITEM_GEARBOX_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_CUSTOM_GEARBOX_WOOD.get());
                        entries.accept(ItemRegistry.ITEM_LEATHER_BELT.get());
                        entries.accept(ItemRegistry.ITEM_CHARCOAL_FILTER.get());
                        entries.accept(ItemRegistry.ITEM_CHARCOAL_RESPIRATOR.get());
                        entries.accept(ItemRegistry.ITEM_ITEM_BELT.get());
                        entries.accept(ItemRegistry.ITEM_WATER_WHEEL_SMALL.get());
                        entries.accept(ItemRegistry.ITEM_WATER_WHEEL_LARGE.get());
                        entries.accept(ItemRegistry.ITEM_PRIMITIVE_ANVIL.get());
//                        entries.accept(ItemRegistry.);
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> MGC2Machines = TABS.register("magneticraft2_machines", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.Magneticraft2.Machines"))
//                    .icon()
                    .displayItems((enabledFeatures, entries) -> {

                    })
                    .build());
    public static final RegistryObject<CreativeModeTab> MGC2Plants = TABS.register("magneticraft2_plants", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.Magneticraft2.Plants"))
                    .icon(() -> new ItemStack(ItemRegistry.rice.get()))
                    .displayItems((enabledFeatures, entries) -> {
                        entries.accept(ItemRegistry.rice_seed.get());
                        entries.accept(ItemRegistry.rice.get());
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> MGC2Ores = TABS.register("magneticraft2_ores", () -> //Never doing this again...
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.Magneticraft2.Ores"))
                    .icon(() -> new ItemStack(ItemRegistry.MAGNETITE_ITEM.get()))
                    .displayItems((enabledFeatures, entries) -> {
                        entries.accept(ItemRegistry.CHROMITE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.CINNABAR_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.GALENA_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.GARNIERITE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.LIMONITE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.MAGNETITE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.MANGANESE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.QUARTZ_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.SILICIUM_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.SULFUR_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.TANTALITE_DEEPSLATE_ITEM.get());
                        entries.accept(ItemRegistry.ANTHRACITE_ITEM.get());
                        entries.accept(ItemRegistry.APATITE_ITEM.get());
                        entries.accept(ItemRegistry.BAUXITE_ITEM.get());
                        entries.accept(ItemRegistry.CASSITERITE_ITEM.get());
                        entries.accept(ItemRegistry.CHALCOCITE_ITEM.get());
                        entries.accept(ItemRegistry.CHROMITE_ITEM.get());
                        entries.accept(ItemRegistry.CINNABAR_ITEM.get());
                        entries.accept(ItemRegistry.COBALTITE_ITEM.get());
                        entries.accept(ItemRegistry.CRYOLITE_ITEM.get());
                        entries.accept(ItemRegistry.GALENA_ITEM.get());
                        entries.accept(ItemRegistry.GARNIERITE_ITEM.get());
                        entries.accept(ItemRegistry.GRAPHITE_ITEM.get());
                        entries.accept(ItemRegistry.HEMATITE_ITEM.get());
                        entries.accept(ItemRegistry.KAOLINITE_ITEM.get());
                        entries.accept(ItemRegistry.KIMBERLITE_ITEM.get());
                        entries.accept(ItemRegistry.LIGNITE_ITEM.get());
                        entries.accept(ItemRegistry.LIMONITE_ITEM.get());
                        entries.accept(ItemRegistry.MAGNETITE_ITEM.get());
                        entries.accept(ItemRegistry.MANGANESE_ITEM.get());
                        entries.accept(ItemRegistry.OSMIRIDIUM_ITEM.get());
                        entries.accept(ItemRegistry.PLATINIUM_ITEM.get());
                        entries.accept(ItemRegistry.QUARTZ_ITEM.get());
                        entries.accept(ItemRegistry.SALTPETER_ITEM.get());
                        entries.accept(ItemRegistry.SILICIUM_ITEM.get());
                        entries.accept(ItemRegistry.SILVER_ITEM.get());
                        entries.accept(ItemRegistry.SPHALERITE_ITEM.get());
                        entries.accept(ItemRegistry.SULFUR_ITEM.get());
                        entries.accept(ItemRegistry.TANTALITE_ITEM.get());
                        entries.accept(ItemRegistry.TITANITE_ITEM.get());
                        entries.accept(ItemRegistry.URANINITE_ITEM.get());
                        entries.accept(ItemRegistry.WOLFRAMITE_ITEM.get());
                    })
                    .build());
}
