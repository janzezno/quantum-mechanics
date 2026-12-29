# Qubits

A Qubit Cell holds one qubit. The Qubit Generator prepares it, the Gate Station turns it, the Measurement Chamber and
the Bloch Viewer measure it, and the Qubit Storage keeps it cold. All of them work on the same object, a Bloch vector.

Code: [`BlochVector`](../../physics/src/main/java/qmech/physics/quantum/BlochVector.java),
[`Gate`](../../physics/src/main/java/qmech/physics/quantum/Gate.java),
[`Gates`](../../physics/src/main/java/qmech/physics/quantum/Gates.java),
[`MeasurementBasis`](../../physics/src/main/java/qmech/physics/quantum/MeasurementBasis.java),
[`StateVector`](../../physics/src/main/java/qmech/physics/quantum/StateVector.java),
[`GateKernels`](../../physics/src/main/java/qmech/physics/quantum/GateKernels.java),
[`Circuit`](../../physics/src/main/java/qmech/physics/quantum/Circuit.java),
[`DensityMatrix`](../../physics/src/main/java/qmech/physics/quantum/DensityMatrix.java),
[`BellState`](../../physics/src/main/java/qmech/physics/quantum/BellState.java),
[`Concurrence`](../../physics/src/main/java/qmech/physics/quantum/Concurrence.java),
[`Chsh`](../../physics/src/main/java/qmech/physics/quantum/Chsh.java),
[`Teleportation`](../../physics/src/main/java/qmech/physics/quantum/Teleportation.java).

## The Bloch ball

A pure qubit state is $|\psi\rangle = \alpha|0\rangle + \beta|1\rangle$ with $|\alpha|^2 + |\beta|^2 = 1$. A cell has to
hold more than that: a qubit that has decohered, or one half of an entangled pair, is in a *mixed* state, which no
single ket describes. The general single-qubit state is a 2×2 density matrix, and every one of them can be written as

$$\rho = \frac{I + xX + yY + zZ}{2} = \frac12 \begin{pmatrix} 1 + z & x - iy \\ x + iy & 1 - z \end{pmatrix}$$

where $X, Y, Z$ are the Pauli matrices. The real vector $\vec r = (x, y, z)$ is the Bloch vector, and $\rho$ is a valid
state exactly when $|\vec r| \le 1$:

- A **pure** state lies on the surface, $|\vec r| = 1$.
- A **mixed** state lies inside. The centre, $\rho = I/2$, is the maximally mixed state: every measurement of it is a
  coin toss. An unpolarized beam and a fully decohered qubit are both here.
- Each component is the expectation value of its Pauli operator: $x = \langle X \rangle$, and so on.

Going back from a matrix: $x = 2\,\mathrm{Re}\,\rho_{10}$, $y = 2\,\mathrm{Im}\,\rho_{10}$, $z = \rho_{00} - \rho_{11}$.
Positive semi-definiteness is the same condition as $|\vec r| \le 1$, so the constructor's length check is the whole
validity test. It allows $10^{-9}$ of rounding.

Three numbers per cell is all the state a Qubit Cell stores, plus a timestamp for its decay
([Decoherence](decoherence.md)).

## Gates

A gate is a 2×2 unitary $U$, and it acts as $\rho \to U \rho U^\dagger$. On the Bloch ball every unitary is a rotation:
it turns the vector about some axis and keeps its length, so a gate can never purify a mixed state or spoil a pure one.

The [`Gate`](../../physics/src/main/java/qmech/physics/quantum/Gate.java) constructor rejects any matrix with
$\|U^\dagger U - I\|$ above $10^{-10}$ per entry, so no gate can break the conservation of probability. That still
leaves up to $10^{-10}$ of rounding in a gate, and a cell sent through gates millions of times would creep toward the
surface or out of the ball. So [`BlochVector.apply`](../../physics/src/main/java/qmech/physics/quantum/BlochVector.java)
divides the result by $\mathrm{tr}(U\rho U^\dagger)$. Since $U\rho U^\dagger$ is positive semi-definite for any $U$,
the quotient is always a valid state.

The Gate Station offers the standard single-qubit set:

| Gate | Matrix or definition | On the Bloch ball |
|---|---|---|
| X, Y, Z | Pauli matrices | half turn about x, y, z |
| H | $\frac{1}{\sqrt2}\begin{pmatrix}1&1\\1&-1\end{pmatrix}$ | half turn about (x + z)/√2: $\|0\rangle \to \|+\rangle$ |
| S, T | $\mathrm{diag}(1, i)$, $\mathrm{diag}(1, e^{i\pi/4})$ | quarter and eighth turn about z |
| Rx, Ry, Rz(θ) | $e^{-i\theta X/2}$, $e^{-i\theta Y/2}$, $e^{-i\theta Z/2}$ | turn by θ about x, y, z |
| P(φ) | $\mathrm{diag}(1, e^{i\varphi})$ | turn by φ about z; equals Rz(φ) up to a global phase |
| I | identity | nothing |

The station steps angles in 15° steps.

## Measurement

Measuring along a unit axis $\vec n$ gives outcome 0 (the state $+\vec n$) with probability $(1 + \vec r \cdot \vec n)/2$
and outcome 1 (the state $-\vec n$) with probability $(1 - \vec r \cdot \vec n)/2$. That is the Born rule
$\mathrm{tr}(\Pi\rho)$ for the projector $\Pi$ onto the outcome's eigenstate, written in Bloch form. Afterwards the qubit
*is* that eigenstate, so measuring again along the same axis repeats the outcome.

The Measurement Chamber measures along Z, X or Y:

| Basis | Outcome 0 | Outcome 1 |
|---|---|---|
| Z | $\|0\rangle$ | $\|1\rangle$ |
| X | $\|+\rangle = (\|0\rangle + \|1\rangle)/\sqrt2$ | $\|-\rangle = (\|0\rangle - \|1\rangle)/\sqrt2$ |
| Y | $\|{+i}\rangle = (\|0\rangle + i\|1\rangle)/\sqrt2$ | $\|{-i}\rangle = (\|0\rangle - i\|1\rangle)/\sqrt2$ |

On a register, X and Y measurements rotate the basis onto Z ($H$ for X, $H S^\dagger$ for Y), measure in Z and
rotate back.

The outcome is drawn as `random.nextDouble() < p0 ? 0 : 1`. Since `nextDouble()` lies in $[0, 1)$, an outcome of
probability zero is never drawn, not even once in $2^{53}$ draws.

A cell remembers whether it has been measured since it was prepared. A measured cell sits in an eigenstate of whatever
basis measured it, so measuring it again says nothing about how it was prepared. Machines still measure it, but a run's
statistics count only fresh cells.

## Tomography: the Bloch Viewer

The Bloch Viewer estimates the state of a *preparation*, not of one cell: one cell can be measured only once. It
measures fresh cells along X, Y and Z in turn and estimates each component as the mean of its outcomes,

$$\hat x = \frac{n_0 - n_1}{n_0 + n_1}$$

and so on for $\hat y$ and $\hat z$. Sampling noise can put the three means outside the ball. Then the nearest
physical estimate is the point on the surface in the same direction, so the viewer scales the vector back to length 1.
A shorter vector keeps its length, so a decohered preparation shows as a short arrow. Each component's standard error is
$\sqrt{(1 - m^2)/N}$ ([Statistics](statistics.md)).

## Registers

Several qubits are stored as a [`StateVector`](../../physics/src/main/java/qmech/physics/quantum/StateVector.java):
$2^n$ complex amplitudes in two primitive `double[]` arrays, $16 \cdot 2^n$ bytes in all. Qubit $k$ is bit $k$ of
the basis index, so index $6 = 0b110$ is $|110\rangle$, with the highest qubit written first.

A gate on qubit $k$ mixes only pairs of amplitudes whose indices differ in bit $k$. So one pass over the array applies
it in place, at $O(2^n)$ cost and with no allocation, and no $2^n \times 2^n$ matrix is ever built
([`GateKernels`](../../physics/src/main/java/qmech/physics/quantum/GateKernels.java)). Controlled gates (CNOT, CZ,
Toffoli) are the same kernel restricted to indices whose control bits are set. SWAP is a permutation of amplitudes, so
it is exact.

Measuring one qubit draws the outcome by the Born rule, keeps the branch of the register consistent with it and
renormalizes. An entangled partner collapses with it. The reduced density matrix of one qubit, with the rest traced
out, gives its Bloch vector, which is shorter than 1 exactly when that qubit is entangled with the others.

`StateVector` allows up to 30 qubits, the most whose index still fits an `int`. Memory doubles with every qubit, so the
server config caps machines far lower: `maxQubits` is 16 by default (1 MiB) and at most 20 (16 MiB).

## Circuits

A [`Circuit`](../../physics/src/main/java/qmech/physics/quantum/Circuit.java) is a list of gates on numbered qubits,
run in order on a state vector or a density matrix. It takes the gates of the table above plus CNOT, CZ, SWAP and
Toffoli, on up to 20 qubits and with at most 1024 gates.

A circuit is saved as text, with gate names from [OpenQASM](https://openqasm.com/):

```
qubits 2; h 0; cx 0 1
```

The names are `id x y z h s t`, then `rx ry rz p` with an angle, as in `rx(90) 0`, then `cx cz swap ccx`. Controls come
first and the target last. Angles are whole degrees from 0 to 359, so two equal circuits also compare equal. A turn by
360° is the identity up to a global phase, which can't be observed because no gate here controls a rotation.

Gates that share no qubit can run at the same time. `Circuit.layers` puts each gate in the earliest step in which all
its qubits are free. The number of steps is the circuit's depth. A register has to stay coherent for the whole depth,
so for the same number of gates a shallower circuit loses less to decoherence.

## Bell states

The four maximally entangled states of two qubits are

$$|\Phi^\pm\rangle = \frac{|00\rangle \pm |11\rangle}{\sqrt2}, \qquad |\Psi^\pm\rangle = \frac{|01\rangle \pm |10\rangle}{\sqrt2}$$

Each half on its own is maximally mixed (Bloch vector 0), yet the pair is pure. A Hadamard on qubit 0 followed by
CNOT(0, 1) makes them from $|00\rangle$, $|01\rangle$, $|10\rangle$ and $|11\rangle$ (in that order, up to a global
phase, with the index read as $2q_1 + q_0$). Running that circuit backwards and measuring both qubits in Z is a Bell
measurement: the two bits name the Bell state.

## Noisy registers

A state vector holds only pure states. Once each qubit of an entangled pair decays on its own, the pair is mixed, so a
noisy register keeps its full density matrix
([`DensityMatrix`](../../physics/src/main/java/qmech/physics/quantum/DensityMatrix.java)): $4^n$ complex entries, up
to 6 qubits (64 kB). Entry $\rho_{rc}$ sits at index $(r \ll n) \,|\, c$, so the row is the high half of the bits and
the column the low half.

- **Gates.** $\rho \to U\rho U^\dagger$ is $U$ acting on the row index and $U^*$ on the column index. Seen as a vector
  of $4^n$ entries, that is two passes of the same stride kernel as a state vector, one on bit $k + n$ with $U$ and
  one on bit $k$ with $U^*$. Controls shift the same way.
- **Decay of one qubit.** The [decay law](decoherence.md#the-decay-law) of a single qubit is a linear map on 2×2
  matrices. Writing $P = e^{-t/T_1}$, $C = e^{-t/T_2}$ and $p_0^{eq} = (1 + z_{eq})/2$:

  $$m_{00} \to P\,m_{00} + (1 - P)\,p_0^{eq}\,(m_{00} + m_{11}), \qquad m_{01} \to C\,m_{01}$$

  and $m_{11}$ likewise with $p_1^{eq} = 1 - p_0^{eq}$. On a register it acts on every 2×2 block of the decaying
  qubit, $|a\rangle\langle b| \otimes$ (the rest), which is the channel $\Phi \otimes \mathrm{id}$. For a lone qubit it
  is the Bloch equations exactly. It keeps the trace of every block, so the other qubits' reduced states don't change:
  decay of one half of a pair sends nothing to the other half.
- **Measurement.** The outcome probability is the sum of the diagonal entries with the qubit's bit set. Collapse keeps
  the entries whose row and column both agree with the outcome and divides them by its probability. The draw is the
  same as a state vector's, so for a pure state and one seed both give the same outcomes.

A dephased $|\Phi^+\rangle$ shows the difference between entanglement and correlation. With its coherences gone it is
$\tfrac12(|00\rangle\langle00| + |11\rangle\langle11|)$: Z outcomes still always agree, but X outcomes agree only half
the time. A classical mixture like this can't violate a Bell inequality.

### Saving a pair

The two local Bloch vectors alone cannot distinguish the Bell states. Each half is maximally mixed in
all four cases. The server therefore saves one shared $4\times4$ density matrix per pair, including
the imaginary parts of the coherences. Each half has its own clock because the two qubits can spend
time in different environments.

`DensityMatrix.fromPairMatrix` checks that the saved matrix is Hermitian, has trace one and is positive
semidefinite. The last condition ensures that every possible measurement has nonnegative probabilities.
The check uses the same pivoted Cholesky factorization as [concurrence](#concurrence). A pure state
has rank one, so a zero pivot is expected once the first column accounts for the entire matrix. The
remaining entries must then vanish to within rounding error. The register keeps the original entries
so that repeated saves never introduce a new rounding step.

### A half in a cell

A Qubit Cell can hold one half of a saved pair
([`Qubits`](../../neoforge/src/main/java/qmech/common/qubit/Qubits.java)). Every machine that reads the cell acts on
that half's qubit in the shared matrix:

- **Decay** runs from the half's own clock, at the place where it is read. Operations on different qubits commute, so
  it doesn't matter that one half has caught up to the present and the other hasn't. Charging the partner's time later
  gives the same matrix as charging both halves together.
- **A gate** is the single-qubit gate on that qubit of the register.
- **A measurement** collapses the shared matrix, so the partner's later outcomes follow the
  [Born rule](#measurement) for the collapsed state, wherever the partner is. The measured half is now in a product
  state with its partner. The cell keeps the eigenstate as a single qubit, and the pair releases that half.
- **A half on its own.** When the partner is destroyed or measured, the remaining half's reduced state predicts every
  measurement that can still be made on it (see [below](#what-survives-when-a-qubit-is-lost)). At its next read the
  cell holds that state as a single qubit, and the pair is freed.

A cell holds only a reference to its half, and copying the reference doesn't copy the qubit. Every read of a half
hands the cell a new reference, and an older copy of the reference reads as a lost qubit: maximally mixed and
already measured.

A new pair leaves the Entanglement Source as one stack of two cells that carry the same reference, with no half named.
The first of them that a machine reads takes half 0 and the second half 1; a third copy reads as lost. This is exact
because the source's pairs (Werner states of Φ+) don't change when the two qubits are swapped, and nothing can act
on an unnamed half before it is named. Both halves' clocks start when the pair is made, so each is charged for its
time at the place it is first read, like any cell.

A pair's label, the four hex digits shown on both cells, is visible to the client and set when the pair is made.
Only an action on that cell itself removes it (its own measurement or a reset); an event at the partner never
changes it, or a player could read off the label that the far half was measured.

## What survives when a qubit is lost?

The partial trace gives the state of the qubits we keep. For each row and column of that state, sum over
the same assignment $e$ of the discarded bits on both sides.

$$\rho_{\rm kept}[r,c] = \sum_e \rho[(r,e),(c,e)]$$

The arguments to `reducedState` set the bit order. For example, `reducedState(2, 0)` puts the original bit 2 in
bit 0 and the original bit 0 in bit 1. Keeping no qubits gives the scalar trace, available through `trace()`.

Discard one qubit from $(|000\rangle + |111\rangle)/\sqrt{2}$ (a GHZ state). The two terms disagree on the
discarded bit, so the off-diagonal entries disappear. The pair left behind is the classical mixture above.
In the W state $(|001\rangle + |010\rangle + |100\rangle)/\sqrt{3}$, two terms agree on the discarded bit.
The pair retains a $2/3$ share of $|\Psi^+\rangle$ and a $1/3$ share of $|00\rangle$.

## Concurrence

[Wootters' concurrence](https://arxiv.org/pdf/quant-ph/9709029) measures the entanglement of a pair.
It is zero for a separable state and one for a Bell state. For a pure state with amplitudes $a,b,c,d$ it
is $2|ad-bc|$. The mixed pairs left by the GHZ and W states have concurrence 0 and $2/3$ respectively.

For a mixed state, factor $\rho = XX^\dagger$ by pivoted Cholesky and form the symmetric spin-flip
matrix $M = X^T(Y \otimes Y)X$, where $Y$ is the Pauli gate. Its singular values in decreasing order
give the four weights in Wootters' formula, with zeros for missing columns.

$$C = \max(0,\lambda_1-\lambda_2-\lambda_3-\lambda_4)$$

The real matrix for $z \mapsto M\bar z$ is symmetric. Squaring the map gives $M\bar M = MM^\dagger$,
and multiplying an eigenvector by $i$ reverses the sign of its eigenvalue. So Jacobi rotations on
the following matrix give the weights in pairs $\pm\lambda_i$ directly, avoiding a loss of precision
from squaring small singular values.

$$\begin{pmatrix}\Re M & \Im M \\ \Im M & -\Re M\end{pmatrix}$$

For a Werner state, `BellState.PSI_MINUS.werner(v)` mixes a fraction $v$ of the singlet with $1-v$ of
white noise $I/4$. The other Bell states give the same result up to local gates. In the Bell basis
the chosen state has weight $(1+3v)/4$ and the other three each have $(1-v)/4$. The spin flip preserves
each Bell projector, so these are also the four weights above. Concurrence is $\max(0,(3v-1)/2)$.
The pair becomes entangled when visibility exceeds one third.

## The CHSH test

How much of that entanglement can a Bell test reveal? Alice measures qubit 0 at angle $a_0$ or $a_1$.
Bob measures qubit 1 at $b_0$ or $b_1$. Each angle $\theta$ runs from Z toward X on the Bloch sphere,
so the observable is $Z\cos\theta + X\sin\theta$. Rotating by $R_y(-\theta)$ brings that axis to Z.

Count outcome 0 as $+1$ and outcome 1 as $-1$. The product is positive whenever the two bits agree.
For each choice of settings, `Chsh.expected` reads the four probabilities from the diagonal of the
rotated density matrix and computes

$$E_{ij} = P(00) + P(11) - P(01) - P(10).$$

The CHSH statistic is $S = |E_{00} + E_{01} + E_{10} - E_{11}|$. If each side had local answers
fixed in advance, the signed sum for one pair would be $A_0(B_0+B_1)+A_1(B_0-B_1)$. One bracket
vanishes and the other is $\pm 2$, so averaging over any mixture of such answers gives $S \le 2$.

For $|\Phi^+\rangle$, the ZZ and XX correlations are both 1 and the cross terms vanish. This gives
$E(a,b)=\cos(a-b)$. The singlet reverses the sign. With Alice at $0,\pi/2$ and Bob at $\pi/4,-\pi/4$,
the first three correlations for $|\Phi^+\rangle$ are $1/\sqrt{2}$ and the last is $-1/\sqrt{2}$.
Both states give $S=2\sqrt{2}$. White noise contributes zero to every correlation, so a Werner pair
gives $S=2\sqrt{2}\,v$. It takes $v>1/\sqrt{2}$ to violate the inequality with these settings,
even though concurrence is already positive above $1/3$.

For a sampled test, `Chsh.Batch` fixes the number of pairs per setting before the first measurement.
It draws settings without replacement from those four quotas. Each trial measures one fresh pair,
leaves both qubits collapsed along their chosen axes and counts whether the two outcomes agreed.
Only a complete batch returns the four means.

Each mean of $n$ outcomes $\pm 1$ has variance $(1-E_{ij}^2)/n$, and the four samples are independent,
so the standard error of S is

$$\sigma_S = \sqrt{\frac{4 - \sum E_{ij}^2}{n}}.$$

At the best angles a perfect pair has $E_{ij}^2 = 1/2$, so $\sigma_S = \sqrt{2/n}$. The Bell Test
Apparatus counts S as a violation when it lies at least $3\sigma_S$ above 2.

The apparatus measures halves of a stored pair, so it takes the steps one at a time:
`Batch.drawSetting` picks the angles, `Chsh.toZ` gives the rotation for each side, and
`Batch.record` counts the outcome. It shows no correlation before the batch is complete. If a player
could watch S build up and restart an unlucky batch, the batches that finished would no longer be a
fair sample.

## Teleportation

A shared $|\Phi^+\rangle$ pair and two classical bits move a qubit's state to another place. Call the qubit to send
the source, and the halves of the pair near and far. With the source in $|\psi\rangle$, the same three-qubit state can
be written in the Bell basis of the source and the near half:

$$|\psi\rangle|\Phi^+\rangle = \tfrac12\big(|\Phi^+\rangle|\psi\rangle + |\Phi^-\rangle Z|\psi\rangle
+ |\Psi^+\rangle X|\psi\rangle + |\Psi^-\rangle XZ|\psi\rangle\big)$$

`Teleportation.measure` makes a Bell measurement on those two qubits. Each of the four results has probability 1/4
whatever the source was, so the bits say nothing about the state. The far half is left in $|\psi\rangle$ up to a known
gate, and `Teleportation.correction` undoes it: I, Z, X or Y in the order above ($Y = iXZ$, and a global phase can't be
observed).

- **Nothing is copied.** The source and the near half end in the Z eigenstates that the two bits name, and the pair is
  spent.
- **Nothing outruns the bits.** Averaged over the four results, the uncorrected far half has the same density matrix as
  before the measurement. It carries the state only once the bits have arrived and the gate is applied.

A noisy pair sends a noisy state. A Werner pair of visibility $v$ shrinks the Bloch vector to $v$ times its length. In
general, if $F = \langle\Phi^+|\rho|\Phi^+\rangle$ is the fidelity of the pair, the received state's fidelity averaged
over all pure sources is [$(2F + 1)/3$](https://arxiv.org/abs/quant-ph/9807091). Measuring the source and sending only the
result reaches at most $2/3$, so the pair helps once $F > 1/2$. For a Werner pair that is $v > 1/3$, the same point where
it becomes entangled.

The source may itself be half of another pair. Its partner then ends up entangled with the far half, although the two
never met. This is entanglement swapping, and the visibilities of two Werner pairs multiply.
