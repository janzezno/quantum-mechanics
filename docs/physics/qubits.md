# Qubits

A Qubit Cell holds one qubit. The Qubit Generator prepares it, the Gate Station turns it, the Measurement Chamber and
the Bloch Viewer measure it, and the Qubit Storage keeps it cold. All of them work on the same object, a Bloch vector.

Code: [`BlochVector`](../../physics/src/main/java/qmech/physics/quantum/BlochVector.java),
[`Gate`](../../physics/src/main/java/qmech/physics/quantum/Gate.java),
[`Gates`](../../physics/src/main/java/qmech/physics/quantum/Gates.java),
[`MeasurementBasis`](../../physics/src/main/java/qmech/physics/quantum/MeasurementBasis.java),
[`StateVector`](../../physics/src/main/java/qmech/physics/quantum/StateVector.java),
[`GateKernels`](../../physics/src/main/java/qmech/physics/quantum/GateKernels.java).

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
