package qmech.common.research;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.network.chat.Component;

/** One result a research needs: which kind of experiment, under which conditions, and what it must measure. */
public sealed interface ExperimentCriterion permits DoubleSlitCriterion, PhotoelectricCriterion, SternGerlachCriterion,
        QubitMeasurementCriterion, InterferometerCriterion {

    Codec<ExperimentCriterion> CODEC = ExperimentType.CODEC.dispatch("type", ExperimentCriterion::type, ExperimentType::criterionCodec);

    ExperimentType type();

    /**
     * Each condition this criterion sets, in the order a player meets them: the setup first, then the measurement. A
     * condition the definition leaves out has no check.
     *
     * @throws IllegalArgumentException if {@code result} comes from another kind of experiment
     */
    List<Check> checks(ExperimentResult result);

    /** Because the checks decide, what a player reads in a checklist is what a Research Station counts. */
    default boolean test(ExperimentResult result) {
        return result.type() == type() && checks(result).stream().allMatch(Check::passed);
    }

    Component describe();
}
