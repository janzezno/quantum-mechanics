# Stern–Gerlach

An Atom Oven sends silver atoms through a row of Stern–Gerlach Magnets to a Spin Detector. Each magnet measures the
spin along its own axis. Measuring along x after z randomizes z again: the experiment shows that the spin components
don't commute.

Code: [`SternGerlachSequence`](../../physics/src/main/java/qmech/physics/quantum/SternGerlachSequence.java),
[`BlochVector.probabilityAlong`](../../physics/src/main/java/qmech/physics/quantum/BlochVector.java). World side:
[`SpinDetectorBlockEntity`](../../neoforge/src/main/java/qmech/common/beamline/SpinDetectorBlockEntity.java),
[`MagnetSetting`](../../neoforge/src/main/java/qmech/common/beamline/MagnetSetting.java).

## The model

A spin-½ state is a point in the Bloch ball, like a qubit ([Qubits](qubits.md)). The oven's atoms are unpolarized:
each spin is in the maximally mixed state at the centre.

A magnet's field gradient splits the beam in two by the spin along the field, so it measures the spin along that
axis $\vec n$: up with the Born probability $(1 + \vec r \cdot \vec n)/2$, or down. Each atom leaves in one beam or the
other, collapsed onto that beam's spin state.

The axis lies across the beam at an angle $\theta$ from vertical,

$$\vec n = (\sin\theta, 0, \cos\theta)$$

in the frame where z points up, x to the right as seen from the oven, and y along the beam. A magnet's angle runs from
0° to 165° in 15° steps: 180° is the same magnet with its beams swapped. 0° measures along z (up or down) and 90° along x
(right or left).

## Filters and analyzers

A magnet set to let one beam through is a **filter**: it absorbs the atoms of the other. A magnet that passes both
beams still **measures**, since each atom leaves in one beam or the other. The detector behind the last magnet sees that
magnet's two spots, so the last magnet is the **analyzer**. Without any magnet the atoms land in one spot.

The classic sequence: a filter at 0° keeps spin up along z. An analyzer at 0° then finds every atom up. Put a filter at
90° between them, and the analyzer finds half up and half down again: the x measurement erased what z had established.

## Two ways to compute

- **One atom at a time** (`sendAtom`), for the detector's counts. Each magnet draws the outcome by the Born rule from
  the atom's current state and collapses it, and a filter absorbs the atom if it leaves in the other beam. Each
  magnet's two eigenstates are computed once, so an atom allocates nothing on its way.
- **The exact distribution** (`probability`), for tests and for the transmission through each gap. It follows the beam
  as a whole: a filter keeps the share of atoms in its beam and leaves them in its spin state, and a magnet that passes
  both beams leaves the mixture of its two states, $\vec r \to (\vec r \cdot \vec n)\,\vec n$.

The oven sends 4 atoms per tick while powered.

## Judging a run

The research criterion compares the run's magnets by the angles between them, modulo 180°. Turning the whole apparatus
about the beam changes no physics, and a magnet turned by 180° is the same magnet with its beams swapped. So the
sequence 0°, 90°, then 0° also accepts 90°, 0°, then 90°.

The measured polarization along the analyzer, $P = (n_\uparrow - n_\downarrow)/(n_\uparrow + n_\downarrow)$, is
judged by $|P|$, so a run passes whichever beam its filters kept. Its standard error is at most $1/\sqrt N$
([Statistics](statistics.md)).
