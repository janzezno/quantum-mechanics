# Decoherence

A qubit left alone doesn't keep its state. Its surroundings exchange energy with it and jiggle its frequency, and the
Bloch vector shrinks. That is why Qubit Cells are kept cold and shielded, and why stale cells stop finding ore. This
page covers the decay law, how the environment sets its rates, and how the mod applies it without ticking every cell.

Code: [`Decoherence`](../../physics/src/main/java/qmech/physics/quantum/Decoherence.java),
[`QubitModel`](../../physics/src/main/java/qmech/physics/quantum/QubitModel.java),
[`Environment`](../../physics/src/main/java/qmech/physics/quantum/Environment.java),
[`Cryostat`](../../physics/src/main/java/qmech/physics/thermal/Cryostat.java). World side:
[`Environments`](../../neoforge/src/main/java/qmech/common/environment/Environments.java),
[`Cryogenics`](../../neoforge/src/main/java/qmech/common/environment/Cryogenics.java),
[`QubitState`](../../neoforge/src/main/java/qmech/common/qubit/QubitState.java),
[`QubitStorageBlockEntity`](../../neoforge/src/main/java/qmech/common/qubit/QubitStorageBlockEntity.java).

## The decay law

The model is the Bloch equations without a drive, in the frame that turns with the qubit, so there is no Larmor
precession. After $t$ seconds:

$$x(t) = x\,e^{-t/T_2}, \qquad y(t) = y\,e^{-t/T_2}, \qquad z(t) = z_{eq} + (z - z_{eq})\,e^{-t/T_1}$$

- **T₁** is energy relaxation (generalized amplitude damping). Energy exchange with the surroundings pulls the
  populations toward thermal equilibrium $z_{eq}$. A warm qubit has $z_{eq} \approx 0$ and shrinks to the centre of the
  ball. A cryogenic one has $z_{eq} \approx 1$ and drifts to $|0\rangle$.
- **T₂** is the loss of coherence, the length of the vector's x–y part. Energy loss alone already dephases at the rate
  $1/(2T_1)$, so $T_2 \le 2T_1$. A longer T₂ would not be a physical (completely positive) channel, and the
  constructor refuses it.

The equilibrium follows from the Boltzmann ratio of the populations, $p_1/p_0 = e^{-hf/k_BT}$:

$$z_{eq} = \tanh\frac{hf}{2k_BT}$$

At 0 K it is 1, the ground state. The mod's qubits are 5 GHz transmons, and at room temperature (288 K)
$z_{eq} \approx 4 \cdot 10^{-4}$: practically the fully mixed centre.

In code, $z$ is computed as the weighted mean $z\,e^{-t/T_1} + z_{eq}(1 - e^{-t/T_1})$. With $T_1 = \infty$ the
weight is exactly 1, so $z$ comes back unchanged bit for bit.

## Where the rates come from

[`QubitModel`](../../physics/src/main/java/qmech/physics/quantum/QubitModel.java) turns an
[`Environment`](../../physics/src/main/java/qmech/physics/quantum/Environment.java) (temperature, electromagnetic noise,
radiation) into T₁, T₂ and $z_{eq}$. Each source is a channel with its own rate, and rates add:

| Channel | Rate | Pulls toward |
|---|---|---|
| Thermal bath | $\Gamma_{th} = \coth(hf/2k_BT)\,/\,T_{1,0}$ | $z_{th} = \tanh(hf/2k_BT)$ |
| Radiation | $\Gamma_{rad} = c_{rad} \cdot \text{dose rate}$ | $z = 0$ |
| Noise | $\Gamma_\varphi = c_{noise} \cdot \text{noise}$ | dephasing only |

$$\frac{1}{T_1} = \Gamma_{th} + \Gamma_{rad}, \qquad z_{eq} = \frac{\Gamma_{th}\,z_{th}}{\Gamma_{th} + \Gamma_{rad}}, \qquad \frac{1}{T_2} = \frac{1}{2T_1} + \Gamma_\varphi$$

- **Thermal bath.** A qubit coupled to a bath of bosons with $\bar n$ quanta per mode decays at $\gamma(\bar n + 1)$ and
  is excited at $\gamma \bar n$. The sum is $\gamma \coth(hf/2k_BT)$. At 0 K only spontaneous emission is left, at the
  rate $1/T_{1,0}$. When $k_BT \gg hf$ the rate grows in proportion to $T$, which is why cooling lengthens T₁ so much.
  The net downward rate $\Gamma_{th} z_{th} = 1/T_{1,0}$ is the same at every temperature.
- **Radiation** breaks Cooper pairs into quasiparticles, which drive both transitions alike, so it pulls toward the
  mixed centre. The mod has no radiation source of its own. Other mods can register one.
- **Electromagnetic noise** only shifts the qubit's frequency at random. It dephases without exchanging energy.

Every channel keeps $T_2 \le 2T_1$, so the result is always physical. The server's `coherenceTimeMultiplier` stretches
both lifetimes by the same factor, applied after the rates are summed. That keeps the balance between channels, the
equilibrium and the bound.

### Calibration

The model is calibrated so that a quiet qubit at 288 K has $T_1 = 600$ s of game time, which fixes
$T_{1,0} = 600\text{ s} \cdot \coth(hf/2k_B \cdot 288\text{ K}) \approx 1.44 \cdot 10^6$ s. One unit of noise dephases
at $1/(2 \cdot 600\text{ s})$, the quiet room-temperature rate, so a running machine one block away halves T₂ at room
temperature. One Sv/h of radiation relaxes as fast as room temperature.

| Where the cell is | T₁ | T₂ | $z_{eq}$ |
|---|---|---|---|
| 288 K, quiet | 10 min | 20 min | 0.0004 |
| 288 K, a running machine one block away | 10 min | 10 min | 0.0004 |
| 77 K, quiet | 37 min | 75 min | 0.0016 |
| 4 K, quiet | 12 h | 24 h | 0.03 |
| 4 K, one unshielded machine one block away | 12 h | 20 min | 0.03 |
| 4 K, the same machine behind a shield | 12 h | 14 h | 0.03 |

The last three rows show why the Qubit Storage needs both cooling and a shield: a Cryocooler is itself a running
machine beside the storage, so cooling alone lengthens T₁ but leaves T₂ near its warm value.

## The environment in the world

[`Environments.sample`](../../neoforge/src/main/java/qmech/common/environment/Environments.java) builds the environment
at a block position:

- **Temperature.** The biome's climate temperature on a scale where plains are 288 K and one unit of vanilla's biome
  temperature is 25 K (desert 318 K, snowy plains 268 K). Above y = 80 it cools as vanilla does, without vanilla's noise
  term so a reading doesn't jitter from block to block. A dimension where water boils (the Nether) is 40 K warmer.
  Blocks in the `qmech:heat_sources` data map add their temperature change times $1/d^2$. Blocks alone can't cool
  below 200 K: cryogenic temperatures take machines built for them.
- **Noise.** Blocks in the `qmech:em_noise_sources` data map add their noise times $1/d^2$. A running qmech machine
  makes one unit one block away. Another mod's block that offers FE and has no entry counts a quarter of a unit, since
  holding FE doesn't prove a block runs anything. A lightning strike adds 10,000 units at one block, out to 32 blocks,
  for 40 ticks.
- **Radiation.** The sum of the registered radiation sources.

Heat and noise sources count within 8 blocks. Each chunk section's sources are found by one scan, which is kept until a
block in the section changes, and a sample adds up the sources of the 27 sections around it at their exact distances.

## Cooling and shielding

The Qubit Storage's inside has a temperature of its own. A running Cryocooler whose cold head touches the storage pulls
it toward 4 K, the base of a two-stage helium cryocooler. When the coolers stop, it warms back toward its surroundings.
Each process is Newton's law of cooling:

$$\text{cooling: } T(t) = T_{base} + (T_0 - T_{base})\,e^{-n t/\tau_{cool}}, \qquad \text{warming: } T(t) = T_{amb} + (T_0 - T_{amb})\,e^{-t/\tau_{warm}}$$

with $\tau_{cool} = 30$ s, $\tau_{warm} = 120$ s, and $n$ cold heads. Their cooling power adds, so $n$ heads pull the
heat out $n$ times as fast. The base temperature is set by the helium cycle and is the same for any number. While the
cooler runs, the heat leaking in is left out: a working cryostat's insulation keeps it far below the cooler's capacity.
The closed forms compose exactly, so the temperature can be read whenever it matters, not every tick. Between two
readings the storage adds up the seconds each cold head actually ran and cools for that long, then warms for the time
none ran, so a cooler short of power cools only as much as the power it gets.

A Decoherence Shield touching the storage lets in 1 % of the outside noise, lightning included, about what a mu-metal
and superconducting shield gives at low frequencies. More shields do no more. A shield does nothing against radiation,
which takes mass, not a magnetic shield.

### Dilution

The Dilution Refrigerator goes below the cryocooler's 4 K. Its built-in cryocooler first precools the mixing chamber
along the curve above. Below 4.2 K, where helium boils, the ³He/⁴He mixture condenses and dilution takes over. ³He
crossing from the concentrated phase into the dilute one takes up heat at a rate $\dot Q = a T^2$, and below 1 K the heat
capacity of the metal around it is electronic, $C = \gamma T$. Then $\gamma T\,\dot T = -a(T^2 - T_{base}^2)$, so the
square of the temperature relaxes exponentially:

$$T(t)^2 = T_{base}^2 + (T_0^2 - T_{base}^2)\,e^{-t/\tau_{dil}}$$

with $T_{base} = 10$ mK and $\tau_{dil} = 20$ s. From room temperature that gives 3.6 min of precooling, 130 mK after
about 6 min and 20 mK after 7.3 min. Without power, or with the structure broken, it warms along the cryostat's warming
curve. A formed cryostat shields its inside as a Decoherence Shield does.

Code: [`DilutionCryostat`](../../physics/src/main/java/qmech/physics/thermal/DilutionCryostat.java),
[`DilutionRefrigeratorBlockEntity`](../../neoforge/src/main/java/qmech/common/environment/DilutionRefrigeratorBlockEntity.java).

### Thermal photons

For a single qubit, 4 K is already cold: T₁ is 12 hours. Millikelvin matters for operations that couple two qubits.
The coupler between them is an oscillator, and at temperature $T$ each of its modes holds the Bose–Einstein number of
photons

$$\bar n = \frac{1}{e^{hf/k_BT} - 1}$$

At 5 GHz that is about 1,200 at 288 K, 16 at 4 K, 0.1 at 100 mK and $4 \cdot 10^{-11}$ at 10 mK. A thermal photon in the
coupler shifts the qubits' phases at random during the operation. It is the same bath as T₁'s: a two-level system in
it has $z_{eq} = 1/(2\bar n + 1)$.

### Entangling through a thermal coupler

The Entanglement Source entangles two qubits through a coupler with two modes at the refrigerator's inside
temperature. A thermal mode is empty with probability $1/(1+\bar n)$, so both are empty with probability

$$v = \frac{1}{(1+\bar n)^2}$$

The operation makes Φ+ when both are empty. A photon in either mode kicks the qubits' phases and populations at random
during the operation, which the model takes as fully scrambling the pair: it leaves the maximally mixed state $I/4$.
The pair is the Werner state $v\,|\Phi^+\rangle\langle\Phi^+| + (1-v)\,I/4$, whose CHSH value is $2\sqrt2\,v$ at
every choice of angles. It beats 2 only for $v > 1/\sqrt2$, that is $\bar n < 2^{1/4} - 1 = 0.189$, which at 5 GHz is
below 130.5 mK.

| T | n̄ | v | 2√2 v |
|---|---|---|---|
| 10 mK | 4·10⁻¹¹ | 1.000 | 2.83 |
| 100 mK | 0.100 | 0.826 | 2.34 |
| 130 mK | 0.188 | 0.709 | 2.005 |
| 4 K | 16.2 | 0.0034 | 0.01 |

Code: [`ThermalPhotons`](../../physics/src/main/java/qmech/physics/thermal/ThermalPhotons.java),
[`ThermalCoupler`](../../physics/src/main/java/qmech/physics/thermal/ThermalCoupler.java).

## Lazy decay

Decay depends only on elapsed time, and decaying for $a$ seconds then $b$ seconds equals decaying for $a + b$ seconds.
So no cell is ticked. Each [`QubitState`](../../neoforge/src/main/java/qmech/common/qubit/QubitState.java) carries the
game tick up to which its vector is decayed. Whoever reads it next *settles* it first: decays it from that tick to now,
in the environment it sat in, then stamps it with the present tick. A cell in a chest costs nothing.

The Qubit Storage settles its cells at the right environment for each stretch of time:

- **A cell comes in.** Its time outside is charged at the ambient environment at the storage, as any machine charges a
  cell it reads.
- **The inside changes.** Every 10 ticks the storage samples its inside. When the sample differs from the last one,
  every cell is settled up to now at the old environment, so each stretch is charged at the environment it was spent
  in, to within one interval.
- **A cell leaves.** By any way out (a hopper, a click, a shift-click, a hotbar swap, breaking the block), its time
  inside is charged at the inside environment while it is still in its slot. A cell taken out never carries the
  storage's protection away.

A Scanner Dock does the same for the magazine of the scanner docked in it. A cell queued beside the scanner still counts
as outside until it is loaded.

The inside temperature is saved with the world. While the storage is unloaded no machine runs there, so its temperature
holds, and its cells' unloaded time is charged at the inside as it was saved.
