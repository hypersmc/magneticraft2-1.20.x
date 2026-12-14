package com.magneticraft2.common.systems.Multiblocking.json;

import com.google.gson.*;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractions;
import com.magneticraft2.common.utils.Magneticraft2ConfigCommon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author JumpWatch on 10-06-2023
 * @Project mgc2-1.20
* @version 1.0.0
 * The MultiblockDataCodec class provides JSON serialization and deserialization logic
 * for the MultiblockData class, allowing it to be stored and retrieved in a JSON format.
 *
 * <ul>
 * <li>Implements {@code JsonSerializer<MultiblockData>} to define how MultiblockData objects
 * are converted into JSON.</li>
 * <li>Implements {@code JsonDeserializer<MultiblockData>} to define how JSON is converted
 * back into MultiblockData objects.</li>
 * <li>Supports the validation of block identifiers during deserialization.</li>
 * <li>Handles advanced nested structures in MultiblockData, such as settings, structure,
 * blocks, inputs, and outputs, using additional adapters for modularity.</li>
 * <li>Includes logging outputs for debugging in development mode, controlled by
 * Magneticraft2ConfigCommon.GENERAL.DevMode configurations.</li>
 * </ul>
 *
 * Additionally, the class provides validation of block identifiers via the
 * {@code validateAndGetBlock} method to ensure the correctness of block data during deserialization.
 *
 * Inner classes are used for managing serialization and deserialization tasks for
 * nested structures:
 * <ul>
 * <li>{@code MultiblockInputAdapter} - Handles (de)serialization for MultiblockInput instances.</li>
 * <li>{@code MultiblockOutputAdapter} - Handles (de)serialization for MultiblockOutput instances.</li>
 * <li>{@code MultiblockSettingsAdapter} - Handles (de)serialization for MultiblockSettings instances.</li>
 * <li>{@code MultiblockStructureAdapter} - Handles (de)serialization for MultiblockStructure instances.</li>
 * </ul>
 *
 * This codec is intended for use in scenarios where MultiblockData JSON structures are needed,
 * such as configuration persistence, network transmission, or debugging purposes.
 */
public class MultiblockDataCodec implements JsonSerializer<MultiblockData>, JsonDeserializer<MultiblockData> {
    private static final Logger LOGGER = LogManager.getLogger("Magneticraft2 MultiblockDataCodec");

    @Override
    public JsonElement serialize(MultiblockData multiblockData, Type type, JsonSerializationContext context) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("name", multiblockData.getName());
        jsonObject.add("structure", context.serialize(multiblockData.getStructure()));
        jsonObject.add("blocks", context.serialize(multiblockData.getBlocks()));
        jsonObject.add("settings", context.serialize(multiblockData.getSettings()));
        return jsonObject;
    }

    @Override
    public MultiblockData deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject jsonObject = json.getAsJsonObject();
            String name = jsonObject.get("name").getAsString();
            JsonObject structureObject = jsonObject.getAsJsonObject("structure");
            MultiblockStructure structure = context.deserialize(structureObject, MultiblockStructure.class);

            Map<String, Block> blocks = null;
            try {
                JsonObject blocksObject = structureObject.getAsJsonObject("blocks");
                blocks = new HashMap<>();

                for (Map.Entry<String, JsonElement> entry : blocksObject.entrySet()) {
                    String key = entry.getKey();
                    String blockIdentifier = entry.getValue().getAsString();

                    // Perform validation to ensure blockIdentifier is a valid block
                    Block value = validateAndGetBlock(blockIdentifier);

                    blocks.put(key, value);
                }
            } catch (JsonParseException e) {
                if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                    LOGGER.info("Error during blocks deserialization: " + e.getMessage());
                }
                throw e;
            }
            if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                LOGGER.info("Starting to deserialize Settings");
                LOGGER.info("Settings object: " + jsonObject.get("settings").toString());
            }
            MultiblockSettings settings = context.deserialize(jsonObject.get("settings"), MultiblockSettings.class);
            if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                LOGGER.info("Finished deserializing Settings");
            }
            return new MultiblockData(name, structure, blocks, settings);
        } catch (JsonParseException e) {
            if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                LOGGER.info("Error during MultiblockData deserialize: " + e.getMessage());
            }
            throw e;
        }
    }
    private Block validateAndGetBlock(String blockIdentifier) {
        ResourceLocation blockId = new ResourceLocation(blockIdentifier);
        Block block = ForgeRegistries.BLOCKS.getValue(blockId);
        String namespace = blockId.toString();
        String bl = block.toString();
        if (!blockIdentifier.equals(bl.replace("Block{", "").replace("}", ""))){
            throw new IllegalArgumentException("Block not found for identifier: " + blockIdentifier);
        }
        if (block != null && blockId != null) {
            return block;
        }else{
            throw new IllegalArgumentException("An unknown error has occurred!");
        }
    }

    private static class MultiblockInputAdapter implements JsonSerializer<MultiblockInput>, JsonDeserializer<MultiblockInput> {

        @Override
        public JsonElement serialize(MultiblockInput multiblockInput, Type type, JsonSerializationContext context) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("slot", multiblockInput.getSlot());
            jsonObject.addProperty("type", multiblockInput.getType());
            jsonObject.add("allowedItems", context.serialize(multiblockInput.getAllowedItems()));
            jsonObject.addProperty("size", multiblockInput.getSize());
            return jsonObject;
        }

        @Override
        public MultiblockInput deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            try {
                JsonObject jsonObject = json.getAsJsonObject();
                int slot = jsonObject.get("slot").getAsInt();
                String typeString = jsonObject.get("type").getAsString();
                List<String> allowedItems = context.deserialize(jsonObject.get("allowedItems"), List.class);
                int size = jsonObject.get("size").getAsInt();
                return new MultiblockInput(slot, typeString, allowedItems, size);
            }catch (JsonParseException e) {
                if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                    LOGGER.info("Error during MultiblockInput deserialize: " + e.getMessage());
                }
                throw e;
            }
        }
    }

    private static class MultiblockOutputAdapter implements JsonSerializer<MultiblockOutput>, JsonDeserializer<MultiblockOutput> {

        @Override
        public JsonElement serialize(MultiblockOutput multiblockOutput, Type type, JsonSerializationContext context) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("slot", multiblockOutput.getSlot());
            jsonObject.addProperty("type", multiblockOutput.getType());
            jsonObject.add("allowedItems", context.serialize(multiblockOutput.getAllowedItems()));
            jsonObject.addProperty("size", multiblockOutput.getSize());
            return jsonObject;
        }

        @Override
        public MultiblockOutput deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            try {
                JsonObject jsonObject = json.getAsJsonObject();
                int slot = jsonObject.get("slot").getAsInt();
                String typeString = jsonObject.get("type").getAsString();
                List<String> allowedItems = context.deserialize(jsonObject.get("allowedItems"), List.class);
                int size = jsonObject.get("size").getAsInt();
                return new MultiblockOutput(slot, typeString, allowedItems, size);
            }catch (JsonParseException e) {
                if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                    LOGGER.info("Error during MultiblockOutput deserialize: " + e.getMessage());
                }
                throw e;
            }
        }
    }

    private static class MultiblockSettingsAdapter implements JsonSerializer<MultiblockSettings>, JsonDeserializer<MultiblockSettings> {

        @Override
        public JsonElement serialize(MultiblockSettings multiblockSettings, Type type, JsonSerializationContext context) {
            if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                LOGGER.info("MultiblockSettings started serialization");
            }
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("replacewhenformed", multiblockSettings.getReplaceWhenFormed());
            jsonObject.addProperty("inventory", multiblockSettings.hasInventory());
            jsonObject.addProperty("power", multiblockSettings.hasPower());
            jsonObject.addProperty("fuel", multiblockSettings.hasFuel());
            jsonObject.addProperty("fluid", multiblockSettings.hasFluid());
            jsonObject.add("inputs", context.serialize(multiblockSettings.getInputs()));
            jsonObject.add("outputs", context.serialize(multiblockSettings.getOutputs()));
            if (!multiblockSettings.getInteractions().definitions().isEmpty()) {
                jsonObject.add("interactions", MultiblockInteractionCodec.write(multiblockSettings.getInteractions()));
            }
            if (!multiblockSettings.getVoxelProfile().isBlank()) {
                jsonObject.addProperty("voxel_profile", multiblockSettings.getVoxelProfile());
            }
            if (!multiblockSettings.getRenderAirAnchors().isEmpty()) {
                JsonArray anchors = new JsonArray();
                for (BlockPos anchor : multiblockSettings.getRenderAirAnchors()) {
                    JsonArray xyz = new JsonArray();
                    xyz.add(anchor.getX());
                    xyz.add(anchor.getY());
                    xyz.add(anchor.getZ());
                    anchors.add(xyz);
                }
                jsonObject.add("render_air_anchors", anchors);
            }
            return jsonObject;
        }

        @Override
        public MultiblockSettings deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                LOGGER.info("MultiblockSettings started deserialization");
            }
            try {
                JsonObject jsonObject = json.getAsJsonObject();
                String replaceWhenFormed = jsonObject.get("replacewhenformed").getAsString();
                boolean hasInventory = jsonObject.get("inventory").getAsBoolean();
                boolean hasPower = jsonObject.get("power").getAsBoolean();
                boolean hasFuel = jsonObject.get("fuel").getAsBoolean();
                boolean hasFluid = jsonObject.get("fluid").getAsBoolean();
                List<MultiblockInput> inputs = context.deserialize(jsonObject.get("inputs"), List.class);
                List<MultiblockOutput> outputs = context.deserialize(jsonObject.get("outputs"), List.class);
                // The key is optional: existing Copper/Stone multiblocks remain unchanged.
                List<BlockPos> renderAirAnchors = new ArrayList<>();
                if (jsonObject.has("render_air_anchors")) {
                    for (JsonElement entry : jsonObject.getAsJsonArray("render_air_anchors")) {
                        if (!entry.isJsonArray() || entry.getAsJsonArray().size() != 3) {
                            throw new JsonParseException("render_air_anchors entries must be [dx,dy,dz]");
                        }
                        JsonArray xyz = entry.getAsJsonArray();
                        renderAirAnchors.add(new BlockPos(
                                xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt()));
                    }
                }
                String voxelProfile = jsonObject.has("voxel_profile")
                        ? jsonObject.get("voxel_profile").getAsString() : "";
                if (!voxelProfile.isEmpty() && ResourceLocation.tryParse(voxelProfile) == null) {
                    throw new JsonParseException("Invalid voxel_profile resource location: " + voxelProfile);
                }
                MultiblockInteractions interactions = jsonObject.has("interactions")
                        ? MultiblockInteractionCodec.read(jsonObject.get("interactions")) : MultiblockInteractions.EMPTY;
                return new MultiblockSettings(replaceWhenFormed, hasInventory, hasPower, hasFuel, hasFluid,
                        inputs, outputs, renderAirAnchors, voxelProfile, interactions);
            }catch (JsonParseException e) {
                if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                    LOGGER.info("Error during MultiblockSettings deserialize: " + e.getMessage());
                }
                throw e;
            }
        }
    }

    private static class MultiblockStructureAdapter implements JsonSerializer<MultiblockStructure>, JsonDeserializer<MultiblockStructure> {

        @Override
        public JsonElement serialize(MultiblockStructure multiblockStructure, Type type, JsonSerializationContext context) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.add("dimensions", context.serialize(multiblockStructure.getDimensions()));
            jsonObject.add("layout", context.serialize(multiblockStructure.getLayout()));
            jsonObject.add("blocks", context.serialize(multiblockStructure.getBlocks()));
            return jsonObject;
        }

        @Override
        public MultiblockStructure deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            try {
                JsonObject jsonObject = json.getAsJsonObject();

                int[] dimensions = null;
                try {
                    dimensions = context.deserialize(jsonObject.get("dimensions"), int[].class);
                } catch (JsonParseException e) {
                    if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                        LOGGER.info("Error during dimensions deserialization: " + e.getMessage());
                    }
                    throw e;
                }

                Map<String, List<List<String>>> layout = new HashMap<>();
                try {
                    JsonObject layoutObject = jsonObject.getAsJsonObject("layout");
                    for (Map.Entry<String, JsonElement> entry : layoutObject.entrySet()) {
                        String layerName = entry.getKey();
                        JsonArray layerArray = entry.getValue().getAsJsonArray();
                        List<List<String>> layer = new ArrayList<>();
                        for (JsonElement element : layerArray) {
                            JsonArray rowArray = element.getAsJsonArray();
                            List<String> row = new ArrayList<>();
                            for (JsonElement element2 : rowArray) {
                                String value = element2.getAsString();
                                row.add(value);
                            }
                            layer.add(row);
                        }
                        layout.put(layerName, layer);
                    }
                } catch (JsonParseException e) {
                    if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                        LOGGER.info("Error during layout deserialization: " + e.getMessage());
                    }
                    throw e;
                }

                Map<String, Block> blocks = null;
                try {
                    JsonObject blocksObject = jsonObject.getAsJsonObject("blocks");
                    blocks = new HashMap<>();

                    for (Map.Entry<String, JsonElement> entry : blocksObject.entrySet()) {
                        String key = entry.getKey();
                        String blockIdentifier = entry.getValue().getAsString();
                        // Perform validation to ensure blockIdentifier is a valid block
                        Block value = validateAndGetBlock(blockIdentifier);
                        blocks.put(key, value);
                    }
                } catch (JsonParseException e) {
                    if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                        LOGGER.info("Error during blocks deserialization: " + e.getMessage());
                    }
                    throw e;
                }

                return new MultiblockStructure(dimensions, layout, blocks);
            } catch (JsonParseException e) {
                if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
                    LOGGER.info("Error during MultiblockStructure deserialize: " + e.getMessage());
                }
                throw e;
            }
        }
        private Block validateAndGetBlock(String blockIdentifier) {
            ResourceLocation blockId = new ResourceLocation(blockIdentifier);
            Block block = ForgeRegistries.BLOCKS.getValue(blockId);
            String namespace = blockId.toString();
            String bl = block.toString();
            if (!blockIdentifier.equals(bl.replace("Block{", "").replace("}", ""))){
                throw new IllegalArgumentException("Block not found for identifier: " + blockIdentifier);
            }
            if (block != null && blockId != null) {
                return block;
            }else{
                throw new IllegalArgumentException("An unknown error has occurred!");
            }
        }



    }

    public static Gson createGson() {
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(MultiblockData.class, new MultiblockDataCodec());
        if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
            LOGGER.info("Registered adapter MultiblockData");
        }
        gsonBuilder.registerTypeAdapter(MultiblockInput.class, new MultiblockInputAdapter());
        if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
            LOGGER.info("Registered adapter MultiblockInput");
        }
        gsonBuilder.registerTypeAdapter(MultiblockOutput.class, new MultiblockOutputAdapter());
        if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
            LOGGER.info("Registered adapter MultiblockOutput");
        }
        gsonBuilder.registerTypeAdapter(MultiblockSettings.class, new MultiblockSettingsAdapter());
        if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
            LOGGER.info("Registered adapter MultiblockSettings");
        }
        gsonBuilder.registerTypeAdapter(MultiblockStructure.class, new MultiblockStructureAdapter());
        if (Magneticraft2ConfigCommon.GENERAL.DevMode.get()) {
            LOGGER.info("Registered adapter MultiblockStructure");
        }
        return gsonBuilder.create();
    }
}
