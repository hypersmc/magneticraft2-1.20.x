package com.magneticraft2.common.blockentity.stage.steel;
import com.magneticraft2.common.block.stage.steel.SteelBoilerVesselBlock;
import com.magneticraft2.common.block.stage.steam.BoilerServiceFittingBlock;
import com.magneticraft2.common.systems.steam.BoilerAssemblyHost;
import com.magneticraft2.common.systems.steam.BoilerAssemblyRecovery;
import com.magneticraft2.common.systems.steam.BoilerWarmup;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;
import java.util.Map;
import java.util.LinkedHashMap;
import com.magneticraft2.common.blockentity.general.BaseBlockEntityMagneticraft2;
import com.magneticraft2.common.registry.registers.BlockEntityRegistry;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockController;
import com.magneticraft2.common.systems.Multiblocking.core.BoilerNativeGeometryMigration;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockRenderParts;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockVoxelHost;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockVoxelNbt;
import com.magneticraft2.common.systems.Multiblocking.core.MultiblockVoxelProfiles;
import com.magneticraft2.common.systems.Multiblocking.json.Multiblock;
import com.magneticraft2.common.systems.Multiblocking.json.MultiblockRegistry;
import com.magneticraft2.common.systems.Multiblocking.json.MultiblockStructure;
import com.magneticraft2.common.utils.MultiBlockProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.List;

/** Steel vessel owner for water/HEAT and finite Steam output; no legacy pressure, power or engine capability. */
public final class SteelBoilerVesselBlockEntity extends BaseBlockEntityMagneticraft2 implements MultiblockVoxelHost, BoilerAssemblyHost {
    // Optional V2 metadata: old vessels remain inert and use their old lifecycle.
    private final BoilerWarmup warmup = new BoilerWarmup(this);
    public BoilerWarmup warmup() { return warmup; }
    private UUID boilerIdentity = UUID.randomUUID();
    private boolean boilerV2Tracked;
    @Nullable private BoilerAssemblyHost.Link boilerFirebox;
    private static final String PREFIX="steel_boiler_vessel_";
    private boolean formed;
    private String blueprintName="",replacementModel="",voxelProfileName="";
    private Direction matchedFacing=Direction.SOUTH;
    private List<BlockPos> renderAirAnchors=List.of();
    @Nullable private VoxelShape collision,selection;
    public SteelBoilerVesselBlockEntity(BlockPos pos,BlockState state){
        super(BlockEntityRegistry.STEEL_BOILER_VESSEL_BE.get(),pos,state);
        menuProvider=null;
    }
    public boolean isFormed(){return formed;}
    public String boilerGeometryProfile(){return voxelProfileName;}
    public Direction boilerGeometryFacing(){return matchedFacing;}

    @Override public UUID boilerAssemblyId() { return boilerIdentity; }
    @Override public BlockPos boilerAssemblyPosition() { return worldPosition; }
    @Override public boolean boilerAssemblyTracked() { return boilerV2Tracked; }
    @Override public boolean boilerAssemblyFormed() { return formed; }
    @Override public Map<BlockPos, BlockState> boilerOriginalBlocks() {
        MultiblockController controller = getMultiblockController();
        return controller == null ? Map.of() : Map.copyOf(controller.getBlockMap());
    }
    @Override public @Nullable BoilerAssemblyHost.Link boilerChild() { return boilerFirebox; }
    public boolean canLinkBoilerFirebox(BlockPos front) {
        // An unresolved old link must not be overwritten, including unloaded chunks.
        return formed && boilerFirebox == null;
    }
    public void linkBoilerFirebox(BlockPos front, UUID identity) {
        if (!canLinkBoilerFirebox(front)) throw new IllegalStateException("Boiler already has a firebox");
        boilerV2Tracked = true;
        boilerFirebox = new BoilerAssemblyHost.Link(front.immutable(), identity);
        sync();
    }
    public void unlinkBoilerFirebox(UUID identity) {
        if (boilerFirebox != null && boilerFirebox.identity().equals(identity)) {
            boilerFirebox = null;
            warmup.stopFuel();
            sync();
        }
    }
    @Override public Map<BlockPos, BlockState> claimBoilerOriginalBlocks() {
        MultiblockController controller = getMultiblockController();
        if (!formed || !boilerV2Tracked || controller == null) return Map.of();
        Map<BlockPos, BlockState> original = new LinkedHashMap<>(controller.getBlockMap());
        // Fluid/heat are explicitly spilled, not also returned in dropped blocks.
        warmup.discardContents();
        // Clear authoritative ownership before any reentrant world callback.
        formed = false;
        controller.setFormed(false);
        controller.getBlockMap().clear();
        boilerFirebox = null;
        setChanged();
        return original;
    }
    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            if (boilerV2Tracked) BoilerAssemblyRecovery.wake(server);
            if (formed) BoilerNativeGeometryMigration.queue(server, worldPosition);
        }
    }

    @Override protected void interactableNoGui(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide && hand == InteractionHand.MAIN_HAND && formed)
            warmup.status(player);
    }
    @Override public void setMultiblockVoxelShapes(VoxelShape coll,VoxelShape sel){
        collision=coll;selection=sel;sync();
    }
    @Nullable public VoxelShape localCollision(){return collision;}
    @Nullable public VoxelShape localSelection(){return selection==null?collision:selection;}
    private static Direction facingFromName(String name){
        if(name.endsWith("_north"))return Direction.NORTH;
        if(name.endsWith("_east"))return Direction.EAST;
        if(name.endsWith("_west"))return Direction.WEST;
        return Direction.SOUTH;
    }
    @Override protected @Nullable MultiblockStructure identifyMultiblockStructure(Level world,BlockPos pos){
        for(Multiblock bp:MultiblockRegistry.getRegisteredMultiblocks().values()){
            if(!bp.getName().startsWith(PREFIX))continue;
            MultiblockStructure s=bp.getStructure();
            if(!matchesStructure(world,pos,s,bp))continue;
            blueprintName=bp.getName();replacementModel=bp.getSettings().getReplaceWhenFormed();
            voxelProfileName=bp.getSettings().getVoxelProfile();
            renderAirAnchors=bp.getSettings().getRenderAirAnchors();
            matchedFacing=facingFromName(blueprintName);
            return s;
        }
        return null;
    }
    @Override protected @Nullable MultiblockController createMultiblockController(){
        if(level==null||level.isClientSide||formed)return null;
        MultiblockStructure s=identifyMultiblockStructure(level,worldPosition);
        if(s==null||!MultiblockVoxelProfiles.exists(voxelProfileName))return null;
        MultiblockController c=new MultiblockController(s);
        c.identifyAndAddModules(level,worldPosition,s);
        if (!c.isValidStructure(level,worldPosition)
                || !BoilerNativeGeometryMigration.validFormation(level, worldPosition, c.getBlockMap(),
                        "steel_boiler_vessel", matchedFacing, voxelProfileName, renderAirAnchors)) return null;
        if(!c.createStructure(level,worldPosition))return null;
        c.setFormed(true);setMultiblockController(c);formed=true;
        BlockState state=level.getBlockState(worldPosition);
        if(state.hasProperty(SteelBoilerVesselBlock.IS_FORMED))
            level.setBlock(worldPosition,state.setValue(SteelBoilerVesselBlock.IS_FORMED,true)
                 .setValue(SteelBoilerVesselBlock.FACING,matchedFacing),Block.UPDATE_ALL);
        MultiblockRenderParts.assign(level,worldPosition,c,"steel_boiler_vessel",
                matchedFacing,renderAirAnchors,voxelProfileName);
        requestModelDataUpdate();sync();return c;
    }

    /**
     * Steam 0-A fittings are independently owned blocks, not the original
     * multiblock filler positions. Drop them before the vessel is dismantled.
     */
    @Override public void onDestroy(Level world) {
        if (boilerV2Tracked) {
            if (formed && world instanceof ServerLevel server)
                BoilerAssemblyRecovery.request(server,
                        new BoilerAssemblyHost.Link(worldPosition, boilerIdentity), true, null);
            return; // V2 original-state ownership has already moved to recovery.
        }
        if (!world.isClientSide && formed) {
            warmup.discardContents();
            formed = false; // prevents duplicate attachment drops on reentry
            BlockState controllerState = world.getBlockState(worldPosition);
            if (controllerState.hasProperty(SteelBoilerVesselBlock.FACING)) {
                Direction facing = controllerState.getValue(SteelBoilerVesselBlock.FACING);
                BoilerServiceFittingBlock.Role[] roles = BoilerServiceFittingBlock.Role.values();
                for (int i = roles.length - 1; i >= 0; i--) {
                    BoilerServiceFittingBlock.Role role = roles[i];
                    BlockPos target = BoilerServiceFittingBlock.attachmentPosition(worldPosition, role, facing);
                    if (!world.hasChunkAt(target)) continue;
                    BlockState part = world.getBlockState(target);
                    if (part.getBlock() instanceof BoilerServiceFittingBlock fitting
                            && fitting.role() == role
                            && part.getValue(BoilerServiceFittingBlock.FACING) == facing)
                        world.destroyBlock(target, true);
                }
            }
        }
        super.onDestroy(world);
    }

    @Override public void load(CompoundTag tag){
        super.load(tag);
        warmup.load(tag);
        boilerIdentity = tag.hasUUID("BoilerV2Id") ? tag.getUUID("BoilerV2Id") : UUID.randomUUID();
        boilerV2Tracked = tag.getBoolean("BoilerV2Tracked");
        boilerFirebox = tag.hasUUID("BoilerV2ChildId")
                ? new BoilerAssemblyHost.Link(BlockPos.of(tag.getLong("BoilerV2ChildPos")),
                        tag.getUUID("BoilerV2ChildId")) : null;
        MultiblockPersistentData saved=loadMultiblockData(tag);
        blueprintName=saved.blueprintName();formed=saved.formed();
        replacementModel=saved.replacementModel();matchedFacing=facingFromName(blueprintName);
        voxelProfileName=tag.getString("BoilerVesselVoxelProfile");
        collision=MultiblockVoxelNbt.read(tag,"BoilerVesselCollision");
        selection=MultiblockVoxelNbt.read(tag,"BoilerVesselSelection");
        if (level != null && level.isClientSide) requestModelDataUpdate();
    }
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);
        warmup.save(tag);
        tag.putUUID("BoilerV2Id", boilerIdentity);
        tag.putBoolean("BoilerV2Tracked", boilerV2Tracked);
        if (boilerFirebox != null) {
            tag.putUUID("BoilerV2ChildId", boilerFirebox.identity());
            tag.putLong("BoilerV2ChildPos", boilerFirebox.position().asLong());
        }
        saveMultiblockData(tag,blueprintName,formed,replacementModel);
        if(!voxelProfileName.isBlank())tag.putString("BoilerVesselVoxelProfile",voxelProfileName);
        MultiblockVoxelNbt.write(tag,"BoilerVesselCollision",collision);
        MultiblockVoxelNbt.write(tag,"BoilerVesselSelection",selection);
    }
    @Override public CompoundTag sync(){
        setChanged();
        if(level!=null&&!level.isClientSide)
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_ALL);
        return getUpdateTag();
    }
    @Override public CompoundTag getUpdateTag(){CompoundTag tag=new CompoundTag();saveAdditional(tag);return tag;}
    @Override public @Nullable Packet<ClientGamePacketListener> getUpdatePacket(){
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public void onDataPacket(Connection conn,ClientboundBlockEntityDataPacket packet){
        if(packet.getTag()!=null)load(packet.getTag());
    }
    @Override public int capacityE(){return 0;}
    @Override public int maxtransferE(){return 0;}
    @Override public int capacityH(){return 0;}
    @Override public int maxtransferH(){return 0;}
    @Override public int capacityW(){return 0;}
    @Override public int maxtransferW(){return 0;}
    @Override public int capacityF(){return 0;}
    @Override public int tanks(){return 0;}
    @Override public int invsize(){return 0;}
    @Override public int capacityP(){return 0;}
    @Override public int maxtransferP(){return 0;}
    @Override public boolean itemcape(){return false;}
    @Override public boolean energycape(){return false;}
    @Override public boolean heatcape(){return false;}
    @Override public boolean wattcape(){return false;}
    @Override public boolean fluidcape(){return false;}
    @Override public boolean pressurecape(){return false;}
    @Override public boolean HeatCanReceive(){return false;}
    @Override public boolean HeatCanSend(){return false;}
    @Override public boolean WattCanReceive(){return false;}
    @Override public boolean WattCanSend(){return false;}
    @Override public boolean EnergyCanReceive(){return false;}
    @Override public boolean EnergyCanSend(){return false;}
    @Override public boolean PressureCanReceive(){return false;}
    @Override public boolean PressureCanSend(){return false;}
    @Override public Level getThisWorld(){return level;}
    @Override public BlockPos getThisPosition(){return worldPosition;}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition).inflate(6D);}
    @Override public @NotNull ModelData getModelData(){
        return super.getModelData().derive().with(MultiBlockProperties.MODEL_NAME,replacementModel).build();
    }
    @Override public Component getDisplayName(){
        return Component.translatable("block.magneticraft2.steel_boiler_vessel");
    }
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inv,
            net.minecraft.world.entity.player.Player player){return null;}
}
