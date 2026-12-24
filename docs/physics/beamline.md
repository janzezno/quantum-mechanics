# Beamline

Beamlines are built from blocks: a source, optical components, and a detector. The mod reads the layout from block
positions and computes what reaches each detector by adding complex amplitudes. It never steps a beam per tick: a
layout is solved once when it changes, and then each particle is one draw from the solved probabilities.

Code: [`OpticalModes`](../../physics/src/main/java/qmech/physics/optics/OpticalModes.java). World side:
[`Beamline`](../../neoforge/src/main/java/qmech/common/beamline/Beamline.java),
[`Interferometer`](../../neoforge/src/main/java/qmech/common/beamline/Interferometer.java),
[`BeamSourceBlockEntity`](../../neoforge/src/main/java/qmech/common/beamline/BeamSourceBlockEntity.java),
[`PhotonRun`](../../neoforge/src/main/java/qmech/common/beamline/PhotonRun.java).

## Tracing

A beam leaves its source's front and runs along a straight horizontal line. It crosses air and blocks tagged
`qmech:beam_transparent` (clear glass). Distances come from block positions, one block being one metre.

- **Slit experiments** ([Double slit](double-slit.md)): the beam may pass one Slit Plate and any number of Which-Path
  Detectors, each facing along the beam, and ends at a Detection Screen facing the source.
- **Light** from a Light Source runs the same way to a Photoelectric Cell ([Photoelectric effect](photoelectric.md)).
- **Atoms** from an Atom Oven pass Stern–Gerlach Magnets to a Spin Detector ([Stern–Gerlach](stern-gerlach.md)).
- **Lasers** can also branch: Mirrors and Beam Splitters turn the beam, and Phase Shifters, Polarizers and Wave Plates
  act on it, ending at Single-Photon Detectors. That is an interferometer, below.
- **Power** from a Power Laser runs to a Photonic Generator ([Solar power](solar.md)).

Anything else stops the beam. A source keeps its last trace with the cells it crossed and their block states, and
checks each tick, by identity comparisons along the path, that nothing changed. A new trace or setting rebuilds the
experiment. So a steady beam costs a few comparisons per tick and allocates nothing.

## Optical modes

An interferometer carries one monochromatic photon through a network of ideal elements.
[`OpticalModes`](../../physics/src/main/java/qmech/physics/optics/OpticalModes.java) gives each path two complex
amplitudes, for two orthogonal linear polarizations (vertical and horizontal in the local frame). Elements act in
propagation order:

| Element | Action |
|---|---|
| Free propagation over $L$ | phase $2\pi L/\lambda$ |
| Phase Shifter | phase $\varphi$, 0–345° in 15° steps |
| Mirror | phase $\pi/2$ (factor $i$), the same reflection convention as the splitter |
| Beam Splitter | outputs $t a + i r b$ and $t b + i r a$, with $t = \sqrt{1-R}$, $r = \sqrt R$ |
| Polarizer | projects onto its transmission axis; the rest is absorbed |
| Wave Plate | the slow axis falls behind the fast axis by $\pi/2$ (quarter wave) or $\pi$ (half wave) |
| Single-Photon Detector | counts $\|V\|^2 + \|H\|^2$ |

Some reasons behind the details:

- **Propagation phase.** Even one metre spans millions of wavelengths, so the distance is first reduced modulo
  $\lambda$ (`Math.IEEEremainder`). Multiplying the raw distance by $2\pi/\lambda$ would lose the phase to rounding.
- **The splitter's $i$.** A symmetric lossless splitter must be unitary, and the relative phase $\pi/2$ between
  transmission and reflection is what makes its two columns orthogonal. A splitter acts on both polarizations
  separately.
- **Detectors add powers.** A detector sums the squared moduli of both polarizations. So orthogonal polarizations on
  two arms remove interference even though the detector can't read polarization: the marker is still there.
- **Absorption.** A polarizer adds the power it rejects to an absorption total. Different absorption events can be told
  apart, so their probabilities add. The solved distribution has one entry per output plus one for absorption, so a
  single draw accounts for every photon.

**Frame.** The horizontal axis is carried by every reflection into the outgoing beam's horizontal axis, so mirrors and
splitters act alike on both polarizations. A real reflection mirrors the picture: looking along the beam, the
horizontal axis points to the same side after an even number of reflections and to the other side after an odd number,
so light at 45° comes out of one reflection at 135°. The world side places polarizer and wave-plate angles in that
frame: an angle set on a block is read looking at its front, clockwise from up, and mirrored through the back.

## Solving a network

[`Interferometer`](../../neoforge/src/main/java/qmech/common/beamline/Interferometer.java) traces one laser's network.
Each splitter has two pairs of input ports, one for each direction through the plate, and the two inputs of a pair
share one node even when their arms have different lengths. Visiting the outputs first detects feedback loops.
Reversing that order then gives each splitter both incoming amplitudes before it acts. So the solve is linear in the
size of the network, with no enumeration of the exponentially many routes. A network has at most 8 outputs.

The solved probabilities go into a [`HitDistribution`](../../physics/src/main/java/qmech/physics/optics/HitDistribution.java),
and each photon the laser sends is one draw from it ([Randomness](randomness.md)).

## Visibility and which-path

Two paths recombined by a balanced splitter can show fringes of visibility

$$V = \frac{2\,|\langle a | b \rangle|}{\|a\|^2 + \|b\|^2}$$

where $a$ and $b$ are their polarization amplitudes. A phase sweep in either path moves each output between
$(1 \pm V)/2$ of the power the two carry. Which-path distinguishability is then $D = \sqrt{1 - V^2}$ (Englert's duality,
an equality for these pure states). Orthogonal polarizations, or an empty path, give $V = 0$. The analyzer reports $D$
where the last two beams meet. When no two beams meet, $D = 1$: the port alone tells the path.

## Why two lossless outputs prove interference

The Mach–Zehnder research asks for a dark port, and the criterion has to make sure only interference can produce one.

Without interference, a beam splitter shares its inputs' photons equally: inputs carrying $p$ and $q$ give $(p + q)/2$
at each output. A lossless apparatus with two outputs has one splitter that divides the beam and any number that
recombine it, so without interference each port gets exactly half. A port far from half, such as a dark one, can only
come from interfering amplitudes.

So the criterion requires exactly two outputs and no absorption. More outputs would let a cascade of splitters fake a
dark port (1/2, 1/4, 1/8 …). Absorption would let a polarizer darken a port by absorbing its photons.

## The quantum eraser

Marking the two arms with orthogonal polarizations makes them distinguishable ($D = 1$). Each port of a lossless
two-output apparatus then gets half, whatever the phase.

A Polarizer in front of each output, passing the same polarization at every port, projects both arms onto one
polarization and forgets which arm a detected photon came from. The detected photons show fringes again, a dark port
among them, while half of all photons are absorbed.

The eraser condition requires that, after the last splitter on its route, every detector sees exactly one Polarizer,
all at the same angle in the solver's frame, and no Wave Plate. Without it, one Polarizer that blocks one port and
leaves the other alone would darken that port without any interference.
