package qmech.physics.optics;

/** Einstein's equation, {@code K_max = hf − φ}, in eV, so a kinetic energy is also its stopping voltage in volts. */
public final class PhotoelectricEffect {

    /** Sodium's work function, in eV (CRC Handbook of Chemistry and Physics, "Electron work function of the elements"). */
    public static final double SODIUM_WORK_FUNCTION_EV = 2.36;

    private PhotoelectricEffect() {
    }

    /** 0 when the photon ejects none. */
    public static double maxKineticEnergyEv(double photonEnergyEv, double workFunctionEv) {
        requirePositive(photonEnergyEv, "A photon energy");
        requirePositive(workFunctionEv, "A work function");
        return Math.max(0, photonEnergyEv - workFunctionEv);
    }

    public static double thresholdWavelength(double workFunctionEv) {
        requirePositive(workFunctionEv, "A work function");
        return DeBroglie.photonWavelength(workFunctionEv);
    }

    static void requirePositive(double value, String what) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(what + " is finite and positive, got " + value);
        }
    }
}
