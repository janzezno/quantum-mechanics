package qmech.common.research;

import java.text.NumberFormat;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.network.chat.Component;
import qmech.common.QMLang;
import qmech.physics.stats.LimitTest;

/**
 * Why a run fails a check, and the one thing to do about it. A failure names its cause and never shows a bare p-value.
 *
 * @param action one step the player can take, such as "Set the Which-Path Detector to 0%"
 */
public record Diagnosis(Cause cause, Component action) {

    public static Diagnosis setupFault(Component action) {
        return new Diagnosis(Cause.SETUP_FAULT, action);
    }

    /** "{@code more} the rest", such as "188 more hits". */
    public static Diagnosis shortOf(long count, long needed, QMLang more) {
        return new Diagnosis(Cause.TOO_FEW_SAMPLES, more.translate(NumberFormat.getIntegerInstance().format(Math.max(needed - count, 0))));
    }

    /**
     * Too few samples while the miss is within noise ({@link LimitTest}), else a weak signal fixed by {@code action}.
     *
     * @param errorAtLimit the standard error of the reading if its truth sat on the given limit
     */
    public static Diagnosis miss(MinMaxBounds.Doubles range, double value, DoubleUnaryOperator errorAtLimit, Component action) {
        return judge(range, value, errorAtLimit) == LimitTest.Verdict.OUTSIDE
                ? new Diagnosis(Cause.WEAK_SIGNAL, action)
                : new Diagnosis(Cause.TOO_FEW_SAMPLES, QMLang.ACTION_KEEP_GOING.translate());
    }

    public static LimitTest.Verdict judge(MinMaxBounds.Doubles range, double value, DoubleUnaryOperator errorAtLimit) {
        return LimitTest.judge(value, range.min().orElse(Double.NEGATIVE_INFINITY), range.max().orElse(Double.POSITIVE_INFINITY), errorAtLimit);
    }

    public static boolean above(MinMaxBounds.Doubles range, double value) {
        return range.max().isPresent() && value > range.max().get();
    }

    /** "Setup fault: Set the Which-Path Detector to 0%". */
    public Component text() {
        return QMLang.CAUSE_HINT.translate(cause.label(), action);
    }

    public enum Cause {
        /** The apparatus isn't the one the criterion asks for. */
        SETUP_FAULT(QMLang.CAUSE_SETUP_FAULT),
        /** The setup is accepted and the samples are enough, but the effect is weaker than the criterion needs. */
        WEAK_SIGNAL(QMLang.CAUSE_WEAK_SIGNAL),
        /** The run hasn't counted enough to settle the result. */
        TOO_FEW_SAMPLES(QMLang.CAUSE_TOO_FEW_SAMPLES);

        private final QMLang label;

        Cause(QMLang label) {
            this.label = label;
        }

        public Component label() {
            return label.translate();
        }
    }
}
