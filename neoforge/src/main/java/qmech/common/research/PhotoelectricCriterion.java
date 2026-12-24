package qmech.common.research;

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
import qmech.common.beamline.LightSourceBlockEntity;
import qmech.common.beamline.PhotoelectricCellBlockEntity;

/**
 * A photoelectric result a research needs. Every condition left out accepts anything.
 * <pre>{@code
 * {
 *   "type": "qmech:photoelectric",
 *   "intensity": {"min": 100},  // the Light Source's intensity in percent, a range as in vanilla predicates
 *   "min_photons": 10000,
 *   "electrons": {"max": 0}     // electrons that reached the anode, a range
 * }
 * }</pre>
 * No electrons proves nothing until enough photons fell on the cathode, so a criterion asking for none also sets
 * {@code min_photons}.
 */
public record PhotoelectricCriterion(MinMaxBounds.Ints intensity, int minPhotons, MinMaxBounds.Ints electrons) implements ExperimentCriterion {

    public static final MapCodec<PhotoelectricCriterion> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            MinMaxBounds.Ints.CODEC.optionalFieldOf("intensity", MinMaxBounds.Ints.ANY).forGetter(PhotoelectricCriterion::intensity),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_photons", 0).forGetter(PhotoelectricCriterion::minPhotons),
            MinMaxBounds.Ints.CODEC.optionalFieldOf("electrons", MinMaxBounds.Ints.ANY).forGetter(PhotoelectricCriterion::electrons)
    ).apply(instance, PhotoelectricCriterion::new));

    @Override
    public ExperimentType type() {
        return ExperimentType.PHOTOELECTRIC;
    }

    /** Below this, no electron from light above the threshold is still plausible: {@code (1 − η)^N} reaches 10⁻⁴ here. */
    public static final long EMISSION_EVIDENT_PHOTONS = (long) Math.ceil(Math.log(1e-4) / Math.log(1 - PhotoelectricCellBlockEntity.QUANTUM_EFFICIENCY));

    /**
     * The filter decides whether any electron comes out, so electrons where none may be, or none after
     * {@link #EMISSION_EVIDENT_PHOTONS}, are a setup fault; too few electrons with some counted just need more light.
     */
    @Override
    public List<Check> checks(ExperimentResult result) {
        if (!(result instanceof PhotoelectricResult run)) {
            throw new IllegalArgumentException("Not a photoelectric result: " + result);
        }
        NumberFormat format = NumberFormat.getIntegerInstance();
        List<Check> checks = new ArrayList<>();
        if (!intensity.isAny()) {
            Component range = Check.range(intensity, value -> value + "%");
            checks.add(Check.measured(QMLang.CHECK_INTENSITY, QMLang.CHECK_PERCENT.translate(run.intensity()), range,
                    intensity.matches(run.intensity()), Diagnosis.setupFault(QMLang.ACTION_SET_INTENSITY.translate(range))));
        }
        if (minPhotons > 0) {
            checks.add(Check.count(QMLang.CHECK_PHOTONS, run.photons(), minPhotons, QMLang.ACTION_MORE_PHOTONS));
        }
        if (!electrons.isAny()) {
            Optional<Integer> max = electrons.max();
            Component needs = max.isPresent() && max.get() <= 0 ? QMLang.CHECK_NONE.translate() : Check.range(electrons, format::format);
            checks.add(Check.measured(QMLang.CHECK_ELECTRONS, Component.literal(format.format(run.electrons())), needs,
                    electrons.matches(saturated(run.electrons())), electronsDiagnosis(run)));
        }
        return checks;
    }

    private Diagnosis electronsDiagnosis(PhotoelectricResult run) {
        Optional<Integer> max = electrons.max();
        if (max.isPresent() && run.electrons() > max.get()) {
            return Diagnosis.setupFault(QMLang.ACTION_LONGER_WAVELENGTH.translate());
        }
        if (run.electrons() == 0 && run.photons() >= EMISSION_EVIDENT_PHOTONS) {
            return Diagnosis.setupFault(QMLang.ACTION_SHORTER_WAVELENGTH.translate());
        }
        return Diagnosis.shortOf(run.electrons(), electrons.min().orElse(0), QMLang.ACTION_MORE_ELECTRONS);
    }

    private static int saturated(long count) {
        return (int) Math.min(count, Integer.MAX_VALUE);
    }

    /** For example "Photoelectric: full intensity, at least 10,000 photons, no electrons". */
    @Override
    public Component describe() {
        NumberFormat format = NumberFormat.getIntegerInstance();
        List<Component> conditions = new ArrayList<>();
        Optional<Integer> minIntensity = intensity.min();
        Optional<Integer> maxIntensity = intensity.max();
        if (minIntensity.isPresent() && maxIntensity.isEmpty() && minIntensity.get() >= LightSourceBlockEntity.INTENSITIES.max()) {
            conditions.add(QMLang.CRITERION_FULL_INTENSITY.translate());
        } else if (minIntensity.isPresent() && maxIntensity.isPresent()) {
            conditions.add(QMLang.CRITERION_INTENSITY_BETWEEN.translate(minIntensity.get(), maxIntensity.get()));
        } else if (minIntensity.isPresent()) {
            conditions.add(QMLang.CRITERION_INTENSITY_AT_LEAST.translate(minIntensity.get()));
        } else if (maxIntensity.isPresent()) {
            conditions.add(QMLang.CRITERION_INTENSITY_AT_MOST.translate(maxIntensity.get()));
        }
        if (minPhotons > 0) {
            conditions.add(QMLang.CRITERION_MIN_PHOTONS.translate(format.format(minPhotons)));
        }
        Optional<Integer> minElectrons = electrons.min();
        Optional<Integer> maxElectrons = electrons.max();
        if (maxElectrons.isPresent() && maxElectrons.get() <= 0) {
            conditions.add(QMLang.CRITERION_NO_ELECTRONS.translate());
        } else if (minElectrons.isPresent() && maxElectrons.isPresent()) {
            conditions.add(QMLang.CRITERION_ELECTRONS_BETWEEN.translate(format.format(minElectrons.get()), format.format(maxElectrons.get())));
        } else if (minElectrons.isPresent()) {
            conditions.add(QMLang.CRITERION_ELECTRONS_AT_LEAST.translate(format.format(minElectrons.get())));
        } else if (maxElectrons.isPresent()) {
            conditions.add(QMLang.CRITERION_ELECTRONS_AT_MOST.translate(format.format(maxElectrons.get())));
        }
        return QMLang.CRITERION_PHOTOELECTRIC.translate(ComponentUtils.formatList(conditions, Component.literal(", ")));
    }
}
