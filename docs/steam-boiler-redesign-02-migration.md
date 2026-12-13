# Steam Boiler & Firebox — Redesign 02-D3

Source-level migration patch for Magneticraft2 Forge 1.20.1. Pinned repository: `hypersmc/magneticraft2-1.20.x`, `feature/steam-age`, commit `9463af6e271ab4846be5e4426664a867af52aaa9`. Requires the accepted D1, D2-A, D2-B, D2-C1 and D2-C2 overlays in order. Prefer the separate combined integration candidate when starting from the clean baseline. Do not apply to a production world before verification.

## Implementation

- Installs the two accepted canonical SOUTH 02-C collision and selection resources byte-for-byte, using the existing Voxel V2 resource IDs and rotation/cache system. Newly formed installations use these profiles immediately.
- `BoilerNativeGeometryMigration` runs server-side, queued by boiler controller load and boiler filler load, with deferred work retried on chunk-load events. No new ticker, forced chunk loads, world scanning or per-frame geometry. A load event may cause bounded revalidation of the entire assembly. Costs need measurement in Minecraft.
- Checks the exact original paid/air footprint, current formed state, facing, controller ownership, profile, loaded chunks and every filler master/UUID before changing any cell. Legacy untracked vessels may have null filler UUIDs; tracked hosts require exact UUID matching. Invalid or incompatible assemblies are left untouched with a warning. A required-air cell already occupied by another block causes refusal rather than deleting the block.
- Plans all local collision and selection shapes before applying, using the existing V2 clip helper and the existing 512-box snapshot limit. Reuses `setV2ModelPart`, `setMultiblockVoxelShapes` and existing block-entity sync; updates the controller's visual property only after filler assignments. No construction block placement/replacement, no teardown and no new NBT format.
- Existing linked V2 fireboxes validate reciprocal vessel ownership and chimney attachment stamps. Plans contiguous stacks top-down using the D2-C2 `forSection` helper; updates only same-block visual states. Existing legacy one-post chimneys outside the V2 stack are untouched. No recovery token changes or re-adoption.
- Compares actual saved model keys and geometric shape equality rather than trusting a single persisted version bit. Repeated reconciliation should not write unchanged snapshots; a partially persisted update is eligible for repair on a later load. Entire assembly footprint must be loaded before migration; no claim of cross-chunk atomic disk persistence.
- Adds formation preflight for the approved stock footprints before construction blocks can be replaced. Incompatible custom footprints, profile IDs, air anchors or unexpected block entities are rejected rather than routed to a nonexistent native model. This intentionally does not support arbitrary custom boiler layouts with the fixed native meshes. A custom datapack overriding the same canonical profile ID still supplies its geometry through the existing profile system; only the shipped profiles have been geometrically validated.
- Water, HEAT, steam, fuel queue, burning fuel, pressure, relief behavior, conservation ledger, original construction map, IDs, links and attachment data are not altered by migration code. No changes to BoilerWarmup, capabilities, recovery processing or pressure calculations in D3.

## Installation

Use a clean development checkout and backup. Apply earlier local overlays first, or use the combined archive instead. Do not rerun earlier installers after later stages modify their targets.

```
python3 install.py /path/to/magneticraft2-1.20.x
python3 install.py /path/to/magneticraft2-1.20.x --apply
python3 tests/validate.py /path/to/magneticraft2-1.20.x
```

The manifest checks 360 prior overlay hashes, 17 prerequisite Git blob hashes (including formation definitions), four direct overlay targets, and three exact context-checked source transforms against their pinned before/after Git blob hashes. Three source changes are distributed as exact transformations rather than full source copies; no Git operations are performed. A complete-checkout installer run has not been performed. Individual file replacement is atomic, but the installer is not a multi-file transaction. Stop the game and use a clean checkout.

Build using JDK 17:

```
./gradlew build
```

## Validation and limitations

See `validation.txt`. The production migration class is compiled with `javac --release 17` on JDK 21 in a typed recording harness, including actual D1 model key helper, C2 rim methods and V2 clip method. Fixture footprints are independently derived from the eight pinned formation definitions. This is not a real Forge build, NBT roundtrip, event-bus execution, network synchronization test or Minecraft `VoxelShape` optimizer test. The opaque gameplay payload in the harness checks absence of writes, not actual BoilerWarmup persistence. Canonical collision/selection coverage is validated against all four paid-cell orientations separately. Full Forge compilation and in-game acceptance remain outstanding. Missing profiles or unloaded dependencies defer migration until another load event; incompatible assemblies are not automatically repaired. A full live `/reload` migration of already loaded machines is not implemented.

## Runtime regression tests (disposable worlds)

1. Build on JDK 17, start dedicated server and client, check model/profile load logs; form new boiler vessels and Firebox V2 in all four facings. Check 77 paid cells, seven air cells, all fittings and collision/selection.
2. Before installing, back up a legacy save with formed vessels (untracked and linked), four orientations, partial and full chimneys, stored water/HEAT/steam, active burning and queued fuel. Record UUIDs, links, ledger totals and construction map via NBT/commands. Pause or account for ordinary simulation ticks during comparison.
3. Open the copied save with the full redesign, load every footprint chunk. Check native controller properties, filler model IDs/local shape snapshots, chimney section/rim states, and unchanged gameplay/ownership data except ordinary simulation. Do not dismantle/reform to get the new models.
4. Test chunk-boundary assemblies with the controller and part chunks loaded separately; no migration writes while any required dependency is unavailable. Load the remaining chunks, save/reload; ensure no missing geometry or phantom collision. Verify second load does not rewrite matching snapshots; measure chunk-load cost.
5. Test an incompatible datapack footprint, blocked required-air cell, missing filler and mismatched owner in disposable fixtures. Migration must refuse without deleting blocks or consuming the ledger. Unformed blocks and old single-post chimneys retain legacy behavior.
6. Check actual gauge/relief states, chimney placement/removal, protection and recovery: exactly-once drops, no orphan sections, no fuel duplication. Repeat with creative mode and unloaded chunks; verify no stale ownership records.
7. Repeat all 12 S1-A fuel/water/Steam Engine I acceptance tests. Check multiplayer client updates, resource reload, save/reload and rendering/physics performance; compare FPS/TPS and chunk-load latency with the baseline.

Nothing pushed to GitHub. Not approved for production survival use.
