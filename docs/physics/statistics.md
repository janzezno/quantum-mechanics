# Statistics

Every research in the mod is passed by a measured result: a visibility, a share of photons, a polarization, an
expectation value. Measurements are noisy, so a criterion has to make sure that noise can't pass for a result, and the
experiment screens have to tell a player whether a run that falls short needs more samples or a better setup.

Code: [`LimitTest`](../../physics/src/main/java/qmech/physics/stats/LimitTest.java). World side: the criteria in
[`qmech.common.research`](../../neoforge/src/main/java/qmech/common/research), such as
[`DoubleSlitCriterion`](../../neoforge/src/main/java/qmech/common/research/DoubleSlitCriterion.java).

## Standard errors

| Quantity | Standard error | At most |
|---|---|---|
| A share $p$ over $N$ independent trials (a port's share of photons) | $\sqrt{p(1-p)/N}$ | $1/(2\sqrt N)$ |
| A mean $m$ of $N$ outcomes of ±1 (a polarization, $\langle\sigma\rangle$) | $\sqrt{(1-m^2)/N}$ | $1/\sqrt N$ |
| A fringe visibility from $N$ hits | $1/\sqrt{J}$, the fit's observed information | see [Double slit](double-slit.md) |

## Settled results

A criterion with a range accepts only a measurement precise enough to settle it:

- **Share, polarization and expectation** criteria count at least 100 samples. That pins a share to within 0.05 and a
  ±1 mean to within 0.1, one standard error at worst.
- **Visibility** criteria require that the screen resolves the fringes and that the fit's standard error is at most
  0.1 (by default). With fringes the screen can't resolve, 500 hits fit any visibility, so "visibility at most 0.2" would
  pass for fringes that are still there.
- **Counts of zero** need enough trials to mean something. A photoelectric run with no electrons proves the threshold
  only after enough photons ([Photoelectric effect](photoelectric.md)).

Polarization and expectation are judged by their absolute value, so a run passes whichever of the two states its setup
favours.

## The shipped thresholds

Each limit of the mod's own research sits far enough from what a working setup gives, and from what a wrong one gives,
that chance decides neither. The margins below are in standard errors of the table above, at the sample count the
research asks for.

| Research | Sample | Limit | Margin |
|---|---|---|---|
| Wave–Particle Duality, Matter Waves | 500 hits | fringes visible at ≥ 0.8, gone at ≤ 0.2 | the fit's own error, at most 0.1 |
| Photoelectric Effect | 50,000 photons at full intensity; 300 electrons at the lowest | no electron; electrons | [Photoelectric effect](photoelectric.md) |
| Spin | 500 atoms | repeated z: $\lvert P\rvert \ge 0.9$; z, x, z: $\lvert P\rvert \le 0.2$ | 0.2 is 4.5σ of a 50/50 polarization |
| Superposition | 300 measurements | $\lvert\langle X\rangle\rvert \ge 0.9$ for $\lvert+\rangle$; $\lvert\langle Z\rangle\rvert \le 0.2$ | 0.2 is 3.5σ: a fair $\lvert+\rangle$ misses it in 0.04 % of runs (exact binomial) |
| Mach–Zehnder | 500 photons | dark port share ≤ 0.05 | without interference the port gets 0.5, 20σ away |
| Quantum Eraser | 500 photons | arms marked with $D \ge 0.99$; each port 0.4–0.6 unerased, dark port ≤ 0.05 erased | 0.1 is 4.5σ of a half share |

The eraser's $D \ge 0.99$ takes a Half-Wave Plate at 45°, which marks the arms fully ($D = 1$). At 0.99 the fringes keep
a visibility of at most 0.14, so a port stays within 43–57 % and can't go dark. The next plate setting, 30°, gives
$D = 0.87$ and doesn't pass.

## Why a run fell short

When a run misses a criterion's range, the experiment screen says whether the miss is real.
[`LimitTest`](../../physics/src/main/java/qmech/physics/stats/LimitTest.java) assumes the truth sits on the limit the
reading misses and asks how far the reading lies from it, in standard errors $\sigma$ of a reading at that truth:

- **Inside**: the value is in the range.
- **Outside**: it misses by at least $2\sigma$. A truth on the limit misses that far in about 2.3 % of runs, and a truth
  inside the range less often still. The setup needs changing.
- **Unsettled**: it misses by less, or there is no reading yet. More samples will tell.

The line sits at $2\sigma$, on the cautious side of a plain $1\sigma$. Telling a player that a working setup is wrong
costs them a setup that works; telling them to keep a broken one running costs only time.

For an unsettled miss the screen estimates how many samples the run needs in all. The error falls as $1/\sqrt N$, so a
run with error $\sigma$ after $N$ samples needs $\lceil N(\sigma/\sigma_{target})^2 \rceil$. The ratio is nudged down by
far less than the rounding of a sample count, so a result like 980.0000000002 isn't rounded up to 981.
