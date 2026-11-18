# Magneticraft2

**A technology and engineering mod for Minecraft 1.20.1 (Forge).**

Magneticraft2 takes you from primitive tools and hand-built workshops toward increasingly complex industry. Instead of skipping straight to a magic machine block, you build power transmission, process resources through real production steps, and learn to make machines work together.

> **Development status:** Magneticraft2 is actively developed and is **not feature-complete**. This repository contains working systems alongside unfinished features, experiments, and future designs. A documented concept is not necessarily available in the current game build.

## What makes Magneticraft2 different?

- **Mechanical engineering:** Shafts, gears, belts, ratios, RPM, torque, load and overload matter. A power source must actually drive the machinery.
- **Meaningful resource processing:** Ores move through stages such as crushing, washing, sifting, heating and metalworking. Material quality and processing choices have consequences.
- **Machines you build:** Many machines are formed from **JSON-defined multiblock structures**, with physical inputs, outputs, motion and in-world feedback.
- **Connected production:** Conveyors, mechanical components, fluid handling and automation let a workshop grow into a factory.
- **Equipment that needs care:** Replaceable working parts and component wear are part of the machinery, rather than arbitrary durability on everything.
- **Believable progression:** Each age develops the materials, tools and processes needed to reach the next, while keeping earlier machinery useful.

## Technology progression

| Age | Direction |
| --- | --- |
| **Stone** | Primitive tools, basic heat and the first material processing. |
| **Copper** | Early mechanical power, gears, shafts, conveyors and ore processing. |
| **Bronze** | More capable workshops, casting, improved metalworking and larger processing machinery. |
| **Iron** | Wrought-iron production, stronger components and the foundations of industrial construction. |
| **Steel** | Heavier metallurgy, precision manufacturing and equipment needed for the next power era. |
| **Steam** | Boilers, engines, pressure networks and mechanical power on a larger scale. |
| **Gasoline** | Internal-combustion machinery and fuel-based power. |
| **Electric Generator** | Electrical generation, distribution and motor-driven industry. |
| **Nuclear** | Advanced materials and high-end energy technology. |

Stone, Copper and Bronze systems have been developed in the codebase, and Iron work is underway. **Later ages describe the planned progression, not a claim that their content is already playable.** Individual machines can still be awaiting testing or refinement.

## Playing the mod

- **Minecraft:** 1.20.1
- **Mod loader:** Minecraft Forge (the project currently targets Forge 47.x)
- **Status:** Development builds; expect changes and incomplete content.

Check [GitHub Releases](https://github.com/hypersmc/magneticraft2-1.20.x/releases) for published builds and their instructions. If no suitable build is published, this repository can be built from source; it is not itself a downloadable, stable modpack.

The in-game **World of Magneticraft2** guide uses Patchouli, and the project includes JEI integration for recipes and multiblock information. Consult the instructions for the particular build for its mod dependencies.

## Building from source

**Requirements:** JDK 17, Git, and a Minecraft development environment supported by ForgeGradle. The included Gradle wrapper downloads the Gradle version used by the project.

```bash
git clone https://github.com/hypersmc/magneticraft2-1.20.x.git
cd magneticraft2-1.20.x
./gradlew build
```

Build outputs appear under `build/libs/` if the build succeeds. For a development client:

```bash
./gradlew runClient
```

On Windows, use `gradlew.bat` instead of `./gradlew`. The current Linux client-run configuration is set up for **X11**; a Wayland-only session may need an X11-compatible environment. The project uses Java 17 as its compilation toolchain even if other Java versions are installed.

A successful compilation does **not** mean that all machines, save/reload behavior, multiplayer or visuals have passed in-game verification.

## Documentation and modding

The design is intentionally data-driven where practical. Machine structures and recipes can be customized through JSON, while client-side models and animation definitions are documented separately from gameplay logic.

Start with:

- [Ore processing by age](docs/ore-processing-by-age.md) — material progression and the distinction between implemented and proposed recipes.
- [Bronze production plan](docs/bronze-age-production-plan.md) and [Iron roadmap](docs/iron-age-roadmap.md) — workshop and industrial progression.
- [Multiblock Rendering V2](docs/multiblock-rendering-v2.md) — how large machines use block-local rendered parts.
- [JSON animation scene graph](docs/json-animation-scene-graph.md) — resource-pack-driven machine visuals.
- [Visual identity and textures](docs/visual-identity-and-texture-roadmap.md) — the Magneticraft2 look and texture standards.
- [Air and steam networks](docs/pressure-and-gas-networks.md) — transport architecture and its current limitations.

See the [`docs/` directory](docs/) for machine-specific contracts, acceptance checklists and experimental work. **Documents may describe draft PRs or future goals**; always check the actual branch and code before treating a feature as finished.

## Bugs, feedback and contributions

Use [GitHub Issues](https://github.com/hypersmc/magneticraft2-1.20.x/issues) to report problems or suggest improvements. For a useful bug report, include the exact mod/Forge versions, steps to reproduce, logs and (for visual or mechanical issues) screenshots or a short recording.

Contributions should preserve existing mechanics and save compatibility where possible, make focused changes, and include build results plus relevant in-game regression tests. Please do not treat a proposed roadmap item as permission to redesign working systems.

## Credits and licensing

Magneticraft2 is developed by **JumpWatch and contributors**, with thanks to the original Magneticraft team for their support of the project.

The mod's current metadata declares **All Rights Reserved** (see [`gradle.properties`](gradle.properties)). The repository's existing [`LICENSE.txt`](LICENSE.txt) contains inherited Minecraft Forge MDK licensing text; it should **not** be assumed to grant a license for Magneticraft2's original code, models or textures. Third-party components retain their respective licenses.

*Magneticraft2 is an independent Minecraft mod and is not affiliated with Mojang or Microsoft.*
