package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FraunhoferPatternTest {

    private static final double RED = 650e-9;
    private static final double GREEN = 532e-9;

    private static final SlitAperture DEFAULT_SLITS = SlitAperture.doubleSlit(20e-6, 70e-6);
    private static final ScreenGeometry DEFAULT_SCREEN = new ScreenGeometry(5, 1, 128);

    @Test
    void intensityFollowsTheDesignFormula() {
        double visibility = 0.7;
        assertEquals(1 + visibility, FraunhoferPattern.intensity(0, RED, DEFAULT_SLITS, visibility), 1e-15);
        assertEquals(0, FraunhoferPattern.intensity(RED / 20e-6, RED, DEFAULT_SLITS, visibility), 1e-15);
        double sine = RED / (2 * 70e-6);
        double beta = Math.PI * 20e-6 * sine / RED;
        double envelope = Math.pow(Math.sin(beta) / beta, 2);
        assertEquals(envelope * (1 - visibility), FraunhoferPattern.intensity(sine, RED, DEFAULT_SLITS, visibility), 1e-15);
        assertEquals(envelope, FraunhoferPattern.intensity(sine, RED, SlitAperture.single(20e-6), visibility), 1e-15);
    }

    @Test
    void binnedPatternMatchesDirectIntegration() {
        assertMatchesDirectIntegration(RED, DEFAULT_SLITS, DEFAULT_SCREEN);
        assertMatchesDirectIntegration(RED, SlitAperture.doubleSlit(1e-6, 3e-6), new ScreenGeometry(1, 1, 128));
        assertMatchesDirectIntegration(GREEN, SlitAperture.single(20e-6), new ScreenGeometry(4, 1, 128));
        assertMatchesDirectIntegration(DeBroglie.electronWavelength(50), SlitAperture.doubleSlit(15e-9, 50e-9), DEFAULT_SCREEN);
    }

    @Test
    void probabilitiesAreNormalizedAndNonNegativeAcrossTheSettingRanges() {
        assertNormalized(750e-9, SlitAperture.single(10e-9), new ScreenGeometry(1, 1, 128));
        assertNormalized(400e-9, SlitAperture.doubleSlit(100e-6, 1e-3), new ScreenGeometry(1, 1, 128));
        assertNormalized(DeBroglie.electronWavelength(10_000), SlitAperture.doubleSlit(100e-6, 1e-3), new ScreenGeometry(1, 1, 128));
        assertNormalized(DeBroglie.electronWavelength(10), SlitAperture.doubleSlit(10e-9, 1e-3), new ScreenGeometry(32, 1, 128));
        assertNormalized(RED, DEFAULT_SLITS, DEFAULT_SCREEN);
    }

    @Test
    void theWholeFarFieldHoldsTheKnownIntegrals() {
        // Over all angles, ∫ sinc²(πas/λ) ds = λ/a, and the interference term integrates to zero once d ≥ a.
        double wavelength = DeBroglie.electronWavelength(100);
        SlitAperture slits = SlitAperture.doubleSlit(100e-6, 300e-6);
        BinnedPattern pattern = BinnedPattern.compute(wavelength, slits, new ScreenGeometry(1, 2e6, 128));
        double envelope = 0;
        double interference = 0;
        for (int bin = 0; bin < pattern.bins(); bin++) {
            envelope += pattern.envelope(bin);
            interference += pattern.interference(bin);
        }
        double expected = wavelength / slits.width();
        assertEquals(expected, envelope, 1e-6 * expected);
        assertEquals(0, interference, 1e-6 * expected);
    }

    @Test
    void fringeSpacingIsLambdaLOverD() {
        assertFringesAt(RED, SlitAperture.doubleSlit(2e-6, 70e-6), new ScreenGeometry(5, 0.3, 3000), 0.12);
        assertFringesAt(GREEN, SlitAperture.doubleSlit(2e-6, 140e-6), new ScreenGeometry(8, 0.3, 3000), 0.12);
        assertFringesAt(DeBroglie.electronWavelength(50), SlitAperture.doubleSlit(5e-9, 50e-9), new ScreenGeometry(5, 0.1, 1000), 0.04);
    }

    @Test
    void anExperimentStatesTheFringeSpacingItsPatternShows() {
        SlitExperiment light = new SlitExperiment(RED, SlitAperture.doubleSlit(2e-6, 70e-6), new ScreenGeometry(5, 0.3, 3000), 0);
        assertEquals(650e-9 * 5 / 70e-6, light.fringeSpacing(), 1e-15);
        assertFringesAt(light.wavelength(), light.aperture(), light.screen(), 0.12, light.fringeSpacing());
        double lambda = DeBroglie.electronWavelength(50);
        SlitExperiment electrons = new SlitExperiment(lambda, SlitAperture.doubleSlit(5e-9, 50e-9), new ScreenGeometry(5, 0.1, 1000), 0.5);
        assertFringesAt(lambda, electrons.aperture(), electrons.screen(), 0.04, electrons.fringeSpacing());
        assertTrue(Double.isNaN(new SlitExperiment(RED, SlitAperture.single(20e-6), DEFAULT_SCREEN, 0).fringeSpacing()), "one slit has fringes");
    }

    @Test
    void aBinIsTheScreensWidthOverItsBins() {
        assertEquals(1.0 / 128, DEFAULT_SCREEN.binWidth(), 1e-18);
        assertEquals(DEFAULT_SCREEN.edgePosition(1) - DEFAULT_SCREEN.edgePosition(0), DEFAULT_SCREEN.binWidth(), 1e-15);
        assertEquals(1e-4, new ScreenGeometry(5, 0.3, 3000).binWidth(), 1e-18);
    }

    @Test
    void wideAngleFringesSitWhereSinThetaIsMLambdaOverD() {
        SlitAperture slits = SlitAperture.doubleSlit(0.1e-6, 3e-6);
        ScreenGeometry screen = new ScreenGeometry(1, 1, 3000);
        double[] p = BinnedPattern.compute(RED, slits, screen).probabilities(1);
        // Hits per unit sin θ: at wide angles a bin spans less sin θ (d sin θ / dx = cos³θ / L).
        double[] density = new double[p.length];
        for (int bin = 0; bin < p.length; bin++) {
            density[bin] = p[bin] / (screen.edgeSine(bin + 1) - screen.edgeSine(bin));
        }
        List<Double> maxima = localMaxima(density, screen, 0.45, 0.05);
        assertEquals(3, maxima.size(), "orders −1, 0 and 1");
        double first = screen.distance() * Math.tan(Math.asin(RED / slits.separation()));
        double binWidth = screen.width() / screen.bins();
        assertEquals(-first, maxima.get(0), 1.5 * binWidth);
        assertEquals(0, maxima.get(1), 1.5 * binWidth);
        assertEquals(first, maxima.get(2), 1.5 * binWidth);
        assertTrue(first - RED * screen.distance() / slits.separation() > 10 * binWidth, "the test must tell sin θ from tan θ");
    }

    @Test
    void theDefaultSetupShowsAboutSevenFringesInTheCentralLobe() {
        double[] p = BinnedPattern.compute(RED, DEFAULT_SLITS, DEFAULT_SCREEN).probabilities(1);
        double spacing = RED * DEFAULT_SCREEN.distance() / DEFAULT_SLITS.separation();
        double lobe = RED * DEFAULT_SCREEN.distance() / DEFAULT_SLITS.width();
        assertEquals(0.0464, spacing, 1e-4);
        int maxima = localMaxima(p, DEFAULT_SCREEN, lobe, 0.01).size();
        assertEquals(7, maxima, "bright fringes inside the central lobe");
    }

    @Test
    void aSingleSlitHasNoInterferenceAndItsFirstZeroAtLambdaOverA() {
        SlitAperture slit = SlitAperture.single(20e-6);
        ScreenGeometry screen = new ScreenGeometry(4, 0.3, 3000);
        BinnedPattern pattern = BinnedPattern.compute(GREEN, slit, screen);
        assertFalse(pattern.hasInterference());
        double[] full = pattern.probabilities(1);
        double[] none = pattern.probabilities(0);
        double peak = 0;
        for (int bin = 0; bin < pattern.bins(); bin++) {
            assertEquals(0, pattern.interference(bin), 0);
            assertEquals(full[bin], none[bin], 0);
            peak = Math.max(peak, full[bin]);
        }
        double zero = screen.distance() * Math.tan(Math.asin(GREEN / slit.width()));
        int bin = screen.binAt(zero);
        assertTrue(full[bin] < 1e-5 * peak, "the bin at the first zero holds " + full[bin] / peak + " of the peak");
        assertTrue(full[screen.binAt(-zero)] < 1e-5 * peak, "the zero on the other side");
    }

    @Test
    void fringesFinerThanABinWashOutIntoTheCentre() {
        BinnedPattern pattern = BinnedPattern.compute(DeBroglie.electronWavelength(50), DEFAULT_SLITS, DEFAULT_SCREEN);
        double[] full = pattern.probabilities(1);
        double[] none = pattern.probabilities(0);
        assertTrue(full[63] + full[64] > 0.999, "the central bins hold " + (full[63] + full[64]));
        for (int bin = 0; bin < pattern.bins(); bin++) {
            assertEquals(none[bin], full[bin], 1e-6, "bin " + bin);
        }
    }

    @Test
    void wellResolvedFringesKeepMostOfTheirContrast() {
        // |cos φ| averages 2/π over a fringe, the most the binned interference term can keep.
        BinnedPattern pattern = BinnedPattern.compute(RED, DEFAULT_SLITS, DEFAULT_SCREEN);
        assertTrue(pattern.fringeContrast() > 0.5 && pattern.fringeContrast() <= 2 / Math.PI, "contrast " + pattern.fringeContrast());
        assertTrue(pattern.resolvesFringes());
    }

    @Test
    void aSingleSlitHasNoFringesToResolve() {
        BinnedPattern pattern = BinnedPattern.compute(GREEN, SlitAperture.single(20e-6), DEFAULT_SCREEN);
        assertEquals(0, pattern.fringeContrast(), 0);
        assertFalse(pattern.resolvesFringes());
    }

    @Test
    void fringesFinerThanABinAreNotResolved() {
        BinnedPattern pattern = BinnedPattern.compute(DeBroglie.electronWavelength(50), DEFAULT_SLITS, DEFAULT_SCREEN);
        assertTrue(pattern.fringeContrast() < 1e-3, "contrast " + pattern.fringeContrast());
        assertFalse(pattern.resolvesFringes());
    }

    @Test
    void fringesThatRepeatEveryBinAverageOut() {
        // 410 µm apart the fringes repeat every 1.01 bins, so each bin holds one whole fringe; 400 µm apart, every 1.04.
        BinnedPattern oneBin = BinnedPattern.compute(RED, SlitAperture.doubleSlit(20e-6, 410e-6), DEFAULT_SCREEN);
        assertEquals(0.0148, oneBin.fringeContrast(), 0.0005);
        assertFalse(oneBin.resolvesFringes());
        BinnedPattern nearlyOneBin = BinnedPattern.compute(RED, SlitAperture.doubleSlit(20e-6, 400e-6), DEFAULT_SCREEN);
        assertEquals(0.0301, nearlyOneBin.fringeContrast(), 0.0005);
        assertTrue(nearlyOneBin.resolvesFringes());
    }

    @Test
    void setupsOutsideThePhysicalRangeAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> SlitAperture.doubleSlit(20e-6, 10e-6));
        assertThrows(IllegalArgumentException.class, () -> SlitAperture.single(0));
        assertThrows(IllegalArgumentException.class, () -> new SlitAperture(3, 1e-6, 2e-6));
        assertThrows(IllegalArgumentException.class, () -> new ScreenGeometry(0, 1, 128));
        assertThrows(IllegalArgumentException.class, () -> new ScreenGeometry(5, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> BinnedPattern.compute(-1, DEFAULT_SLITS, DEFAULT_SCREEN));
        assertThrows(IllegalArgumentException.class, () -> BinnedPattern.compute(RED, DEFAULT_SLITS, DEFAULT_SCREEN).probabilities(1.5));
    }

    @Test
    void anExperimentCombinesItsPartsAndDetector() {
        SlitExperiment experiment = new SlitExperiment(RED, DEFAULT_SLITS, DEFAULT_SCREEN, 0.6);
        assertEquals(0.8, experiment.visibility(), 1e-15);
        double[] expected = BinnedPattern.compute(RED, DEFAULT_SLITS, DEFAULT_SCREEN).probabilities(0.8);
        double[] actual = experiment.probabilities();
        for (int bin = 0; bin < expected.length; bin++) {
            assertEquals(expected[bin], actual[bin], 0);
        }
        assertThrows(IllegalArgumentException.class, () -> new SlitExperiment(RED, DEFAULT_SLITS, DEFAULT_SCREEN, 1.2));
    }

    /** Integrates the intensity over each bin with Simpson's rule, independently of the closed form under test. */
    private static void assertMatchesDirectIntegration(double wavelength, SlitAperture slits, ScreenGeometry screen) {
        for (double visibility : new double[] {0, 0.55, 1}) {
            double[] direct = new double[screen.bins()];
            double total = 0;
            for (int bin = 0; bin < screen.bins(); bin++) {
                direct[bin] = simpson(screen.edgeSine(bin), screen.edgeSine(bin + 1), wavelength, slits, visibility);
                total += direct[bin];
            }
            double[] closedForm = BinnedPattern.compute(wavelength, slits, screen).probabilities(visibility);
            for (int bin = 0; bin < screen.bins(); bin++) {
                assertEquals(direct[bin] / total, closedForm[bin], 1e-10, "bin " + bin + " at V = " + visibility + " for " + slits);
            }
        }
    }

    private static double simpson(double from, double to, double wavelength, SlitAperture slits, double visibility) {
        int intervals = 2048;
        double h = (to - from) / intervals;
        double sum = designIntensity(from, wavelength, slits, visibility) + designIntensity(to, wavelength, slits, visibility);
        for (int i = 1; i < intervals; i++) {
            sum += (i % 2 == 1 ? 4 : 2) * designIntensity(from + i * h, wavelength, slits, visibility);
        }
        return sum * h / 3;
    }

    /** I(θ) ∝ sinc²(πa sin θ / λ) · [1 + V cos(2πd sin θ / λ)]. */
    private static double designIntensity(double sine, double wavelength, SlitAperture slits, double visibility) {
        double beta = Math.PI * slits.width() * sine / wavelength;
        double envelope = beta == 0 ? 1 : Math.pow(Math.sin(beta) / beta, 2);
        if (slits.slitCount() == 1) {
            return envelope;
        }
        return envelope * (1 + visibility * Math.cos(2 * Math.PI * slits.separation() * sine / wavelength));
    }

    private static void assertNormalized(double wavelength, SlitAperture slits, ScreenGeometry screen) {
        BinnedPattern pattern = BinnedPattern.compute(wavelength, slits, screen);
        for (int bin = 0; bin < pattern.bins(); bin++) {
            assertTrue(Math.abs(pattern.interference(bin)) <= pattern.envelope(bin), "|interference| exceeds the envelope in bin " + bin);
        }
        for (double visibility : new double[] {0, 0.5, 1}) {
            double total = 0;
            for (double p : pattern.probabilities(visibility)) {
                assertTrue(p >= 0 && Double.isFinite(p), "probability " + p + " for " + slits);
                total += p;
            }
            assertEquals(1, total, 1e-12, "total for " + slits + " at λ = " + wavelength);
        }
    }

    private static void assertFringesAt(double wavelength, SlitAperture slits, ScreenGeometry screen, double range) {
        assertFringesAt(wavelength, slits, screen, range, wavelength * screen.distance() / slits.separation());
    }

    private static void assertFringesAt(double wavelength, SlitAperture slits, ScreenGeometry screen, double range, double spacing) {
        double[] p = BinnedPattern.compute(wavelength, slits, screen).probabilities(1);
        List<Double> maxima = localMaxima(p, screen, range, 0.05);
        double binWidth = screen.width() / screen.bins();
        int count = 2 * (int) Math.floor(range / spacing) + 1;
        assertEquals(count, maxima.size(), "bright fringes within " + range + " m for " + slits);
        for (int i = 0; i < maxima.size(); i++) {
            int order = i - maxima.size() / 2;
            double exact = screen.distance() * Math.tan(Math.asin(order * wavelength / slits.separation()));
            assertEquals(exact, maxima.get(i), 1.5 * binWidth, "fringe " + order);
        }
        double measured = (maxima.getLast() - maxima.getFirst()) / (maxima.size() - 1);
        assertEquals(spacing, measured, 0.01 * spacing, "fringe spacing λL/d");
    }

    private static List<Double> localMaxima(double[] p, ScreenGeometry screen, double range, double minFraction) {
        double peak = 0;
        for (double value : p) {
            peak = Math.max(peak, value);
        }
        List<Double> maxima = new ArrayList<>();
        for (int bin = 1; bin < p.length - 1; bin++) {
            double x = screen.binCentre(bin);
            if (Math.abs(x) < range && p[bin] > p[bin - 1] && p[bin] >= p[bin + 1] && p[bin] > minFraction * peak) {
                maxima.add(x);
            }
        }
        return maxima;
    }
}
