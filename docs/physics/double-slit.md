# Double slit

A Laser Emitter or an Electron Gun sends particles one at a time through a Slit Plate to a Detection Screen. Each
particle lands at one spot, drawn from the Born-rule probability, and the interference pattern builds up dot by dot.
Which-Path Detectors between the slits and the screen wash the fringes out by exactly as much as they learn.

Code: [`FraunhoferPattern`](../../physics/src/main/java/qmech/physics/optics/FraunhoferPattern.java),
[`SlitAperture`](../../physics/src/main/java/qmech/physics/optics/SlitAperture.java),
[`ScreenGeometry`](../../physics/src/main/java/qmech/physics/optics/ScreenGeometry.java),
[`BinnedPattern`](../../physics/src/main/java/qmech/physics/optics/BinnedPattern.java),
[`HitDistribution`](../../physics/src/main/java/qmech/physics/optics/HitDistribution.java),
[`Complementarity`](../../physics/src/main/java/qmech/physics/optics/Complementarity.java),
[`VisibilityEstimator`](../../physics/src/main/java/qmech/physics/optics/VisibilityEstimator.java),
[`DeBroglie`](../../physics/src/main/java/qmech/physics/optics/DeBroglie.java),
[`SpecialFunctions`](../../physics/src/main/java/qmech/physics/math/SpecialFunctions.java).

## The far-field pattern

Two slits of width $a$ whose centres are $d$ apart, lit by a plane wave of wavelength $\lambda$, give the far-field
(Fraunhofer) intensity

$$I(\theta) \propto \mathrm{sinc}^2\beta \cdot \left[1 + V\cos\varphi\right], \qquad \beta = \frac{\pi a \sin\theta}{\lambda}, \qquad \varphi = \frac{2\pi d \sin\theta}{\lambda}$$

where $V$ is the fringe visibility. A single slit has only the envelope $\mathrm{sinc}^2\beta$.

- The bright fringes sit where $\sin\theta = m\lambda/d$. On a screen at distance $L$ that is $x \approx m\lambda L/d$
  for small angles, so the fringe spacing near the middle is $\lambda L/d$.
- The envelope's first zeros are at $\sin\theta = \pm\lambda/a$.

The intensity is taken per unit $\sin\theta$, the variable in which the far field is the Fourier transform of the
slits. Obliquity factors, which correct the pattern at wide angles beyond the Fraunhofer approximation, are left out.
The far-field form holds once the screen is well beyond $a^2/\lambda$, a few centimetres at most over the Slit Plate's
range, so it holds for every screen a block or more away.

The slits are long compared with their width, so the pattern varies only across them. A hit's height on the screen is
drawn uniformly.

## Settings

| Setting | Range |
|---|---|
| Laser wavelength | 400–700 nm in 10 nm steps |
| Electron energy | 10 eV – 10 keV, in steps of 1, 1.5, 2, 3, 5, 7 per decade |
| Slit width $a$ | 10 nm – 100 µm, the same steps |
| Slit separation $d$ | 20 nm – 1 mm, the same steps, and at least $a$ |
| Which-path strength $D$ | 0–100 % in 5 % steps |
| Screen | 1 m wide, 128 bins across, 128 rows |

The slit-to-screen distance comes from block positions, one block being one metre.

## De Broglie wavelengths

An electron's wavelength is $\lambda = h/p$. With the momentum from the relativistic energy–momentum relation,
$(pc)^2 = E_k^2 + 2E_k mc^2$, a particle of rest energy $mc^2$ and kinetic energy $E_k$ has

$$\lambda = \frac{hc}{\sqrt{E_k^2 + 2E_k\,mc^2}}$$

For slow particles this is the familiar $h/\sqrt{2mE_k}$, and for a photon ($m = 0$) it is $hc/E$. The exact formula
costs nothing and stays right at the gun's 10 keV, where the non-relativistic one is already 0.5 % off.
$hc \approx 1239.84$ eV·nm. A 50 eV electron has $\lambda \approx 0.17$ nm, thousands of times shorter than visible light.
So electrons sent through slits made for light give fringes far too fine for the screen to resolve.

## Exact binning

The screen records hits in 128 bins, and a bin can be much wider than a fringe. Sampling the intensity at the bin's
centre would then be wrong, so each bin gets the exact integral of the pattern over its width.
[`BinnedPattern`](../../physics/src/main/java/qmech/physics/optics/BinnedPattern.java) stores two numbers per bin, both
integrals over the bin in $\sin\theta$:

$$A_i = \int_{\text{bin } i} \mathrm{sinc}^2\beta, \qquad B_i = \int_{\text{bin } i} \mathrm{sinc}^2\beta \cos\varphi$$

At visibility $V$, a bin's Born-rule probability is $(A_i + V B_i) / \sum_j (A_j + V B_j)$.

Both integrals have closed-form antiderivatives in the sine integral $\mathrm{Si}(x) = \int_0^x \sin t / t\,dt$. In
$u = \beta$, with $r = 2d/a$ so that $\varphi = ru$:

$$\int \mathrm{sinc}^2 u\,du = \mathrm{Si}(2u) - \frac{\sin^2 u}{u}$$

$$\int \mathrm{sinc}^2 u \cos(ru)\,du = -\frac{\cos(ru)\sin^2 u}{u} + \frac14\left[(r+2)\,\mathrm{Si}((r+2)u) + (r-2)\,\mathrm{Si}((r-2)u) - 2r\,\mathrm{Si}(ru)\right]$$

Both are zero at $u = 0$. Writing $\mathrm{sinc}^2 u = (1 - \cos 2u)/2u^2$ splits the integrand into cosines over $u^2$,
each of which integrates through Si. Their $1/u$ parts combine into the first term, which keeps the result accurate near
$u = 0$.

So the result is right for bins of any width, including when thousands of fringes fall into one bin and average out.
A pattern costs a few sine integrals per bin edge. Two guards absorb rounding far out in the tails: $A_i$ is clamped at
0, and $B_i$ to $[-A_i, A_i]$ (since $|\cos\varphi| \le 1$), so no probability goes negative.

[`SpecialFunctions.sineIntegral`](../../physics/src/main/java/qmech/physics/math/SpecialFunctions.java) is accurate to
a few units in the last place. Up to $|x| = 4$ it sums the power series
$\sum (-1)^n x^{2n+1} / ((2n+1)(2n+1)!)$. Beyond, it uses $\mathrm{Si}(x) = \pi/2 + \mathrm{Im}[e^{-ix}E_1(ix)]$ with the
continued fraction of the exponential integral, evaluated by the modified Lentz method (Numerical Recipes, `cisi`).

## Drawing hits

[`HitDistribution`](../../physics/src/main/java/qmech/physics/optics/HitDistribution.java) draws each hit's bin by
inverting the cumulative distribution with a binary search: one random number and $\log_2(\text{bins})$ comparisons
per hit, with no allocation. Bins of zero probability have zero width in the cumulative array, so they are never hit.
The cumulative value is set to exactly 1 from the last possible bin on, so rounding leaves no sliver of probability for
the bins after it.

## Complementarity

A which-path detector leaves a marker in state $|m_1\rangle$ when the particle takes the first slit and $|m_2\rangle$
when it takes the second, so the particle and the marker end up entangled. Tracing the marker out multiplies the
interference term by the overlap $\gamma = |\langle m_1 | m_2 \rangle|$. The fringes keep visibility $V = \gamma$, while
measuring the marker tells the paths apart with distinguishability $D = \sqrt{1 - \gamma^2}$. For markers in pure states
this reaches the bound:

$$V = \sqrt{1 - D^2}$$

Independent detectors leave independent markers, whose overlaps multiply, so two detectors combine to
$D = \sqrt{1 - (1 - D_1^2)(1 - D_2^2)}$. Detectors count only between the slits and the screen: before the slits there
is only one path, so there is nothing to tell apart.

The code computes $\sqrt{1 - D^2}$ as $\sqrt{(1 - D)(1 + D)}$, which keeps its precision when $D$ is close to 1.

## Measuring the visibility

The Quantum Analyzer reports the visibility the hits show, with its standard error. The textbook estimate,
$(I_{max} - I_{min})/(I_{max} + I_{min})$, is biased upward by noise when there are no fringes and ignores the
envelope. [`VisibilityEstimator`](../../physics/src/main/java/qmech/physics/optics/VisibilityEstimator.java) instead
fits the known pattern to the counts by maximum likelihood, the way an experimenter would. The geometry is known, so
$V$ is the only free parameter, and the estimate maximizes the multinomial log-likelihood

$$\ell(V) = \sum_i n_i \ln(A_i + V B_i) - N \ln\Big(\sum A + V \sum B\Big)$$

over $0 \le V \le 1$, where $n_i$ are the counts and $N$ their sum. $\ell$ need not be concave, so a 21-point grid finds
the right neighbourhood and golden-section search refines it, about seventy evaluations in all. The standard error is
$1/\sqrt{J}$, from the observed information

$$J = -\ell''(\hat V) = \sum_i n_i \left(\frac{B_i}{A_i + \hat V B_i}\right)^2 - N\left(\frac{\sum B}{\sum A + \hat V \sum B}\right)^2$$

Bins the pattern can't reach ($A_i = 0$) are left out: no visibility makes a hit there more or less likely.

**Resolved fringes.** The fringe contrast $\sum|B_i| / \sum A_i$ measures how much of the fringes survives binning. It
is at most $2/\pi$ (the mean of $|\cos\varphi|$) for fringes many bins wide and near 0 when each bin averages over
whole fringes. Below 0.02 the screen doesn't resolve the fringes: then even thousands of hits leave the visibility's
standard error near 1 (about $1/(\text{contrast} \cdot \sqrt{N})$), and a research criterion doesn't accept the result
([Statistics](statistics.md)).
