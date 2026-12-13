# Steam Age — playable industrial progression

Date: 2026-12-13. Branch: `feature/steam-age`, based on merged Steel PR #19 (merge `4e45ad8045e70bdf2a44640c05beb70467cc87c4`).
Status: planning baseline for discussion; new features and balance values below are proposals, not implemented or independently approved. No existing mechanics are silently replaced.

## 1. Identity and exit goal

Steel gives the player industrial materials and pressure-rated construction. Steam converts finite fuel and water into continuous mechanical production at a larger scale. The achievement is a self-sustaining, controllable mechanical workshop, not electricity and not merely a faster water wheel.

Core loop:
```
Pre-Steam mechanical source -> existing water pump -> Copper Water Pipe
Solid fuel -> existing logistics -> Firebox V2
Water + fuel -> Boiler Vessel -> STEAM-only pipe -> Steam Engine I
Engine -> Steel Gear V2 transmission -> manufacturing / feedwater pump
```
The first plant must be cold-startable without its own output. A water wheel or manual setup can prime the water supply; do not make a running steam engine a prerequisite for its own first operation. A sustained plant must consume real fuel and water and meet real shaft demand; no free energy from a closed loop.

## 2. Inherited implementation and evidence

- Steel I-IV fabrication, structural vessel, physical fittings, Firebox V2 and chimney are inherited from merged #19.
- BoilerWarmup owns water, abstract HEAT, a real 16-item manual fuel queue, finite steam production and conservation ledgers. Existing vessel-local pressure, gauge, pressure-driven outlet and local relief are format-4 behavior; the older format-3 network relief remains a compatibility path. Existing rupture threshold is separate. Earlier user single-player acceptance is recorded in steam0c-vessel-pressure.md and steam-boiler-fuel-queue.md.
- Automatic liquid feed is already source-implemented: FluidPipeNetwork.findEndpoints recognizes BOILER_WATER_INLET and delegates to BoilerWarmup.waterHandlerForInlet, which checks the physical pipe cell and formed vessel. Test before adding any new capability. Existing mechanical water pump and Copper fluid tank are available.
- Firebox BE advertises no item capability; manual queue documentation explicitly excludes hopper/arm/belt automation. Audit the existing logistics interfaces before exposing a bounded input adapter, not a second inventory.
- SteamEngineBlockEntity consumes existing network Steam with a persisted milli-Steam credit, pressure-dependent drive, Gear V2 source demand and exhaust accounting. Review 03b is the accepted native visual baseline (commit 5daf56f642bbfda3ad236ecc7c3b2bf20c1e500b). On 2026-12-12 player reported 7/7: native art without packs, no missing models, four orientations, animation and power, save/resource reload, no noticeable FPS regression, multiplayer. This is player-reported acceptance, not independent measurements or a separately confirmed Gradle build. Freeze engine geometry, UVs and mechanical contract.
- Wooden clutch already has registered resource assets; inspect implementation and existing gearbox/shaft/flywheel system before proposing a new clutch or regulator. Do not fork Gear V2.
- Existing docs sometimes describe earlier slices as not implemented; current master source wins. See linked contracts below.

## 3. Staged implementation roadmap

| Milestone | Priority | Deliverable and rationale | Exit gate |
| --- | --- | --- | --- |
| S0 Baseline | Core, first | Record inherited acceptance; run JDK17 build and existing Java/Node tests; inventory actual recipes, ports, old issues and boiler appearance; establish reference factory and FPS/TPS measurements | Reproducible cold-start and failure baseline; no unrecorded regressions |
| S1 Boiler completion | Core | Verify existing automatic feedwater, manual queue, firebox/chimney, gauge and relief; add bounded automated fuel intake only if missing; localize status; improve boiler art if screenshot evidence shows defects | Full manual and automatic firing cycle, correct sides/rotation, no item or fluid duplication, safe shutdown and restart |
| S2 Steam distribution/control | Core | Audit existing Steam pipes, rupture, pressure math and topology; provide physical manual isolation valve and pressure gauge/test point if absent and needed; separate boiler and network readings; inspect whether a throttle/regulator is necessary | Isolate one consumer without draining unrelated branches; reconnect safely; conserve steam and energy; no AIR/liquid crossover |
| S3 Mechanical plant | Core | Reuse existing Steel shafts, gears, gearboxes, flywheels and clutch; validate load isolation, cold start, speed ratios, stall/recovery and multiple consumers. Steel clutch upgrade only if existing limits justify it; no independent animation | Engine supplies actual loaded machines and stops on starvation/overload; weak-link behavior works |
| S4 Industrial production | Core | Make Steam useful by unlocking one genuinely load-gated recipe/tooling tier in existing Forge Hammer, Rolling Mill or Mechanical Press; choose from measured loads and material accounting. Add a second process only if it fills a documented progression gap | Measurable useful throughput or heavier products not available to earlier sources alone; no blanket speed buffs or duplicate machines |
| S5 Efficiency expansion | Optional after core | Surface condenser / exhaust recovery, feedwater reserve, optional pressure regulator or governor, mechanical stoker if direct fuel adapter proves insufficient | Separate low-pressure exhaust from live supply, finite recovery and cooling cost; no perpetual motion |
| S6 Release/handoff | Core | Survival test factory, JEI/Patchouli, recipes, tool wear, quality propagation, documentation, save migration, performance and dedicated server regression | Core acceptance gates pass; no unresolved blocking defects; Gasoline Age can begin |

### S1 implementation order

1. Inspect boiler in-game from all four facings: vessel, firebox, chimney, feedwater flange, steam takeoff, gauge, relief and collisions. Retain the current structure/IDs and material ownership. A texture polish is not permission to redesign the vessel.
2. Run the existing pump with a pre-Steam source, correct and wrong inlet faces, manual fill/drain, full tank, disconnect and reload. Fix only observed defects.
3. Expose fuel insertion at a physically accessible firebox feed point (proposed), reusing the existing queue and inventory ownership. Use established item port/arm/belt interfaces if compatible; hopper interoperability is a separate acceptance case. Simulated insertion is pure; unsupported/container fuels rejected, maximum 16 queued items unless a balance change is explicitly approved. No extraction/refund of burning fuel, exactly-once drops of queued fuel.
4. Verify manual extinction, dry boiler, obstructed flue, water exhaustion, stopped pump, blocked steam outlet, local relief, fuel starvation and unloaded dependencies. Status must explain why it stops.
5. Art pass only if needed: same 16 texels/block, dark cast iron, steel shell, copper/brass fittings, clear gauge, true firebox/flue; no fake pipes, arbitrary UV stretching or extra render cost.

### S2 control requirements

A shutoff valve should have a real closed/open topology or flow semantics, not just a visual block. Preserve stored steam on both sides and use existing split/merge accounting. Network pressure instruments are read-only and use real pressure; a gauge attached to the vessel continues to report vessel pressure. Never bypass pressure rating/relief. Prefer event-driven graph invalidation and cached reads; no per-pipe ticker. Pressure regulation (if approved) must be based on actual flow and pressure differences, not magically set a node's pressure.

### S3/S4 production candidate register

Core candidate: heavy industrial stock working in the existing Forge Hammer/Press/Rolling Mill using steel service tooling and actual high torque. Possible outputs are thicker/heavier stock, large structural parts and precision machine blanks; confirm which are already manufactured before adding recipe IDs. If a heavy-duty machine is needed, prefer one justified larger machine rather than duplicates of every earlier processor. Existing water pump, ore-processing, air blower, conveyor and transfer arms are consumers to regression-test. An upgraded mechanical pump/compressor is conditional on measured limits, not a default new machine. Existing Steel rated headroom must be load-tested. Candidate high-load recipe must be achievable using the actual engine output and gearing, with documented source-equivalent power demand, throughput, wear, mass/quality and startup requirements; gearing alone must not create free power. No new output or balance number is accepted by this plan.

### S5 optional candidates

- Condenser: recover a bounded fraction of metered exhaust into water via a physically distinct exhaust connection, cooling water/air and heat rejection. Retain atmospheric exhaust as a simple valid build; do not alter accepted engine model or make recovery mandatory without approval. Use mass accounting including sub-unit credit and explicit losses. An exhaust port change requires a separate mechanical/visual review.
- Mechanical governor or steam throttle: only if actual plant behavior demonstrates a useful player control problem; no arbitrary stable RPM regardless of supply/load.
- Stoker / larger boiler / Steam Engine II: defer until the first plant demonstrates a capacity bottleneck. Ash/soot, boiler scale, maintenance and material quality effects are optional proposals requiring consistent existing wear policy and meaningful gameplay, not random failures.

## 4. Content boundary

**Core:** inherited boiler/firebox/chimney/fittings, water pump and pipe/tank, fuel automation, existing Steam pipe/engine/Steel transmission, practical steam isolation/measurement where absent, at least one meaningful industrial manufacturing unlock, book/JEI and survival validation.

**Conditional:** Steel clutch, pressure regulator, heavy industrial machine, pump/compressor upgrade, condenser, stoker, higher capacity boiler/engine, maintenance extensions. Do not implement all merely because listed.

**Outside Steam:** gasoline refining and combustion engines (Gasoline Age); generators, motors, electrical networks, volts/amps/watts, bare/insulated cables and transformers (Electric Generator Age); nuclear equipment. No RF/FE shortcut. Existing progression remains Stone > Copper > Bronze > Iron > Steel > Steam > Gasoline > Electric Generator > Nuclear. Fuel/refinery readiness requirements may be designed at handoff, not implemented prematurely.

## 5. Final acceptance factory

Build from a normal survival inventory using the existing material recipes; no Creative-only bypass. Pre-Steam water pump primes boiler, firebox uses real fuel, steam flows into Engine I, steel transmission drives at least two real consumers and can feed the pump after startup. Record:
- Correct formation and actual connections in four facings; item/fluid/steam sides, JEI/Patchouli, exact paid structure return on controller/port/filler break.
- Cold start, normal loaded operation, stable supply, pressure response, valve isolation (if included), empty fuel/water, blocked flue, no outlet, relief/rupture, overload, stop/restart; two engines sharing supply and topology split/merge.
- Mass/heat/steam/fuel/credit ledger and no net free mechanical work; tool wear and material quality maintained; simulation purity.
- Save/reload mid-burn and under load, invalid datapack, chunk unload/reload (no forced loads or offline catch-up), exactly-once recovery; compatibility with older machines/saves.
- JDK17 `./gradlew build`, standalone tests and actual in-game tests; genuine dedicated two-client test, client/server state and visual checks; measured FPS/TPS with one and multiple plants at comparable settings.
- No arbitrary per-frame/per-tick allocations, no per-pipe BE/ticker, bounded graph traversal; do not raise limits without measurement.

## 6. References

- [Boiler network contract](steam-age-boiler-network-integration-contract.md)
- [Manual warmup](steam0b-manual-warmup.md), [generation](steam0c-generation-output.md), [local vessel pressure](steam0c-vessel-pressure.md), [fuel queue](steam-boiler-fuel-queue.md)
- [Steam Engine I](steam1-stationary-engine.md), [accepted source integration](steam1-minecraft-style-integration.md), [final artwork](steam1-texture-review-03b.md)
- [Steel readiness](steel-age-steam-readiness-roadmap.md), [electrical boundary](electrical-power-network-design-contract.md)

Next authorized implementation slice should be S0/S1 inspection and boiler regression; no new gameplay code is introduced by this document.
