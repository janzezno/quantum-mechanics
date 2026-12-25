# Photoelectric effect

The first experiment: a Light Source (a mercury lamp with a filter wheel) shines on a Photoelectric Cell with a sodium
cathode. Below a threshold wavelength no electron ever leaves, however bright the light. Above it, the cell's
electrometer settles at a voltage that depends on the colour and not on the brightness.

Code: [`PhotoelectricEffect`](../../physics/src/main/java/qmech/physics/optics/PhotoelectricEffect.java),
[`PhotoelectricCell`](../../physics/src/main/java/qmech/physics/optics/PhotoelectricCell.java). World side:
[`PhotoelectricCellBlockEntity`](../../neoforge/src/main/java/qmech/common/beamline/PhotoelectricCellBlockEntity.java),
[`LightFilter`](../../neoforge/src/main/java/qmech/common/beamline/LightFilter.java).

## Einstein's equation

A photon gives all its energy $hf$ to one electron, which must spend the metal's work function $\varphi$ to leave it.
So no electron leaves unless $hf > \varphi$, however many photons arrive, and the fastest leave with

$$K_{max} = hf - \varphi$$

Energies are in electronvolts, so $K_{max}$ in eV is also the voltage, in volts, that stops the fastest electron. The
longest wavelength that ejects electrons is $\lambda = hc/\varphi$.

Sodium's work function is 2.36 eV (CRC Handbook of Chemistry and Physics), so its threshold is 525 nm. The lamp's lines
are mercury's strongest in and near the visible (NIST Atomic Spectra Database), to the nearest nanometre:

| Filter | Wavelength | Photon energy | $K_{max}$ on sodium |
|---|---|---|---|
| Yellow | 578 nm | 2.15 eV | none |
| Green | 546 nm | 2.27 eV | none |
| Blue | 436 nm | 2.84 eV | 0.48 eV |
| Violet | 405 nm | 3.06 eV | 0.70 eV |
| Ultraviolet | 365 nm | 3.40 eV | 1.04 eV |

The yellow doublet at 577.0 and 579.1 nm counts as one line at 578 nm. Without a filter all five lines shine at once,
each photon from any of them equally often.

## The photocell and its electrometer

The cell is a vacuum photocell read by a self-charging electrometer, as in the h/e apparatus of teaching labs. Light
ejects electrons from the cathode, they charge the anode, and the anode's voltage rises until it turns back even the
fastest of them. The reading then stops at the stopping voltage $(hf - \varphi)/e$. Brighter light only gets it there
sooner.

The model, one photon at a time:

- A photon with $E \le \varphi$ ejects nothing.
- A photon with $E > \varphi$ ejects one electron with probability $\eta$, the quantum efficiency, taken as the same at
  every energy. The cell has $\eta = 10\,\%$.
- The electron's kinetic energy is uniform on $(0, K_{max}]$. Electrons come from levels down to $hf - \varphi$ below
  the top of the metal's band, and an even spread is the textbook simplification. The draw is $K_{max}(1 - u)$ with
  $u \in [0, 1)$, so every electron leaves with some energy.
- It reaches the anode, at voltage $V$, if its kinetic energy exceeds $eV$, and then raises the anode by one step of
  $e/C$, 1 mV in the cell.

So per photon $dV/dN = \eta \cdot \text{step} \cdot (1 - V/K_{max})$, and after $N$ photons

$$V \approx K_{max}\left(1 - e^{-\eta\,\text{step}\,N / K_{max}}\right)$$

An electron arrives only with more than $eV$ to spare, so the reading never passes $K_{max}$ by a whole step. Light of
several lines charges the cell to the stopping voltage of its highest.

## What "no electrons" proves

The research that shows the threshold asks for a run in which no electron reached the anode. That proves nothing
until enough photons fell on the cathode, so the criterion also sets a minimum photon count. At $\eta = 10\,\%$, 88
photons above the threshold leave none behind with probability $0.9^{88} < 10^{-4}$, and the research asks for 50,000
([Statistics](statistics.md)).

The dim run asks for 300 electrons. An anode at the stopping voltage turns every electron back, so a run counts at most
about $K_{max}/\text{step}$ of them: 480 under the blue line, the weakest that ejects any.
