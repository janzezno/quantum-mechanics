# Quantum sensing

The Quantum Scanner is a handheld Ramsey magnetometer. It tells whether a chosen ore lies within 20 blocks, and which
way, by spending a batch of prepared Qubit Cells. Fresh cells find ore; stale cells can't tell, and the scanner says so.
That is what makes cooling and carrying fresh cells matter.

Code: [`RamseySensing`](../../physics/src/main/java/qmech/physics/quantum/RamseySensing.java). World side:
[`QuantumScannerItem`](../../neoforge/src/main/java/qmech/common/scanner/QuantumScannerItem.java),
[`ScannerTarget`](../../neoforge/src/main/java/qmech/common/scanner/ScannerTarget.java),
[`ScanReading`](../../neoforge/src/main/java/qmech/common/scanner/ScanReading.java).

The method is the Ramsey protocol of quantum magnetometry (Degen, Reinhard and Cappellaro, Rev. Mod. Phys. 89, 035002,
§IV.A and §IV.E).

## The one invented coupling

Ore gives off no field that turns a qubit's phase. The scanner assumes one, and that assumption is the only thing in
it that isn't real physics:

- Each target block within $R = 20$ blocks gives off a field of size $s \cdot \min(1, (r_0/r)^2)$ pointing toward it,
  for a block of strength $s$ at distance $r$, with $r_0 = 4$ blocks. Past $R$ it gives nothing. The inverse square makes
  the needle favour the nearest ore where veins are common.
- The fields of all target blocks add up as vectors to $\vec B$, which turns a probe's phase by

$$\varphi = \varphi_{max} \tanh(|\vec B| / B_0), \qquad \varphi_{max} = 1.5\text{ rad}, \quad B_0 = 0.025$$

The scanner is tuned to one target at a time, so only that target's blocks count. Targets are a datapack registry
(`qmech:scanner_target`), so packs choose what the scanner finds and how strong each target is.

A single block of strength 1 at the edge of the range has a field of $(4/20)^2 = 0.04$ and turns a probe by 1.38 rad.

## Everything after the coupling

A probe is prepared in $|+\rangle$, turned by $R_z(\varphi)$, and measured along x or y. A probe with transverse
contrast $C$ (the length of its x–y part, 1 when fresh, shrinking as it decoheres) reads up

$$\text{along x: } \frac{1 + C\cos\varphi}{2}, \qquad \text{along y: } \frac{1 + C\sin\varphi}{2}$$

Every cell is first settled where the holder stands ([Decoherence](decoherence.md)), so its real age and environment set
its contrast. The scanner never reads a state directly: what it knows about the cells' coherence, it measured with them.

## Three kinds of probe

A scan is a batch of 36 shots, dealt in blocks of six: strength, axis, strength, axis, strength, contrast. So each kind
of probe sees cells of the same ages.

- **Strength probes** (18) turn by the field's size $\varphi$, as a spin's phase turns with $|\vec B|$ whatever the
  field's direction (Larmor precession), and are read along y. They say whether a target is there.
- **Axis probes** (12, four per world axis) sense one world axis and are read along y. Together they give the field's
  direction.
- **Contrast probes** (6) turn by $\varphi$ and are read along x. They say whether the probes were coherent.

Splitting strength from direction is what lets a small batch find a target in any direction. Probes along the world
axes alone would see a target on a diagonal turn each of them by only $\varphi/\sqrt3$.

**Direction.** The horizontal axis probes work as a compass: they split the whole $\varphi$ by the direction of the
field's horizontal part, $\varphi_x = \varphi B_x / |B_h|$, however steeply the field dips. The vertical probe turns by
its share of the whole field, $\varphi_y = \varphi B_y / |\vec B|$. Had the horizontal probes taken their share of the
whole field too, a target steeply below would turn them by only $\varphi \cos(\text{dip})$, and their few shots could
no longer tell its bearing. The lean the probes read, $\arctan(\hat y_y / \sqrt{\hat y_x^2 + \hat y_z^2})$, is about
$\arctan(\sin(\text{dip}))$: it grows with the dip and reaches 45° straight up or down.

**Bearing error.** One axis component's standard error without a field is $\sigma = 1/\sqrt n$ for $n$ shots. The bearing's
typical error is taken as $\arctan(\sqrt2\,\sigma / |\hat y_h|)$: a few shots per axis have heavier tails than a normal
spread (four coin flips all land alike one time in eight), so the error is widened by $\sqrt2$, and twice it covers
96 % of bearings.

## The verdict

The batch is judged once, as a whole:

1. **Detected** when at least the detection threshold of strength probes read up. Without a field every y readout is a
   fair coin, whatever the probes' contrast, so the threshold is exact: the lowest count that field-free scans reach at
   most 0.5 % of the time. For 18 strength probes that is 15. A single block of strength 1 at the range's edge gives fresh
   probes a find 99.998 % of the time.
2. **Nothing** when every contrast probe reads up and fresh probes would find a reference vein (5 blocks at the edge of
   the range) at least 95 % of the time. A probe in a target's field reads x up only $(1 + C\cos\varphi)/2$ of the time,
   about half near a strong target, so a full contrast readout rules a target out. One contrast probe may read down if at
   most half the strength probes read up (and more than a probe fault has), since a target pulls that count well above
   half. Over bare rock this lifts "nothing" from 49 % to 71 % at $C = e^{-1/4}$, while a target there is still missed as
   "nothing" 0.5 % of the time; at $C = e^{-1}$ that is 3 %, and 7 % at $C = 0$. Tired probes read x down more often,
   so they rarely claim "nothing".
3. **Probe fault** when the strength readout lies as far below an even split as a find lies above it, or every contrast
   probe reads down. A $|+\rangle$ probe turned by less than $\pi/2$ reads neither below zero; a $|-\rangle$ probe turns
   both round.
4. **Too faint** when the contrast readout passes the same test but the reference is too faint for the batch to rule out.
5. Otherwise **low coherence**: undecided, and fresher probes would tell.

**Measured contrast.** Strength and contrast probes turn by the same $\varphi$ and read $C\sin\varphi$ and
$C\cos\varphi$, so $C^2 = (C\sin\varphi)^2 + (C\cos\varphi)^2$ whatever the field. Each square comes from a mean
$\hat m$ of $n$ shots, whose noise adds $(1 - m^2)/n$ to $\hat m^2$, so $(n\hat m^2 - 1)/(n - 1)$ estimates $m^2$ without
that bias.

Each scan stands alone. The scanner never gives a distance or coordinates: the player homes in by walking along the
needle and scanning again.
