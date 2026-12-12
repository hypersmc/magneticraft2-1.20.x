# Steam Engine I — accepted texture review 03b

Base: `1325ec68bfc9eaeb3f739c022182e489906e1659` (PR #19, `feature/steel-age-foundations`).

The player visually accepted Review 03b in Minecraft Forge 1.20.1 on 2026-12-12, after reporting triangular edge artifacts in Review 03. The final screenshots show the engine from both sides with no obvious recurrence of the marked artifacts. This is visual acceptance, not a full build, FPS, all-orientation or multiplayer test.

## Scope

Install the exact 320 native mesh JSONs and nine PNGs from the accepted resource pack into `src/main/resources`. No Java, model positions, normals, winding, triangle counts, animations, collision, multiblock, port or gameplay changes. Keep earlier material sprites to avoid affecting older references. No resource pack is required after integration. The foundation PNG and UVs are identical to Review 03. The seven 512x512 artwork sheets use 16-texel gutters and 16 texels/block; estimated additional raw atlas texel memory is approximately 9.3 MiB including a full mip chain (actual atlas allocation may differ).

Review 03b groups near-coplanar faces largest-first by rigid group and original material treatment. It checks normal similarity, point-to-plane distance <= 0.000012 blocks and projected edge lengths before merging; actual maximum merged plane distance was about 0.00000191 blocks. Numerical chart gaps are closed at 0.001 texel scale for painting only. This avoids treating internal triangle boundaries as physical edges. The artwork generator uses the existing UV-clipped tessellation, so no additional runtime triangles are introduced. 800 charts (hub 13, fixed bearings 46), 4,397 moving triangles, 51,072 triangles across moving models and all four static facings. See `docs/steam1-texture-review-03b/report.json` for the original pre-integration validation report; its runtime and Git flags describe the review package, not the later player acceptance.

## Reproduction

Use the accepted `Steam_I_Minecraft_Style_Prototype.zip` (external source archive; all 105 entries checked by the exporter), extracted to a directory. Requires Python, NumPy, SciPy, Shapely and Pillow, and Java for the arithmetic test. Run from repository root with an empty output directory:

```sh
python3 tools/steam-age/steam_texture_03b/review03.py /path/to/Steam_I_Minecraft_Style_Prototype src/main/resources/assets/magneticraft2/textures/block/steam_review/foundation.png /path/to/empty/output
java tools/steam-age/CheckMeshFloat.java /path/to/empty/output/triangles.bin
python3 tools/steam-age/steam_texture_03b/render_native.py /path/to/empty/output
```

The accepted exporter is retained in a dedicated directory alongside its historical clipping helpers for reproducibility. The only integration adaptation is accepting the already-committed foundation PNG directly, with an explicit SHA-256 guard; the earlier Review 02 ZIP argument remains supported. The existing mechanical/source exporter remains unchanged. Do not overwrite the authored meshes by rerunning the earlier provisional export without subsequently running the texture pass. Review generated resources before copying `output/pack/assets` into `src/main/resources`.

## Remaining regression tests

Run `./gradlew build` (JDK17). Disable all Steam review resource packs; launch the mod, reload resources, inspect all four facings including stopped/running hub and bearings, check gear meshing, pipe and shaft connections, output load, save/reload and forming/dismantling; compare FPS with previous baseline and test two clients. No compilation or multiplayer verification is claimed here.
