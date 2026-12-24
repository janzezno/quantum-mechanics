package qmech.common.research;

import com.mojang.serialization.Codec;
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
import qmech.common.beamline.MagnetPort;
import qmech.common.beamline.MagnetSetting;
import qmech.physics.stats.LimitTest;

/**
 * A Stern–Gerlach result a research needs. Every condition left out accepts anything.
 * <pre>{@code
 * {
 *   "type": "qmech:stern_gerlach",
 *   "filters": [0, 90],          // magnets that pass one beam, in order from the oven, by angle in degrees
 *   "analyzer": 0,               // the last magnet, which passes both beams, by angle
 *   "min_atoms": 500,            // atoms the detector counted in the two beams
 *   "polarization": {"max": 0.2} // |P| along the analyzer, a range as in vanilla predicates
 * }
 * }</pre>
 * The run must have exactly these magnets, compared by the angles between them modulo 180°, so {@code [0, 90]} then 0
 * accepts z, x, z as well as x, z, x. The range applies to {@code |P|}, so a run passes whichever beam its filters kept.
 */
public record SternGerlachCriterion(List<Integer> filters, int analyzer, int minAtoms, MinMaxBounds.Doubles polarization) implements ExperimentCriterion {

    /** The fewest atoms that settle a polarization range: a standard error of at most 0.1. */
    public static final int MIN_SETTLED_ATOMS = 100;

    private static final Codec<Integer> ANGLE = Codec.intRange(0, MagnetSetting.HALF_TURN - 1);

    public static final MapCodec<SternGerlachCriterion> CODEC = RecordCodecBuilder.<SternGerlachCriterion>mapCodec(instance -> instance.group(
            ANGLE.listOf().optionalFieldOf("filters", List.of()).forGetter(SternGerlachCriterion::filters),
            ANGLE.optionalFieldOf("analyzer", 0).forGetter(SternGerlachCriterion::analyzer),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_atoms", 0).forGetter(SternGerlachCriterion::minAtoms),
            MinMaxBounds.Doubles.CODEC.optionalFieldOf("polarization", MinMaxBounds.Doubles.ANY).forGetter(SternGerlachCriterion::polarization)
    ).apply(instance, SternGerlachCriterion::new)).validate(SternGerlachCriterion::validate);

    public SternGerlachCriterion {
        filters = List.copyOf(filters);
    }

    private static DataResult<SternGerlachCriterion> validate(SternGerlachCriterion criterion) {
        if (!criterion.polarization.isAny() && criterion.minAtoms < MIN_SETTLED_ATOMS) {
            return DataResult.error(() -> "A polarization range needs min_atoms of at least " + MIN_SETTLED_ATOMS + ", not " + criterion.minAtoms);
        }
        return DataResult.success(criterion);
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.STERN_GERLACH;
    }

    @Override
    public List<Check> checks(ExperimentResult result) {
        if (!(result instanceof SternGerlachResult run)) {
            throw new IllegalArgumentException("Not a Stern–Gerlach result: " + result);
        }
        List<Check> checks = new ArrayList<>();
        Component magnets = run.magnets().isEmpty() ? QMLang.CHECK_NONE.translate() : Component.literal(MagnetSetting.symbols(run.magnets()));
        Component pattern = ComponentUtils.formatList(pattern(), Component.literal(", "));
        checks.add(Check.setup(QMLang.CHECK_MAGNETS, magnets, pattern, matches(run.magnets()), QMLang.ACTION_SET_MAGNETS.translate(pattern)));
        if (minAtoms > 0) {
            checks.add(Check.count(QMLang.CHECK_ATOMS, run.split(), minAtoms, QMLang.ACTION_MORE_ATOMS));
        }
        if (!polarization.isAny()) {
            double measured = run.polarization();
            // matches() lets NaN through; a run without atoms in either beam has no polarization to be in range.
            boolean passed = Double.isFinite(measured) && polarization.matches(Math.abs(measured));
            Component value = Double.isFinite(measured)
                    ? Component.literal(Check.reading(measured, p -> polarization.matches(Math.abs(p))))
                    : Component.literal("—");
            // With the right magnets the physics sets P exactly (1 or 0), so a miss beyond noise is a run gone wrong.
            checks.add(Check.measured(QMLang.CHECK_POLARIZATION, value, polarizationRange(), passed,
                    Diagnosis.miss(polarization, Math.abs(measured), limit -> LimitTest.meanError(limit, run.split()), QMLang.ACTION_START_AGAIN.translate())));
        }
        return checks;
    }

    /** The filters, then the analyzer passing both beams, at the same angles to one another. */
    private boolean matches(List<MagnetSetting> magnets) {
        int count = filters.size();
        if (magnets.size() != count + 1 || magnets.get(count).port() != MagnetPort.BOTH) {
            return false;
        }
        if (count == 0) {
            return true;
        }
        int turn = magnets.getFirst().angle() - filters.getFirst();
        for (int i = 0; i < count; i++) {
            if (!magnets.get(i).port().isFilter() || !sameAxis(magnets.get(i).angle() - turn, filters.get(i))) {
                return false;
            }
        }
        return sameAxis(magnets.get(count).angle() - turn, analyzer);
    }

    private static boolean sameAxis(int angle, int other) {
        return Math.floorMod(angle - other, MagnetSetting.HALF_TURN) == 0;
    }

    /** Each angle counted from the first filter: "filter, filter at 90°, split at 0°". */
    private List<Component> pattern() {
        List<Component> parts = new ArrayList<>();
        for (int i = 0; i < filters.size(); i++) {
            parts.add(i == 0 ? QMLang.CRITERION_FILTER.translate() : QMLang.CRITERION_FILTER_AT.translate(fromFirstFilter(filters.get(i))));
        }
        parts.add(filters.isEmpty() ? QMLang.CRITERION_SPLIT.translate() : QMLang.CRITERION_SPLIT_AT.translate(fromFirstFilter(analyzer)));
        return parts;
    }

    private int fromFirstFilter(int angle) {
        return Math.floorMod(angle - filters.getFirst(), MagnetSetting.HALF_TURN);
    }

    private Component polarizationRange() {
        Optional<Double> min = polarization.min();
        Optional<Double> max = polarization.max();
        if (min.isPresent() && max.isPresent()) {
            return QMLang.CRITERION_POLARIZATION_BETWEEN.translate(Check.limit(min.get()), Check.limit(max.get()));
        }
        if (min.isPresent()) {
            return QMLang.CRITERION_POLARIZATION_AT_LEAST.translate(Check.limit(min.get()));
        }
        return QMLang.CRITERION_POLARIZATION_AT_MOST.translate(Check.limit(max.orElseThrow()));
    }

    /** For example "Stern–Gerlach: filter, filter at 90°, split at 0°, |P| ≤ 0.2, at least 500 atoms". */
    @Override
    public Component describe() {
        List<Component> conditions = new ArrayList<>(pattern());
        if (!polarization.isAny()) {
            conditions.add(polarizationRange());
        }
        if (minAtoms > 0) {
            conditions.add(QMLang.CRITERION_MIN_ATOMS.translate(NumberFormat.getIntegerInstance().format(minAtoms)));
        }
        return QMLang.CRITERION_STERN_GERLACH.translate(ComponentUtils.formatList(conditions, Component.literal(", ")));
    }
}
