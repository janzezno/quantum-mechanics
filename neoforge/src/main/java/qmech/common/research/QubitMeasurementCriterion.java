package qmech.common.research;

import com.mojang.serialization.DataResult;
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
import qmech.common.qubit.QubitBasis;
import qmech.physics.stats.LimitTest;

/**
 * A qubit-measurement result a research needs. Every condition left out accepts anything.
 * <pre>{@code
 * {
 *   "type": "qmech:qubit_measurement",
 *   "basis": "z",                // the Measurement Chamber's basis: "z", "x" or "y"
 *   "min_measurements": 200,     // counted measurements: cells measured fresh from their preparation
 *   "expectation": {"max": 0.2}  // |⟨σ⟩| along the basis, a range as in vanilla predicates
 * }
 * }</pre>
 * The range applies to {@code |⟨σ⟩|}, so a run passes whichever of the basis's two states its qubits favour.
 */
public record QubitMeasurementCriterion(Optional<QubitBasis> basis, int minMeasurements, MinMaxBounds.Doubles expectation)
        implements ExperimentCriterion {

    /** The fewest measurements that settle an expectation range: a standard error of at most 0.1. */
    public static final int MIN_SETTLED_MEASUREMENTS = 100;

    /** The axis a criterion without a basis names. */
    private static final String ANY_AXIS = "σ";

    public static final MapCodec<QubitMeasurementCriterion> CODEC = RecordCodecBuilder.<QubitMeasurementCriterion>mapCodec(instance -> instance.group(
            QubitBasis.CODEC.optionalFieldOf("basis").forGetter(QubitMeasurementCriterion::basis),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_measurements", 0).forGetter(QubitMeasurementCriterion::minMeasurements),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("expectation", MinMaxBounds.Doubles.ANY).forGetter(QubitMeasurementCriterion::expectation)
    ).apply(instance, QubitMeasurementCriterion::new)).validate(QubitMeasurementCriterion::validate);

    private static DataResult<QubitMeasurementCriterion> validate(QubitMeasurementCriterion criterion) {
        if (!criterion.expectation.isAny() && criterion.minMeasurements < MIN_SETTLED_MEASUREMENTS) {
            return DataResult.error(() -> "An expectation range needs min_measurements of at least " + MIN_SETTLED_MEASUREMENTS + ", not "
                    + criterion.minMeasurements);
        }
        return DataResult.success(criterion);
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.QUBIT_MEASUREMENT;
    }

    @Override
    public List<Check> checks(ExperimentResult result) {
        if (!(result instanceof QubitMeasurementResult run)) {
            throw new IllegalArgumentException("Not a qubit-measurement result: " + result);
        }
        List<Check> checks = new ArrayList<>();
        basis.ifPresent(wanted -> checks.add(Check.setup(QMLang.CHECK_BASIS, Component.literal(run.basis().symbol()),
                Component.literal(wanted.symbol()), run.basis() == wanted, QMLang.ACTION_SET_BASIS.translate(wanted.symbol()))));
        if (minMeasurements > 0) {
            checks.add(Check.count(QMLang.CHECK_MEASUREMENTS, run.counted(), minMeasurements, QMLang.ACTION_MORE_MEASUREMENTS));
        }
        if (!expectation.isAny()) {
            double measured = run.expectation();
            // matches() lets NaN through; a run without counted measurements has no expectation to be in range.
            boolean passed = Double.isFinite(measured) && expectation.matches(Math.abs(measured));
            Component value = Double.isFinite(measured)
                    ? Component.literal(Check.reading(measured, mean -> expectation.matches(Math.abs(mean))))
                    : Component.literal("—");
            // Too certain: the cells aren't in superposition along this basis. Too random: prepared along another basis,
            // or decayed on the way, and fresh cells prepared along this one cure both.
            String symbol = run.basis().symbol();
            Component action = Diagnosis.above(expectation, Math.abs(measured))
                    ? QMLang.ACTION_SUPERPOSE.translate(symbol)
                    : QMLang.ACTION_FRESH_CELLS.translate(symbol);
            checks.add(Check.measured(QMLang.CHECK_EXPECTATION, value, expectationRange(), passed,
                    Diagnosis.miss(expectation, Math.abs(measured), limit -> LimitTest.meanError(limit, run.counted()), action)));
        }
        return checks;
    }

    private Component expectationRange() {
        String axis = basis.map(QubitBasis::symbol).orElse(ANY_AXIS);
        Optional<Double> min = expectation.min();
        Optional<Double> max = expectation.max();
        if (min.isPresent() && max.isPresent()) {
            return QMLang.CRITERION_EXPECTATION_BETWEEN.translate(axis, Check.limit(min.get()), Check.limit(max.get()));
        }
        if (min.isPresent()) {
            return QMLang.CRITERION_EXPECTATION_AT_LEAST.translate(axis, Check.limit(min.get()));
        }
        return QMLang.CRITERION_EXPECTATION_AT_MOST.translate(axis, Check.limit(max.orElseThrow()));
    }

    /** For example "Qubit measurement: in Z, |⟨Z⟩| ≤ 0.2, at least 200 measurements". */
    @Override
    public Component describe() {
        List<Component> conditions = new ArrayList<>();
        basis.ifPresent(wanted -> conditions.add(QMLang.CRITERION_BASIS.translate(wanted.symbol())));
        if (!expectation.isAny()) {
            conditions.add(expectationRange());
        }
        if (minMeasurements > 0) {
            conditions.add(QMLang.CRITERION_MIN_MEASUREMENTS.translate(NumberFormat.getIntegerInstance().format(minMeasurements)));
        }
        Component listed = conditions.isEmpty() ? QMLang.CRITERION_ANY_MEASUREMENT.translate() : ComponentUtils.formatList(conditions, Component.literal(", "));
        return QMLang.CRITERION_QUBIT_MEASUREMENT.translate(listed);
    }
}
