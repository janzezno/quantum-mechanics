package qmech.common.beamline;

import java.util.ArrayList;
import java.util.List;

/**
 * The values a GUI setting steps through, such as slit widths of 10 nm, 15 nm, 20 nm, 30 nm and so on.
 * <p>
 * Block entities save the value itself, so a later change to a scale doesn't shift saved settings; they snap it to
 * the nearest step on load. Menus sync the index, which stays small enough for vanilla's 16-bit menu data.
 */
public final class SettingScale {

    private static final int[] DECADE_STEPS = {10, 15, 20, 30, 50, 70};

    private final int[] values;
    /** Whether the steps grow by ratio, so nearness is measured by ratio too. */
    private final boolean logarithmic;

    private SettingScale(int[] values, boolean logarithmic) {
        this.values = values;
        this.logarithmic = logarithmic;
    }

    public static SettingScale linear(int from, int to, int step) {
        int count = (to - from) / step + 1;
        int[] values = new int[count];
        for (int i = 0; i < count; i++) {
            values[i] = from + i * step;
        }
        return new SettingScale(values, false);
    }

    /** 1, 1.5, 2, 3, 5, 7 in every decade; both ends lie on the series and {@code from} is at least 10, so steps are whole. */
    public static SettingScale decades(int from, int to) {
        List<Integer> values = new ArrayList<>();
        for (long decade = 1; decade * 10 <= to; decade *= 10) {
            for (int step : DECADE_STEPS) {
                long value = decade * step;
                if (value >= from && value <= to) {
                    values.add((int) value);
                }
            }
        }
        return new SettingScale(values.stream().mapToInt(Integer::intValue).toArray(), true);
    }

    public int size() {
        return values.length;
    }

    /** Clamped to the scale. */
    public int value(int index) {
        return values[Math.clamp(index, 0, values.length - 1)];
    }

    /** Nearest by difference on a linear scale (which may start at 0), by ratio on a decade scale. */
    public int indexOf(int value) {
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            double distance = logarithmic ? Math.abs(Math.log((double) Math.max(value, 1) / values[i])) : Math.abs((double) value - values[i]);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    public int snap(int value) {
        return values[indexOf(value)];
    }

    /** Stops at the ends of the scale. */
    public int step(int value, int steps) {
        return value(indexOf(value) + steps);
    }

    public int min() {
        return values[0];
    }

    public int max() {
        return values[values.length - 1];
    }
}
