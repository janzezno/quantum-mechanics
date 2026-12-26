# Randomness

Quantum outcomes are random, and the mod draws every one of them honestly from the Born rule. Where the random numbers
come from matters for three reasons: multiplayer fairness, reproducible tests, and saved games that carry on exactly.

## Only the server rolls

All randomness is drawn on the server. Clients never roll dice and never see a quantum state, only results: hits on a
screen, counts, a Bloch Viewer estimate. If a client could read a cell's state, a player could know a measurement's
outcome before making it, which no real experiment allows.

So a prepared Qubit Cell reaches a client *sealed*
([`QubitSeal`](../../neoforge/src/main/java/qmech/common/qubit/QubitSeal.java)). The server encrypts the state with
AES-GCM under a 128-bit key that it makes at startup and forgets at shutdown, with a fresh 12-byte nonce per seal.
The client holds the sealed bytes beside a placeholder (the maximally mixed state) and sends them back unchanged. The
creative inventory sends a client's copy of an item back to the server, so without the seal a cell moved in creative
mode would lose its state. A seal that doesn't open, from another server run or tampered with, becomes the placeholder.

## Seeded runs

Physics code never calls a global random source. Every method that draws takes a
`java.util.random.RandomGenerator` from its caller, so a fixed seed reproduces a whole run. That is how the unit tests
check statistical claims: they run thousands of shots with a fixed seed and compare against the exact distribution.

In the world, each experiment owns a *run*: a Detection Screen, a Spin Detector, a Photoelectric Cell, a Measurement
Chamber, a Bloch Viewer and a laser's interferometer each keep one. A run has one seed, drawn when it starts, and one
setup. When the setup changes (another wavelength, another magnet, another basis), or the player presses Clear, a new
run starts with a new seed. So the counts of a run always come from one experiment, and a criterion can judge them.

## Resuming a run

The world saves a run's seed and its counts, never a generator object.

- The Measurement Chamber, the Bloch Viewer and a laser's interferometer run make one generator per draw, from the seed
  and the index $n$ of the draw:

  ```java
  new SplittableRandom(seed ^ (n * 0x9E3779B97F4A7C15L))
  ```

  (The constant is $2^{64}/\varphi$, the golden-ratio increment that `SplittableRandom` itself uses to spread seeds.)
  Draw $n$ gives the same outcome whether or not the world was reloaded before it.
- The Detection Screen, the Spin Detector and the Photoelectric Cell use a varying number of random numbers per
  particle, so each draws from one stream and saves how many numbers it has taken. `SplittableRandom` makes its $k$-th
  number by mixing $\text{seed} + k\gamma$, so the stream can start again anywhere:
  [`ResumableRandom`](../../physics/src/main/java/qmech/physics/sim/ResumableRandom.java) gives the same numbers as
  `SplittableRandom` from the same seed, starting at a saved position. Each particle's outcome then depends only on the
  seed and the particles before it, not on how many arrive per tick or when the world was saved.

Either way a loaded run carries on, determined by its seed, with nothing replayed.

## Tests can fix the seed

Each run-owning block entity has a test hook that fixes the seed of its next run, such as
`MeasurementChamberBlockEntity.seedNextRun`. The world-side tests (GameTests) use it to get the same outcomes on every
run, so a test that checks a statistical result never flakes.
