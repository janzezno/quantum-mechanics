package qmech.physics.optics;

/**
 * A slit pattern integrated over a screen's bins in {@code sin θ}: the envelope {@code Aᵢ = ∫ sinc²β} and the
 * interference term {@code Bᵢ = ∫ sinc²β · cos φ}. A bin's share of the hits is {@code (Aᵢ + V·Bᵢ) / Σⱼ(Aⱼ + V·Bⱼ)}. Both
 * integrals are closed forms in the sine integral, so they are exact for bins of any width.
 */
public final class BinnedPattern {

    /** Below this {@link #fringeContrast()} the visibility's standard error stays near 1 even after thousands of hits. */
    public static final double RESOLVED_CONTRAST = 0.02;

    private final double[] envelope;
    private final double[] interference;
    private final double envelopeTotal;
    private final double interferenceTotal;
    private final boolean hasInterference;
    private final double fringeContrast;

    private BinnedPattern(double[] envelope, double[] interference, boolean hasInterference) {
        this.envelope = envelope;
        this.interference = interference;
        this.hasInterference = hasInterference;
        double envelopeSum = 0;
        double interferenceSum = 0;
        double interferenceMagnitude = 0;
        for (int bin = 0; bin < envelope.length; bin++) {
            envelopeSum += envelope[bin];
            interferenceSum += interference[bin];
            interferenceMagnitude += Math.abs(interference[bin]);
        }
        this.envelopeTotal = envelopeSum;
        this.interferenceTotal = interferenceSum;
        this.fringeContrast = envelopeSum > 0 ? interferenceMagnitude / envelopeSum : 0;
    }

    public static BinnedPattern compute(double wavelength, SlitAperture aperture, ScreenGeometry screen) {
        if (!(wavelength > 0) || Double.isInfinite(wavelength)) {
            throw new IllegalArgumentException("A wavelength is finite and positive, got " + wavelength);
        }
        int bins = screen.bins();
        // u = β = scale · sin θ, so ∫ … d(sin θ) = (1/scale) ∫ … du.
        double scale = Math.PI * aperture.width() / wavelength;
        double ratio = 2 * aperture.separation() / aperture.width();
        boolean twoSlits = aperture.isDouble();
        double[] envelope = new double[bins];
        double[] interference = new double[bins];

        double u = scale * screen.edgeSine(0);
        double envelopeBefore = FraunhoferPattern.envelopeIntegral(u);
        double interferenceBefore = twoSlits ? FraunhoferPattern.interferenceIntegral(u, ratio) : 0;
        for (int bin = 0; bin < bins; bin++) {
            u = scale * screen.edgeSine(bin + 1);
            double envelopeAfter = FraunhoferPattern.envelopeIntegral(u);
            // The integrand is never negative; rounding can still leave a bin far out in the tails a hair below zero.
            double binEnvelope = Math.max(0, (envelopeAfter - envelopeBefore) / scale);
            envelope[bin] = binEnvelope;
            envelopeBefore = envelopeAfter;
            if (twoSlits) {
                double interferenceAfter = FraunhoferPattern.interferenceIntegral(u, ratio);
                // |cos φ| ≤ 1, so |Bᵢ| ≤ Aᵢ. Far out, where Bᵢ is a difference of large cancelling terms, rounding could
                // break that and make a probability negative.
                interference[bin] = Math.clamp((interferenceAfter - interferenceBefore) / scale, -binEnvelope, binEnvelope);
                interferenceBefore = interferenceAfter;
            }
        }
        return new BinnedPattern(envelope, interference, twoSlits);
    }

    public int bins() {
        return envelope.length;
    }

    /** {@code ∫ sinc²β d(sin θ)} over the bin. */
    public double envelope(int bin) {
        return envelope[bin];
    }

    /** {@code ∫ sinc²β · cos φ d(sin θ)} over the bin; 0 for a single slit. */
    public double interference(int bin) {
        return interference[bin];
    }

    public double envelopeTotal() {
        return envelopeTotal;
    }

    public double interferenceTotal() {
        return interferenceTotal;
    }

    public boolean hasInterference() {
        return hasInterference;
    }

    /** {@code Σ|Bᵢ| / ΣAᵢ}: at most 2/π, near 0 when each bin averages over whole fringes. */
    public double fringeContrast() {
        return fringeContrast;
    }

    public boolean resolvesFringes() {
        return hasInterference && fringeContrast > RESOLVED_CONTRAST;
    }

    public double[] probabilities(double visibility) {
        if (!(visibility >= 0 && visibility <= 1)) {
            throw new IllegalArgumentException("A visibility lies between 0 and 1, got " + visibility);
        }
        double total = envelopeTotal + visibility * interferenceTotal;
        double[] probabilities = new double[envelope.length];
        for (int bin = 0; bin < envelope.length; bin++) {
            probabilities[bin] = (envelope[bin] + visibility * interference[bin]) / total;
        }
        return probabilities;
    }
}
