# Steam Engine I — Minecraft style prototype

Source-model review candidate, 12 December 2026. No Java, gameplay, architecture or integration changes. No final texture or UV pass.

## Geometry changes
- Transmission: 12 teeth to 8 per gear, two flat flank sections per tooth, 16-sided root. Broad angular teeth follow Gear V2's visual language. Existing axes, 0.25-block face width, supports and reversing 1:1 motion retained.
- Flywheel: 16 to 12 rim segments, eight spokes widened from 3 to 4 pixels, hub radius 0.3125 to 0.375 blocks, simple octagonal collars. Diameter, plane, centre and swept clearances preserved.
- Inlet: square hollow sections, deliberate angled riser and a hollow cuboid elbow. Chest landing moves from X=1.25 to X=1.5; functional endpoint (1.5,3.5,0), orientation and 8×8/6×6 pixel mating flange are unchanged.
- Exhaust: straight square hollow sections and two angular elbows, squared flanges and clamp. Atmospheric mouth stays (2.75,1.25,0), facing -Z. Existing support retained.
- Output journal: 16 to 8 sides. Two additional bearing rings become square housings at the same positions and with unchanged bore clearance.
- Small fasteners on replaced pipe flanges removed; retained cylinder, chest lid, hub and bearing fasteners remain. Cylinder, piston, crosshead, visible pin, guides, connecting rod, crank cheeks/pin and original three bearing housings are unchanged.

`geometry_changes.json` records every added/removed/modified source solid with complete before/after geometry, plus unchanged names. Counts below describe construction solids, not draw calls.

{'baseline': 680, 'revised': 434, 'added': 158, 'removed': 404, 'modified': 24, 'unchanged': 252}

## Actual triangle counts

| Group | Before | After | Reduction |
|---|---:|---:|---:|
| FIXED | 6,900 | 6,384 | 7.5% |
| CRANK | 3,560 | 1,832 | 48.5% |
| SLIDER | 286 | 286 | 0.0% |
| ROD | 192 | 192 | 0.0% |
| OUTPUT | 2,544 | 568 | 77.7% |

Moving total: 6,582 → 2,878 (56.3% reduction). Total including fixed body: 13,482 → 9,262. These are comparable source-export counts; the reported 13,398 native moving triangles belong to a different export stage. No native export or FPS measurement was performed.

## Executed validation
- FCL: 3,601 crank positions at 0.1°; no unexpected cross-rigid-group penetrations above 1e-7 blocks. Same-group structural unions intentionally excluded. Minimum distances sampled at 1°.
- Rod length maximum error 4.44e-16 blocks; stroke exactly 1; piston/crosshead coaxial. Existing analytic pose function reused unchanged. Crosshead capture and pin-to-guide minimum clearance retained (0.03125 blocks).
- Gear planar profiles: all 3,601 positions, zero tooth overlap. Surface gap range 0.00098958–0.00541044 blocks (0.016–0.087 pixels). Nominal underlying involute contact ratio 1.1724. The rendered two-section flank is an approximation with deliberate clearance, not an exact conjugate/load-rated gear profile; this test establishes visual engagement/clearance, not physical torque transfer under load.
- Actual Blender evaluated animation: 181 frames; max attachment error 5.34e-7 blocks; output axis and counter-rotation errors zero.
- Swept bounds: [0,0,0] to [5,3.875,7]. Wheel retains radius 1.625 around unchanged axis. Sampled clearance to all fixed parts 0.03125 blocks; to foundation 0.25.
- Crosshead pin visibility: 32,409 level linkage-side rays, zero occlusions. Added fixed components connect to retained structure in the solid-contact graph.
- Interface flange dimensions checked against repository JSON; output endpoint error zero. Inlet centreline sampled through 404 positions, no pipe-wall obstructions. This does not model pressure flow or internal cylinder/valve passages.
- All 22 exported material definitions are identical to the accepted baseline. Neutral material categories only; no texture replacement.
- Thirty newly affected static overlap pairs are listed in connection_audit.json: pipe/flange seating, chest/lid attachment, and shared output/main bearing housing junctions. These are intentional Boolean unions. No unexpected moving intersections were found. Existing internal stationary unions were retained, not redesigned.

Numerical results are sampled, not a formal continuous collision proof. Blender views were visually inspected for silhouette, gear spacing, pipe continuity and interface seating. In-game verification of this revision is still pending. No Gradle build is applicable to this source-only package; compilation and runtime are unverified.

## Files and reproduction
- Steam_I_Minecraft_Style.blend: cleaned animated model, five rigid groups.
- Steam_I_Minecraft_Style_Components.blend: individually editable construction solids, same analytic drivers.
- Steam_I_Minecraft_Style.bbmodel and .glb: static 60° review pose, separate fixed/crank/slider/rod/output meshes. Blender is the animated source; GLB and Blockbench do not carry the analytic animation.
- geometry.py / geometry.json: editable procedural source and convex geometry. Dependencies physical_geometry.py, baseline_geometry.py, industrial_details.py and baseline JSONs included.
- connection_manifest.json: frozen connection coordinates and revised gear parameters. repository/ contains accepted interface references; style_references/ contains Gear V2 style references read from feature/steel-age-foundations.
- Steam_I_Connection_Review.blend: separate blue repository-derived Steam Pipe and Gear V2 shaft reference objects. References are excluded from machine exports and envelope tests.
- previews/: 13 actual Blender renders; phases/: full-revolution review samples; Before_After.png uses identical cameras and shading for accepted and revised models.

Requires Python numpy/scipy/python-fcl/shapely/Pillow and Blender 4.3.2. Run geometry.py, validate.py, audit_connections.py, verify_interfaces.py; then Blender render_blender.py -- --model-only, finalize_blender.py, render_review.py, component_project.py, render_phases.py; then validate_materials.py and package_style.py. Logs/results shipped. package_style.py needs the previous preview directory beside this package to regenerate comparison images; accepted comparison PNGs are also included.

## In-game review checklist after separate integration approval
- Inspect both sides and all ports at normal gameplay distance, stopped and rotating.
- Connect the standard Steam Pipe and Gear V2 shaft; verify a single seamless inlet/output in every engine orientation.
- Check crosshead pin, guides, rod/crank and reversing gear pair across a full cycle.
- Compare native export triangle counts and frame times using the same scene/camera as baseline.

No new inertia, electrical generation, valve animation or exhaust network was implemented.
