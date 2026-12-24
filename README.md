# Quantum Mechanics

A tech mod for Minecraft 1.21.1 where the machines run on an actual quantum simulation. You start with a light source
and a photoelectric cell, and work your way up to qubits, cryogenic storage and an ore scanner that uses them.

The mod has an in-game guide, the Laboratory Manual. You get one when you first join, and pressing G over an item opens
its page.

The current version is 0.2.0-beta ([changelog](CHANGELOG.md)). It's a beta, so back up your world before updating.

## Requirements

- NeoForge 21.1.268 or newer
- [GuideME](https://github.com/AppliedEnergistics/GuideME) 21.1.22 or newer

Install it on both the client and the server.

Optional:

- [JEI](https://github.com/mezz/JustEnoughItems) or [EMI](https://github.com/emilyploszaj/emi)
- [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) 15.11.0+ (also on the server, for live readings)
- [FTB Teams](https://github.com/FTBTeam/FTB-Teams) 2101.1.12+, for shared team research
- [Mekanism](https://github.com/mekanism/Mekanism) 10.7.19+, for processing niobium and monazite

## Physics

The models behind the simulation are written up in [docs/physics](docs/physics/README.md).

## Building

```sh
./gradlew build
```

Needs Java 21. The jar ends up in `neoforge/build/libs/`. See [CONTRIBUTING.md](CONTRIBUTING.md) for the rest.

## License

MIT. You can use it in modpacks.
