> **Superseded geometry:** the enclosed transmission described below is historical. See [the corrected source-model integration](steam1-physical-source-integration.md) for the accepted exposed gear pair and current assets.

# Steam I industrial physical integration — local test patch

Baseline: Steel Age PR #19, `f63203450756a93214e18bb64381c685bec4be2b`.

This increment resolves the duplicate real/prototype ports in the prior client-only
review pack. It is a source implementation candidate, not an accepted production
release. The old preview resource packs must be disabled when testing.

## Physical connections

Canonical SOUTH coordinates use the source 5 x 4 x 7 envelope, with controller
at source cell (2,0,0). The original cylinder, 1-block stroke, 2.5-block rod,
0.5-block crank throw, crosshead guides, 3.25-block flywheel and crank axis
remain unchanged. Only the terminal steam-inlet pipe and external crank coupling
geometry are replaced. The source GLB material categories are retained from V2;
reference-quality textures are still outstanding.

- Real inlet moves from controller-relative (-2,2,1) to (-1,3,0). Its facing is
  the machine's opposite direction, e.g. NORTH on a SOUTH engine. Pipe endpoint
  is centred at source (1.5,3.5,0), connected to the existing steam chest elbow
  by a hollow offset transition. Original seam matches; the transition is
  internal to the engine envelope. The former side inlet cell becomes air in
  the unformed blueprint; an air proxy may own geometry after formation.
- Exhaust is the lower front opening at source (2.75,1.25,0), not another
  functional inlet. The existing consumed-steam cloud particle is emitted just
  beyond that mouth, rotated into the actual facing; no new pressure network.
- Real Gear V2 output stays in controller-relative (+2,2,5). Its face centre
  is source (5,2.5,5.5). The original crankshaft remains at Y=2.125/Z=5.25.
  A 12T/12T reversing 1:1 spur pair, inside an enclosed offset drive, connects
  these axes. The old external coupling/flange/bolts beyond X=4.8125 are
  replaced, rather than displacing the crankshaft. The drive has a rear plate,
  blind rear output bearing, front bearing plate, shell and front collar.
  The gear face width is 0.09375 blocks; the square two-pixel tip aligns with
  the existing Steel Shaft. The small drive's mechanical strength has not
  been load/stress validated. Its enclosure is real modeled geometry, not an
  extra overlay. Enclosed teeth are generated and checked offline, but not
  submitted to the runtime renderer; the visible shaft tip is animated.

The existing SteamNetworkManager, Gear V2 source and pressure/torque accounting
are unchanged. Gear angles are measured on the positive world axis; the client
converts to the engine-local X axis and reverses the crank angle for the physical
1:1 drive. The output tip uses the same authoritative angle as the external
shaft; no additional simulation/clock. The original slider-crank phase and
mechanism dimensions are retained.

## Static Voxel V2 ownership and compatibility

All four rotated static bodies are divided into 77 block-local model JSONs each.
The real inlet, output and controller block states select their own baked local
mesh directly. All other static cells are selected through the existing
MultiblockRenderParts / filler model-data path. No full fixed body is included
in the new controller BER. The legacy prototype models and animation scene stay
available. 35 required-air anchors per facing cover static/swept geometry;
all 84 paid blocks and the 5 x 4 x 7 footprint remain unchanged. The new
conservative one-pixel-grid Voxel V2 profile contains 243 merged boxes. The two
real module cells use cached local shapes derived from the same shipped profile.
The new static meshes and conservative voxel approximation do not establish
perfect collision fidelity; verify selection and movement in game.

A new `industrial` blockstate property defaults to false. Existing formed
structures retain their previous saved filler keys, collision snapshots, inlet
location, exhaust behavior and animation scene. New formations using the new
voxel profile opt into the new geometry. The four blueprint IDs are preserved;
their new formation layouts and Patchouli Visualize now require the upper-front
inlet. Dismantle/reform a legacy engine to upgrade; no automatic save migration
is attempted. Test on a backed-up world. New formed machines must not be loaded
with an older build that lacks the new models/states/profile.

## Offline verification

- 8,314 valid source triangles matched to the original material labels.
- Terminal inlet and output geometry spliced/replaced: 354 fixed and 238 crank
  source triangles removed in the explicitly scoped terminal regions.
- Original inlet seam edge parity checked; prior conservative source-hull
  broadphase reported no overlaps with retained inlet-neighbor parts. Full
  pipe self-intersection/manifold and whole-assembly FCL tests remain pending.
- 1,201 sampled relative gear angles across a tooth period: zero planar overlap;
  swept tip disks fit the housing interior, shafts clear the bore apertures,
  housing bounds exclude retained fixed source parts, and the original journal
  fits the rear bore. These checks are not a physical strength calculation or
  a full continuous 3D assembly sweep.
- 312 native mesh JSONs (308 static + 4 moving); 58,541 triangles passed the
  independent Java reproduction of loader and identity-bake arithmetic.
  Static surface area preserved across four splits; UV density validation passed.
- 243 nonoverlapping merged boxes reproduce the conservative occupancy grid.
- Exact source edit anchors inspected against PR #19. Local plan-generation
  fixture validates four rotated layouts, block counts, model ownership and
  references. This is not a full checkout compile or runtime test.

## Reproduction

The packaged generated models are ready to use after applying the local patch.
To regenerate in an empty staging directory, use the original industrial ZIP
and V2 resource pack (only its textures are reused):

    python3 tools/steam-age/export_steam_integrated.py ORIGINAL.zip REVIEW_V2.zip /tmp/steam-integrated
    java tools/steam-age/CheckMeshFloat.java /tmp/steam-integrated/triangles.bin

Python needs numpy, scipy and shapely >=2.1; the existing committed mesh/UV
exporters provide shared helpers. The generation tool writes a staging tree,
not the live repository. Do not copy over legacy model IDs. The source hashes
and numerical report are provided in the local patch bundle.

## In-game acceptance checklist

1. Run `./gradlew build` (JDK17); no missing model, mesh, animation or voxel errors.
2. Disable both previous Steam I preview resource packs. Back up the test world.
3. Form a fresh 5 x 4 x 7 engine using the updated Patchouli pattern. Try all
   four orientations and ensure JEI/Patchouli agree with formation.
4. Check upper inlet aligns with an actual Steam Pipe; lower exhaust must vent
   at its true mouth. Verify no second old inlet housing remains.
5. Connect Steel Shaft to the real centred output; inspect the bearing/gearbox
   transition. No detached false shaft or housing; check rotation direction,
   phase and square shaft connection under load, then stall/overload/recovery.
6. Stop and restart steam supply; check consumption and pressure remain valid.
7. F3+T, save/reload, walk around all sides, inspect collision/selection and
   chunk boundaries. Confirm old formed engines still operate as before.
8. Break the controller, inlet, output and a filler on separate test engines;
   verify exactly 84 paid blocks returned in total, air proxies disappear,
   and the Gear V2 network disconnects. Test a dedicated server and two clients.
9. Compare FPS at identical camera positions and with multiple running engines.

Full ForgeGradle compilation is unverified: the tool environment could not
resolve github.com for a checkout. Final art, actual model bake, runtime,
multiplayer, performance, full 3D geometry collision and load suitability remain
open. Do not merge PR #19 until acceptance is established.
