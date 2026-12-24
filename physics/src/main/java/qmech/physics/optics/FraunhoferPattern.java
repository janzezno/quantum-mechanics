package qmech.physics.optics;

import qmech.physics.math.SpecialFunctions;

/**
 * The far-field pattern of one or two slits, per unit {@code sin θ}, without obliquity factors:
 * <pre>
 * I(θ) ∝ sinc²(β) · [1 + V·cos φ],   β = π·a·sin θ / λ,   φ = 2π·d·sin θ / λ
 * </pre>
 */
public final class FraunhoferPattern {

    private FraunhoferPattern() {
    }

    /** Scaled so the envelope is 1 straight ahead; {@code visibility} is ignored for a single slit. */
    public static double intensity(double sine, double wavelength, SlitAperture aperture, double visibility) {
        double beta = Math.PI * aperture.width() * sine / wavelength;
        double sinc = beta == 0 ? 1 : Math.sin(beta) / beta;
        double envelope = sinc * sinc;
        if (!aperture.isDouble()) {
            return envelope;
        }
        return envelope * (1 + visibility * Math.cos(2 * Math.PI * aperture.separation() * sine / wavelength));
    }

    /** {@code ∫ sinc²u du = Si(2u) − sin²u / u}, zero at {@code u = 0}. */
    static double envelopeIntegral(double u) {
        if (u == 0) {
            return 0;
        }
        double sin = Math.sin(u);
        return SpecialFunctions.sineIntegral(2 * u) - sin * sin / u;
    }

    /**
     * With {@code r = 2d/a}, so that {@code φ = r·u}:
     * <pre>
     * ∫ sinc²u · cos(ru) du = −cos(ru)·sin²u / u + ¼·[(r+2)·Si((r+2)u) + (r−2)·Si((r−2)u) − 2r·Si(ru)]
     * </pre>
     * zero at {@code u = 0}. The {@code 1/u} parts are gathered into the first term, which keeps it accurate near 0.
     */
    static double interferenceIntegral(double u, double r) {
        if (u == 0) {
            return 0;
        }
        double sin = Math.sin(u);
        double sineIntegrals = (r + 2) * SpecialFunctions.sineIntegral((r + 2) * u)
                + (r - 2) * SpecialFunctions.sineIntegral((r - 2) * u)
                - 2 * r * SpecialFunctions.sineIntegral(r * u);
        return -Math.cos(r * u) * sin * sin / u + sineIntegrals / 4;
    }
}
