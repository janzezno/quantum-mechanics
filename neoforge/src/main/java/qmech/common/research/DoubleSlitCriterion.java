package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.ExtraCodecs;
import qmech.common.QMLang;
import qmech.common.beamline.BeamParticle;
import qmech.physics.stats.LimitTest;

/**
 * A double-slit result a research needs. Every condition left out accepts anything.
 * <pre>{@code
 * {
 *   "type": "qmech:double_slit",
 *   "particle": "photon",       // or "electron"
 *   "slits": 2,                 // 1 or 2
 *   "which_path": false,        // true: a which-path detector in the beam (D > 0); false: none (D = 0)
 *   "min_hits": 500,
 *   "visibility": {"min": 0.8}, // a range, as in vanilla predicates
 *   "max_error": 0.1            // default 0.1
 * }
 * }</pre>
 * A visibility range counts only a measurement that settles it: fringes the screen resolves, and a standard error of at
 * most {@code max_error}. Unresolved fringes fit any visibility, so "at most 0.2" would pass for fringes still there.
 */
public record DoubleSlitCriterion(Optional<BeamParticle> particle, Optional<Integer> slits, Optional<Boolean> whichPath, int minHits,
        MinMaxBounds.Doubles visibility, double maxError) implements ExperimentCriterion {

    /** Wide enough for a well-built setup at 500 hits (σ ≈ 0.03 at V = 1, 0.06 at V = 0), narrow enough to tell 0.8 from 0.2. */
    public static final double DEFAULT_MAX_ERROR = 0.1;

    public static final MapCodec<DoubleSlitCriterion> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BeamParticle.CODEC.optionalFieldOf("particle").forGetter(DoubleSlitCriterion::particle),
            Codec.intRange(1, 2).optionalFieldOf("slits").forGetter(DoubleSlitCriterion::slits),
            Codec.BOOL.optionalFieldOf("which_path").forGetter(DoubleSlitCriterion::whichPath),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_hits", 0).forGetter(DoubleSlitCriterion::minHits),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("visibility", MinMaxBounds.Doubles.ANY).forGetter(DoubleSlitCriterion::visibility),
            Codec.doubleRange(0, 1).optionalFieldOf("max_error", DEFAULT_MAX_ERROR).forGetter(DoubleSlitCriterion::maxError)
    ).apply(instance, DoubleSlitCriterion::new));

    @Override
    public ExperimentType type() {
        return ExperimentType.DOUBLE_SLIT;
    }

    /**
     * A visibility that misses beyond noise has one cause the player controls, the which-path detector, since
     * {@code V = √(1 − D²)}; without a detector, the fringes are barely resolved and want spreading.
     */
    @Override
    public List<Check> checks(ExperimentResult result) {
        if (!(result instanceof DoubleSlitResult run)) {
            throw new IllegalArgumentException("Not a double-slit result: " + result);
        }
        List<Check> checks = new ArrayList<>();
        particle.ifPresent(wanted -> checks.add(Check.setup(QMLang.CHECK_PARTICLES, particleName(run.particle()), particleName(wanted),
                wanted == run.particle(), (wanted == BeamParticle.PHOTON ? QMLang.ACTION_USE_LASER : QMLang.ACTION_USE_ELECTRON_GUN).translate())));
        slits.ifPresent(wanted -> checks.add(Check.setup(QMLang.CHECK_SLITS, Component.literal(Integer.toString(run.slits())),
                Component.literal(Integer.toString(wanted)), wanted == run.slits(), (wanted == 1 ? QMLang.ACTION_ONE_SLIT : QMLang.ACTION_TWO_SLITS).translate())));
        whichPath.ifPresent(wanted -> {
            boolean detected = run.distinguishability() > 0;
            Component value = detected ? QMLang.CHECK_PERCENT.translate((int) Math.round(run.distinguishability() * 100)) : QMLang.CHECK_OFF.translate();
            checks.add(Check.setup(QMLang.CHECK_WHICH_PATH, value, (wanted ? QMLang.CHECK_ON : QMLang.CHECK_OFF).translate(), wanted == detected,
                    (wanted ? QMLang.ACTION_WHICH_PATH_ON : QMLang.ACTION_WHICH_PATH_OFF).translate()));
        });
        if (minHits > 0) {
            checks.add(Check.count(QMLang.CHECK_HITS, run.hits(), minHits, QMLang.ACTION_MORE_HITS));
        }
        if (!visibility.isAny()) {
            checks.add(Check.setup(QMLang.CHECK_FRINGES, (run.resolved() ? QMLang.CHECK_RESOLVED : QMLang.CHECK_TOO_FINE).translate(),
                    QMLang.CHECK_RESOLVED.translate(), run.resolved(), QMLang.ACTION_SPREAD_FRINGES.translate()));
            // Without resolved fringes the fit can put V anywhere in [0, 1]. Neither it nor its error is a useful reading.
            if (!run.resolved()) {
                return checks;
            }
            double error = run.standardError();
            Component errorValue = Double.isFinite(error)
                    ? QMLang.CHECK_PLUS_MINUS.translate(Check.reading(error, value -> value <= maxError))
                    : Component.literal("—");
            checks.add(Check.measured(QMLang.CHECK_ERROR, errorValue, QMLang.CHECK_AT_MOST.translate(Check.limit(maxError)), error <= maxError,
                    moreHitsFor(run)));
            // matches() lets NaN through; a run without hits has no visibility to be in range.
            double measured = run.visibility();
            Component visibilityValue = Double.isFinite(measured) ? Component.literal(Check.reading(measured, visibility::matches)) : Component.literal("—");
            checks.add(Check.measured(QMLang.CHECK_VISIBILITY, visibilityValue, Check.range(visibility, Check::limit),
                    Double.isFinite(measured) && visibility.matches(measured),
                    Diagnosis.miss(visibility, measured, limit -> error, visibilityAction(run, measured))));
        }
        return checks;
    }

    /** The error falls as {@code 1/√N}, so the run needs about {@code N (σ/max)²} hits in all. */
    private Diagnosis moreHitsFor(DoubleSlitResult run) {
        double error = run.standardError();
        if (run.hits() <= 0 || !Double.isFinite(error) || error <= maxError) {
            return new Diagnosis(Diagnosis.Cause.TOO_FEW_SAMPLES, QMLang.ACTION_KEEP_GOING.translate());
        }
        long needed = LimitTest.samplesFor(run.hits(), error, maxError);
        return new Diagnosis(Diagnosis.Cause.TOO_FEW_SAMPLES,
                QMLang.ACTION_ABOUT_MORE_HITS.translate(NumberFormat.getIntegerInstance().format(needed - run.hits())));
    }

    private Component visibilityAction(DoubleSlitResult run, double measured) {
        if (Diagnosis.above(visibility, measured)) {
            return (run.distinguishability() < 1 ? QMLang.ACTION_WHICH_PATH_RAISE : QMLang.ACTION_START_AGAIN).translate();
        }
        return (run.distinguishability() > 0 ? QMLang.ACTION_WHICH_PATH_LOWER : QMLang.ACTION_SPREAD_FRINGES).translate();
    }

    private static Component particleName(BeamParticle particle) {
        return (particle == BeamParticle.PHOTON ? QMLang.CRITERION_PHOTONS : QMLang.CRITERION_ELECTRONS).translate();
    }

    /** For example "Double-slit: photons, two slits, no which-path detection, visibility ≥ 0.8, at least 500 hits". */
    @Override
    public Component describe() {
        List<Component> conditions = new ArrayList<>();
        particle.ifPresent(value -> conditions.add((value == BeamParticle.PHOTON ? QMLang.CRITERION_PHOTONS : QMLang.CRITERION_ELECTRONS).translate()));
        slits.ifPresent(value -> conditions.add((value == 1 ? QMLang.CRITERION_ONE_SLIT : QMLang.CRITERION_TWO_SLITS).translate()));
        whichPath.ifPresent(value -> conditions.add((value ? QMLang.CRITERION_WHICH_PATH : QMLang.CRITERION_NO_WHICH_PATH).translate()));
        Optional<Double> min = visibility.min();
        Optional<Double> max = visibility.max();
        if (min.isPresent() && max.isPresent()) {
            conditions.add(QMLang.CRITERION_VISIBILITY_BETWEEN.translate(Check.limit(min.get()), Check.limit(max.get())));
        } else if (min.isPresent()) {
            conditions.add(QMLang.CRITERION_VISIBILITY_AT_LEAST.translate(Check.limit(min.get())));
        } else if (max.isPresent()) {
            conditions.add(QMLang.CRITERION_VISIBILITY_AT_MOST.translate(Check.limit(max.get())));
        }
        if (minHits > 0) {
            conditions.add(QMLang.CRITERION_MIN_HITS.translate(minHits));
        }
        return QMLang.CRITERION_DOUBLE_SLIT.translate(ComponentUtils.formatList(conditions, Component.literal(", ")));
    }
}
