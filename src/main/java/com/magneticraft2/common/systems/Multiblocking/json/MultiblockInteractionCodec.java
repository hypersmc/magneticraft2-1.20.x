package com.magneticraft2.common.systems.Multiblocking.json;

import com.google.gson.*;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractions;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.*;

/** Strict parser for the initial manual-only V3 schema. */
final class MultiblockInteractionCodec {
    private MultiblockInteractionCodec() {}
    static MultiblockInteractions read(JsonElement value) {
        try {
            List<Definition> definitions = new ArrayList<>();
            for (JsonElement element : value.getAsJsonArray()) {
                JsonObject obj = element.getAsJsonObject();
                String id = string(obj.get("id"));
                String action = string(obj.get("action"));
                Action kind = switch (action) {
                    case "toggle_component" -> Action.TOGGLE_COMPONENT;
                    case "item_access" -> Action.ITEM_ACCESS;
                    default -> throw new IllegalArgumentException("Unknown action: " + action);
                };
                String key = kind == Action.TOGGLE_COMPONENT ? "component" : "endpoint";
                fields(obj, Set.of("id","action",key,"manual"));
                List<Region> regions = new ArrayList<>();
                for (JsonElement raw : obj.getAsJsonArray("manual")) {
                    JsonObject region = raw.getAsJsonObject();
                    fields(region, Set.of("cell","bounds","faces","requires"));
                    JsonArray cell = region.getAsJsonArray("cell");
                    JsonArray bounds = region.getAsJsonArray("bounds");
                    if (cell.size()!=3 || bounds.size()!=6) throw new IllegalArgumentException("Expected 3 cell and 6 bounds coordinates");
                    BlockPos pos = new BlockPos(integer(cell.get(0)),integer(cell.get(1)),integer(cell.get(2)));
                    Bounds box = new Bounds(number(bounds.get(0)),number(bounds.get(1)),number(bounds.get(2)),
                            number(bounds.get(3)),number(bounds.get(4)),number(bounds.get(5)));
                    Set<Direction> faces = EnumSet.noneOf(Direction.class);
                    for (JsonElement face : region.getAsJsonArray("faces")) {
                        String name = string(face);
                        Direction direction = Direction.byName(name);
                        if (direction == null || !direction.getName().equals(name) || !faces.add(direction))
                            throw new IllegalArgumentException("Invalid or duplicate face: " + name);
                    }
                    Map<String,String> states = new HashMap<>();
                    if (region.has("requires")) region.getAsJsonObject("requires").entrySet()
                            .forEach(e -> states.put(e.getKey(),string(e.getValue())));
                    regions.add(new Region(pos,box,faces,states));
                }
                definitions.add(new Definition(id,kind,string(obj.get(key)),regions));
            }
            return definitions.isEmpty() ? MultiblockInteractions.EMPTY : new MultiblockInteractions(definitions);
        } catch (RuntimeException e) {
            throw new JsonParseException("Invalid settings.interactions: " + e.getMessage(),e);
        }
    }
    private static void fields(JsonObject obj, Set<String> allowed) {
        for (String key : obj.keySet()) if (!allowed.contains(key))
            throw new IllegalArgumentException("Unknown or not yet supported interaction field: " + key);
    }
    private static String string(JsonElement e) {
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Expected string");
        return e.getAsString();
    }
    private static double number(JsonElement e) {
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("Expected number");
        return e.getAsDouble();
    }
    private static int integer(JsonElement e) {
        double n=number(e);
        if (!Double.isFinite(n) || n != Math.rint(n) || n < Integer.MIN_VALUE || n > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Expected integer cell coordinate");
        return (int)n;
    }
    static JsonArray write(MultiblockInteractions interactions) {
        JsonArray array = new JsonArray();
        for (Definition d : interactions.definitions()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id",d.id());
            boolean toggle = d.action()==Action.TOGGLE_COMPONENT;
            obj.addProperty("action",toggle?"toggle_component":"item_access");
            obj.addProperty(toggle?"component":"endpoint",d.target());
            JsonArray manual = new JsonArray();
            for (Region r : d.manual()) {
                JsonObject region = new JsonObject();
                JsonArray cell = new JsonArray();
                cell.add(r.cell().getX());cell.add(r.cell().getY());cell.add(r.cell().getZ());
                region.add("cell",cell);
                Bounds b=r.bounds();
                JsonArray bounds = new JsonArray();
                for(double n:new double[]{b.x0(),b.y0(),b.z0(),b.x1(),b.y1(),b.z1()}) bounds.add(n);
                region.add("bounds",bounds);
                JsonArray faces = new JsonArray();
                r.faces().stream().sorted().forEach(f -> faces.add(f.getName()));
                region.add("faces",faces);
                if (!r.requires().isEmpty()) {
                    JsonObject requires = new JsonObject();
                    new TreeMap<>(r.requires()).forEach(requires::addProperty);
                    region.add("requires",requires);
                }
                manual.add(region);
            }
            obj.add("manual",manual);
            array.add(obj);
        }
        return array;
    }
}
