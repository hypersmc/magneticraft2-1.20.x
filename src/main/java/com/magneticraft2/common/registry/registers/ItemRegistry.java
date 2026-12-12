package com.magneticraft2.common.registry.registers;

import com.magneticraft2.common.blockitems.beltblockitem;
import com.magneticraft2.common.item.creativeitems.MBdebugger;
import com.magneticraft2.common.item.creativeitems.multiblock_filler_item;
import com.magneticraft2.common.item.creativeitems.pitkiln_item;
import com.magneticraft2.common.item.general.Blueprintmarker;
import com.magneticraft2.common.item.general.pebble;
import com.magneticraft2.common.item.stage.copper.ItemBeltItem;
import com.magneticraft2.common.item.stage.copper.CopperFluidPipeItem;
import com.magneticraft2.common.item.stage.copper.LeatherBeltItem;
import com.magneticraft2.common.item.stage.bronze.BronzePouringLadleItem;
import com.magneticraft2.common.item.stage.bronze.IronBloomItem;
import com.magneticraft2.common.item.stage.bronze.CharcoalRespiratorItem;
import com.magneticraft2.common.item.stage.iron.WroughtIronIngotItem;
import com.magneticraft2.common.item.stage.iron.WroughtIronBarItem;
import com.magneticraft2.common.item.stage.steel.SteelStockItem;
import com.magneticraft2.common.item.stage.steam.BoilerServiceFittingItem;
import com.magneticraft2.common.item.stage.stone.pots.ceramicPot;
import com.magneticraft2.common.item.stage.stone.pots.clayPot;
import com.magneticraft2.common.item.stage.stone.slagitem;
import com.magneticraft2.common.item.stage.stone.tools.FireStarter;
import com.magneticraft2.common.item.stage.stone.tools.StoneHammer;
import com.magneticraft2.common.item.stage.stone.tools.StoneKnife;
import com.magneticraft2.common.magneticraft2;
import com.magneticraft2.common.registry.ModFoods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static com.magneticraft2.common.magneticraft2.MOD_ID;
import static com.magneticraft2.common.registry.registers.BlockRegistry.*;

/**
 * @author JumpWatch on 30-06-2023
 * @Project mgc2-1.20
* @version 1.0.0
 */
@Mod.EventBusSubscriber(modid = magneticraft2.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ItemRegistry {
    private static final Logger LOGGER = LogManager.getLogger("MGC2-ItemRegistry");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static void init(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
    public static final Item.Properties ITEM_PROPERTIES = new Item.Properties();
    public static final Item.Properties ORE_PROPERTIES = new Item.Properties();
    public static <B extends Block> RegistryObject<Item> fromBlock(RegistryObject<B> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), ITEM_PROPERTIES));
    }
    public static <B extends Block> RegistryObject<Item> fromBlockOre(RegistryObject<B> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), ORE_PROPERTIES));
    }
    //Items after this line
    //Should sort this for each stage

    public static final RegistryObject<Blueprintmarker> item_blueprintmarker = ITEMS.register("blueprint", Blueprintmarker::new);
    public static final RegistryObject<BlockItem> item_beltblock = ITEMS.register("beltblock", () -> new beltblockitem(beltblock.get(), new Item.Properties()));
    public static final RegistryObject<multiblock_filler_item> item_multiblock_filler = ITEMS.register("multiblock_filler_item", () -> new multiblock_filler_item(multiblockfiller.get(), new Item.Properties()));
    public static final RegistryObject<pitkiln_item> item_pitkiln = ITEMS.register("pitkilnblock", () -> new pitkiln_item(PitKilnblock.get(), new Item.Properties().stacksTo(1)));
    public static final RegistryObject<MBdebugger> item_mbdebugger = ITEMS.register("mbdebugger", MBdebugger::new);
    //Blocks to items
//    public static final RegistryObject<Item> item_pitkiln = fromBlock(PitKilnblock); no reason to have a pitkiln block as its never a block that should be set.
    public static final RegistryObject<Item> ITEM_ANCIENT_PROJECTOR = ITEMS.register("ancient_projector", () -> new com.magneticraft2.common.hologram.AncientProjectorItem(BlockRegistry.ANCIENT_PROJECTOR.get()));
    public static final RegistryObject<Item> item_projector = fromBlock(protectortest);
    public static final RegistryObject<Item> item_testpowermoduleblock = fromBlock(testpowermoduleblock);
    public static final RegistryObject<Item> item_testpollutionblock = fromBlock(testpollutionblock);
    public static final RegistryObject<Item> item_blueprintmakermultiblock = fromBlock(blueprintmultiblock);
    public static final RegistryObject<Item> item_primitivefurnacemultiblock = fromBlock(primitivefurnacemultiblock);
    public static final RegistryObject<Item> item_primitivestoragecellarmultiblock = fromBlock(primitivestoragecellarmultiblock);
    public static final RegistryObject<Item> item_primitivefurnacemultiblock_nogui = fromBlock(primitivefurnace_multiblock_nogui);
    public static final RegistryObject<Item> item_bellowsmultiblockmodule = fromBlock(bellowsmultiblockmodule);



    //Stone
    public static final RegistryObject<Item> rice_seed = ITEMS.register("rice_seed", () -> new ItemNameBlockItem(rice_plant.get(), new Item.Properties()));
    public static final RegistryObject<Item> rice = ITEMS.register("rice", () -> new Item(new Item.Properties().food(ModFoods.rice)));
    public static final RegistryObject<clayPot> item_clay_pot = ITEMS.register("clay_pot", clayPot::new);
    public static final RegistryObject<ceramicPot> item_ceramic_pot = ITEMS.register("ceramic_pot", ceramicPot::new);
    public static final RegistryObject<FireStarter> item_fire_starter = ITEMS.register("firestarter", FireStarter::new);
    public static final RegistryObject<StoneHammer> item_stone_hammer = ITEMS.register("primitive_hammer", StoneHammer::new);
    public static final RegistryObject<slagitem> item_slag = ITEMS.register("slagitem", slagitem::new);
    public static final RegistryObject<StoneKnife> item_stone_knife = ITEMS.register("stoneknife", () -> new StoneKnife(Tiers.WOOD, 0,0, ITEM_PROPERTIES));
    public static final RegistryObject<pebble> item_pebble = ITEMS.register("pebble", pebble::new);
    public static final RegistryObject<Item> ITEM_PRIMITIVE_ANVIL = fromBlock(Primitive_anvillBlock);
    //Copper
    public static final RegistryObject<Item> ITEM_COPPER_PLATE = ITEMS.register("copper_plate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CRUSHED_CHALCOCITE = ITEMS.register("crushed_chalcocite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CRUSHED_CASSITERITE = ITEMS.register("crushed_cassiterite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_WASHED_CASSITERITE = ITEMS.register("washed_cassiterite", () -> new Item(new Item.Properties()));
    // Copper-age expansion: processed material forms (quality grades follow later).
    public static final RegistryObject<Item> ITEM_WASHED_CHALCOCITE = ITEMS.register("washed_chalcocite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_COPPER_CONCENTRATE = ITEMS.register("copper_concentrate", () -> new Item(new Item.Properties()));
    // K2 selective ore-roasting output; separate from the existing Copper-age route.
    public static final RegistryObject<Item> ITEM_ROASTED_COPPER_CONCENTRATE =
            ITEMS.register("roasted_copper_concentrate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_SIFTER_MESH = ITEMS.register("sifter_mesh", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_CRUSHED_QUARTZ = ITEMS.register("crushed_quartz", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_WASHED_QUARTZ = ITEMS.register("washed_quartz", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_TIN_CONCENTRATE = ITEMS.register("tin_concentrate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_TIN_INGOT = ITEMS.register("tin_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_CHARGE = ITEMS.register("bronze_charge", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_INGOT = ITEMS.register("bronze_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CHARCOAL_FILTER = ITEMS.register("charcoal_filter",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<CharcoalRespiratorItem> ITEM_CHARCOAL_RESPIRATOR =
            ITEMS.register("charcoal_respirator", CharcoalRespiratorItem::new);
    public static final RegistryObject<Item> ITEM_WOODEN_GEAR_PATTERN =
            ITEMS.register("wooden_gear_pattern", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_WOODEN_BEARING_PATTERN =
            ITEMS.register("wooden_bearing_pattern", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BRONZE_PATTERN_MAKER = fromBlock(BRONZE_PATTERN_MAKER);
    public static final RegistryObject<Item> ITEM_BRONZE_MOLD_TABLE = fromBlock(BRONZE_MOLD_TABLE);
    public static final RegistryObject<Item> ITEM_BRONZE_MECHANICAL_LATHE = fromBlock(BRONZE_MECHANICAL_LATHE);
    public static final RegistryObject<Item> ITEM_BRONZE_STAMP_MILL = fromBlock(BRONZE_STAMP_MILL);
    public static final RegistryObject<Item> ITEM_BRONZE_FORGE_HAMMER = fromBlock(BRONZE_FORGE_HAMMER);
    public static final RegistryObject<Item> ITEM_BRONZE_FORGE_DIE =
            ITEMS.register("bronze_forge_die", () -> new Item(new Item.Properties().stacksTo(16)));
    // Iron I: a forged replacement for the existing Bronze Forge Hammer die.
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_FORGE_DIE =
            ITEMS.register("wrought_iron_forge_die", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BRONZE_ROLLING_MILL = fromBlock(BRONZE_ROLLING_MILL);
    public static final RegistryObject<Item> ITEM_BRONZE_ROLLER_SLEEVES =
            ITEMS.register("bronze_roller_sleeves", () -> new Item(new Item.Properties().stacksTo(16)));
    // An optional longer-lived maintenance part for the existing Bronze Rolling Mill.
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_ROLLER_SLEEVES =
            ITEMS.register("wrought_iron_roller_sleeves", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_COPPER_SHEET =
            ITEMS.register("copper_sheet", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_MECHANICAL_PRESS = fromBlock(BRONZE_MECHANICAL_PRESS);
    public static final RegistryObject<Item> ITEM_BRONZE_PRESS_DIE =
            ITEMS.register("bronze_press_die", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_COPPER_PANEL =
            ITEMS.register("copper_panel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_PRECISION_BORING_MACHINE = fromBlock(BRONZE_PRECISION_BORING_MACHINE);
    public static final RegistryObject<Item> ITEM_ABRASIVE_BORING_BIT =
            ITEMS.register("abrasive_boring_bit", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BRONZE_MECHANICAL_SAWMILL = fromBlock(BRONZE_MECHANICAL_SAWMILL);
    public static final RegistryObject<Item> ITEM_BRONZE_MECHANICAL_ASSEMBLY_STATION = fromBlock(BRONZE_MECHANICAL_ASSEMBLY_STATION);
    public static final RegistryObject<Item> ITEM_BRONZE_SAW_BLADE =
            ITEMS.register("bronze_saw_blade", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BRONZE_FOUNDRY_SAND_MIXER = fromBlock(BRONZE_FOUNDRY_SAND_MIXER);
    public static final RegistryObject<Item> ITEM_BRONZE_INDUSTRIAL_AIR_BLOWER = fromBlock(BRONZE_INDUSTRIAL_AIR_BLOWER);
    public static final RegistryObject<Item> ITEM_BRONZE_MIXER_PADDLES =
            ITEMS.register("bronze_mixer_paddles", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_SPENT_MOLDING_SAND =
            ITEMS.register("spent_molding_sand", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_SAND_RECLAMATION_BLEND =
            ITEMS.register("sand_reclamation_blend", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_RECLAIMED_MOLDING_SAND =
            ITEMS.register("reclaimed_molding_sand", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_SAWN_PATTERN_STOCK =
            ITEMS.register("sawn_pattern_stock", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_BUSHING =
            ITEMS.register("bronze_bushing", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_ROTARY_ORE_CLASSIFIER = fromBlock(ROTARY_ORE_CLASSIFIER);
    public static final RegistryObject<Item> ITEM_WATER_SETTLING_TANK = fromBlock(WATER_SETTLING_TANK);
    public static final RegistryObject<Item> ITEM_CHARCOAL_RETORT = fromBlock(CHARCOAL_RETORT);
    public static final RegistryObject<Item> ITEM_WOOD_TAR =
            ITEMS.register("wood_tar", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_SETTLED_SEDIMENT =
            ITEMS.register("settled_sediment", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CLASSIFIER_SCREEN =
            ITEMS.register("bronze_classifier_screen", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_CLASSIFIED_CHALCOCITE =
            ITEMS.register("classified_chalcocite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CLASSIFIED_CASSITERITE =
            ITEMS.register("classified_cassiterite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_CLASSIFIED_QUARTZ =
            ITEMS.register("classified_quartz", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_STAMP_SHOE =
            ITEMS.register("bronze_stamp_shoe", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BRONZE_FOUNDRY = fromBlock(BRONZE_FOUNDRY);
    public static final RegistryObject<Item> ITEM_BLOOMERY_FURNACE = fromBlock(BLOOMERY_FURNACE);
    public static final RegistryObject<Item> ITEM_CRUSHED_MAGNETITE = ITEMS.register("crushed_magnetite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_WASHED_MAGNETITE = ITEMS.register("washed_magnetite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_MAGNETITE_CONCENTRATE = ITEMS.register("magnetite_concentrate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<IronBloomItem> ITEM_IRON_BLOOM =
            ITEMS.register("iron_bloom", IronBloomItem::new);
    public static final RegistryObject<WroughtIronIngotItem> ITEM_WROUGHT_IRON_INGOT =
            ITEMS.register("wrought_iron_ingot", WroughtIronIngotItem::new);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_PLATE =
            ITEMS.register("wrought_iron_plate", () -> new Item(new Item.Properties()));
    // Cold-finished wrought sheet, two half-ingot sheets per forged plate.
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_SHEET =
            ITEMS.register("wrought_iron_sheet", () -> new Item(new Item.Properties()));
    public static final RegistryObject<WroughtIronBarItem> ITEM_WROUGHT_IRON_BAR =
            ITEMS.register("wrought_iron_bar", WroughtIronBarItem::new);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_ROD =
            ITEMS.register("wrought_iron_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_IRON_GEAR_BLANK_MEDIUM =
            ITEMS.register("iron_gear_blank_medium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_PRECISION_IRON_GEAR_MEDIUM =
            ITEMS.register("precision_iron_gear_medium", () -> new Item(new Item.Properties()));
    // Bored from an existing forged Iron Gear Blank on the Bronze Precision Boring Machine.
    // Carries the forged metal provenance; bronze liner is fitted only at machine assembly.
    public static final RegistryObject<Item> ITEM_IRON_BEARING_HOUSING =
            ITEMS.register("iron_bearing_housing", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_IRON_GEAR_BLANK_LARGE =
            ITEMS.register("iron_gear_blank_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_PRECISION_IRON_GEAR_LARGE =
            ITEMS.register("precision_iron_gear_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_IRON_SHEAR_BLADE =
            ITEMS.register("iron_shear_blade", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_RIVETED_IRON_FRAME = fromBlock(RIVETED_IRON_FRAME);
    public static final RegistryObject<Item> ITEM_RIVETED_IRON_CASING = fromBlock(RIVETED_IRON_CASING);
    public static final RegistryObject<Item> ITEM_IRON_RIVET_BLANK =
            ITEMS.register("iron_rivet_blank", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_IRON_RIVET =
            ITEMS.register("iron_rivet", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_IRON_STOCK_SHEAR = fromBlock(IRON_STOCK_SHEAR);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_GEAR_MEDIUM =
            fromBlock(WROUGHT_IRON_GEAR_MEDIUM);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_GEAR_LARGE =
            fromBlock(WROUGHT_IRON_GEAR_LARGE);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_SHAFT = fromBlock(WROUGHT_IRON_SHAFT);
    public static final RegistryObject<Item> ITEM_WROUGHT_IRON_GEARBOX = fromBlock(WROUGHT_IRON_GEARBOX);
    // Steel III mechanical transmission with stable distinct registry IDs.
    public static final RegistryObject<Item> ITEM_STEEL_GEAR_MEDIUM = fromBlock(STEEL_GEAR_MEDIUM);
    public static final RegistryObject<Item> ITEM_STEEL_GEAR_LARGE = fromBlock(STEEL_GEAR_LARGE);
    public static final RegistryObject<Item> ITEM_STEEL_SHAFT = fromBlock(STEEL_SHAFT);
    public static final RegistryObject<Item> ITEM_STEEL_GEARBOX = fromBlock(STEEL_GEARBOX);
    public static final RegistryObject<Item> ITEM_IRON_STRUCTURAL_BEAM = fromBlock(IRON_STRUCTURAL_BEAM);
    public static final RegistryObject<Item> ITEM_IRON_PLATE_PANEL = fromBlock(IRON_PLATE_PANEL);
    public static final RegistryObject<Item> ITEM_IRON_MACHINE_FOUNDATION = fromBlock(IRON_MACHINE_FOUNDATION);
    public static final RegistryObject<Item> ITEM_IRON_FLOOR_GRATING = fromBlock(IRON_FLOOR_GRATING);
    public static final RegistryObject<Item> ITEM_IRON_CATWALK_RAILING = fromBlock(IRON_CATWALK_RAILING);
    public static final RegistryObject<Item> ITEM_IRON_SERVICE_HATCH = fromBlock(IRON_SERVICE_HATCH);
    public static final RegistryObject<Item> ITEM_REFRACTORY_KILN = fromBlock(REFRACTORY_KILN);
    public static final RegistryObject<Item> ITEM_IRON_FORGE_HEARTH = fromBlock(IRON_FORGE_HEARTH);
    public static final RegistryObject<Item> ITEM_STEEL_COKE_OVEN = fromBlock(STEEL_COKE_OVEN);
    public static final RegistryObject<Item> ITEM_STEEL_BLAST_FURNACE = fromBlock(STEEL_BLAST_FURNACE);
    public static final RegistryObject<Item> ITEM_STEEL_REFINING_FURNACE = fromBlock(STEEL_REFINING_FURNACE);
    public static final RegistryObject<Item> ITEM_METALLURGICAL_COKE =
            ITEMS.register("metallurgical_coke", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_PIG_IRON =
            ITEMS.register("pig_iron", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_REFINED_STEEL_INGOT =
            ITEMS.register("refined_steel_ingot", SteelStockItem::new);
    // Steel II: one ingot-equivalent per plate or bar; four quarter-stock rods
    // per bar. Existing workshop BEs and hot-stock rules perform processing.
    public static final RegistryObject<Item> ITEM_REFINED_STEEL_PLATE =
            ITEMS.register("refined_steel_plate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_REFINED_STEEL_BAR =
            ITEMS.register("refined_steel_bar", SteelStockItem::new);
    public static final RegistryObject<Item> ITEM_REFINED_STEEL_ROD =
            ITEMS.register("refined_steel_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_STEEL_ROLLER_SLEEVES =
            ITEMS.register("steel_roller_sleeves", () -> new Item(new Item.Properties().stacksTo(16)));
    // Steel IV-A: tangible heavy plate and formed boiler stock. These are not
    // functioning boilers or Steam network machines.
    public static final RegistryObject<Item> ITEM_HEAVY_STEEL_PLATE =
            ITEMS.register("heavy_steel_plate", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_STEEL_PRESS_DIE =
            ITEMS.register("steel_press_die", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BOILER_SHELL_SECTION =
            ITEMS.register("boiler_shell_section", () -> new Item(new Item.Properties().stacksTo(16)));
    // Steel IV-B: static boiler and pressure-line fabrication components.
    // These items do not implement operating boiler or steam capabilities.
    public static final RegistryObject<Item> ITEM_BOILER_END_PLATE =
            ITEMS.register("boiler_end_plate", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BOILER_REINFORCEMENT_FLANGE =
            ITEMS.register("boiler_reinforcement_flange", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_PRESSURE_PIPE_COUPLING =
            ITEMS.register("pressure_pipe_coupling", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_STEEL_BORING_BIT =
            ITEMS.register("steel_boring_bit", () -> new Item(new Item.Properties().stacksTo(16)));
    // Steel IV-C physically placeable products of the existing Assembly Station.
    public static final RegistryObject<Item> ITEM_BOILER_SHELL_PANEL = fromBlock(BOILER_SHELL_PANEL);
    public static final RegistryObject<Item> ITEM_BOILER_END_JOINT = fromBlock(BOILER_END_JOINT);
    public static final RegistryObject<Item> ITEM_STEEL_BOILER_VESSEL = fromBlock(STEEL_BOILER_VESSEL);
    public static final RegistryObject<Item> ITEM_BOILER_WATER_INLET = ITEMS.register("boiler_water_inlet",
                    () -> new BoilerServiceFittingItem(BOILER_WATER_INLET.get(), new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BOILER_STEAM_OUTLET = ITEMS.register("boiler_steam_outlet",
                    () -> new BoilerServiceFittingItem(BOILER_STEAM_OUTLET.get(), new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BOILER_FIREBOX_MOUNT = ITEMS.register("boiler_firebox_mount",
                    () -> new BoilerServiceFittingItem(BOILER_FIREBOX_MOUNT.get(), new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BOILER_SAFETY_MOUNT = ITEMS.register("boiler_safety_mount",
                    () -> new BoilerServiceFittingItem(BOILER_SAFETY_MOUNT.get(), new Item.Properties()));
    // First useful Steel product; existing Forge Hammer maintenance handles
    // stable save IDs and the 384/768/1536 material service tiers.
    public static final RegistryObject<Item> ITEM_BOILER_FLUE_CHIMNEY = ITEMS.register("boiler_flue_chimney",
                    () -> new BoilerServiceFittingItem(BOILER_FLUE_CHIMNEY.get(), new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BOILER_FIREBOX_LINING = fromBlock(BOILER_FIREBOX_LINING);
    public static final RegistryObject<Item> ITEM_BOILER_FIREBOX_FRONT = fromBlock(BOILER_FIREBOX_FRONT);
    public static final RegistryObject<Item> ITEM_STEAM_ENGINE = fromBlock(STEAM_ENGINE);
    public static final RegistryObject<Item> ITEM_STEAM_ENGINE_INLET = fromBlock(STEAM_ENGINE_INLET);
    public static final RegistryObject<Item> ITEM_STEAM_ENGINE_OUTPUT = fromBlock(STEAM_ENGINE_OUTPUT);
    public static final RegistryObject<Item> ITEM_STEEL_FORGE_DIE =
            ITEMS.register("steel_forge_die", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_ORE_ROASTING_KILN = fromBlock(ORE_ROASTING_KILN);
    public static final RegistryObject<Item> ITEM_UNFIRED_REFRACTORY_BATCH =
            ITEMS.register("unfired_refractory_batch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_FIRED_REFRACTORY_CERAMIC =
            ITEMS.register("fired_refractory_ceramic", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_BRONZE_CASTING_BASIN = fromBlock(BRONZE_CASTING_BASIN);
    public static final RegistryObject<BronzePouringLadleItem> ITEM_BRONZE_POURING_LADLE =
            ITEMS.register("bronze_pouring_ladle", BronzePouringLadleItem::new);
    public static final RegistryObject<Item> ITEM_LATHE_CUTTER =
            ITEMS.register("bronze_lathe_cutter", () -> new Item(new Item.Properties().durability(64)));
    // One cold wrought rod is precision-bored into a cutter holder in the existing Bronze Boring Machine.
    public static final RegistryObject<Item> ITEM_PRECISION_IRON_TOOLHOLDER =
            ITEMS.register("precision_iron_toolholder", () -> new Item(new Item.Properties()));
    // Retains the Flint cutting edge, with a more durable wrought-iron mounting assembly.
    public static final RegistryObject<Item> ITEM_IRON_LATHE_CUTTER =
            ITEMS.register("iron_lathe_cutter", () -> new Item(new Item.Properties().durability(128)));
    public static final RegistryObject<Item> ITEM_PRECISION_BRONZE_GEAR =
            ITEMS.register("precision_bronze_gear", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_PRECISION_BRONZE_BEARING =
            ITEMS.register("precision_bronze_bearing", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_ROUGH_BRONZE_GEAR =
            ITEMS.register("rough_bronze_gear", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_ROUGH_BRONZE_BEARING =
            ITEMS.register("rough_bronze_bearing", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITEM_GEAR_SAND_MOLD =
            ITEMS.register("gear_sand_mold", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_BEARING_SAND_MOLD =
            ITEMS.register("bearing_sand_mold", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ITEM_PRIMITIVE_GRINDER_BASE = fromBlock(primitive_grinder_bmultiblock);
    public static final RegistryObject<Item> ITEM_PRIMITIVE_GRINDER_TOP = fromBlock(primitive_grindertop);
    public static final RegistryObject<Item> ITEM_GEAR_MEDIUM_WOOD = fromBlock(GEAR_MEDIUM_WOOD);
    public static final RegistryObject<Item> ITEM_GEAR_LARGE_WOOD = fromBlock(GEAR_LARGE_WOOD);
    public static final RegistryObject<Item> ITEM_GEAR_LARGE_WITH_HANDLE_WOOD = fromBlock(GEAR_LARGE_WITH_HANDLE_WOOD);
    public static final RegistryObject<Item> ITEM_SHAFT_WOOD = fromBlock(SHAFT_WOOD);
    public static final RegistryObject<Item> ITEM_CLUTCH_WOOD = fromBlock(CLUTCH_WOOD);
    public static final RegistryObject<Item> ITEM_OVERLOAD_DISCONNECT_WOOD = fromBlock(OVERLOAD_DISCONNECT_WOOD);
    public static final RegistryObject<Item> ITEM_MECHANICAL_BRAKE_WOOD = fromBlock(MECHANICAL_BRAKE_WOOD);
    public static final RegistryObject<Item> ITEM_CRANK_WOOD = fromBlock(CRANK_WOOD);
    public static final RegistryObject<Item> ITEM_MECHANICAL_BELLOWS = fromBlock(MECHANICAL_BELLOWS);
    public static final RegistryObject<Item> ITEM_FLYWHEEL_WOOD = fromBlock(FLYWHEEL_WOOD);
    public static final RegistryObject<Item> ITEM_IRON_FLYWHEEL = fromBlock(IRON_FLYWHEEL);
    public static final RegistryObject<Item> ITEM_MECHANICAL_ORE_WASHER = fromBlock(MECHANICAL_ORE_WASHER);
    public static final RegistryObject<Item> ITEM_MECHANICAL_SIFTER = fromBlock(MECHANICAL_SIFTER);
    public static final RegistryObject<Item> ITEM_MECHANICAL_INPUT_MODULE = fromBlock(MECHANICAL_INPUT_MODULE);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_ITEM_INPUT = fromBlock(MULTIBLOCK_ITEM_INPUT);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_ITEM_OUTPUT = fromBlock(MULTIBLOCK_ITEM_OUTPUT);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_ITEM_PRIMARY_OUTPUT = fromBlock(MULTIBLOCK_ITEM_PRIMARY_OUTPUT);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_ITEM_BYPRODUCT_OUTPUT = fromBlock(MULTIBLOCK_ITEM_BYPRODUCT_OUTPUT);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_FLUID_INPUT = fromBlock(MULTIBLOCK_FLUID_INPUT);
    public static final RegistryObject<Item> ITEM_MULTIBLOCK_FLUID_OUTPUT = fromBlock(MULTIBLOCK_FLUID_OUTPUT);
    public static final RegistryObject<Item> ITEM_WATER_PIPE = ITEMS.register(
            "water_pipe", () -> new CopperFluidPipeItem(WATER_PIPE.get(), ITEM_PROPERTIES));
    public static final RegistryObject<Item> ITEM_BRONZE_AIR_DUCT = fromBlock(BRONZE_AIR_DUCT);
    public static final RegistryObject<Item> ITEM_STEAM_PIPE = fromBlock(STEAM_PIPE);
    public static final RegistryObject<Item> ITEM_MECHANICAL_WATER_PUMP = fromBlock(MECHANICAL_WATER_PUMP);
    public static final RegistryObject<Item> ITEM_MECHANICAL_TRANSFER_ARM = fromBlock(MECHANICAL_TRANSFER_ARM);
    public static final RegistryObject<Item> ITEM_COPPER_FLUID_TANK = fromBlock(COPPER_FLUID_TANK);
    public static final RegistryObject<Item> ITEM_PULLEY_SMALL_WOOD = fromBlock(PULLEY_SMALL_WOOD);
    public static final RegistryObject<Item> ITEM_PULLEY_LARGE_WOOD = fromBlock(PULLEY_LARGE_WOOD);
    public static final RegistryObject<Item> ITEM_CONVEYOR_ROLLER = fromBlock(CONVEYOR_ROLLER);
    public static final RegistryObject<Item> ITEM_GEARBOX_WOOD = fromBlock(GEARBOX_WOOD);
    public static final RegistryObject<Item> ITEM_CUSTOM_GEARBOX_WOOD = fromBlock(CUSTOM_GEARBOX_WOOD);
    public static final RegistryObject<LeatherBeltItem> ITEM_LEATHER_BELT = ITEMS.register("leather_belt", LeatherBeltItem::new);
    public static final RegistryObject<ItemBeltItem> ITEM_ITEM_BELT = ITEMS.register("item_belt", ItemBeltItem::new);
    public static final RegistryObject<Item> ITEM_WATER_WHEEL_SMALL = fromBlock(WATER_WHEEL_SMALL);
    public static final RegistryObject<Item> ITEM_WATER_WHEEL_LARGE = fromBlock(WATER_WHEEL_LARGE);





    //ores
    public static final RegistryObject<Item> BAUXITE_ITEM = fromBlockOre(BAUXITE_ORE);
    public static final RegistryObject<Item> APATITE_ITEM = fromBlockOre(APATITE_ORE);
    public static final RegistryObject<Item> CHROMITE_ITEM = fromBlockOre(CHROMITE_ORE);
    public static final RegistryObject<Item> CHROMITE_DEEPSLATE_ITEM = fromBlockOre(CHROMITE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> LIGNITE_ITEM = fromBlockOre(LIGNITE_ORE);
    public static final RegistryObject<Item> COBALTITE_ITEM = fromBlockOre(COBALTITE_ORE);
    public static final RegistryObject<Item> CHALCOCITE_ITEM = fromBlockOre(CHALCOCITE_ORE);
    public static final RegistryObject<Item> CRYOLITE_ITEM = fromBlockOre(CRYOLITE_ORE);
    public static final RegistryObject<Item> KIMBERLITE_ITEM = fromBlockOre(KIMBERLITE_ORE);
    public static final RegistryObject<Item> GRAPHITE_ITEM = fromBlockOre(GRAPHITE_ORE);
    public static final RegistryObject<Item> MAGNETITE_ITEM = fromBlockOre(MAGNETITE_ORE);
    public static final RegistryObject<Item> MAGNETITE_DEEPSLATE_ITEM = fromBlockOre(MAGNETITE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> HEMATITE_ITEM = fromBlockOre(HEMATITE_ORE);
    public static final RegistryObject<Item> LIMONITE_ITEM = fromBlockOre(LIMONITE_ORE);
    public static final RegistryObject<Item> LIMONITE_DEEPSLATE_ITEM = fromBlockOre(LIMONITE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> KAOLINITE_ITEM = fromBlockOre(KAOLINITE_ORE);
    public static final RegistryObject<Item> GALENA_ITEM = fromBlockOre(GALENA_ORE);
    public static final RegistryObject<Item> GALENA_DEEPSLATE_ITEM = fromBlockOre(GALENA_DEEPSLATE_ORE);
    public static final RegistryObject<Item> MANGANESE_ITEM = fromBlockOre(MANGANESE_ORE);
    public static final RegistryObject<Item> MANGANESE_DEEPSLATE_ITEM = fromBlockOre(MANGANESE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> CINNABAR_ITEM = fromBlockOre(CINNABAR_ORE);
    public static final RegistryObject<Item> CINNABAR_DEEPSLATE_ITEM = fromBlockOre(CINNABAR_DEEPSLATE_ORE);
    public static final RegistryObject<Item> GARNIERITE_ITEM = fromBlockOre(GARNIERITE_ORE);
    public static final RegistryObject<Item> GARNIERITE_DEEPSLATE_ITEM = fromBlockOre(GARNIERITE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> OSMIRIDIUM_ITEM = fromBlockOre(OSMIRIDIUM_ORE);
    public static final RegistryObject<Item> PLATINIUM_ITEM = fromBlockOre(PLATINIUM_ORE);
    public static final RegistryObject<Item> QUARTZ_ITEM = fromBlockOre(QUARTZ_ORE);
    public static final RegistryObject<Item> QUARTZ_DEEPSLATE_ITEM = fromBlockOre(QUARTZ_DEEPSLATE_ORE);
    public static final RegistryObject<Item> SALTPETER_ITEM = fromBlockOre(SALTPETER_ORE);
    public static final RegistryObject<Item> SILICIUM_ITEM = fromBlockOre(SILICIUM_ORE);
    public static final RegistryObject<Item> SILICIUM_DEEPSLATE_ITEM = fromBlockOre(SILICIUM_DEEPSLATE_ORE);
    public static final RegistryObject<Item> SILVER_ITEM = fromBlockOre(SILVER_ORE);
    public static final RegistryObject<Item> SULFUR_ITEM = fromBlockOre(SULFUR_ORE);
    public static final RegistryObject<Item> SULFUR_DEEPSLATE_ITEM = fromBlockOre(SULFUR_DEEPSLATE_ORE);
    public static final RegistryObject<Item> TANTALITE_ITEM = fromBlockOre(TANTALITE_ORE);
    public static final RegistryObject<Item> TANTALITE_DEEPSLATE_ITEM = fromBlockOre(TANTALITE_DEEPSLATE_ORE);
    public static final RegistryObject<Item> CASSITERITE_ITEM = fromBlockOre(CASSITERITE_ORE);
    public static final RegistryObject<Item> TITANITE_ITEM = fromBlockOre(TITANITE_ORE);
    public static final RegistryObject<Item> WOLFRAMITE_ITEM = fromBlockOre(WOLFRAMITE_ORE);
    public static final RegistryObject<Item> URANINITE_ITEM = fromBlockOre(URANINITE_ORE);
    public static final RegistryObject<Item> SPHALERITE_ITEM = fromBlockOre(SPHALERITE_ORE);
    public static final RegistryObject<Item> ANTHRACITE_ITEM = fromBlockOre(ANTHRACITE_ORE);
}
