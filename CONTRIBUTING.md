# Contributing

Bug reports and ideas are welcome in the issue tracker. Please use its forms, so a report comes with versions and a
log.

## Building and testing

You need Java 21. The Gradle wrapper downloads everything else.

```sh
./gradlew build                        # compile, unit tests, jar
./gradlew :neoforge:runClient          # start Minecraft with the mod
./gradlew :physics:test                # the simulation's unit tests
./gradlew :neoforge:runGameTestServer  # in-world tests on a headless server
./gradlew :neoforge:runData            # regenerate neoforge/src/generated/resources
```

A change should leave `build` and `runGameTestServer` green. CI runs both on every push and pull request, and also
fails when the committed generated resources differ from what `runData` writes.

## How the code is laid out

- `physics/` is the simulation. It is plain Java with the JDK as its only dependency, and Minecraft isn't on its
  classpath, so the compiler keeps it that way. New physics goes there first, with a JUnit test.
- `neoforge/` reads the world, calls `physics/` and applies the result. World behaviour is tested with GameTests in
  `qmech.gametest`.
- Models, block states, loot tables, recipes, tags and language files come from the datagen providers in
  `qmech.datagen`. Edit the provider rather than the JSON, run `runData`, and commit the generated files with the
  change.
- Textures and sounds are plain files under `neoforge/src/main/resources/assets/qmech`.

## Style

- Follow `.editorconfig`: 4-space indents and lines up to 160 characters.
- Keep comments sparse. A comment explains what the code can't say for itself: a formula's source, a unit, a
  non-obvious contract or a quirk of Minecraft or NeoForge. Longer physics explanations belong in
  [docs/physics](docs/physics/README.md).
- Every simulated result has to come from the model. Don't script an outcome to make a feature easier to use.

By contributing, you agree that your work is licensed under the project's [MIT License](LICENSE).
