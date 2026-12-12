# Steam I Minecraft-style source integration — 2026-12-12

Supersedes the geometry in commit f7df32c63a242810d97a0d832c2b7f029c651248. Source: Steam_I_Minecraft_Style_Prototype.zip, 105 listed hashes verified. Its accepted physical geometry matches the previous source archive byte for byte. Mechanical interfaces, 84 paid blocks, 35 air anchors per facing, all 79 static cells per facing and all 93 collision cell positions remain unchanged. Eight-tooth exposed gear pair retains 1:1 counter-rotation and four-pixel face width. No changes to simulation, animation channels, port block states or blueprint.

## Reproduction
From repository root, extract the source archive, then run:

    python3 tools/steam-age/export_steam_style.py /path/to/Steam_I_Minecraft_Style_Prototype /path/to/empty/staging
    python3 tools/steam-age/check_steam_style_gears.py /path/to/Steam_I_Minecraft_Style_Prototype
    java tools/steam-age/CheckMeshFloat.java /path/to/empty/staging/triangles.bin

Exporter uses existing UV and mesh-v1 helpers. Fixed body retains original UV lattice; moving parts use a translated UV lattice (U +0.371, V +0.419 tile units), keeping intermediate transforms in double precision until final quantization. This avoids near-coincident UV cuts that failed winding validation on the revised source. No geometry offsets, density scaling, loader changes or relaxed validation. Original 22 material aliases and provisional textures unchanged.

Source moving triangles 6,582 -> 2,878. Actual native moving triangles 13,398 -> 4,397 (67.18% reduction). Native static SOUTH 12,465 -> 11,675; EAST 12,460 -> 11,673; NORTH 12,450 -> 11,663; WEST 12,452 -> 11,664. All 51,072 exported triangles passed the standalone Java arithmetic reproduction. 72,020 analytic transform comparisons passed. Independently checked 69 protected source pieces unchanged; 3,601 planar gear-profile samples zero overlap, minimum gap 0.0009895791 blocks. Supplied FCL reports no unexpected collisions; FCL unavailable for independent rerun. Approximate tooth flanks do not certify physical torque capacity. Inlet ring and shaft mating areas checked on exported mesh.

Regenerated 248 conservative collision boxes and module-local collision/selection shapes; all existing cell keys remain valid. Collision is conservative swept occupancy, not exact moving surface collision. Previously formed industrial engines persist old collision shapes; dismantle and form a new engine for testing. Disable earlier review resource packs. F3 industrial=true and SteamEngineVoxelProfile=magneticraft2:steam_engine_integrated. Verify both ports, gear engagement/counter-rotation, exhaust, drive under load, all facings, save/reload, F3+T and FPS against previous version. Final artistic textures, Forge compilation and in-game acceptance are unverified. No inertia or electrical generation added.
