# Multiblock Interaction V3 — architecture audit and proposed contract

Status: proposal for review; no gameplay implementation or migration approved by this document.
Baseline: feature/steam-age, branched into feature/multiblock-interaction-v3. At branch creation Steam was six commits ahead of master and zero behind (master comparison SHA d863ce3c9e1ad82594297daf87c04c227590920b). Earlier default-branch audit snapshot: 4e45ad8045e70bdf2a44640c05beb70467cc87c4. Relevant files were re-read on the V3 branch where noted below. This is a static source audit, not a build or runtime acceptance report.

## Purpose and non-goals

A machine's physical design determines where functionality is accessible; its controller determines what that functionality does. Restore direct world interaction, including opening a physical door and then inserting or removing material at an exposed location. Preserve recipes, inventories, automation, paid construction materials, formation and existing worlds. Initial scope: item input, primary output, byproduct output and the physical component states needed to access them. Do not redesign pressure, steam, fluid, gear, wear or rendering frameworks. No new generic visible ports or hidden inventory blocks. No automatic migration of all machines.

## Audit evidence

Paths below are relative to src/main/java/com/magneticraft2 unless stated otherwise.

- common/block/stage/stone/PrimitiveFurnaceMultiblock_nogui.java: interactableNoGui transforms the original hit to canonical WEST coordinates, resolves AABB FurnaceZone and accesses slots 0/1/2/3 (material/fuel/product/byproduct). Face is logged but not used to filter zones. One-item insertion, empty-hand retrieval, creative handling and sync already exist.
- common/block/stage/stone/PrimitiveStorageCellarMultiblock.java: same hit helper, shelf/wall/slot selection. Demonstrates multiple physical inventory locations.
- common/block/stage/stone/Primitive_anvilBlock.java: use inserts a copper ingot, hammers workpiece or retrieves it. Primitive_anvilEntity persists and synchronizes workpiece. This is a useful direct-interaction reference, not a multiblock routing implementation.
- common/block/stage/iron/IronServiceHatchBlock.java (V3 branch): vanilla TrapDoorBlock provides actual open state, collision, hinge, waterlogging and redstone behavior without a block entity. Reuse for genuine standalone hatches where appropriate; do not assume it solves arbitrary animated formed-cell doors.
- common/block/general/Multiblockfiller.java: use resolves owner, may open menu, forwards original BlockHitResult with controller position to block interaction; special PASS for boiler service fitting items. V3 must preserve nonparticipating behavior and distinguish consumed, denied and unmatched hits. Do not blindly fall through after a blocked V3 action.
- common/blockentity/general/Multiblockfiller_tile.java (V3 branch): owner coordinates, baked model ID and local collision/selection snapshots; existing side-tuyere pressure/gas delegation is a precedent for item capability routing. Steam branch adds boiler native-geometry migration queue; preserve it.
- common/systems/Multiblocking/core/MultiblockController.java (V3 branch): formation records original states, replaces ordinary cells with fillers, retains IMultiblockModule cells; destroyStructure deactivates modules, returns original paid blocks and clears ledger. It does not explicitly reset isFormed in that method. Do not rely solely on that flag for stale capability safety. BaseBlockEntityMagneticraft2.onDestroy drops inventory before structure teardown. Audit all destruction entry points before implementation.
- common/systems/Multiblocking/core/MultiblockRenderParts.java: assigns baked cell geometry and collision/selection, validates opt-in AIR anchors and skips real module cells. Keep Steam-specific changes intact.
- common/blockentity/stage/copper/MultiblockItemPortBlockEntity.java: forwards directly to controller itemHandler; four modes INPUT, COMBINED_OUTPUT, PRIMARY_OUTPUT, BYPRODUCT_OUTPUT. Machine-specific slot mapping and recipe filters are duplicated across manual and automated paths. Legacy capability ignores side; onDeactivate changes formed flag, while invalidateCaps invalidates optional. Retort byproduct port also delegates FLUID_HANDLER: do not remove or alter this path.
- common/blockentity/stage/copper/MechanicalTransferArmBlockEntity.java: getHandler tries side.getOpposite(), then null side, then vanilla container wrappers. Simulated extraction precedes real extraction; destination uses insertItem remainder. Strict V3 null-side policy must not be bypassed.
- common/systems/GEAR/ItemBeltConnectionManager.java and ConveyorRollerBlockEntity.java: belt cargo is not IItemHandler; arm uses dedicated belt operations. No direct item-handler transfer found in these two inspected files; wider integrations still require verification.
- common/blockentity/stage/steel/SteelProcessBlockEntity.java (V3 branch): existing R05/R06 profile selection, controller inventory slots 0/3/4 input, 1 product, 2 slag; public controller item capability deliberately denied. Existing interactableNoGui handles separate fuel queue, empty-hand sneak retrieval and inspection. Preserve fallback only at intended locations; denied hatch interactions cannot become fuel insertion. Existing recipe reservations and output capacity checks stay authoritative.
- common/systems/Multiblocking/json/MultiblockInput.java and MultiblockOutput.java (V3 branch): existing fields slot/type/allowedItems/size, no spatial fields. Default-branch search found getters only in settings and codec, not proof of exhaustive absence. Keep these fields unchanged; optional spatial interactions are a distinct concern.
- client/animation/AnimationFrame.java and MachineVisualRenderer.java (V3 branch): immutable client presentation frame carries real synchronized angles, state flags, integer/scalar/item channels; scalar channels normalized 0..1. Existing visual bindings are not gameplay logic. docs/json-animation-scene-graph.md and docs/json-animation-motion-tracks.md confirm limited state conditions and typed inputs. No arbitrary door-state gameplay contract was established by this inspection.
- compatibility/JEI/MultiblockJeiRecipe.java (V3 branch): Steel recipe display derives inputs, product and slag from SteelProcessRecipe, not physical port inventory. Keep recipe adapter intact. Full construction preview and JEI registration audit remains required.
- src/main/resources/assets/magneticraft2/patchouli_books/world_of_magneticraft/en_us/entries/steelage.json (V3 branch): construction patterns explicitly name legacy ports. Update only when an approved blueprint changes, together with all orientations and construction preview tests.

## Proposed contract

Use an optional interactions section in existing MultiblockSettings / MultiblockDataCodec, default empty. Retain existing inputs/outputs. Compile validated immutable definitions once per datapack reload/formation, indexed by cell and face, not per tick. The exact JSON schema below is proposed, not frozen.

Definitions reference named controller endpoints rather than raw slots. Controller owns endpoint policy, ingredient acceptance, insert/extract rights, quantities and sync. Legacy adapters remain unchanged initially. Manual actions and automation share endpoint semantics but have independent spatial access. Use separate explicit manual regions and automation faces. Multiple manual regions per cell are allowed; ambiguous automation endpoints on one face are rejected unless a deliberate composite policy is later approved.

Example (illustrative, not R06 coordinates):
```json
{
  "settings": {
    "interactions": [
      {
        "id": "charging_handle",
        "action": "toggle_component",
        "component": "charging_door",
        "manual": [{"cell": [0,1,0], "bounds": [2,2,2,14,14,14], "faces": ["west"]}]
      },
      {
        "id": "charging_chamber",
        "action": "item_access",
        "endpoint": "material_input",
        "manual": [{"cell": [0,1,0], "bounds": [2,2,2,14,14,14], "faces": ["west"], "requires": {"charging_door":"open"}}],
        "automation": [{"cell": [0,2,0], "faces": ["up"]}]
      }
    ]
  }
}
```
The handle/chamber example deliberately requires a state-dependent non-overlap rule: the closed handle region and open handle region must be authored separately or transformed by approved component pose; the example is not a valid complete machine definition. Never resolve ambiguous overlapping active actions by arbitrary JSON order.

Use controller-relative canonical WEST cell offsets; use local 0..16 bounds for manual boxes; convert fractional coordinates through MultiblockHitHelper. Rotate integer cell centers and face normals consistently, not integer corners with the fractional 1-x transform. Existing four-facing blueprint files must resolve to one consistent convention; avoid double rotation. Validate against formed cells, not merely bounding dimensions. Reject unknown endpoint/component IDs, unsupported state, invalid/NaN bounds, empty faces, conflicting active regions, unsupported cells, duplicate IDs and ambiguous automation. A data reload must not silently reinterpret an existing formed machine: retain validated active layout identity or fail closed until explicit compatible rebinding.

## Stateful moving components

Controller owns persisted logical state (initially open/closed, optionally transition state if animation needs it). Server approves toggle, checks machine policy, updates state and synchronizes through existing update packets. Client animation consumes synchronized state through an explicitly typed visual binding; resource packs cannot authorize access. No client-only animation clock may determine inventory permissions. Reuse existing animation scene graph and item channels; add the smallest typed state-driven motion extension only if current tracks cannot express door travel.

Use baked static machine geometry plus separately rendered moving component; never duplicate closed door in baked geometry. Define cached open/closed selection and collision shapes per affected cell; update only on state changes. Server and client must agree on accessible pose. For transitions, deny chamber interaction until open pose is valid; closing must not trap players or create phantom collision. An opened handle must remain reachable. No per-frame voxel rebuilding or hidden collision workarounds. Doors that swing outside owning cell require explicit geometry/ownership validation. Prefer an initial compact single-cell door design if compatible with accepted R06. Do not alter R06 without review.

No universal rule that opening halts processing or enables automation: machine policy decides. Initial prototype preserves current processing; any door/heat interlock needs separate gameplay approval. A closed manual hatch may coexist with independent permanent automation connection. If automation shares a gated aperture it must obey the same state policy.

## Routing and lifecycle

Player hit -> existing owner resolution -> verify loaded, formed controller and cell membership -> resolve transformed hit, face and active state -> dispatch action -> server inventory/component update -> existing sync. Explicit outcome: unmatched allows approved legacy fallback, matched denied consumes without mutating, matched handled consumes. Preserve offhand/creative semantics and avoid duplicate processing from both hands.

Automation -> existing filler getCapability(ITEM_HANDLER, side) -> verify declared cell/face -> cached restricted handler. No capability for null side in strict V3 unless an explicitly reviewed safe unsided endpoint is needed. No raw controller handler exposure. Existing pressure and fluid branches unchanged. Handler must revalidate current owner identity, formation generation, cell ownership, loaded state, and access condition on every operation; simulate must not mutate. Cache wrappers per active endpoint/face; do not allocate for every request. Invalidate before teardown, on cell/controller unload, rebind and removal. Old resolved handler must fail closed even after LazyOptional invalidation. Do not force chunk loads; validate membership using existing ledger and identity token, not position alone. Establish capability revival after controller reload without scanning or loading all cells; test cached neighbor integrations. Reuse existing block entities; no new ticking proxy per cell.

## Migration and prototype

Choose Steel Coke Oven provisionally: accepted R06 profile, two item endpoints, no AIR. Keep recipes, inventory NBT, fuel queue, material costs, formation and legacy port IDs intact. First build a small opt-in test of region lookup/debug and state gate, then integrate physical door and item endpoints. Do not make a new construction requirement without approval. For old formed layouts preserve legacy behavior, ledger and port ownership. New layout migration requires explicit version/identity, approved costs and coordinated Patchouli/JEI/model/voxel updates. No silent in-place conversion or duplicate endpoint exposure. Coke Oven does not test byproduct separation; a second three-endpoint test fixture or approved machine is necessary before claiming general completion.

Alternatives rejected provisionally: universal visible port variants preserve visual coupling; raw slot JSON couples models to internals; a new interaction/animation engine duplicates established infrastructure; wholesale legacy refactor increases regression risk. Existing port handlers can later share endpoint helpers incrementally once behavior parity is demonstrated.

## Milestones and acceptance

1. Review contract and resolve remaining audit questions below.
2. Optional validated region definitions, pure coordinate tests and DevMode debugger using Primitive Furnace debug pattern. No machine migrations.
3. Stateful physical door with persistent state, synchronized selection/collision and animation. Verify all four orientations, closed/open/transition hit behavior, reload and two clients.
4. Controller endpoint adapters, manual transfer, face-restricted automation and invalidation. Test simulate, invalid inputs, full inventory, wrong face, null side, cached stale handlers, simultaneous automation/manual, chunk boundaries, teardown and reformation.
5. Coke Oven integration preserving R06 and existing fuel/recipe behavior; then byproduct fixture. Test hoppers, arm, belt-arm transfers, old worlds, inventory conservation, Patchouli and JEI.
6. Gradle build, dedicated server startup, in-game visual acceptance, multiplayer, large factory performance comparison. No merge-ready declaration without evidence.

Outstanding audit before implementation: full animation loader/schema and renderer pose integration for state-driven motion; all teardown/removal/unload paths and controller identity persistence; full JEI construction preview/registration; actual R06 model and voxel cell accessibility; wider automation consumers and reload behavior. Confirm current branch source identity and review concrete schema before coding. No tests run, no runtime claims, no gameplay changes in this document.
