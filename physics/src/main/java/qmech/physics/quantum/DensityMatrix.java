package qmech.physics.quantum;

import java.util.Arrays;
import java.util.random.RandomGenerator;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

/**
 * The exact mixed state {@code ρ} of a small register, for qubits that decay while entangled. Qubit {@code k} is bit
 * {@code k} of a basis index, as in {@link StateVector}. Entry {@code ρ[r][c]} sits at {@code (r << n) | c}, so the row
 * index is the high half of the bits: a gate applies {@code U} on the row bits and {@code U*} on the column bits with the
 * same stride kernels, which is {@code ρ → UρU†}. Gates, decay and measurement work in place. Not thread-safe.
 */
public final class DensityMatrix {

    /** {@code 4⁶} entries, 64 kB. */
    public static final int MAX_QUBITS = 6;

    private static final double PAIR_TOLERANCE = 1e-12;

    private final int qubitCount;
    private final int dimension;
    private final double[] re;
    private final double[] im;

    private DensityMatrix(int qubitCount) {
        if (qubitCount < 1 || qubitCount > MAX_QUBITS) {
            throw new IllegalArgumentException("A density matrix holds 1 to " + MAX_QUBITS + " qubits, got " + qubitCount);
        }
        this.qubitCount = qubitCount;
        this.dimension = 1 << qubitCount;
        this.re = new double[dimension * dimension];
        this.im = new double[dimension * dimension];
    }

    private DensityMatrix(DensityMatrix other) {
        this.qubitCount = other.qubitCount;
        this.dimension = other.dimension;
        this.re = other.re.clone();
        this.im = other.im.clone();
    }

    /** Restores the full 4×4 matrix of a pair, checking physicality without rounding the stored entries. */
    public static DensityMatrix fromPairMatrix(ComplexMatrix matrix) {
        if (matrix.rows() != 4 || matrix.cols() != 4) {
            throw new IllegalArgumentException("A two-qubit density matrix is 4×4");
        }
        DensityMatrix pair = new DensityMatrix(2);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                int i = pair.index(r, c);
                pair.re[i] = matrix.re(r, c);
                pair.im[i] = matrix.im(r, c);
                if (!(matrix.get(r, c).abs2() <= 1 + PAIR_TOLERANCE)) {
                    throw new IllegalArgumentException("Density matrix entries must have magnitude at most one");
                }
            }
        }
        if (!matrix.isHermitian(PAIR_TOLERANCE) || !(Math.abs(pair.trace() - 1) <= PAIR_TOLERANCE)) {
            throw new IllegalArgumentException("A density matrix must be Hermitian with trace one");
        }
        pair.pairFactors();
        return pair;
    }

    /** {@code |ψ⟩⟨ψ|}. */
    public static DensityMatrix of(StateVector pure) {
        DensityMatrix rho = new DensityMatrix(pure.qubitCount());
        for (int r = 0; r < rho.dimension; r++) {
            Complex a = pure.amplitude(r);
            for (int c = 0; c < rho.dimension; c++) {
                Complex b = pure.amplitude(c);
                int i = rho.index(r, c);
                rho.re[i] = a.re() * b.re() + a.im() * b.im();
                rho.im[i] = a.im() * b.re() - a.re() * b.im();
            }
        }
        return rho;
    }

    /** Independent qubits: {@code qubits[k]} is qubit {@code k}. */
    public static DensityMatrix product(BlochVector... qubits) {
        if (qubits.length == 0) {
            throw new IllegalArgumentException("A product needs at least one qubit");
        }
        DensityMatrix rho = new DensityMatrix(qubits.length);
        ComplexMatrix[] factors = new ComplexMatrix[qubits.length];
        for (int k = 0; k < qubits.length; k++) {
            factors[k] = qubits[k].toDensityMatrix();
        }
        for (int r = 0; r < rho.dimension; r++) {
            for (int c = 0; c < rho.dimension; c++) {
                double entryRe = 1;
                double entryIm = 0;
                for (int k = 0; k < qubits.length; k++) {
                    int a = (r >> k) & 1;
                    int b = (c >> k) & 1;
                    double fr = factors[k].re(a, b);
                    double fi = factors[k].im(a, b);
                    double nextRe = entryRe * fr - entryIm * fi;
                    entryIm = entryRe * fi + entryIm * fr;
                    entryRe = nextRe;
                }
                int i = rho.index(r, c);
                rho.re[i] = entryRe;
                rho.im[i] = entryIm;
            }
        }
        return rho;
    }

    /** Two independent registers as one: {@code low} keeps its qubit numbers, those of {@code high} follow. */
    public static DensityMatrix tensor(DensityMatrix low, DensityMatrix high) {
        DensityMatrix rho = new DensityMatrix(low.qubitCount + high.qubitCount);
        int lowMask = low.dimension - 1;
        for (int r = 0; r < rho.dimension; r++) {
            for (int c = 0; c < rho.dimension; c++) {
                int a = low.index(r & lowMask, c & lowMask);
                int b = high.index(r >> low.qubitCount, c >> low.qubitCount);
                int i = rho.index(r, c);
                rho.re[i] = low.re[a] * high.re[b] - low.im[a] * high.im[b];
                rho.im[i] = low.re[a] * high.im[b] + low.im[a] * high.re[b];
            }
        }
        return rho;
    }

    /** {@code w·a + (1 − w)·b}: state {@code a} with probability {@code w}, else {@code b}. */
    public static DensityMatrix mixture(double weight, DensityMatrix a, DensityMatrix b) {
        if (!(weight >= 0 && weight <= 1)) {
            throw new IllegalArgumentException("A mixture weight lies in [0, 1], got " + weight);
        }
        if (a.qubitCount != b.qubitCount) {
            throw new IllegalArgumentException("Cannot mix " + a.qubitCount + " and " + b.qubitCount + " qubits");
        }
        DensityMatrix rho = new DensityMatrix(a.qubitCount);
        for (int i = 0; i < rho.re.length; i++) {
            rho.re[i] = weight * a.re[i] + (1 - weight) * b.re[i];
            rho.im[i] = weight * a.im[i] + (1 - weight) * b.im[i];
        }
        return rho;
    }

    public DensityMatrix copy() {
        return new DensityMatrix(this);
    }

    public int qubitCount() {
        return qubitCount;
    }

    public int dimension() {
        return dimension;
    }

    public Complex get(int row, int col) {
        int i = index(row, col);
        return new Complex(re[i], im[i]);
    }

    /** The population of basis state {@code |index⟩}. */
    public double probability(int index) {
        return re[index(index, index)];
    }

    public double probabilityOfOne(int qubit) {
        requireQubit(qubit);
        int bit = 1 << qubit;
        double sum = 0;
        for (int d = 0; d < dimension; d++) {
            if ((d & bit) != 0) {
                sum += probability(d);
            }
        }
        return sum;
    }

    public double trace() {
        double sum = 0;
        for (int d = 0; d < dimension; d++) {
            sum += probability(d);
        }
        return sum;
    }

    /** {@code Tr ρ²}: 1 for a pure state, {@code 2⁻ⁿ} for a fully mixed one. */
    public double purity() {
        // ρ is Hermitian, so Tr ρ² = Σ ρ_rc·ρ_cr = Σ |ρ_rc|².
        double sum = 0;
        for (int i = 0; i < re.length; i++) {
            sum += re[i] * re[i] + im[i] * im[i];
        }
        return sum;
    }

    /** {@code ⟨ψ|ρ|ψ⟩}, the probability of finding the register in {@code ψ}. */
    public double fidelity(StateVector pure) {
        if (pure.qubitCount() != qubitCount) {
            throw new IllegalArgumentException("Cannot compare " + qubitCount + " qubits with a " + pure.qubitCount() + "-qubit state");
        }
        double sum = 0;
        for (int r = 0; r < dimension; r++) {
            Complex a = pure.amplitude(r);
            for (int c = 0; c < dimension; c++) {
                Complex b = pure.amplitude(c);
                int i = index(r, c);
                // Re(conj(a)·ρ·b); the imaginary parts cancel over the sum.
                double rhoBRe = re[i] * b.re() - im[i] * b.im();
                double rhoBIm = re[i] * b.im() + im[i] * b.re();
                sum += a.re() * rhoBRe + a.im() * rhoBIm;
            }
        }
        return sum;
    }

    public DensityMatrix apply(Gate gate, int target) {
        requireQubit(target);
        conjugateBy(gate, target, 0);
        return this;
    }

    public DensityMatrix applyControlled(Gate gate, int control, int target) {
        return applyControlled(gate, new int[] {control}, target);
    }

    public DensityMatrix applyControlled(Gate gate, int[] controls, int target) {
        conjugateBy(gate, target, GateKernels.controlMask(qubitCount, controls, target));
        return this;
    }

    public DensityMatrix cnot(int control, int target) {
        return applyControlled(Gates.X, control, target);
    }

    public DensityMatrix cz(int a, int b) {
        return applyControlled(Gates.Z, a, b);
    }

    public DensityMatrix toffoli(int control1, int control2, int target) {
        return applyControlled(Gates.X, new int[] {control1, control2}, target);
    }

    public DensityMatrix swap(int a, int b) {
        GateKernels.requireTwoQubits(qubitCount, a, b);
        GateKernels.swap(re, im, a + qubitCount, b + qubitCount);
        GateKernels.swap(re, im, a, b);
        return this;
    }

    /**
     * Lets {@code qubit} decay for {@code seconds} while the others are left alone: the channel of {@link Decoherence}
     * applied to that qubit, which keeps its partners' reduced states unchanged.
     */
    public DensityMatrix decohere(int qubit, Decoherence channel, double seconds) {
        requireQubit(qubit);
        double coherence = channel.coherence(seconds);
        double population = channel.population(seconds);
        double towardZero = (1 - population) * (1 + channel.equilibriumZ()) / 2;
        double towardOne = (1 - population) * (1 - channel.equilibriumZ()) / 2;
        int colBit = 1 << qubit;
        int rowBit = colBit << qubitCount;
        for (int i00 = 0; i00 < re.length; i00++) {
            if ((i00 & (rowBit | colBit)) != 0) {
                continue;
            }
            int i01 = i00 | colBit;
            int i10 = i00 | rowBit;
            int i11 = i00 | rowBit | colBit;
            // Each block |a⟩⟨b| ⊗ rest: populations relax toward z_eq, keeping their sum; coherences shrink.
            double sumRe = re[i00] + re[i11];
            double sumIm = im[i00] + im[i11];
            re[i00] = re[i00] * population + sumRe * towardZero;
            im[i00] = im[i00] * population + sumIm * towardZero;
            re[i11] = re[i11] * population + sumRe * towardOne;
            im[i11] = im[i11] * population + sumIm * towardOne;
            re[i01] *= coherence;
            im[i01] *= coherence;
            re[i10] *= coherence;
            im[i10] *= coherence;
        }
        return this;
    }

    /** Measures one qubit and collapses the register, entangled partners included. Returns 0 for the +1 eigenstate. */
    public int measure(int qubit, MeasurementBasis basis, RandomGenerator random) {
        requireQubit(qubit);
        if (basis != MeasurementBasis.Z) {
            conjugateBy(basis.toZ(), qubit, 0);
        }
        int bit = 1 << qubit;
        double p0 = 0;
        double p1 = 0;
        for (int d = 0; d < dimension; d++) {
            if ((d & bit) == 0) {
                p0 += probability(d);
            } else {
                p1 += probability(d);
            }
        }
        // The same draw as StateVector, so a pure state gives the same outcomes for one seed.
        int outcome = random.nextDouble() * (p0 + p1) < p0 ? 0 : 1;
        double scale = 1 / (outcome == 0 ? p0 : p1);
        int keptBit = outcome == 0 ? 0 : bit;
        for (int r = 0; r < dimension; r++) {
            for (int c = 0; c < dimension; c++) {
                int i = index(r, c);
                if ((r & bit) == keptBit && (c & bit) == keptBit) {
                    re[i] *= scale;
                    im[i] *= scale;
                } else {
                    re[i] = 0;
                    im[i] = 0;
                }
            }
        }
        if (basis != MeasurementBasis.Z) {
            conjugateBy(basis.fromZ(), qubit, 0);
        }
        return outcome;
    }

    /**
     * Partial trace onto a nonempty subset. Qubit {@code k} of the new register is qubit {@code kept[k]} of this one.
     */
    public DensityMatrix reducedState(int... kept) {
        DensityMatrix reduced = new DensityMatrix(kept.length);
        int[] offsets = new int[reduced.dimension];
        int mask = 0;
        for (int k = 0; k < kept.length; k++) {
            requireQubit(kept[k]);
            int bit = 1 << kept[k];
            if ((mask & bit) != 0) {
                throw new IllegalArgumentException("Cannot keep qubit " + kept[k] + " twice");
            }
            mask |= bit;
            for (int i = 0; i < (1 << k); i++) {
                offsets[i | (1 << k)] = offsets[i] | bit;
            }
        }
        for (int rest = 0; rest < dimension; rest++) {
            if ((rest & mask) != 0) {
                continue;
            }
            int out = 0;
            for (int row : offsets) {
                for (int col : offsets) {
                    int source = index(rest | row, rest | col);
                    reduced.re[out] += re[source];
                    reduced.im[out] += im[source];
                    out++;
                }
            }
        }
        return reduced;
    }

    /** One qubit's density matrix, with the rest of the register traced out. */
    public ComplexMatrix reducedDensityMatrix(int qubit) {
        requireQubit(qubit);
        int bit = 1 << qubit;
        double p0 = 0;
        double p1 = 0;
        double coherenceRe = 0;
        double coherenceIm = 0;
        for (int rest = 0; rest < dimension; rest++) {
            if ((rest & bit) != 0) {
                continue;
            }
            p0 += probability(rest);
            p1 += probability(rest | bit);
            int i10 = index(rest | bit, rest);
            coherenceRe += re[i10];
            coherenceIm += im[i10];
        }
        return ComplexMatrix.of(2, 2,
                Complex.real(p0), new Complex(coherenceRe, -coherenceIm),
                new Complex(coherenceRe, coherenceIm), Complex.real(p1));
    }

    public BlochVector blochVector(int qubit) {
        return BlochVector.fromDensityMatrix(reducedDensityMatrix(qubit));
    }

    public ComplexMatrix toMatrix() {
        Complex[] entries = new Complex[re.length];
        for (int r = 0; r < dimension; r++) {
            for (int c = 0; c < dimension; c++) {
                entries[r * dimension + c] = get(r, c);
            }
        }
        return ComplexMatrix.of(dimension, dimension, entries);
    }

    public boolean approxEquals(DensityMatrix other, double tolerance) {
        if (other.qubitCount != qubitCount) {
            return false;
        }
        for (int i = 0; i < re.length; i++) {
            if (Math.abs(re[i] - other.re[i]) > tolerance || Math.abs(im[i] - other.im[i]) > tolerance) {
                return false;
            }
        }
        return true;
    }

    // Pivoted Cholesky. A pure state needs only one column, even when its first amplitude vanishes.
    Complex[][] pairFactors() {
        if (qubitCount != 2) {
            throw new IllegalArgumentException("Expected a pair, got " + qubitCount + " qubits");
        }
        Complex[][] rest = new Complex[dimension][dimension];
        for (int i = 0; i < dimension; i++) {
            for (int j = 0; j < dimension; j++) {
                rest[i][j] = get(i, j);
            }
        }
        Complex[][] columns = new Complex[dimension][dimension];
        for (int k = 0; k < dimension; k++) {
            int pivot = 0;
            for (int i = 1; i < dimension; i++) {
                if (rest[i][i].re() > rest[pivot][pivot].re()) {
                    pivot = i;
                }
            }
            double weight = rest[pivot][pivot].re();
            if (weight <= 1e-15) {
                // A positive semidefinite remainder with zero diagonal must vanish everywhere.
                for (Complex[] row : rest) {
                    for (Complex entry : row) {
                        if (!(entry.abs() <= PAIR_TOLERANCE)) {
                            throw new IllegalArgumentException("A density matrix must be positive semidefinite");
                        }
                    }
                }
                return Arrays.copyOf(columns, k);
            }
            Complex[] column = columns[k];
            double scale = 1 / Math.sqrt(weight);
            for (int i = 0; i < dimension; i++) {
                column[i] = rest[i][pivot].scale(scale);
            }
            for (int i = 0; i < dimension; i++) {
                for (int j = 0; j < dimension; j++) {
                    rest[i][j] = rest[i][j].subtract(column[i].multiply(column[j].conjugate()));
                }
            }
        }
        return columns;
    }

    private void conjugateBy(Gate gate, int target, int controlMask) {
        GateKernels.applySingle(re, im, target + qubitCount, controlMask << qubitCount, gate.matrix());
        GateKernels.applySingle(re, im, target, controlMask, gate.matrix().conjugate());
    }

    private int index(int row, int col) {
        if (row < 0 || row >= dimension || col < 0 || col >= dimension) {
            throw new IndexOutOfBoundsException("Entry (" + row + ", " + col + ") is outside a " + dimension + "×" + dimension + " density matrix");
        }
        return (row << qubitCount) | col;
    }

    private void requireQubit(int qubit) {
        GateKernels.requireQubit(qubitCount, qubit);
    }
}
