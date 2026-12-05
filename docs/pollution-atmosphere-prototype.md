# Atmospheric pollution — first visual prototype (PR #21)

## Scope
Reuses the original chunk-based SavedData and test pollution block. No real machine emissions, toxic effects, environmental damage, scrubbers, wind or water pollution are enabled yet.

## Server contract
- The original Overworld MGC2_PollutionData file and pollutionMap/x/z/level NBT format remain. Other dimensions now use separate storage. Old cross-dimension or wrongly indexed pollution cannot be identified reliably; existing entries are not silently reinterpreted.
- Nonnegative sparse integer values; 100 is a visual reference, not a hard storage cap.
- Once every 20 game ticks, diffuse from loaded contaminated cells above 100 toward loaded cleaner neighbors, at most 10% per neighbor; simultaneously apply deltas. Unloaded chunks are never requested. Once per 200 ticks, each loaded positive cell loses one unit naturally. These intervals and rates are provisional tuning, not approved gameplay balance.
- Each player receives one 17 x 17 chunk snapshot per second in their own dimension (289 fixed VarInts plus dimension/center/header, normally about 300 bytes payload; up to about 1.5 KB). Entire snapshots replace previous grids; no global per-cell broadcast. Channel protocol version 1.0.1 requires matching updated client/server.
- The existing test block emits 40 units once per second while its actual chunk is below 110. Test emissions only; removal stops emissions but leaves accumulated pollution.

## Client contract
- Bilinear sampling around chunk centers, including negative coordinates; fade between snapshots over 0.8 seconds. Clear on logout/world unload, reject wrong dimensions.
- Air-only fog uses original color luminance and existing distances; preserve underwater/lava/powder-snow, blindness and darkness. Severe pollution approaches 32-block distant visibility where vanilla allows it. Zero/trace contamination does not modify fog.
- Regional soft haze is an approximation, not volumetric scattering. Terrain-anchored cell centers, gentle deterministic drift, feathered procedural triangle fans, depth test and color-only writes, one private batch at AFTER_PARTICLES. No texture stretching, particle entities, custom shaders or per-chunk draw calls.
- Client config in magneticraft2-client.toml: "Pollution graphics" = 0 (off), 1 (fog only), 2 (short 64-block haze), 3 (full 112-block haze, default). The candidate grid is bounded to 9 x 9 or 15 x 15 cells, with terrain caching refreshed at most every 10 game ticks while stationary. At most 225 x 108 vertices per frame, actually reduced by distance/strength. Shader-pack/Fabulous interoperability is unverified.
- Local fog is currently chunk-column based (including caves/height); regional haze is surface-relative and does not model roofs, ventilation or vertical concentrations. Heightmap anchoring, cloud shape, color, density and fade ranges require in-game tuning.

## Acceptance checklist
1. Build with ./gradlew build and start a client and dedicated server with matching JARs.
2. In a fresh creative world, find the existing test pollution block and place it in a chunk well away from origin (also test negative coordinates). Wait several seconds; compare F3 chunk coordinates and visual response.
3. Place several sources in adjacent chunks. Walk across borders and look back from 30–100 blocks away; fog should interpolate, haze should stay over the contaminated area, no rectangular overlay or depth-write occlusion.
4. Remove all sources; observe that emission stops but pollution remains, diffuses and slowly decays. Restart/rejoin without sources; saved pollution should appear within one second.
5. Test water, lava, powder snow, blindness, darkness, day/night, rain, caves, first/third person, camera height, glass, translucent machinery, Fast/Fancy/Fabulous, F3+T and graphics 0/1/2/3.
6. Two clients in different regions and dimensions; teleport, disconnect, rejoin and switch worlds. Only the local dimension's data is visible; no stale smog.
7. Compare FPS and server MSPT with pollution off/on, clean and heavily polluted areas. Profile instead of assuming an improvement.
8. Verify existing machine/gear renders and live menu world startup/teardown are unaffected.

## Status
Source implementation only. Full Forge compilation and in-game visual, multiplayer, persistence and performance tests are pending. The execution environment cannot resolve github.com to clone the repository or obtain Forge dependencies. No claim of merge readiness.

## V2 — depth-aware ray-marched atmosphere

Supersedes the original client fog and billboard contracts above. The screenshot test of V1 showed the uniform vanilla fog ring dominating the effect. V2 removes both pollution fog mutation and billboard rendering entirely. Server persistence, diffusion/decay, test block, synchronization and protocol stay unchanged.

- The existing 17x17 chunk grid is sampled at its centers into a small RGBA8 texture (density, two height bytes, validity). The GPU interpolates between centers. Upload at most once per world tick; terrain sampled at four positions per loaded chunk, cached for 10 ticks. No extra world/chunk loads. Density is bounded by the existing snapshot range, not a new server cap.
- Forge RegisterShadersEvent registers two core shaders using the same API as the hologram shader. AFTER_LEVEL renders before the first-person hand and GUI. Invert the projection and camera-relative view matrix once. Raymarch actual world-space density, bounded by scene depth and quality range. Terrain-relative height envelope and continuous periodic noise give gradual edges and drift. Clear air has zero extinction. Read vanilla fog luminance for color only.
- An independent full-resolution depth copy avoids framebuffer feedback. The first pass writes opacity and 16-bit scene distance to a reduced-resolution RGBA8 target. A second pass uses four depth-weighted taps and straight-alpha composition without writing scene depth or alpha. No per-chunk draw calls, particles, entities, or vanilla fog override. Both passes are fullscreen triangles.
- Existing client setting retains its key and numeric range, but quality 1 is now low-cost custom pollution rather than fog-only: 0 off; 1 quarter-resolution, max 16 steps, 64 blocks; 2 third-resolution, max 28 steps, 96 blocks; 3 half-resolution, max 40 steps, 112 blocks. The actual sample count is bounded by ray length. No GPU passes when the grid has no visible contamination.
- Two offscreen targets are allocated lazily, resized only as needed and released on world exit/disable. On shader registration or Java render failure, disable the effect with a log rather than intentionally falling back to the rejected fog ring. Stencil-enabled or mismatched viewport targets are skipped. No claim of compatibility with shader packs or unusual framebuffer pipelines.
- Tuning (height, extinction, noise, quality) is provisional. This is a lightweight absorption approximation with uniform tint, not full multiple-scattering or sun-shadowed volumetrics. Main depth usually describes opaque surfaces; water/glass/weather/particles and Fabulous rendering require specific visual checks. Chunk height estimates cannot describe every roof/cave/vent. Coarse upsampling may leave clean edges when depth samples disagree, and banding is possible.

### V2 acceptance
1. Run ./gradlew build; start a client, confirm both shaders load (no pollution shader errors), F3+T, resize and switch quality levels.
2. Repeat the original test block scene in fresh air, with 0 and 3. Vanilla distant visibility and sky/fog must match when looking away from contamination. Stand 20–100 blocks away; look toward and away from affected chunks, fly over them, turn in place and cross their borders.
3. Put a solid wall between the camera and contamination, then move behind it and look around the edge. Smog behind the wall must not cover it. Test near gears, ground edges, glass, water, rain, night, underwater, blindness and darkness.
4. Remove sources and watch the volume dissipate; leave/rejoin and dimension change; verify no stale density and no effect in a clean world. Compare render distance and frame time at 0/1/2/3 with clean and dense scenes, including the live title scene.
5. Existing server behavior and network protocol must be unchanged. No real machine sources or gameplay penalties added.

Source prototype; full Forge compilation, shader load/link in Minecraft, framebuffer correctness, visual quality and performance are unverified until tested.

### V2.1 — correct Forge 1.20.1 view-matrix capture
The first player screenshot showed no obvious pollution. Forge's 1.20.1 GameRenderer patch passes the local projection-building PoseStack to AFTER_LEVEL, but LevelRenderer's AFTER_BLOCK_ENTITIES passes the actual world-view PoseStack. The original implementation incorrectly treated both as the same transform. Capture the inverse of projection times view during AFTER_BLOCK_ENTITIES, then consume it once at AFTER_LEVEL (same world and camera). Keep depth sampling and composite after the world is drawn. No change to shader density, colors or gameplay.

F3 now shows the pollution rendering status, raw interpolated local amount, normalized peak in the cached field, count of loaded contaminated cells, shader/snapshot state, and a center-ray/camera-forward dot product (normally near +1, with small deviations from view effects). "Both passes submitted" is CPU-side submission, not proof of correct pixel output. No GPU readback or per-frame logging. A new screenshot with F3 open will distinguish missing snapshot, no loaded pollution, unsupported framebuffer, missing shader/view and apparent successful submission. Shader output and the visual fix still require the player's runtime test.

### V2.2 — F3-only GPU pipeline probe
Player evidence after V2.1: Q3, local 100.3, peak 100/100, 104 loaded polluted cells, center-ray dot 1.000, shaders/snapshot OK and both passes submitted, yet no visible atmosphere. This excludes a missing client snapshot and gross camera-direction mismatch, but does not prove that the GPU wrote correct output. No density or fog tuning is justified yet.

ForgeGui posts CustomizeGuiOverlayEvent.DebugText even when vanilla debug text is off. Gate diagnostics on options.renderDebug. Put the diagnostic lines at the top of the left debug list. On F3 opening (or resource reload), and then at most once every two seconds with F3 open, read the 17x17 GPU field texture and three bottom/center/top screen samples. No readback with F3 closed. The temporary march target is cleared only on probe frames to an alpha-zero sentinel; the shader writes alpha 255 even for zero opacity. Readback uses separate read framebuffer binding and restores it. Explicitly set the required blend state after ShaderInstance.apply (overwrite march; straight-alpha composite), because vanilla rendering can change GL blending independently of cached shader BlendMode.

Interpretation:
- GPU cell R GPU/CPU density, H GPU/CPU relative terrain, A validity, camH camera height relative to min build height. A should be 255 in the loaded player chunk.
- Depth source/copy for each screen point should match.
- R is march opacity (0..255), A is write sentinel (255 means the shader wrote that point), D is encoded scene-distance fraction, delta is max RGB byte difference in the main target before/after composite, P checks the bound GL program and blend enable state.
- A=0 points at missing draw, A=255 and R=0 points at density/depth/ray integration, positive R with zero delta points at composition/target. Positive delta with an unchanged final screenshot suggests a later render stage overwrote the result.
- Probe frames may stall briefly due to synchronous readback; use F3 closed when benchmarking. Compile and runtime verification still pending. No claim that this fixes the invisible smog until GPU/visual evidence is supplied.

### V2.3 — use a client-synchronized terrain heightmap

The player's V2.2 screenshot shows Q3, local pollution 104.0, 114 contaminated loaded cells, correct ray direction (1.000), GPU density 255/255, validity 255, matching copied depth, both program/blend checks OK, and written alpha 255 at all three probe points. However, the GPU/CPU relative terrain height is 0/0, camera height is 123.0, and all three ray-march opacities are zero. The fragment shader rejects heights above the terrain envelope (36 blocks). Vanilla F3 shows real client surface/motion-blocking height at about Y=55. The renderer queried MOTION_BLOCKING_NO_LEAVES, a LIVE_WORLD heightmap that is not included in the server-to-client heightmap packet. Its uninitialized value placed the terrain anchor at min build height.

Use MOTION_BLOCKING, a CLIENT heightmap transmitted in the chunk packet, for the existing four-point cached terrain sampling. This is a source-level correction, not a compensating offset, density increase, or shader rewrite. The motion-blocking map may include leaves/roofs; the existing four-point minimum remains a coarse terrain estimate. More accurate canopy/ventilation handling is not part of this fix.

Regression: In the same flat desert scene, F3 should report a GPU/CPU H value around 119–120 relative to min Y=-64 (exact value depends on terrain and heightmap convention), rather than 0. With camH 123 and nonzero pollution, rays passing through the field should now yield positive R and, where opacity is nonzero and the target differs in color, positive RGB delta. Sky rays above the layer and nearby occluded surfaces may correctly remain clear. Then close F3, verify smog is visible, check from outside and above, and confirm clean-air and off-setting behavior. Compilation, final visual appearance, FPS and occlusion remain unverified until the new commit is run.

### V2.4 — artifact-first depth-edge resolve

Player screenshots demonstrate visible terrain-relative smog, but black and bright speckles along distant machinery silhouettes. The old composite returned alpha=0 if all four depth taps were rejected, leaving entirely clear pixels on objects too thin for the reduced-resolution buffer. Substituting a merely nearest-depth 3x3 sample can still include polluted air behind an occluder. Use a stronger correction rather than relaxing that guard: ordinary pixels use bilinear 2x2 reconstruction; if any contributing tap is unwritten or differs in ray distance by more than max(0.35 block, 2% of full-resolution distance), re-integrate the exact full-resolution ray bounded by its own depth. The actual density function, extinction 0.085, optical-depth limit, height envelope, noise, color, quality divisors, max sample counts and range stay unchanged. Both shaders import the same GLSL include and receive the same ray uniforms. Clear the small offscreen march target to RGBA zero every frame; alpha=1 marks a valid march result. No clear-air holes by design when no coarse sample is suitable. No server/gameplay changes.

Offline verification: expanded the namespaced Forge shader import in an EGL/Mesa llvmpipe OpenGL 4.5 core test (GLSL 150). Both shader programs compiled and linked. Tested synthetic depth textures with thin one-/two-pixel foreground silhouettes at 64x48 and 65x49, a near clean wall in front of distant pollution, a flat depth surface and a zero-density field, using a full-resolution march as reference. The old resolve (CPU reconstruction of its formula from the actual coarse GPU buffer) produced 64 and 49 false-clear pixels in the two thin-silhouette cases; the new GPU resolve produced zero. Maximum opacity byte errors on thin foreground geometry fell from 174 to 0 and 155 to 1 respectively. The clean wall remained zero opacity; the zero-density field remained zero everywhere. Smooth-region errors remain possible (the synthetic wall case had a max error of 17 bytes elsewhere). This is not a Minecraft integration or hardware-performance test. Edge-heavy scenes can cost more GPU work because some full-resolution pixels perform up to the existing per-quality ray budget; the fallback rate depends on depth complexity. The 2% threshold is provisional and may need profiling/tuning.

In-game regression: rebuild, F3+T, revisit the same dense desert, stand still then slowly pan past gears/shafts/belts, walk toward/away from thin silhouettes, check a clean foreground wall with pollution behind it, look across sky/ground edges and from above. Compare frame times Q1/Q2/Q3 and off, with F3 closed. Confirm no density/color change apart from correction of erroneous pixels, and test transparent blocks/particles and resize. Full Forge build and real visual/performance acceptance remain pending.
