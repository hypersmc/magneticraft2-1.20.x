> **Superseded geometry:** see [Minecraft-style integration](steam1-minecraft-style-integration.md) for the revised source model, simpler transmission and current native assets. The physical interfaces remain unchanged.

# Steam I — corrected source-model integration

Supersedes the terminal enclosed offset-drive geometry in `docs/steam1-integrated-ports.md` and the previous procedural `export_steam_integrated.py` output. Source: `Steam_I_Physical_Connection_Correction.zip`, reviewed source supplied by the project owner. Archive SHA-256: `d759c4a1e83868cd5438a79ce00b4ceb776b5a3298f9fad297e2f08be943af0c`. All 68 manifest entries verified; original ZIP is retained separately, not added to the runtime resource tree. The exact source connection contract, mechanical reports and export report are in `docs/steam1-physical-source/`.

## Geometry and integration

- Use the cleaned, material-tagged Blockbench meshes directly at their 60-degree reference pose. Preserve the existing slider-crank animation role transforms, including the -90 degree crank reference phase. The OUTPUT group is inverse-posed around the standard gear axis and uses the existing real output angle; the CRANK group uses its negative. Both gears are visible, counter-rotating 12-tooth members. No synthesized transmission, hidden coupling, or renderer-position workaround.
- Original crank axis (Y=2.125, Z=5.25), 1-block stroke, 2.5-block rod, 0.5-block throw and 3.25-block flywheel unchanged. Output axis (Y=2.5, Z=5.5), 2x2 pixel shaft at source X=5. The inlet frame is 8x8 pixels with a 6x6 opening at source Z=0, centred on (X=1.5,Y=3.5). The atmospheric exhaust remains distinct at (2.75,1.25,0). Source origin is controller cell (2,0,0).
- The previous real inlet/output block positions, outward faces, 84 paid construction blocks, 35 required air anchors per facing, 93 occupied collision cells, and 5x4x7 envelope are unchanged. Static meshes are split into 79 cells per facing; two added static support cells in each facing already have paid panel/filler owners. The real controller and modules own their respective static cells exactly once; the controller BER renders only the four moving groups. No general Gear V2 or gameplay-rule changes.
- Voxel V2 collision/selection regenerated from conservative per-piece swept bounds at one-model-pixel resolution (243 merged boxes). Module-local shapes are regenerated from this profile. These are conservative proxies, not exact concave collision or continuous swept-solid proof.
- The existing 22 provisional material textures are retained, and the original face categories are used directly. UV clipping retains one texture repeat per block. Final pixel-art texture authoring is out of scope. Compact decimal vertex serialization preserves the exact loader float32 values; no precision loss from JSON shortening.

## Reproduction

Extract the reviewed source archive and run from repository root (Python with numpy and shapely):

    python3 tools/steam-age/export_steam_corrected.py /path/to/Steam_I_Physical_Connection_Correction /path/to/empty/output
    python3 tools/steam-age/check_steam_corrected_gears.py /path/to/Steam_I_Physical_Connection_Correction
    java tools/steam-age/CheckMeshFloat.java /path/to/output/triangles.bin

The exporter writes resource files under `output/src/main/resources`, `integration_report.json` and the Java arithmetic test input. It deliberately does not install code or alter the source archive. Static selector inventory and module shapes must match the generated cell lists/profile, as checked for this commit. No old procedural coupling exporter is invoked.

## Verification

Source reports: 3,601 FCL sampled poses, zero unexpected penetrations, 181 evaluated Blender frames, unchanged 22 material categories. The supplied full FCL/Blender tests were not rerun in this environment (FCL/Blender unavailable). Independently rechecked all 68 source hashes, 110 protected exact source parts, 3,601 planar gear positions with zero tooth overlap and positive gap, actual inlet and shaft terminal surface bounds and areas, 72,020 rigid-transform comparisons (max error 6.28e-15 blocks), and 63,225 exported triangle loader/identity-bake arithmetic checks in Java. 320 mesh JSONs (316 static, four moving). Max UV edge-length error 2.39e-7 blocks. The Forge build and in-game model bake remain unverified: local Git checkout is blocked by DNS. These are not measurements of runtime FPS or stress/load capacity.

The exposed pair raises moving triangle count from 5,098 to 13,398 per engine before conversion to baked quads. Static geometry stays chunk-baked; benchmark actual FPS before acceptance. Do not silently simplify approved gear teeth or change the source geometry to improve performance.

## Test and save compatibility

This updates the previous industrial draft geometry in place, keeping resource IDs and legacy non-industrial assets. Existing formed industrial engines from the preceding draft retain saved filler render keys and local voxel snapshots; they must be dismantled and re-formed once to pick up the two new static cell keys and corrected collision snapshots. No automatic world migration is included. Back up the test world first. Disable both older client preview resource packs before testing. Legacy non-industrial formed engines remain untouched until rebuilt; no automatic removal or teleportation of modules.

1. Run `./gradlew build`, then start client and form a fresh engine from the existing Patchouli pattern.
2. In all four facings: check the real upper inlet at the front, actual connected Steam Pipe, lower atmospheric exhaust, single output at the outboard bearing and continuous Steel Shaft connection; no legacy module cubes or detached fake ports.
3. Run under steam pressure and mechanical load; check crank and output counterrotate, both gears mesh, the rod and crosshead move correctly, and the external shaft stays phase-aligned. Check start/stop, overload and interrupted pipe.
4. Check selection/collision, chunk visibility, F3+T, save/reload, teardown/drop conservation and FPS compared with the previous prototype. Dedicated-server/multi-client verification remains pending.
5. Keep PR #19 draft until runtime acceptance and final material work.
