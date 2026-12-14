package com.magneticraft2.common.systems.Multiblocking.json;

import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockInteractions;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockHitHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Executable contract fixture, independent of world or machine inventory. */
public final class MultiblockInteractionContractTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        String json = """
            [{"id":"charge","action":"item_access","endpoint":"material_input",
              "manual":[{"cell":[-2,1,3],"bounds":[0,0,0,16,16,16],
              "faces":["west"],"requires":{"door":"open"}}]}]
            """;
        var interactions = MultiblockInteractionCodec.read(JsonParser.parseString(json));
        check(interactions.definitions().equals(MultiblockInteractionCodec.read(
                MultiblockInteractionCodec.write(interactions)).definitions()), "Round trip");
        BlockPos master = new BlockPos(10,64,-20);
        Direction[] facings = {Direction.WEST,Direction.NORTH,Direction.EAST,Direction.SOUTH};
        BlockPos[] cells = {new BlockPos(-2,1,3),new BlockPos(-3,1,-2),
                new BlockPos(2,1,-3),new BlockPos(3,1,2)};
        for (int i=0;i<facings.length;i++) {
            var facing=facings[i];
            Vec3 hit=MultiblockHitHelper.fromCanonicalWest(new Vec3(-2,1.5,3.5),facing)
                    .add(master.getX(),master.getY(),master.getZ());
            var target=new BlockHitResult(hit,facing,master.offset(cells[i]),false);
            check(interactions.resolve(master,facing,target,k->"open").outcome()
                    ==MultiblockInteractions.Outcome.MATCHED,"Open "+facing);
            check(interactions.resolve(master,facing,target,k->"closed").outcome()
                    ==MultiblockInteractions.Outcome.DENIED,"Closed "+facing);
            check(interactions.resolve(master,facing,target,k->null).outcome()
                    ==MultiblockInteractions.Outcome.DENIED,"Missing state "+facing);
            var wrongFace=new BlockHitResult(hit,Direction.UP,master.offset(cells[i]),false);
            check(interactions.resolve(master,facing,wrongFace,k->"open").outcome()
                    ==MultiblockInteractions.Outcome.UNMATCHED,"Wrong face "+facing);
        }
        reject(json.replace("[-2,1,3]","[-2.5,1,3]"));
        reject(json.replace("[0,0,0,16,16,16]","[0,0,0,17,16,16]"));
        reject(json.replace("\"west\"","\"west\",\"west\""));
        reject(json.replace("\"open\"","\"unknown\""));
        String object=json.trim().substring(1,json.trim().length()-1);
        reject("["+object+","+object.replace("\"charge\"","\"other\"")+"]");
        var exclusive=MultiblockInteractionCodec.read(JsonParser.parseString(
                "["+object+","+object.replace("\"charge\"","\"other\"").replace("\"open\"","\"closed\"")+"]"));
        check(exclusive.definitions().size()==2,"Mutually exclusive regions");
        System.out.println("Interaction V3 contract checks passed");
    }
    private static void reject(String json) {
        try {
            MultiblockInteractionCodec.read(JsonParser.parseString(json));
            throw new AssertionError("Invalid definition accepted: "+json);
        } catch (JsonParseException expected) { }
    }
}
