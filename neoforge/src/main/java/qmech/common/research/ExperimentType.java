package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.StringRepresentable;

/** The kinds of experiment whose results count toward research; results and criteria name theirs in a {@code "type"} field. */
public enum ExperimentType implements StringRepresentable {

    DOUBLE_SLIT("qmech:double_slit"),
    PHOTOELECTRIC("qmech:photoelectric"),
    STERN_GERLACH("qmech:stern_gerlach"),
    QUBIT_MEASUREMENT("qmech:qubit_measurement"),
    INTERFEROMETER("qmech:interferometer");

    public static final Codec<ExperimentType> CODEC = StringRepresentable.fromEnum(ExperimentType::values);

    private final String serializedName;

    ExperimentType(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    // Switches rather than constructor arguments, so the enum and the records never wait on each other's static fields.

    MapCodec<? extends ExperimentResult> resultCodec() {
        return switch (this) {
            case DOUBLE_SLIT -> DoubleSlitResult.CODEC;
            case PHOTOELECTRIC -> PhotoelectricResult.CODEC;
            case STERN_GERLACH -> SternGerlachResult.CODEC;
            case QUBIT_MEASUREMENT -> QubitMeasurementResult.CODEC;
            case INTERFEROMETER -> InterferometerResult.CODEC;
        };
    }

    MapCodec<? extends ExperimentCriterion> criterionCodec() {
        return switch (this) {
            case DOUBLE_SLIT -> DoubleSlitCriterion.CODEC;
            case PHOTOELECTRIC -> PhotoelectricCriterion.CODEC;
            case STERN_GERLACH -> SternGerlachCriterion.CODEC;
            case QUBIT_MEASUREMENT -> QubitMeasurementCriterion.CODEC;
            case INTERFEROMETER -> InterferometerCriterion.CODEC;
        };
    }
}
