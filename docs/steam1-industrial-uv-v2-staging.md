# Steam I industrial integration staging — 2026-12-11

PR #19 remains draft. The user confirmed the existing JSON prototype renders and moves in-game. The original 461-part industrial package was supplied again, and its geometry, cleaned Blockbench file and statistics passed the source manifest hash checks. Nothing in the active runtime, saved data or blueprint has been changed in this increment.

## Reproduce the UV staging export

From repository root, with the original supplied ZIP:

    python3 tools/steam-age/export_steam_uv_preview.py /path/to/Steam_I_Industrial_Prototype.zip /path/to/empty/staging
    node tools/steam-age/check_industrial_ownership.mjs /path/to/empty/staging

The UV exporter uses the original exporter's rigid transforms and validates mesh v1. One sprite repeat per block in an orthonormal face-plane frame: clip at UV tile boundaries before clipping to V2 block cells, carrying the UV coordinates through the cuts. No geometry rescaling. Existing dark iron/iron aliases are provisional; this is not final authored texturing. Projection seams, especially curved faces, need visual review.

Executed offline against the supplied archive with equivalent existing exporter helpers: 8,510 source triangles, 8,314 valid source triangles; component output fixed 11,521, crank 3,856, rod 598, slider 829. 312 model JSON files, including 77 static meshes per orientation. Static triangle totals S/E/N/W = 12,027/12,022/12,014/12,016. Static surface area differs by at most 1.8e-8 block^2. Max component edge-length versus UV-length absolute error = 4.07e-7 blocks, max reference pose round-trip error = 1.18e-7 blocks. Microscopic float32 slivers are counted/discarded explicitly. Tiling increases moving triangle count, so FPS must be measured, not presumed.

## Ownership and collision

All 308 actual rotated cell positions/file names were checked; current four blueprints have 65 filler owners, one controller, one inlet, one output, and nine unowned required air cells each. Adding nine anchors to each current blueprint makes 74 filler cells and three special owners; special owners still need separate runtime wiring. This is a candidate only: recalculate after inlet relocation and collision integration.

A separate candidate profile merges a conservative one-model-pixel occupancy union (fixed source AABBs and analytic swept moving-part bounds) into 235 boxes; the source profile limit is 512. The merge exactly covers the sampled occupancy grid without overlap; Minecraft voxel compilation, local NBT limits, module collision, and in-game precision have not been verified. This is not a new FCL result.

## Port integration candidates — not accepted or activated

- Inlet: retain the original chest and elbow, replace only the terminal pipe section from original seam (1.25,3.6875,0.5) to grid-centred boundary port (1.5,3.5,0). Candidate hollow tube uses two 75-degree bends and a short straight section; bore radius 0.09375, outer radius 0.15625; 496 triangles, matches all 16 seam vertices within 1.09e-7 blocks. Broadphase against retained fixed source convex pieces produced zero overlapping AABB pairs. Terminal bolt redesign, self-intersection check, clean-mesh splice and module/blueprint wiring remain outstanding.
- Output: fixed original axis Y=2.125/Z=5.25, Gear V2 axis Y=2.5/Z=5.5, separation 0.4506939094 blocks. Two equal 12-tooth spur profiles at pitch radius 0.2253469547, 25-degree pressure angle and explicit backlash are a possible in-envelope reversing 1:1 transmission in the axial band X=4.9375..5.0. Offline planar polygon check: 1,201 sampled relative angles over one tooth period, zero overlap area, estimated contact ratio 1.087, root-to-input shaft radial margin 0.00498 blocks. This is a design candidate, not an accepted mechanical solution: the thin face width and small hub clearance, full 3D assembly, attachment, bearings, load and reversed rotation binding require review. Do not shift the accepted shaft or silently extend the machine envelope.

## Review and outstanding work

A separate Minecraft 1.20.1 client resource-pack preview overrides only the animation model IDs to display the unchanged industrial source geometry with provisional UVs; it preserves the prior animation mechanism. It intentionally retains the legacy actual module housings and collision. It is not a gameplay fix and must not be used to approve port alignment. Disable it to return to the existing appearance. Static whole-body BER is still in use during this visual-only test; do not activate the split and whole body simultaneously.

The generated assets, numerical reports and the candidate tools are supplied as a local staging ZIP, not checked into the repository. The local container cannot resolve github.com for a checkout/build. The UV exporter is checked in so it can be reproduced from the original source archive. The visual review ZIP and staging ZIP passed archive integrity tests. No ForgeGradle compile, in-game bake, load/save, multiplayer, or FPS measurement was performed this turn. Next: verify review pack geometry/motion/UV/F3+T, resolve and validate physical port assemblies, then implement the versioned formed-state model ownership, real module collision/selection, updated blueprint and Patchouli, and legacy save compatibility before activating production industrial models.


## Visual review V2 follow-up

Player screenshot showed excessive high-contrast dark iron texture noise and a missing crank model. The log identified JsonMeshLoader degenerate triangle 2240. Reproduced on the original review pack: crank triangles 2240, 2623 and 2817 fail actual Java float subtraction/cross-product semantics although the original Python double subtraction check passed. The UV exporter now checks both loader arithmetic and identity-bake float arithmetic, rejects non-microscopic failures, and accounts for discarded slivers. The runtime loader and its validation threshold are unchanged.

Regenerated all 312 staging model JSONs locally; 64,880 triangles passed a standalone Java reproduction of the loader's float subtraction, normal, winding and identity-bake cross-product checks. Same 77 static cells per facing. This is not a Forge build or a full Minecraft bake test.

Visual review V2 is a separate client resource pack, not a production asset activation. The original source GLB has 22 retained material categories and matching triangle counts; its hash matched the supplied manifest. Transformed GLB triangle corner coordinates were matched to all 8,314 valid Blockbench source triangles at the reference pose, maximum matching error 3.02e-7 blocks, no ambiguous material matches. The review pack uses those original category assignments and provisional 16x16 low-contrast textures based on the original neutral material palette, retaining UV density and kinematics. Three microscopic crank triangles removed, approximately 2.75e-10 block^2 surface area before Java rounding. All 16,801 review pack triangles passed the same standalone Java arithmetic checks. The review palette generation and GLB mapping were performed locally; they are not yet committed as a reproducible repository pipeline. The staging exporter still produces its earlier two-material preview. Do not confuse these two assets.

Player should disable V1, enable V2, reload resources, confirm crank renders/moves and review texture readability. Actual Forge compilation, game bake, final materials, port alignment, collision, performance and permanent activation remain unverified. The unrelated primitive_storagecellar_west missing minecraft:room1 reference is out of scope.
