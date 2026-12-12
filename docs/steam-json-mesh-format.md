# Magneticraft2 JSON mesh format v1 and Steam I migration

## Scope and compatibility

First increment of the approved JSON geometry migration, on Steel Age PR #19. The active Steam I temporary prototype now uses four self-contained indexed JSON baked models with the new client-only `magneticraft2:mesh` loader. Its model IDs, component transforms, phase, slider-crank solver, Gear V2 source, physical modules, recipes, blueprints, Voxel V2 profile and NBT remain unchanged. The four obsolete runtime OBJ/MTL pairs are removed; the current static body is deliberately still a controller BER component until the industrial geometry has valid block-local ownership. No change to machine logic or saves.

The old OBJ materials had Ka=1 1 1 with Forge's default emissive ambient behavior. The converted temporary models explicitly use `lighting: "unlit"` and their original center UV sample, so this migration does not silently change the old preview lighting. Ordinary new mesh models default to normal world lighting; no final UV or material work is claimed.

## Format

A model JSON contains `"loader":"magneticraft2:mesh"`, `mesh_format:1`, `units:"blocks"`, `space:"block"|"component"`, optional `lighting:"normal"|"unlit"`, normal Minecraft `textures` aliases (including particle), an indexed `vertices` array of [x,y,z,u,v,nx,ny,nz] records and `triangles` records [textureAlias,a,b,c]. Vertex coordinates are corner-relative block units, not model pixels; UVs are normalized top-left sprite coordinates. Use outward winding and explicit unit normals. A block-local mesh is confined to 0..1 on all axes before and after the model/root transform; a component mesh allows +/-64 block coordinates for real animated assemblies. Limits: 65,536 vertices and 32,768 triangles per model. Empty/invalid arrays, nonfinite values, invalid indices, nonunit normals, incorrect winding, degenerate/collapsed triangles, unsupported UV locking and missing texture aliases fail with diagnostics rather than invent geometry.

The Forge 1.20.1 geometry loader parses once per model load, resolves atlas sprites during baking, and uses the ordinary model-builder/QuadBakingVertexConsumer pipeline. A triangle is encoded as a quad with its final corner repeated, just as a triangular OBJ face; the extra triangle has zero area. Face normals and UVs are explicitly supplied. Geometry is baked, not reconstructed every frame. Arbitrary faces are unculled by default (not assumed to be a full occluding block face); no separate renderer, GL buffer, shader, entity, game-state or network subsystem. The existing `AnimatedComponentRenderer` still consumes BakedModel. Block-local outputs are compatible with the existing V2 selector when the corresponding model IDs and owner cells are wired. Supported geometry is triangles, not arbitrary polygons, bones or scene hierarchies.

## Current-runtime conversion verification

Against parent 014750b392038139a3285581967d6f0c3a18dcd8, all 1,816 OBJ triangles (fixed 1040, crank 440, rod 204, slider 132) were read from the exact previous files, indexed by full corner tuples and reconstructed in original face order. Positions, UVs (old flip_v=true), normals and material aliases matched exactly; every converted triangle passed float32 coordinate/normal/index/area/winding checks. Source triangle count and geometry did not change. JSON size is approximately 174 KiB versus 297 KiB old wrappers/OBJ/MTL. API source checked against the August 2023 Forge 1.20.x implementation of SimpleUnbakedGeometry, QuadBakingVertexConsumer and ObjModel (commit ab70bde1d648125acee073a93a25d4b8f08985c9) and the project's existing geometry loader. Full Forge 47.1.16 compilation, actual model bake, lighting parity and runtime rendering are NOT verified: local Git checkout fails DNS, no ForgeGradle dependency cache.

## Industrial source staging, not activated

Run the standard-library Python exporter from this repository:

    python3 tools/steam-age/export_steam_mesh.py /path/to/Steam_I_Industrial_Prototype.zip /path/to/empty/staging

Input is the supplied cleaned Blockbench free-mesh JSON plus its geometry.json, mesh statistics and SHA256 manifest. The input is the 461-part industrial baseline. The exporter deliberately does not convert the raw overlapping convex solids into a rendered shell and does not depend on OBJ files. It checks hashes and refuses already-textured inputs rather than discarding authored UVs. The source mesh has no authored textures: all generated assets use explicit center-UV placeholders for geometry inspection, not final material assignment or texture mapping.

The package's cleaned meshes were exported at 60 degrees. The exporter undoes the exact existing SliderCrankSolver pose at 60 degrees and produces the four canonical model-coordinate groups; the rod is big-end-relative, follower is crosshead-relative, crank retains the +90 degree rest convention and fixed body is controller-relative. Actual tested reference-pose round-trip error <= 1.171e-7 blocks. 57,616 independent basis-point transform comparisons across 3,601 crank positions match the source motion equations to <= 6.29e-15 blocks. These are transform checks, not a new FCL/Blender collision test.

8,510 source triangles -> 8,314 valid triangles. 196 exactly zero-area source triangles discarded, with zero measured surface-area loss. Static original faces are clipped to cell bounds without adding closure faces, keeping their original flat normals. All four facings have 77 occupied render cells; 11,428 triangles after splitting in south/east, 11,424 in north/west (four negligible float slivers each, total removed area about 1.21e-9 block^2). Maximum static area difference <2e-8 block^2 from 169.8429156 block^2. The report lists required cell ownership and port coordinates. This is a geometry/numeric validation, not a Minecraft FPS or rendering test.

Do not copy the staging assets over the live prototype model names or render both the whole fixed body and its split parts. The existing South blueprint owns 66 of 77 required static cells through controller/filler; two other cells are real modules (inlet [-2,2,1], output [2,2,5]); nine are currently unowned required air: [-2,3,0],[-2,3,1],[-1,3,0],[-1,3,1],[0,1,2],[0,1,3],[0,2,2],[0,3,0],[0,3,1]. Add/verify physical ownership, collision/selection, rotated blueprints and Patchouli before enabling the industrial chunk meshes. Do not silently drop faces in unowned cells.

The industrial inlet is at source (1.25,3.6875,0), outward -Z; the exhaust at (2.75,1.25,0), outward -Z. Controller-relative X subtracts 2. Existing horizontal inlet at (-2,2,1) faces west; it does not connect to that inlet. The industrial shaft endpoint at (5,2.125,5.25) is not coaxial with the adjacent standard block-grid shaft at Y=2.5/Z=5.5 (0.375 vertical and 0.25 longitudinal difference). A real connection design is required, not cosmetic offsets or changing the accepted crankshaft axis. These are reasons to stage rather than activate the new industrial meshes today. Final UVs and a safe existing-formed-save migration are also outstanding.

## Regression gate

1. Build on JDK 17 with `./gradlew build`; ensure no shader/model/mesh bake exceptions or missing model log.
2. Load an existing formed Steam Engine and form a fresh one in all four facings. Compare the older temporary shape, positions, shading and motion at the same camera/phase. Test stationary and running, partial ticks, load/overload and F3+T. No new model IDs or save migration are needed for this format-only switch.
3. Confirm inlet and output remain on their prior functional paths, not claimed fixed by this commit; test pressure, gear connection, save/reload and teardown exactly as before.
4. After the separately reviewed industrial integration, verify all 77 cells are correctly owned, no missing or doubled static geometry, correct selection/collision, physically joined inlet/output/exhaust, native UVs, no seams at chunk boundaries, correct moving-part pose, resource reload and multiple-engine FPS with real measurements.

Do not mark PR #19 ready to merge on these source/offline checks.
