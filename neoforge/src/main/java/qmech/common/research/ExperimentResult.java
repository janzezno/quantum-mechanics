package qmech.common.research;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.network.chat.Component;

/** What an experiment run measured: the setup and the numbers, evidence that research {@link ExperimentCriterion criteria} judge. */
public sealed interface ExperimentResult permits DoubleSlitResult, PhotoelectricResult, SternGerlachResult,
        QubitMeasurementResult, InterferometerResult {

    Codec<ExperimentResult> CODEC = ExperimentType.CODEC.dispatch("type", ExperimentResult::type, ExperimentType::resultCodec);

    ExperimentType type();

    void describe(List<Component> lines);
}
