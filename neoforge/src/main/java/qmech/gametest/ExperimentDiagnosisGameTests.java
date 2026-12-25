package qmech.gametest;

import java.text.NumberFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.MagnetPort;
import qmech.common.beamline.MagnetSetting;
import qmech.common.qubit.QubitBasis;
import qmech.common.registries.QMResearch;
import qmech.common.research.Check;
import qmech.common.research.Diagnosis;
import qmech.common.research.DoubleSlitCriterion;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.ExperimentResult;
import qmech.common.research.InterferometerCriterion;
import qmech.common.research.InterferometerResult;
import qmech.common.research.PhotoelectricCriterion;
import qmech.common.research.PhotoelectricResult;
import qmech.common.research.QubitMeasurementCriterion;
import qmech.common.research.QubitMeasurementResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchChecklist;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchProgress;
import qmech.common.research.SternGerlachCriterion;
import qmech.common.research.SternGerlachResult;
import qmech.physics.stats.LimitTest;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ExperimentDiagnosisGameTests {

    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();
    private static final ResourceLocation DUALITY = QMResearch.WAVE_PARTICLE_DUALITY.location();
    private static final ResourceLocation SPIN = QMResearch.SPIN.location();
    private static final ResourceLocation SUPERPOSITION = QMResearch.SUPERPOSITION.location();
    private static final ResourceLocation MACH_ZEHNDER = QMResearch.MACH_ZEHNDER.location();
    private static final ResourceLocation ERASER = QMResearch.QUANTUM_ERASER.location();
    private static final MagnetSetting Z_UP = new MagnetSetting(0, MagnetPort.UP);
    private static final MagnetSetting Z_SPLIT = new MagnetSetting(0, MagnetPort.BOTH);
    private static final MagnetSetting X_UP = new MagnetSetting(90, MagnetPort.UP);
    /** What a correct setup may lose by bad luck at a shipped limit's minimum count: almost never. */
    private static final double MAX_MISS_ODDS = 1e-3;
    /** How often a correct setup may be told its signal is weak. */
    private static final double MAX_WEAK_SIGNAL_ODDS = 1e-6;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void doubleSlitFailuresNameTheirCauseAndOneAction(GameTestHelper helper) {
        List<ExperimentCriterion> duality = criteria(helper, DUALITY);
        ExperimentCriterion fringes = duality.get(0);
        ExperimentCriterion lost = duality.get(1);
        assertDiagnosis(helper, fringes, slit(BeamParticle.ELECTRON, 2, 0, 600, 0.95, 0.03, true), Diagnosis.Cause.SETUP_FAULT, QMLang.ACTION_USE_LASER);
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 1, 0, 600, 0.95, 0.03, true), Diagnosis.Cause.SETUP_FAULT, QMLang.ACTION_TWO_SLITS);
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 2, 0.05, 600, 0.95, 0.03, true), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_WHICH_PATH_OFF);
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, 0.03, false), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_SPREAD_FRINGES);
        assertDiagnosis(helper, lost, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, 0.03, true), Diagnosis.Cause.SETUP_FAULT, QMLang.ACTION_WHICH_PATH_ON);

        // Too few hits, and an error still too wide: hits bring it down as 1/√N, so 600 at ±0.14 need about 1,176.
        assertAction(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 312, 0.95, 0.03, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_HITS.translate("188"));
        assertAction(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, 0.14, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_ABOUT_MORE_HITS.translate("576"));
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, Double.POSITIVE_INFINITY, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_KEEP_GOING);

        // A visibility within two errors of its limit can't be told from bad luck; beyond them, the signal is weak.
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.75, 0.05, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_KEEP_GOING);
        assertDiagnosis(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.5, 0.05, true), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_SPREAD_FRINGES);
        // A Which-Path Detector at 95 % leaves V = √(1 − 0.95²) ≈ 0.31, 2.75 errors above 0.2.
        assertDiagnosis(helper, lost, slit(BeamParticle.PHOTON, 2, 0.95, 600, 0.31, 0.04, true), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_WHICH_PATH_RAISE);
        assertDiagnosis(helper, lost, slit(BeamParticle.PHOTON, 2, 0.95, 600, 0.25, 0.04, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_KEEP_GOING);
        DoubleSlitCriterion noDetectorRule = new DoubleSlitCriterion(Optional.empty(), Optional.empty(), Optional.empty(),
                500, MinMaxBounds.Doubles.atLeast(0.8), DoubleSlitCriterion.DEFAULT_MAX_ERROR);
        assertDiagnosis(helper, noDetectorRule, slit(BeamParticle.PHOTON, 2, 0.9, 600, 0.44, 0.04, true), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_WHICH_PATH_LOWER);

        assertPasses(helper, fringes, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, 0.03, true));
        assertPasses(helper, lost, slit(BeamParticle.PHOTON, 2, 1, 600, 0.02, 0.06, true));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void spinAndQubitFailuresNameTheirCauseAndOneAction(GameTestHelper helper) {
        ExperimentCriterion random = criteria(helper, SPIN).get(1);
        List<MagnetSetting> zxz = List.of(Z_UP, X_UP, Z_SPLIT);
        assertDiagnosis(helper, random, new SternGerlachResult(List.of(Z_UP, Z_SPLIT), 1_000, 500, 0, 0), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_SET_MAGNETS);
        assertAction(helper, random, new SternGerlachResult(zxz, 1_200, 150, 150, 0), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_ATOMS.translate("200"));
        // |P| = 0.24 over 500 atoms: 0.9 errors past 0.2. |P| = 0.6: the run went wrong.
        assertDiagnosis(helper, random, new SternGerlachResult(zxz, 2_000, 310, 190, 0), Diagnosis.Cause.TOO_FEW_SAMPLES, QMLang.ACTION_KEEP_GOING);
        assertDiagnosis(helper, random, new SternGerlachResult(zxz, 2_000, 400, 100, 0), Diagnosis.Cause.WEAK_SIGNAL, QMLang.ACTION_START_AGAIN);
        assertPasses(helper, random, new SternGerlachResult(zxz, 2_000, 260, 240, 0));

        List<ExperimentCriterion> superposition = criteria(helper, SUPERPOSITION);
        ExperimentCriterion inZ = superposition.get(0);
        ExperimentCriterion inX = superposition.get(1);
        assertAction(helper, inZ, new QubitMeasurementResult(QubitBasis.Y, 150, 150), Diagnosis.Cause.SETUP_FAULT, QMLang.ACTION_SET_BASIS.translate("Z"));
        assertAction(helper, inZ, new QubitMeasurementResult(QubitBasis.Z, 100, 100), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_MEASUREMENTS.translate("100"));
        // |0⟩ in Z is certain, not random: no superposition along Z.
        assertAction(helper, inZ, new QubitMeasurementResult(QubitBasis.Z, 300, 0), Diagnosis.Cause.WEAK_SIGNAL, QMLang.ACTION_SUPERPOSE.translate("Z"));
        // Cells that decayed on the way: ⟨X⟩ = 0.83 is 2.7 errors short of 0.9; 0.87 is 1.3 errors short.
        assertAction(helper, inX, new QubitMeasurementResult(QubitBasis.X, 275, 25), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_FRESH_CELLS.translate("X"));
        assertDiagnosis(helper, inX, new QubitMeasurementResult(QubitBasis.X, 280, 20), Diagnosis.Cause.TOO_FEW_SAMPLES, QMLang.ACTION_KEEP_GOING);
        assertPasses(helper, inX, new QubitMeasurementResult(QubitBasis.X, 300, 0));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void interferometerFailuresNameTheirCauseAndOneAction(GameTestHelper helper) {
        ExperimentCriterion dark = criteria(helper, MACH_ZEHNDER).getFirst();
        assertAction(helper, dark, new InterferometerResult(650, 3, 3, 500, 0, 0, 0, false), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_SET_OUTPUTS.translate(2));
        assertAction(helper, dark, new InterferometerResult(650, 2, 2, 300, 0, 0, 0, false), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_PHOTONS.translate("200"));
        // 30 % at a port that should be dark: an untuned phase. 6 %: one percent past the limit, within noise.
        assertDiagnosis(helper, dark, new InterferometerResult(650, 2, 2, 500, 150, 0, 0, false), Diagnosis.Cause.WEAK_SIGNAL, QMLang.ACTION_DARKEN_PORT);
        assertDiagnosis(helper, dark, new InterferometerResult(650, 2, 2, 500, 30, 0, 0, false), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_KEEP_GOING);
        assertDiagnosis(helper, dark, new InterferometerResult(650, 2, 2, 500, 0, 20, 0, false), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_REMOVE_ABSORBERS);

        List<ExperimentCriterion> eraser = criteria(helper, ERASER);
        ExperimentCriterion marked = eraser.get(0);
        ExperimentCriterion erased = eraser.get(1);
        assertDiagnosis(helper, marked, new InterferometerResult(650, 2, 2, 500, 0, 0, 0.5, false), Diagnosis.Cause.SETUP_FAULT, QMLang.ACTION_MARK_ARM);
        assertDiagnosis(helper, marked, new InterferometerResult(650, 2, 2, 500, 250, 0, 1, true), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_REMOVE_ERASER);
        assertDiagnosis(helper, marked, new InterferometerResult(650, 2, 2, 500, 100, 0, 1, false), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_BRIGHTEN_PORT);
        assertDiagnosis(helper, erased, new InterferometerResult(650, 2, 2, 1_000, 0, 500, 1, false), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_ADD_ERASER);
        assertAction(helper, erased, new InterferometerResult(650, 2, 2, 600, 0, 300, 1, true), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_DETECTED.translate("200"));
        // Polarizers passing one arm's mark keep the which-path information: half the detected photons at each port.
        assertDiagnosis(helper, erased, new InterferometerResult(650, 2, 2, 1_000, 250, 500, 1, true), Diagnosis.Cause.WEAK_SIGNAL,
                QMLang.ACTION_DIAGONAL_POLARIZERS);
        assertPasses(helper, erased, new InterferometerResult(650, 2, 2, 1_000, 0, 500, 1, true));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void photoelectricFailuresNameTheirCauseAndOneAction(GameTestHelper helper) {
        List<ExperimentCriterion> photoelectric = criteria(helper, PHOTOELECTRIC);
        ExperimentCriterion bright = photoelectric.get(0);
        ExperimentCriterion dim = photoelectric.get(1);
        // Light at 10 % efficiency leaves none of 88 photons unconverted with odds below 10⁻⁴.
        helper.assertValueEqual(PhotoelectricCriterion.EMISSION_EVIDENT_PHOTONS, 88L, "photons that make emission evident");

        assertDiagnosis(helper, bright, new PhotoelectricResult(LightFilter.GREEN, 50, 50_000, 0, 0), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_SET_INTENSITY);
        assertAction(helper, bright, new PhotoelectricResult(LightFilter.GREEN, 100, 4_000, 0, 0), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_PHOTONS.translate(NumberFormat.getIntegerInstance().format(46_000)));
        assertDiagnosis(helper, bright, new PhotoelectricResult(LightFilter.VIOLET, 100, 50_000, 5, 0), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_LONGER_WAVELENGTH);

        assertAction(helper, dim, new PhotoelectricResult(LightFilter.VIOLET, 10, 87, 0, 0), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_ELECTRONS.translate("300"));
        assertDiagnosis(helper, dim, new PhotoelectricResult(LightFilter.GREEN, 10, 88, 0, 0), Diagnosis.Cause.SETUP_FAULT,
                QMLang.ACTION_SHORTER_WAVELENGTH);
        assertAction(helper, dim, new PhotoelectricResult(LightFilter.VIOLET, 10, 400, 40, 0), Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_MORE_ELECTRONS.translate("260"));
        assertPasses(helper, dim, new PhotoelectricResult(LightFilter.VIOLET, 10, 4_000, 300, 0));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aChecklistRowShowsTheDiagnosisOfItsFirstFailedCheck(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        ResearchProgress progress = ResearchProgress.NONE.complete(PHOTOELECTRIC);
        ResearchChecklist checklist = ResearchChecklist.of(definitions, progress, slit(BeamParticle.ELECTRON, 2, 0, 312, 0.95, 0.03, true));
        ResearchChecklist.Row fringes = checklist.open().getFirst().rows().get(0);
        helper.assertValueEqual(fringes.state(), ResearchChecklist.State.OPEN, "the fringes row");
        helper.assertValueEqual(fringes.diagnosis(), fringes.firstFailed().diagnosis(), "the row's diagnosis");
        helper.assertValueEqual(fringes.diagnosis().cause(), Diagnosis.Cause.SETUP_FAULT, "the row's cause");

        ResearchChecklist passing = ResearchChecklist.of(definitions, progress, slit(BeamParticle.PHOTON, 2, 0, 600, 0.95, 0.03, true));
        ResearchChecklist.Row passes = passing.open().getFirst().rows().get(0);
        helper.assertValueEqual(passes.state(), ResearchChecklist.State.PASSES, "a passing row");
        helper.assertTrue(passes.diagnosis() == null, "a passing row has a diagnosis");
        helper.assertValueEqual(Diagnosis.setupFault(QMLang.ACTION_USE_LASER.translate()).text(),
                QMLang.CAUSE_HINT.translate(QMLang.CAUSE_SETUP_FAULT.translate(), QMLang.ACTION_USE_LASER.translate()), "the tooltip's first line");
        helper.succeed();
    }

    /**
     * By the exact binomial at each shipped limit's minimum count. A new shipped limit on a share or a ±1 mean needs its
     * ideal value here; double-slit visibility is a fit, whose margins are in {@link DoubleSlitCriterion#DEFAULT_MAX_ERROR}.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aCorrectSetupAlmostNeverMissesAShippedLimit(GameTestHelper helper) {
        // The truth of a correct setup: research, criterion index → |P|, |⟨σ⟩| or share.
        Map<String, Double> ideal = Map.of(
                "qmech:spin#0", 1.0, "qmech:spin#1", 0.0,
                "qmech:superposition#0", 0.0, "qmech:superposition#1", 1.0,
                "qmech:mach_zehnder#0", 0.0,
                "qmech:quantum_eraser#0", 0.5, "qmech:quantum_eraser#1", 0.0);
        int judged = 0;
        for (Map.Entry<ResourceLocation, ResearchDefinition> entry : Research.definitions(helper.getLevel().registryAccess()).entrySet()) {
            List<ExperimentCriterion> criteria = entry.getValue().criteria();
            for (int index = 0; index < criteria.size(); index++) {
                String name = entry.getKey() + "#" + index;
                ExperimentCriterion criterion = criteria.get(index);
                boolean counted = switch (criterion) {
                    case SternGerlachCriterion spin -> !spin.polarization().isAny()
                            && assertOdds(helper, name, ideal, spin.minAtoms(), spin.polarization(), true);
                    case QubitMeasurementCriterion qubit -> !qubit.expectation().isAny()
                            && assertOdds(helper, name, ideal, qubit.minMeasurements(), qubit.expectation(), true);
                    case InterferometerCriterion port -> (!port.share().isAny() && assertOdds(helper, name, ideal, port.minPhotons(), port.share(), false))
                            | (!port.detectedShare().isAny() && assertOdds(helper, name, ideal, port.minDetected(), port.detectedShare(), false));
                    default -> false;
                };
                judged += counted ? 1 : 0;
            }
        }
        helper.assertValueEqual(judged, ideal.size(), "shipped limits judged");
        helper.succeed();
    }

    /**
     * @param mean whether the limit is on |2k/n − 1| (outcomes of ±1) rather than on the share k/n
     */
    private static boolean assertOdds(GameTestHelper helper, String name, Map<String, Double> ideal, int trials, MinMaxBounds.Doubles range,
            boolean mean) {
        Double truth = ideal.get(name);
        if (truth == null) {
            helper.fail("no ideal value for " + name);
            return false;
        }
        double p = mean ? (1 + truth) / 2 : truth;
        DoubleUnaryOperator errorAt = limit -> mean ? LimitTest.meanError(limit, trials) : LimitTest.shareError(limit, trials);
        double miss = 0;
        double weak = 0;
        for (int k = 0; k <= trials; k++) {
            double value = mean ? Math.abs(2.0 * k / trials - 1) : (double) k / trials;
            LimitTest.Verdict verdict = Diagnosis.judge(range, value, errorAt);
            double odds = binomial(trials, k, p);
            miss += verdict == LimitTest.Verdict.INSIDE ? 0 : odds;
            weak += verdict == LimitTest.Verdict.OUTSIDE ? odds : 0;
        }
        helper.assertTrue(miss <= MAX_MISS_ODDS, name + " misses its limit with odds " + miss + " at " + trials);
        helper.assertTrue(weak <= MAX_WEAK_SIGNAL_ODDS, name + " reads as a weak signal with odds " + weak + " at " + trials);
        return true;
    }

    /** The binomial probability of k successes in n trials, by logarithms so 0.5⁵⁰⁰ doesn't underflow on the way. */
    private static double binomial(int n, int k, double p) {
        if (p == 0 || p == 1) {
            return (p == 0 ? k == 0 : k == n) ? 1 : 0;
        }
        double logChoose = 0;
        for (int i = 1; i <= k; i++) {
            logChoose += Math.log(n - k + i) - Math.log(i);
        }
        return Math.exp(logChoose + k * Math.log(p) + (n - k) * Math.log(1 - p));
    }

    private static ExperimentResult slit(BeamParticle particle, int slits, double distinguishability, long hits, double visibility, double error,
            boolean resolved) {
        return ResearchGameTests.measured(particle, slits, distinguishability, hits, visibility, error, resolved);
    }

    private static List<ExperimentCriterion> criteria(GameTestHelper helper, ResourceLocation research) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(research);
        if (definition == null) {
            helper.fail("no research " + research);
        }
        return definition.criteria();
    }

    private static Diagnosis diagnosis(GameTestHelper helper, ExperimentCriterion criterion, ExperimentResult result) {
        Check failed = criterion.checks(result).stream().filter(check -> !check.passed()).findFirst().orElse(null);
        if (failed == null) {
            helper.fail("no check fails for " + result);
        }
        return failed.diagnosis();
    }

    /** Compares the action by translation key, whatever its numbers. */
    private static void assertDiagnosis(GameTestHelper helper, ExperimentCriterion criterion, ExperimentResult result, Diagnosis.Cause cause,
            QMLang action) {
        Diagnosis diagnosis = diagnosis(helper, criterion, result);
        helper.assertValueEqual(diagnosis.cause(), cause, "the cause for " + result);
        String key = diagnosis.action().getContents() instanceof TranslatableContents contents ? contents.getKey() : diagnosis.action().getString();
        helper.assertValueEqual(key, action.key(), "the action for " + result);
    }

    private static void assertAction(GameTestHelper helper, ExperimentCriterion criterion, ExperimentResult result, Diagnosis.Cause cause,
            Component action) {
        Diagnosis diagnosis = diagnosis(helper, criterion, result);
        helper.assertValueEqual(diagnosis.cause(), cause, "the cause for " + result);
        helper.assertValueEqual(diagnosis.action(), action, "the action for " + result);
    }

    private static void assertPasses(GameTestHelper helper, ExperimentCriterion criterion, ExperimentResult result) {
        List<Check> checks = criterion.checks(result);
        helper.assertTrue(checks.stream().allMatch(check -> check.passed() && check.diagnosis() == null), "a passing run has a diagnosis: " + result);
        helper.assertTrue(criterion.test(result), "the run doesn't pass: " + result);
    }
}
