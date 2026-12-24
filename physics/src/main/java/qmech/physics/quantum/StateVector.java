package qmech.physics.quantum;

import java.util.Arrays;
import java.util.random.RandomGenerator;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

/**
 * The pure state of an {@code n}-qubit register: {@code 2ⁿ} amplitudes in two primitive arrays. Qubit {@code k} is bit
 * {@code k} of the basis index, so index {@code 6 = 0b110} is {@code |110⟩}. Gates and measurements work in place and
 * keep the state normalized. Not thread-safe.
 */
public final class StateVector {

    /** The largest register whose index fits an {@code int}; the server config sets a far lower limit. */
    public static final int MAX_QUBITS = 30;

    private final int qubitCount;
    private final double[] re;
    private final double[] im;

    private StateVector(int qubitCount, double[] re, double[] im) {
        this.qubitCount = qubitCount;
        this.re = re;
        this.im = im;
    }

    public static StateVector zero(int qubitCount) {
        return basis(qubitCount, 0);
    }

    public static StateVector basis(int qubitCount, int index) {
        if (qubitCount < 1 || qubitCount > MAX_QUBITS) {
            throw new IllegalArgumentException("A register has 1 to " + MAX_QUBITS + " qubits, got " + qubitCount);
        }
        int dimension = 1 << qubitCount;
        if (index < 0 || index >= dimension) {
            throw new IndexOutOfBoundsException("Basis index " + index + " is outside a " + qubitCount + "-qubit register");
        }
        StateVector state = new StateVector(qubitCount, new double[dimension], new double[dimension]);
        state.re[index] = 1;
        return state;
    }

    /** A state with these amplitudes, scaled to norm 1. */
    public static StateVector of(Complex... amplitudes) {
        int dimension = amplitudes.length;
        if (dimension < 2 || Integer.bitCount(dimension) != 1) {
            throw new IllegalArgumentException("A register has 2ⁿ amplitudes with n ≥ 1, got " + dimension);
        }
        StateVector state = new StateVector(Integer.numberOfTrailingZeros(dimension), new double[dimension], new double[dimension]);
        for (int i = 0; i < dimension; i++) {
            state.re[i] = amplitudes[i].re();
            state.im[i] = amplitudes[i].im();
        }
        double normSquared = state.normSquared();
        if (!(normSquared > 0) || !Double.isFinite(normSquared)) {
            throw new IllegalArgumentException("Amplitudes must be finite and not all zero, got squared norm " + normSquared);
        }
        state.scale(1 / Math.sqrt(normSquared));
        return state;
    }

    public StateVector copy() {
        return new StateVector(qubitCount, re.clone(), im.clone());
    }

    public int qubitCount() {
        return qubitCount;
    }

    public int dimension() {
        return re.length;
    }

    public Complex amplitude(int index) {
        return new Complex(re[index], im[index]);
    }

    public double probability(int index) {
        return re[index] * re[index] + im[index] * im[index];
    }

    public double[] probabilities() {
        double[] probabilities = new double[re.length];
        for (int i = 0; i < re.length; i++) {
            probabilities[i] = probability(i);
        }
        return probabilities;
    }

    public double normSquared() {
        double sum = 0;
        for (int i = 0; i < re.length; i++) {
            sum += probability(i);
        }
        return sum;
    }

    /** {@code ⟨this|other⟩}. */
    public Complex innerProduct(StateVector other) {
        if (other.qubitCount != qubitCount) {
            throw new IllegalArgumentException("Cannot take the inner product of " + qubitCount + " and " + other.qubitCount + " qubits");
        }
        double sumRe = 0;
        double sumIm = 0;
        for (int i = 0; i < re.length; i++) {
            sumRe += re[i] * other.re[i] + im[i] * other.im[i];
            sumIm += re[i] * other.im[i] - im[i] * other.re[i];
        }
        return new Complex(sumRe, sumIm);
    }

    public StateVector apply(Gate gate, int target) {
        requireQubit(target);
        GateKernels.applySingle(re, im, target, 0, gate.matrix());
        return this;
    }

    public StateVector applyControlled(Gate gate, int control, int target) {
        return applyControlled(gate, new int[] {control}, target);
    }

    public StateVector applyControlled(Gate gate, int[] controls, int target) {
        requireQubit(target);
        int controlMask = 0;
        for (int control : controls) {
            requireQubit(control);
            int bit = 1 << control;
            if (control == target || (controlMask & bit) != 0) {
                throw new IllegalArgumentException("Control and target qubits must all differ, got controls "
                        + Arrays.toString(controls) + " and target " + target);
            }
            controlMask |= bit;
        }
        GateKernels.applySingle(re, im, target, controlMask, gate.matrix());
        return this;
    }

    public StateVector cnot(int control, int target) {
        return applyControlled(Gates.X, control, target);
    }

    public StateVector cz(int a, int b) {
        return applyControlled(Gates.Z, a, b);
    }

    public StateVector toffoli(int control1, int control2, int target) {
        return applyControlled(Gates.X, new int[] {control1, control2}, target);
    }

    public StateVector swap(int a, int b) {
        requireQubit(a);
        requireQubit(b);
        if (a == b) {
            throw new IllegalArgumentException("SWAP needs two different qubits, got " + a + " twice");
        }
        GateKernels.swap(re, im, a, b);
        return this;
    }

    public double probabilityOfOne(int qubit) {
        requireQubit(qubit);
        int bit = 1 << qubit;
        double sum = 0;
        for (int i = 0; i < re.length; i++) {
            if ((i & bit) != 0) {
                sum += probability(i);
            }
        }
        return sum;
    }

    /** Measures one qubit and collapses the register, entangled partners included. Returns 0 for the +1 eigenstate. */
    public int measure(int qubit, MeasurementBasis basis, RandomGenerator random) {
        requireQubit(qubit);
        if (basis == MeasurementBasis.Z) {
            return measureZ(qubit, random);
        }
        GateKernels.applySingle(re, im, qubit, 0, basis.toZ().matrix());
        int outcome = measureZ(qubit, random);
        GateKernels.applySingle(re, im, qubit, 0, basis.fromZ().matrix());
        return outcome;
    }

    /** Measures every qubit in Z; bit {@code k} of the result is qubit {@code k}'s outcome. */
    public int measureAll(RandomGenerator random) {
        double threshold = random.nextDouble() * normSquared();
        double cumulative = 0;
        int outcome = -1;
        int lastPossible = 0;
        for (int i = 0; i < re.length; i++) {
            double p = probability(i);
            if (p > 0) {
                lastPossible = i;
            }
            cumulative += p;
            if (threshold < cumulative) {
                outcome = i;
                break;
            }
        }
        if (outcome < 0) {
            // Rounding left the threshold just past the final sum.
            outcome = lastPossible;
        }
        double scale = 1 / Math.sqrt(probability(outcome));
        double keptRe = re[outcome] * scale;
        double keptIm = im[outcome] * scale;
        Arrays.fill(re, 0);
        Arrays.fill(im, 0);
        re[outcome] = keptRe;
        im[outcome] = keptIm;
        return outcome;
    }

    /** One qubit's density matrix, with the rest of the register traced out. */
    public ComplexMatrix reducedDensityMatrix(int qubit) {
        requireQubit(qubit);
        int bit = 1 << qubit;
        double p0 = 0;
        double p1 = 0;
        // ρ₁₀ = Σ over the other qubits of ψ(…1…)·conj(ψ(…0…))
        double coherenceRe = 0;
        double coherenceIm = 0;
        for (int i0 = 0; i0 < re.length; i0++) {
            if ((i0 & bit) != 0) {
                continue;
            }
            int i1 = i0 | bit;
            p0 += probability(i0);
            p1 += probability(i1);
            coherenceRe += re[i1] * re[i0] + im[i1] * im[i0];
            coherenceIm += im[i1] * re[i0] - re[i1] * im[i0];
        }
        return ComplexMatrix.of(2, 2,
                Complex.real(p0), new Complex(coherenceRe, -coherenceIm),
                new Complex(coherenceRe, coherenceIm), Complex.real(p1));
    }

    public BlochVector blochVector(int qubit) {
        return BlochVector.fromDensityMatrix(reducedDensityMatrix(qubit));
    }

    /** Amplitude by amplitude, so a global phase counts as a difference. */
    public boolean approxEquals(StateVector other, double tolerance) {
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

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < re.length; i++) {
            if (probability(i) < 1e-24) {
                continue;
            }
            if (shown == 16) {
                builder.append(" + …");
                break;
            }
            if (shown > 0) {
                builder.append(" + ");
            }
            String bits = Integer.toBinaryString(i);
            builder.append('(').append(amplitude(i)).append(")|").append("0".repeat(qubitCount - bits.length())).append(bits).append('⟩');
            shown++;
        }
        return shown == 0 ? "0" : builder.toString();
    }

    private int measureZ(int qubit, RandomGenerator random) {
        int bit = 1 << qubit;
        double p0 = 0;
        double p1 = 0;
        for (int i = 0; i < re.length; i++) {
            if ((i & bit) == 0) {
                p0 += probability(i);
            } else {
                p1 += probability(i);
            }
        }
        // Comparing against p0 / (p0 + p1) never picks an outcome of probability zero.
        int outcome = random.nextDouble() * (p0 + p1) < p0 ? 0 : 1;
        double scale = 1 / Math.sqrt(outcome == 0 ? p0 : p1);
        int keptBit = outcome == 0 ? 0 : bit;
        for (int i = 0; i < re.length; i++) {
            if ((i & bit) == keptBit) {
                re[i] *= scale;
                im[i] *= scale;
            } else {
                re[i] = 0;
                im[i] = 0;
            }
        }
        return outcome;
    }

    private void scale(double factor) {
        for (int i = 0; i < re.length; i++) {
            re[i] *= factor;
            im[i] *= factor;
        }
    }

    private void requireQubit(int qubit) {
        if (qubit < 0 || qubit >= qubitCount) {
            throw new IndexOutOfBoundsException("Qubit " + qubit + " is outside a " + qubitCount + "-qubit register");
        }
    }
}
