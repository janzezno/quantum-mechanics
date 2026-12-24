package qmech.physics.optics;

/**
 * A slit experiment as set up in the world; two experiments are the same run exactly when they are equal.
 *
 * @param distinguishability the which-path detectors combined; 0 without one
 */
public record SlitExperiment(double wavelength, SlitAperture aperture, ScreenGeometry screen, double distinguishability) {

    public SlitExperiment {
        if (!(wavelength > 0) || Double.isInfinite(wavelength)) {
            throw new IllegalArgumentException("A wavelength is finite and positive, got " + wavelength);
        }
        if (!(distinguishability >= 0 && distinguishability <= 1)) {
            throw new IllegalArgumentException("A distinguishability lies between 0 and 1, got " + distinguishability);
        }
    }

    public double visibility() {
        return Complementarity.visibility(distinguishability);
    }

    /** {@code λL/d} near the middle of the screen; NaN for a single slit. */
    public double fringeSpacing() {
        return aperture.isDouble() ? wavelength * screen.distance() / aperture.separation() : Double.NaN;
    }

    public BinnedPattern pattern() {
        return BinnedPattern.compute(wavelength, aperture, screen);
    }

    public double[] probabilities() {
        return pattern().probabilities(visibility());
    }
}
