# Solar power

The Photonic Generator turns light into FE through a stack of up to two solar cells. Its output follows from two
pieces of physics: the spectrum of the light, and the photoelectric rule with a band gap in place of the work function.
The same model makes power beaming with the Power Laser work.

Code: [`Photovoltaics`](../../physics/src/main/java/qmech/physics/optics/Photovoltaics.java),
[`PhotonSpectrum`](../../physics/src/main/java/qmech/physics/optics/PhotonSpectrum.java),
[`Blackbody`](../../physics/src/main/java/qmech/physics/optics/Blackbody.java),
[`LaserLine`](../../physics/src/main/java/qmech/physics/optics/LaserLine.java). World side:
[`PhotonicGeneratorBlockEntity`](../../neoforge/src/main/java/qmech/common/energy/PhotonicGeneratorBlockEntity.java),
[`Sunlight`](../../neoforge/src/main/java/qmech/common/energy/Sunlight.java),
[`PowerLaserBlockEntity`](../../neoforge/src/main/java/qmech/common/beamline/PowerLaserBlockEntity.java).

## The ultimate efficiency

The model is the "ultimate efficiency" of Shockley and Queisser (1961, J. Appl. Phys. 32, 510). A photon below a
cell's band gap $E_g$ passes through it. A photon at or above the gap is absorbed and gives exactly $E_g$: its energy
above the gap is lost as heat. So a narrow gap catches many photons and keeps little of each, a wide gap keeps much of
few, and the best single gap for a spectrum lies in between.

All a cell needs to know about the light is what share of its photons lies above an energy, $N(\ge E)$, and the mean
energy of a photon, $\langle E \rangle$ (the light's power divided by its photon flux). A single cell then keeps

$$\eta = \frac{E_g \cdot N(\ge E_g)}{\langle E \rangle}$$

of the light's power.

Real cells also lose the difference between the gap and their working voltage, and some carriers to recombination.
Those losses are a fixed factor for a given cell, so they are left to the game's FE scale.

## Stacks

Light meets the cells in order, top first. Each photon goes to the first cell whose gap it clears, so a cell gets only
the photons above its own gap and below the narrowest gap above it:

$$\eta_i = \frac{E_{g,i}\,\big(N(\ge E_{g,i}) - N(\ge E_{above})\big)}{\langle E \rangle}$$

A wide gap on top keeps the energetic photons at its higher gap and lets the rest through to a narrower one: a tandem.
A narrow gap on top takes everything a wider one below could use, which leaves that one dark. A cell whose gap isn't
narrower than every gap above it gets 0.

## The sun as a black body

The sun is close enough to a black body at its effective temperature, 5772 K (IAU 2015 Resolution B3), for these limits:
Shockley and Queisser used one too. Absorption bands of the atmosphere are left out.

By Planck's law the photon flux per unit energy is $n(E) \propto E^2/(e^{E/kT} - 1)$. With $x = E/kT$, the photons
above $x$ come to

$$\Phi(x) = \int_x^\infty \frac{t^2}{e^t - 1}\,dt = \sum_{k=1}^\infty e^{-kx}\left(\frac{x^2}{k} + \frac{2x}{k^2} + \frac{2}{k^3}\right)$$

(expand $1/(e^t - 1) = \sum e^{-kt}$ and integrate each term), and all photons to $\Phi(0) = 2\zeta(3)$. Their energy
is $kT \cdot \pi^4/15$, so a mean photon carries $kT \cdot \pi^4 / (30\,\zeta(3)) \approx 2.70\,kT$, 1.34 eV for the
sun. The series terms shrink monotonically, so the sum stops once a term no longer changes it.

| Stack (top first) | Band gaps | Share of sunlight | FE/t at a clear noon |
|---|---|---|---|
| Silicon | 1.12 eV | 43.8 % | 45 |
| Selenium | 1.95 eV | 30.4 % | 31 |
| Selenium over silicon | 1.95, 1.12 eV | 56.8 % | 58 |
| Silicon over selenium | 1.12, 1.95 eV | 43.8 % | 45 (selenium dark) |

The best single gap for a 5772 K black body is about 1.08 eV, or $2.17\,kT$, at 43.9 %. The FE scale is set so that a
silicon cell alone makes 45 FE per tick at a clear noon, and every other stack scales from it by its efficiency. The
server's `energy.sunlightMultiplier` scales sunlight's FE, and never a beam's.

## Sunlight

[`Sunlight`](../../neoforge/src/main/java/qmech/common/energy/Sunlight.java) gives the light on a horizontal surface,
from 0 to 1. A flat panel catches the sun in proportion to the sine of the sun's height above the horizon (Lambert's
cosine law). Minecraft's sun crosses the zenith at noon, so that is the cosine of the sun angle. Nothing comes through
without open sky above, in a dimension without a sky, or from the moon, whose light is about a four-hundred-thousandth
of the sun's. Clouds let through 30 % in rain and 10 % in a thunderstorm, where the biome has weather at all: desert
skies stay clear. The spectrum is taken as the sun's at every height. Real light near the horizon is redder and dimmer,
having crossed more air, and that is left out.

The generator reads sunlight every 20 ticks. Output between whole FE carries over from tick to tick, so dim light still
adds up.

## Power beaming

A laser is one line: every photon has the same energy $E = hc/\lambda$. All of it goes to the first cell whose gap the
line clears, which keeps $E_g/E$ of it. A line below every gap gives nothing: the photoelectric threshold, unsoftened.
So a line just above a cell's gap is the best light that cell can get, which is why power beaming tunes the laser to
the receiver.

The Power Laser draws up to 80 FE per tick and puts half of it into the beam, as a good diode laser does. Below
8 FE per tick it doesn't lase at all, as a laser diode below its threshold current doesn't, and the FE it draws becomes
heat. Its wavelength runs from 400 to 700 nm in 10 nm steps.

| Laser line | Photon energy | On a selenium cell (1.95 eV) | FE back per FE drawn |
|---|---|---|---|
| 630 nm | 1.968 eV | keeps 99.1 % | 0.50 |
| 640 nm | 1.937 eV | below the gap: nothing | 0 (0.29 with silicon below) |

So the whole link is lossy at every wavelength, and FE → light → FE can never gain.
