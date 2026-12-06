# Pollution gameplay V1 — PR #21

This is a first survival prototype, not final balance. The accepted depth-edge and soot/ash renderer is preserved. Its extinction coefficient alone changes from 0.085 to 0.030 (about 65% lower optical depth for the same ray); simulation units, palette, noise, height envelope, quality tiers and network protocol remain unchanged.

## Emissions

Existing actual operation paths emit into the controller's chunk; no new ticking entities or machines. A burn countdown emits after each consumed 20-tick interval, with the last partial interval rounded up. Paused output does not prevent already ignited fuel from producing pollution. No fuel, no emission. The primitive non-GUI furnace emits when its existing fuel-as-recipe-input batch commits.

| Source | Provisional units |
|---|---:|
| Pit Kiln | 1/s burning |
| Primitive Furnace (non-GUI) | 3/completed batch |
| Charcoal Retort | 1/s burning |
| Bloomery | 2/s burning |
| Iron Forge Hearth | 1/s burning |
| Coke Oven | 3/s burning |
| Blast Furnace | 4/s burning |
| Steel Refining Furnace | 2/s burning |

The legacy GUI Primitive Furnace, other kilns, boiler combustion, ore dust and vanilla furnaces are not wired in this slice. The existing debug block still emits 40 units/s while its chunk is below 110; remove it before comparing normal source and cleanup rates. Server emission, exposure and wear each have separate default-on options. Visual settings do not affect the server.

## Player exposure and protection

Once per second, the server samples the existing four chunk-center pollution values and the same four-point MOTION_BLOCKING surface-height estimate used by the renderer. The vertical envelope approximately matches the mean visual layer (noise is not gameplay). Clean air is a fast path; unloaded chunks are never requested. Air at/under 20 effective pollution recovers 0.75 exposure/s, otherwise gain min(1, (air-20)*0.0075)/s. Exposure is bounded 0–100, stored in the player's Forge persistent data, saved across logout and non-death clones; death resets it. Creative/spectator/disabled exposure are exempt. Water/lava immersion is treated as no airborne exposure. This is not a room, oxygen or gas simulation: roofs and forests affect the approximate heightmap, sealed rooms are not reliably modeled.

- At exposure 25: additional exhaustion while inhaling polluted air.
- At 50: Mining Fatigue I (short refreshes).
- At 75: Weakness I as well.
- No direct damage, custom effect registry, or forced removal of effects supplied by other systems. Effects expire naturally; warning messages only at stage changes.
- Charcoal Respirator occupies the real head slot, provides no combat armor, and has 180 exposed seconds of replaceable filter capacity. Fresh crafted mask includes one filter. Only consumes charge while effective ambient air exceeds 20; reduces inhaled pollution by 90%, not guaranteed immunity at extreme levels. Equipped filter NBT persists. To replace: unequip mask, hold it in main hand, charcoal filter in offhand, sneak-right-click in air. Fresh filter refuses replacement without consumption. Existing vanilla humanoid armor rendering uses a dedicated 64x32 texture and item icon; no entity renderer or geometry hack. The item and filter have actual shaped recipes and creative entries. Textures are provisional pixel-art assets and need in-game appearance review.

## Mechanical air treatment

The formed Bronze Industrial Air Blower receives an optional consumable Charcoal Filter. Right-click its controller with a filter to install it and enter ambient filtration; sneak-empty-hand toggles between installed-filter mode and its original compressed-air mode. Normal empty-hand interaction in filter mode shows remaining charge, running state and local pollution. Same minimum 16 RPM, 5 torque and actual existing Gear V2 supplied-load check. In filter mode each 10 supplied ticks removes one existing unit from the controller chunk and spends exactly one unit of the installed filter's 240-unit capacity. No free removal, no charge used on clean air, no AIR generation or external extraction in filtration mode; previously buffered AIR is retained. A spent filter stalls, right-click installs a new one; existing charge cannot accidentally be overwritten. Mode, progress and remaining charge are persistent, old saves default to normal AIR mode. Dismantling discards installed consumable charge. Captured waste is not yet a resource. Existing blower model and drive are reused; the filter retrofit currently has interaction feedback, not a new visible filter housing. This intentionally does not implement chimneys, gas/exhaust transport, scrubbers, wind or advanced filters.

## Machine contamination

Only the exposed Copper Mechanical Sifter mesh receives a second existing service-cycle debit when a real batch completes in effective pollution >=75. Existing wear counters, worn visuals, blocked-batch semantics and replacement rules stay unchanged. No global torque penalty, new gear wear, or classifier penalty. The threshold and extra cycle are provisional and must be playtested.

## Regression checklist

1. Build on Forge 1.20.1 with Java 17; verify clean world, existing polluted world, F3+T and Q0/Q3. Compare same polluted scene at 0.030 vs the previous 0.085; inspect thin machinery and camera motion. Server exposure must still work with graphics off.
2. Run each connected source, stop it, block its output while fuel continues, reload and verify emission ceases when fuel is exhausted. Check negative coordinates and separate dimensions.
3. Survival player in sustained test-block pollution: verify gradual warnings, exhaustion, Mining Fatigue and Weakness; recovery in clean air, high above the surface and while submerged. Check logout, death, dimension change and creative. No instant penalties or direct damage.
4. Craft, equip, remove, replace respirator filter. Verify actual armor texture and item icon, no combat armor, one charge per polluted second, no charge in clean air, no free reset by re-equip or reload, appropriate behavior with high contamination.
5. Form existing Bronze Air Blower; test unchanged AIR production before installing filter. Install filter, confirm no cleanup without real drive, no AIR output while filtering, no charge consumed on clean air, exact captured quantity, empty filter stops. Toggle back to compressed air and verify saved buffer and existing direct/duct connections. Reload in each mode. Verify cleanup without debug source continually emitting.
6. Run Sifter identical completed batches in clean and polluted air; confirm one versus two cycles, no additional wear for stalled/blocked batches, correct worn stage and replacement. Test old saves.
7. Actual two-client multiplayer, performance, configuration controls and broader progression balance remain pending.

Source implementation and provisional numeric choices require Forge compilation and in-game acceptance. No claim that this gameplay is complete or that existing wider multiblock systems are verified.

## V3.1 — localized outlet concentrations

The player requested denser pollution at the machine outlet. Existing regional pollution remains the persistent mass, diffusion and filtration system. Actual emissions now refresh a transient, dimension-local concentration at the outlet, without adding any extra saved pollution. No persistent data migration. Strength is derived from the existing emission units (150, 180, 210, 240 for normal rates 1–4; debug source capped at 255), full for 20 ticks, then fades to zero by 60 ticks after the last emission. Primitive furnace emits a short pulse per completed batch. The debug block refreshes its own plume only when it actually contributes 40 units, so several blocks in a capped chunk need not all emit. Server sampling uses max(regional, strongest local concentration), not sum. Existing exposure, respirator and sifter systems consume this same effective air sample. Filtration still removes only stored mass; it does not pretend that an active source stopped emitting.

Outlet anchors are derived from existing model/voxel geometry and matched facing, not the controller location: primitive throat at model Y=32, retort and coke oven at the central upper opening (one inward, four up), bloomery and two large steel furnaces at the central upper opening (two inward, five up), open forge bowl (one inward, two up, block-aligned approximation above the bars), pit kiln/test block above their surfaces. The current standard model-specific anchors are intentionally code-side, not a new general exhaust-port schema; custom multiblock geometry and sub-block outlet placement will require data-driven anchors when exhaust networks are introduced.

The 17x17 snapshot retains all original regional cells and adds at most 128 nearby outlet records (BlockPos + unsigned strength byte). Same dimension checks and previous/current interpolation; the packet/channel version changes to 1.0.2, so both sides must update. Sources expire and are pruned on server ticks without loading chunks. A 3x3 chunk neighborhood suffices for server exposure sampling. For rendering, a small RGBA8 texture (272x17, 18,496 bytes) bins the strongest outlets by finite support. Up to eight sources overlap a bin. Assign a retained source to all intersecting bins; if any bin is full, reject the entire weaker source rather than create a chunk boundary seam. Dense factories can therefore omit some visual sources while server exposure still sees them. The diagnostic line reports rendered/dropped sources. Upload at most once per world tick while the field is active. No per-particle, entity, extra draw call, global per-ray source loop, or synchronous readback outside existing F3 probe. Empty bins cost a header fetch; no local source lookups when HasPlumes=0.

Both ray-marching and exact edge resolve use the same local density function: smooth widening support, maximum eight blocks horizontally, from two below the outlet to twelve above, strongest at its base. The stronger of regional or local density wins; source tone darkens only where it dominates. Existing regional density, palette, 0.030 extinction, terrain height, ray budget, depth resolve, simulation, and quality levels are unchanged. This is a stylized short-range concentration field, not smoke fluid dynamics, a gas network, or a mass-conserving local volume simulation. The screenshot from above still exposes a separate regional appearance limitation (normalization saturates at 100, broad terrain layer, camera-relative 112-block high-quality range). This source change is deliberately not a replacement for regional shape/range work.

Regression: activate one source in clean air; view from outside, inside and above, including near a chunk border and negative coordinates. Check that the denser soot is physically centered on the outlet for every orientation, stops/fades when fuel ends, and that accumulated regional smog remains. Test at different elevations and with a foreground wall. Compare empty-source scene with the accepted renderer; inspect thin silhouettes while moving. Confirm identical emitted persistent quantities, exposure higher near the active outlet (below the exposure rate cap), respirator protection, same blower capture rates, and no leaks across dimensions/reconnects. Check high source count, F3 dropped-source diagnostics, Q1/Q2/Q3 and off, F3+T and performance with F3 closed. Full Forge build, actual in-game shader integration, appearance, rotation, exposure, multiplayer, and performance verification remain pending.

Offline V3.1 checks: formula/finite-support, 20/40/60-tick expiry, max composition, atomic bin admission and 194 relative coordinate packing cases including negative world coordinates passed. The exact shader blobs were copied and hash-checked, namespaced includes expanded for an EGL/Mesa llvmpipe OpenGL 4.5 core context. Both GLSL 150 programs compiled and linked. A diagnostic fragment invoking the actual shared densityAndToneAt function sampled a synthetic 240-unit source at X=127.5, Y=300, Z=132.5 in the field. Eight sample points matched the independent CPU kernel to within one 8-bit density unit (peak 240, both sides of the X=128 bin boundary 234, upper plume at +6 blocks 136, all outside-support samples zero); disabled local plumes returned zero in clean regional air. This validates shader decoding and the sampled local kernel, not real Minecraft framebuffer/texture integration or a complete visual regression. The direct local Git checkout still fails to resolve github.com; full Gradle compilation is unverified.
