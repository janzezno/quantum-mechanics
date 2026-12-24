package qmech.common.research;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.NumberFormat;
import java.util.Optional;
import java.util.function.DoublePredicate;
import java.util.function.Function;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;

/**
 * One condition of an {@link ExperimentCriterion} applied to one result, read as one line such as
 * "Hits: 312 (needs ≥ 500)".
 *
 * @param needs     null where the value says it all
 * @param diagnosis why the result fails and the one thing to do; null when it passes
 */
public record Check(Component label, Component value, @Nullable Component needs, @Nullable Diagnosis diagnosis) {

    /** A check on the setup: the requirement shows only while it fails, and a failure is a setup fault fixed by {@code fix}. */
    public static Check setup(QMLang label, Component value, Component wanted, boolean passed, Component fix) {
        return new Check(label.translate(), value, passed ? null : wanted, passed ? null : Diagnosis.setupFault(fix));
    }

    /** A check on a number, which always shows its threshold; {@code diagnosis} is dropped when it passes. */
    public static Check measured(QMLang label, Component value, Component needs, boolean passed, Diagnosis diagnosis) {
        return new Check(label.translate(), value, needs, passed ? null : diagnosis);
    }

    /** A count that must reach {@code needed}: "Hits: 312 (needs ≥ 500)", and "188 more hits" while short. */
    public static Check count(QMLang label, long count, long needed, QMLang more) {
        NumberFormat format = NumberFormat.getIntegerInstance();
        return measured(label, Component.literal(format.format(count)), QMLang.CHECK_AT_LEAST.translate(format.format(needed)), count >= needed,
                Diagnosis.shortOf(count, needed, more));
    }

    public boolean passed() {
        return diagnosis == null;
    }

    /** "label: value", and "(needs …)" when there is a requirement to show. */
    public Component text() {
        return needs == null ? QMLang.CHECK.translate(label, value) : QMLang.CHECK_NEEDS.translate(label, value, needs);
    }

    /** "≥ 0.8", "≤ 0.2", "0.3 to 0.5", or the value itself when both ends are equal. The range needs at least one end. */
    public static <T extends Number> Component range(MinMaxBounds<T> bounds, Function<T, String> format) {
        Optional<T> min = bounds.min();
        Optional<T> max = bounds.max();
        if (min.isPresent() && max.isPresent()) {
            return min.get().equals(max.get())
                    ? Component.literal(format.apply(min.get()))
                    : QMLang.CHECK_BETWEEN.translate(format.apply(min.get()), format.apply(max.get()));
        }
        if (min.isPresent()) {
            return QMLang.CHECK_AT_LEAST.translate(format.apply(min.get()));
        }
        if (max.isPresent()) {
            return QMLang.CHECK_AT_MOST.translate(format.apply(max.get()));
        }
        throw new IllegalArgumentException("A range with no ends is no requirement");
    }

    /** Three significant digits, or more where rounding would change the verdict: 0.7999 against "≥ 0.8" reads "0.7999". */
    public static String reading(double value, DoublePredicate inRange) {
        BigDecimal exact = BigDecimal.valueOf(value);
        boolean passed = inRange.test(value);
        for (int digits = 3; digits < exact.precision(); digits++) {
            BigDecimal rounded = exact.round(new MathContext(digits));
            if (inRange.test(rounded.doubleValue()) == passed) {
                return formatReading(rounded);
            }
        }
        return formatReading(exact);
    }

    public static String limit(double value) {
        return formatReading(BigDecimal.valueOf(value));
    }

    // Even a resolved fit can land extremely close to zero. Use scientific notation for tiny fractions only.
    private static String formatReading(BigDecimal value) {
        BigDecimal compact = value.stripTrailingZeros();
        return compact.scale() < 0 ? compact.toPlainString() : compact.toString();
    }
}
