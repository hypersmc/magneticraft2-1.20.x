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
