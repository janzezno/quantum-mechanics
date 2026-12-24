package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.ExtraCodecs;
import qmech.common.QMLang;
import qmech.physics.stats.LimitTest;

/**
 * An interferometer result a research needs, judged at one output port. Every condition left out accepts anything.
 * <pre>{@code
 * {
 *   "type": "qmech:interferometer",
 *   "outputs": 2,              // Single-Photon Detectors terminating the apparatus
 *   "min_photons": 500,        // photons the laser sent
 *   "share": {"max": 0.05},    // this port's share of them, from 0 to 1, a range as in vanilla predicates
 *   "lossless": true,          // no photon absorbed on the way
 *   "distinguishability": {"min": 0.99}, // which-path distinguishability D where the last two beams meet
 *   "eraser": true,            // the same Polarizer setting in front of every output (see InterferometerResult)
 *   "min_detected": 500,       // photons the detectors counted
 *   "detected_share": {"max": 0.05} // this port's share of those
 * }
 * }</pre>
 * Without interference each port of a lossless two-output apparatus gets exactly half, so only then is a dark port
 * proof; the eraser condition stops one blocking Polarizer from faking one. A share range counts at least
 * {@value #MIN_SETTLED_PHOTONS} photons, so noise can't pass for a result.
 */
public record InterferometerCriterion(Optional<Integer> outputs, int minPhotons, MinMaxBounds.Doubles share, boolean lossless,
        MinMaxBounds.Doubles distinguishability, Optional<Boolean> eraser, int minDetected, MinMaxBounds.Doubles detectedShare)
        implements ExperimentCriterion {

    /** The fewest photons that settle a share range: a standard error of at most 0.05. */
    public static final int MIN_SETTLED_PHOTONS = 100;

    public static final MapCodec<InterferometerCriterion> CODEC = RecordCodecBuilder.<InterferometerCriterion>mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("outputs").forGetter(InterferometerCriterion::outputs),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_photons", 0).forGetter(InterferometerCriterion::minPhotons),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("share", MinMaxBounds.Doubles.ANY).forGetter(InterferometerCriterion::share),
            Codec.BOOL.optionalFieldOf("lossless", false).forGetter(InterferometerCriterion::lossless),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("distinguishability", MinMaxBounds.Doubles.ANY).forGetter(InterferometerCriterion::distinguishability),
            Codec.BOOL.optionalFieldOf("eraser").forGetter(InterferometerCriterion::eraser),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_detected", 0).forGetter(InterferometerCriterion::minDetected),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("detected_share", MinMaxBounds.Doubles.ANY).forGetter(InterferometerCriterion::detectedShare)
    ).apply(instance, InterferometerCriterion::new)).validate(InterferometerCriterion::validate);

    /** No polarization conditions. */
    public InterferometerCriterion(Optional<Integer> outputs, int minPhotons, MinMaxBounds.Doubles share, boolean lossless) {
        this(outputs, minPhotons, share, lossless, MinMaxBounds.Doubles.ANY, Optional.empty(), 0, MinMaxBounds.Doubles.ANY);
    }

    private static DataResult<InterferometerCriterion> validate(InterferometerCriterion criterion) {
        if (!criterion.share.isAny() && criterion.minPhotons < MIN_SETTLED_PHOTONS) {
            return DataResult.error(() -> "A share range needs min_photons of at least " + MIN_SETTLED_PHOTONS + ", not " + criterion.minPhotons);
        }
        if (!criterion.detectedShare.isAny() && criterion.minDetected < MIN_SETTLED_PHOTONS) {
            return DataResult.error(() -> "A detected_share range needs min_detected of at least " + MIN_SETTLED_PHOTONS + ", not " + criterion.minDetected);
        }
        if (!isFraction(criterion.share) || !isFraction(criterion.detectedShare)) {
            return DataResult.error(() -> "A share is a fraction from 0 to 1");
        }
        if (!isFraction(criterion.distinguishability)) {
            return DataResult.error(() -> "A distinguishability lies from 0 to 1");
        }
        return DataResult.success(criterion);
    }

    private static boolean isFraction(MinMaxBounds.Doubles range) {
        return range.min().filter(min -> min < 0 || min > 1).isEmpty() && range.max().filter(max -> max < 0 || max > 1).isEmpty();
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.INTERFEROMETER;
    }

    @Override
    public List<Check> checks(ExperimentResult result) {
        if (!(result instanceof InterferometerResult run)) {
            throw new IllegalArgumentException("Not an interferometer result: " + result);
        }
        List<Check> checks = new ArrayList<>();
        outputs.ifPresent(wanted -> checks.add(Check.setup(QMLang.CHECK_OUTPUTS, Component.literal(Integer.toString(run.outputs())),
                Component.literal(Integer.toString(wanted)), run.outputs() == wanted, QMLang.ACTION_SET_OUTPUTS.translate(wanted))));
        if (!distinguishability.isAny()) {
            // D follows from the polarizations the arms carry, not from counting, so a miss is the setup's.
            double measured = run.distinguishability();
            Component fix = (Diagnosis.above(distinguishability, measured) ? QMLang.ACTION_UNMARK_ARM : QMLang.ACTION_MARK_ARM).translate();
            checks.add(Check.measured(QMLang.CHECK_WHICH_PATH_MARKING,
                    QMLang.CHECK_PERCENT.translate(Check.reading(100 * measured, percent -> distinguishability.matches(percent / 100))),
                    Check.range(distinguishability, InterferometerCriterion::percentText), distinguishability.matches(measured), Diagnosis.setupFault(fix)));
        }
        eraser.ifPresent(wanted -> checks.add(Check.setup(QMLang.CHECK_ERASER, (run.eraser() ? QMLang.CHECK_ON : QMLang.CHECK_OFF).translate(),
                (wanted ? QMLang.CHECK_ON : QMLang.CHECK_OFF).translate(), run.eraser() == wanted,
                (wanted ? QMLang.ACTION_ADD_ERASER : QMLang.ACTION_REMOVE_ERASER).translate())));
        if (minPhotons > 0) {
            checks.add(Check.count(QMLang.CHECK_PHOTONS, run.emitted(), minPhotons, QMLang.ACTION_MORE_PHOTONS));
        }
        if (!share.isAny()) {
            double measured = run.share();
            // matches() lets NaN through; a run without photons has no share to be in range.
            boolean passed = Double.isFinite(measured) && share.matches(measured);
            Component value = Double.isFinite(measured)
                    ? QMLang.CHECK_PERCENT.translate(Check.reading(100 * measured, percent -> share.matches(percent / 100)))
                    : Component.literal("—");
            Component action = (Diagnosis.above(share, measured) ? QMLang.ACTION_DARKEN_PORT : QMLang.ACTION_BRIGHTEN_PORT).translate();
            checks.add(Check.measured(QMLang.CHECK_SHARE, value, shareRange(), passed,
                    Diagnosis.miss(share, measured, limit -> LimitTest.shareError(limit, run.emitted()), action)));
        }
        if (minDetected > 0) {
            checks.add(Check.count(QMLang.CHECK_DETECTED, run.detected(), minDetected, QMLang.ACTION_MORE_DETECTED));
        }
        if (!detectedShare.isAny()) {
            double measured = run.detectedShare();
            boolean passed = Double.isFinite(measured) && detectedShare.matches(measured);
            Component value = Double.isFinite(measured)
                    ? QMLang.CHECK_PERCENT.translate(Check.reading(100 * measured, percent -> detectedShare.matches(percent / 100)))
                    : Component.literal("—");
            // Behind the eraser's polarizers a port darkens only when they pass the diagonal, between the arms' marks;
            // passing one arm's mark keeps the which-path information and leaves both ports at half.
            Component action = (Diagnosis.above(detectedShare, measured) ? QMLang.ACTION_DIAGONAL_POLARIZERS : QMLang.ACTION_BRIGHTEN_PORT).translate();
            checks.add(Check.measured(QMLang.CHECK_DETECTED_SHARE, value, Check.range(detectedShare, InterferometerCriterion::percentText), passed,
                    Diagnosis.miss(detectedShare, measured, limit -> LimitTest.shareError(limit, run.detected()), action)));
        }
        if (lossless) {
            checks.add(Check.measured(QMLang.CHECK_ABSORBED, Component.literal(NumberFormat.getIntegerInstance().format(run.absorbed())),
                    QMLang.CHECK_NONE.translate(), run.absorbed() == 0, Diagnosis.setupFault(QMLang.ACTION_REMOVE_ABSORBERS.translate())));
        }
        return checks;
    }

    private Component shareRange() {
        Optional<Double> min = share.min();
        Optional<Double> max = share.max();
        if (min.isPresent() && max.isPresent()) {
            return QMLang.CRITERION_SHARE_BETWEEN.translate(percent(min.get()), percent(max.get()));
        }
        if (min.isPresent()) {
            return QMLang.CRITERION_SHARE_AT_LEAST.translate(percent(min.get()));
        }
        return QMLang.CRITERION_SHARE_AT_MOST.translate(percent(max.orElseThrow()));
    }

    private static String percentText(double fraction) {
        return percent(fraction) + "%";
    }

    /**
     * A fraction as the percentage a definition means: 0.05 reads "5", where {@code 100 * 0.05} would read
     * "5.000000000000001".
     */
    private static String percent(double fraction) {
        return Check.limit(BigDecimal.valueOf(fraction).movePointRight(2).doubleValue());
    }

    /** For example "Interferometer: 2 outputs, port share ≤ 5%, nothing absorbed, at least 500 photons". */
    @Override
    public Component describe() {
        List<Component> conditions = new ArrayList<>();
        NumberFormat format = NumberFormat.getIntegerInstance();
        outputs.ifPresent(wanted -> conditions.add(QMLang.CRITERION_OUTPUTS.translate(wanted)));
        if (!distinguishability.isAny()) {
            conditions.add(QMLang.CRITERION_WHICH_PATH_MARKING.translate(Check.range(distinguishability, InterferometerCriterion::percentText)));
        }
        eraser.ifPresent(wanted -> conditions.add((wanted ? QMLang.CRITERION_ERASER : QMLang.CRITERION_NO_ERASER).translate()));
        if (!share.isAny()) {
            conditions.add(shareRange());
        }
        if (!detectedShare.isAny()) {
            conditions.add(QMLang.CRITERION_DETECTED_SHARE.translate(Check.range(detectedShare, InterferometerCriterion::percentText)));
        }
        if (lossless) {
            conditions.add(QMLang.CRITERION_LOSSLESS.translate());
        }
        if (minPhotons > 0) {
            conditions.add(QMLang.CRITERION_MIN_PHOTONS.translate(format.format(minPhotons)));
        }
        if (minDetected > 0) {
            conditions.add(QMLang.CRITERION_MIN_DETECTED.translate(format.format(minDetected)));
        }
        Component listed = conditions.isEmpty() ? QMLang.CRITERION_ANY_MEASUREMENT.translate() : ComponentUtils.formatList(conditions, Component.literal(", "));
        return QMLang.CRITERION_INTERFEROMETER.translate(listed);
    }
}
