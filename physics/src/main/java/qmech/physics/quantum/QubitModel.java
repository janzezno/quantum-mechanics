package qmech.physics.quantum;

/**
 * How one kind of qubit responds to its {@link Environment}. Rates add:
 * <pre>
 * thermal bath    Γ_th = coth(hf / 2kT) / T₁₀     toward z_th = tanh(hf / 2kT)
 * radiation       Γ_rad = relaxationPerRadiation · dose rate     toward z = 0
 * 1/T₁ = Γ₁ = Γ_th + Γ_rad          z_eq = (Γ_th·z_th + Γ_rad·0) / Γ₁
 * 1/T₂ = Γ₁/2 + dephasingPerNoise · noise
 * </pre>
 *
 * @param frequency              Hz
 * @param t1AtZeroKelvin         T₁₀ in seconds
 * @param dephasingPerNoise      1/s per unit of noise
 * @param relaxationPerRadiation 1/s per Sv/h
 */
public record QubitModel(double frequency, double t1AtZeroKelvin, double dephasingPerNoise, double relaxationPerRadiation) {

    public QubitModel {
        if (!(frequency > 0) || frequency == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A qubit frequency is finite and positive, got " + frequency + " Hz");
        }
        if (!(t1AtZeroKelvin > 0)) {
            throw new IllegalArgumentException("T₁ at 0 K is positive, got " + t1AtZeroKelvin + " s");
        }
        if (!(dephasingPerNoise >= 0) || !(relaxationPerRadiation >= 0)
                || dephasingPerNoise == Double.POSITIVE_INFINITY || relaxationPerRadiation == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("Couplings are finite and not negative, got " + dephasingPerNoise + " and " + relaxationPerRadiation);
        }
    }

    /** The model whose quiet T₁ (no noise, no radiation) is {@code t1} at {@code temperature}. */
    public static QubitModel calibrated(double frequency, double temperature, double t1, double dephasingPerNoise, double relaxationPerRadiation) {
        if (!(temperature > 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A calibration temperature is finite and positive, got " + temperature + " K");
        }
        return new QubitModel(frequency, t1 * thermalFactor(frequency, temperature), dephasingPerNoise, relaxationPerRadiation);
    }

    public Decoherence decoherence(Environment environment) {
        return decoherence(environment, 1);
    }

    /** Both lifetimes stretched by {@code timeMultiplier} after the rates are summed, so z_eq and {@code T₂ ≤ 2T₁} hold. */
    public Decoherence decoherence(Environment environment, double timeMultiplier) {
        if (!(timeMultiplier > 0) || !Double.isFinite(timeMultiplier)) {
            throw new IllegalArgumentException("Expected a finite positive time multiplier, got " + timeMultiplier);
        }
        double thermalZ = Decoherence.thermalPolarization(frequency, environment.temperature());
        // coth(hf/2kT) = 1 / z_th. Γ_th·z_th = 1/T₁₀ is the net downward rate, the same at every temperature.
        double thermalRate = 1 / (t1AtZeroKelvin * thermalZ);
        double relaxationRate = thermalRate + relaxationPerRadiation * environment.radiation();
        double equilibriumZ = relaxationRate == 0 ? thermalZ : Math.min(1, (1 / t1AtZeroKelvin) / relaxationRate);
        double dephasingRate = relaxationRate * 0.5 + dephasingPerNoise * environment.noise();
        return new Decoherence(timeMultiplier / relaxationRate, timeMultiplier / dephasingRate, equilibriumZ);
    }

    private static double thermalFactor(double frequency, double temperature) {
        return 1 / Decoherence.thermalPolarization(frequency, temperature);
    }
}
