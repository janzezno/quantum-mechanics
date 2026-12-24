package qmech.physics.optics;

import java.util.random.RandomGenerator;

/**
 * A vacuum photocell on a self-charging electrometer. Each photon above φ ejects an electron with probability η, at a
 * kinetic energy uniform on {@code (0, K_max]}; it reaches the anode if that exceeds {@code eV}, and raises it by one
 * step. So {@code V ≈ K_max·(1 − exp(−η·step·N/K_max))} after {@code N} photons, stopping at the stopping voltage. A
 * step of 0 holds the anode. Energies in eV, voltages in volts.
 */
public final class PhotoelectricCell {

    private final double workFunctionEv;
    private final double quantumEfficiency;
    private final double voltageStep;
    private long photons;
    private long electrons;
    private double voltage;

    /**
     * @param quantumEfficiency η, the probability that a photon above the threshold ejects an electron
     * @param voltageStep       volts per electron that arrives; 0 holds the anode
     */
    public PhotoelectricCell(double workFunctionEv, double quantumEfficiency, double voltageStep) {
        this(workFunctionEv, quantumEfficiency, voltageStep, 0, 0, 0);
    }

    public PhotoelectricCell(double workFunctionEv, double quantumEfficiency, double voltageStep, long photons, long electrons, double voltage) {
        PhotoelectricEffect.requirePositive(workFunctionEv, "A work function");
        if (!(quantumEfficiency >= 0 && quantumEfficiency <= 1)) {
            throw new IllegalArgumentException("A quantum efficiency lies between 0 and 1, got " + quantumEfficiency);
        }
        if (!(voltageStep >= 0) || Double.isInfinite(voltageStep)) {
            throw new IllegalArgumentException("A voltage step is finite and not negative, got " + voltageStep);
        }
        if (photons < 0 || electrons < 0 || electrons > photons) {
            throw new IllegalArgumentException("A run has photons ≥ electrons ≥ 0, got " + photons + " and " + electrons);
        }
        if (!(voltage >= 0) || Double.isInfinite(voltage)) {
            throw new IllegalArgumentException("A voltage is finite and not negative, got " + voltage);
        }
        this.workFunctionEv = workFunctionEv;
        this.quantumEfficiency = quantumEfficiency;
        this.voltageStep = voltageStep;
        this.photons = photons;
        this.electrons = electrons;
        this.voltage = voltage;
    }

    /** {@code count} photons, each of an energy drawn evenly from {@code photonEnergiesEv}. */
    public void illuminate(double[] photonEnergiesEv, int count, RandomGenerator random) {
        if (photonEnergiesEv.length == 0) {
            throw new IllegalArgumentException("Light needs at least one photon energy");
        }
        if (count < 0) {
            throw new IllegalArgumentException("A photon count is not negative, got " + count);
        }
        for (int i = 0; i < count; i++) {
            double energy = photonEnergiesEv.length == 1 ? photonEnergiesEv[0] : photonEnergiesEv[random.nextInt(photonEnergiesEv.length)];
            double maxKinetic = energy - workFunctionEv;
            if (maxKinetic <= 0 || random.nextDouble() >= quantumEfficiency) {
                continue;
            }
            // 1 − u lies in (0, 1], so every electron leaves with some energy.
            double kinetic = maxKinetic * (1 - random.nextDouble());
            if (kinetic > voltage) {
                electrons++;
                voltage += voltageStep;
            }
        }
        photons += count;
    }

    public double workFunctionEv() {
        return workFunctionEv;
    }

    public double quantumEfficiency() {
        return quantumEfficiency;
    }

    public double voltageStep() {
        return voltageStep;
    }

    public long photons() {
        return photons;
    }

    public long electrons() {
        return electrons;
    }

    public double voltage() {
        return voltage;
    }
}
