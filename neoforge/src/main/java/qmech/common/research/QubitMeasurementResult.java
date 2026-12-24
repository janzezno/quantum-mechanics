package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.text.NumberFormat;
import java.util.List;
import net.minecraft.network.chat.Component;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.QubitBasis;

/**
 * A run on a Measurement Chamber, as recorded for research: the basis, and how often each outcome came up among the
 * cells measured fresh from their preparation.
 *
 * @param zeros outcome 0: |0⟩, |+⟩ or |+i⟩
 * @param ones  outcome 1: |1⟩, |−⟩ or |−i⟩
 */
public record QubitMeasurementResult(QubitBasis basis, long zeros, long ones) implements ExperimentResult {

    public static final MapCodec<QubitMeasurementResult> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            QubitBasis.CODEC.fieldOf("basis").forGetter(QubitMeasurementResult::basis),
            Codec.LONG.fieldOf("zeros").forGetter(QubitMeasurementResult::zeros),
            Codec.LONG.fieldOf("ones").forGetter(QubitMeasurementResult::ones)
    ).apply(instance, QubitMeasurementResult::new));

    public static QubitMeasurementResult of(MeasurementChamberBlockEntity chamber) {
        return new QubitMeasurementResult(chamber.basis(), chamber.count(0), chamber.count(1));
    }

    public long counted() {
        return zeros + ones;
    }

    /** {@code ⟨σ⟩ = (N₀ − N₁) / (N₀ + N₁)} along the basis axis; NaN before the first counted measurement. */
    public double expectation() {
        return counted() == 0 ? Double.NaN : (double) (zeros - ones) / counted();
    }

    /** {@code √((1 − ⟨σ⟩²) / N)}, at most {@code 1/√N}; infinite without measurements. */
    public double standardError() {
        if (counted() == 0) {
            return Double.POSITIVE_INFINITY;
        }
        double mean = expectation();
        return Math.sqrt(Math.max(0, 1 - mean * mean) / counted());
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.QUBIT_MEASUREMENT;
    }

    @Override
    public void describe(List<Component> lines) {
        NumberFormat format = NumberFormat.getIntegerInstance();
        lines.add(QMLang.MEASUREMENT_BASIS.translate(basis.symbol()));
        lines.add(QMLang.MEASUREMENT_COUNTED.translate(format.format(counted())));
        lines.add(QMLang.OUTCOME_COUNT.translate(basis.ket(0), format.format(zeros)));
        lines.add(QMLang.OUTCOME_COUNT.translate(basis.ket(1), format.format(ones)));
        lines.add(expectationText(basis, expectation(), standardError()));
    }

    /** For example "⟨Z⟩ = 0.02 ± 0.07", or "⟨Z⟩ = —" before the first counted measurement. */
    public static Component expectationText(QubitBasis basis, double expectation, double standardError) {
        return Double.isFinite(expectation)
                ? QMLang.EXPECTATION.translate(basis.symbol(), Units.withError(expectation, standardError))
                : QMLang.EXPECTATION_NONE.translate(basis.symbol());
    }
}
