# Steam S1-A — formed firebox fuel automation

Base: merged Steel #19, Steam roadmap commit `6d52fc7f47de9826b5945651b5d7bee94c6fb1e9`. Source implementation at `f1dca4cdf332bc55544b9fca0dc5a7624948321c`; player acceptance checklist passed 12/12 on 2026-12-13.

## Scope and design

Current master already has pipe-fed water through `FluidPipeNetwork` and the physical Water Inlet. The Firebox Front previously had no item handler, while Mechanical Transfer Arm uses the sided Forge item handler followed by an unsided fallback. This slice exposes only the formed Firebox Front's outward door face, after checking the live reciprocal vessel/firebox UUID links. Unsided, other faces, unformed, orphaned or unloaded owners cannot insert. The handler is invalidated on recovery/removal and recreated on formation/revival; a cached raw handler verifies assembly identity and resolves the loaded owner on each insert.

One virtual ingress slot accepts compatible solid fuel into the existing vessel-owned mixed FIFO. It deliberately presents no readable or extractable storage; the aggregate capacity remains 16 queued items, excluding the current burning item. It uses exactly the same solid-fuel validation and queue admission as manual loading. Simulation calculates the accepted count before mutation; actual insertion marks the vessel dirty and returns a remainder without modifying the offered stack. The existing server tick owns ignition, water/flue interlocks, heat headroom and consumption. No new ticker, second inventory, NBT fields, registry IDs, block geometry, boiler rates, Steam Engine I assets or water/pressure changes. Existing manual extinguish is not a latched shutdown: another queued fuel can ignite once allowed.

## Extended regression checklist

1. Build on JDK17 with `./gradlew build`; run existing `sh tools/steel-age/check-steam0b-warmup.sh` and `node tools/steam-age/check-boiler-fuel-intake.mjs`.
2. Form the boiler and V2 firebox in each orientation; install chimney and service fittings. Connect the existing water pump and Copper Water Pipe to the visible outer water flange; verify correct and wrong side, full tank, disconnect and reload.
3. Aim a Mechanical Transfer Arm at the actual front door and insert coal, charcoal and Metallurgical Coke, then try a horizontal hopper at the same face. Reject all other faces including unsided lookup. No claim is made for direct belt insertion.
4. Insert into an unformed/unlinked firebox, vessel shell, and non-door faces; no fuel lost or accepted. Reject non-fuel and container fuels.
5. Dry boiler: fill 16 queued items, simulate a further insertion (if testing with a harness), attempt a real extra stack; sender retains remainder. Then add water and verify FIFO ignition and manual/automatic queue sharing. Full queue and HEAT headroom must not burn extra items.
6. Reload mid-burn with mixed queued fuel. Confirm remaining fuel and queue persist. Remove firebox/boiler with unburned fuel; exactly-once drops, no refund of current burned fuel. Re-form and verify no stale link.
7. Break/obstruct chimney, drain water, disconnect steam, exhaust fuel, test local pressure and relief, then restore. Queued fuel waits for interlocks; no offline catch-up or forced loads. Current-item extinguish remains existing behavior.
8. Drive Steam Engine I and a real load; verify stable supply, no visual regression, multiplayer, chunk boundaries and comparable FPS/TPS.
9. Supply screenshots of boiler, firebox, chimney, and service fittings from both sides before authorizing any visual changes.

## Limits

Player-reported in-game acceptance covers the twelve tests below. Full Forge build was not independently performed by the assistant; the extended cases above (including all orientations, chunk boundaries, dedicated multiplayer and measured FPS/TPS) are not established by this report. Visual redesign is a separate workstream. No new PR opened or master changed by this slice.

## Player acceptance — 2026-12-13

12/12 passed, as reported by the player:

- [x] Existing water pump automatically fills the boiler
- [x] Mechanical Transfer Arm inserts coal through the firebox door
- [x] Hopper pointing into the firebox inserts fuel
- [x] Incorrect faces reject insertion
- [x] Non-fuel items are rejected
- [x] Full queue rejects excess fuel without losing items
- [x] Dry boiler queues fuel without igniting it
- [x] Adding water allows queued fuel to ignite
- [x] Mixed manual and automated fuel insertion works
- [x] Save/reload preserves queued fuel
- [x] Dismantling returns unburned queued fuel exactly once
- [x] Boiler successfully powers Steam Engine I

S1-A is player-accepted. Next gameplay milestone: S2 steam distribution and control; audit existing network split/merge, conservation and pipe rupture before adding an isolation valve or network pressure instrument.
