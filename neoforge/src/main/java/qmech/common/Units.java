package qmech.common;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Locale;

/** Three significant digits and an SI prefix that keeps the number between 1 and 1000, the same in every locale. */
public final class Units {

    private static final MathContext DIGITS = new MathContext(3);

    private Units() {
    }

    public static String length(double metres) {
        double rounded = round(metres);
        double size = Math.abs(rounded);
        if (size >= 1 || size == 0) {
            return number(rounded) + " m";
        }
        if (size >= 1e-3) {
            return number(rounded * 1e3) + " mm";
        }
        if (size >= 1e-6) {
            return number(rounded * 1e6) + " µm";
        }
        if (size >= 1e-9) {
            return number(rounded * 1e9) + " nm";
        }
        return number(rounded * 1e12) + " pm";
    }

    public static String lengthNm(int nanometres) {
        return length(nanometres / 1e9);
    }

    public static String energy(double electronVolts) {
        double rounded = round(electronVolts);
        if (Math.abs(rounded) >= 1e3) {
            return number(rounded * 1e-3) + " keV";
        }
        return number(rounded) + " eV";
    }

    public static String temperature(double kelvin) {
        double rounded = round(kelvin);
        if (Math.abs(rounded) < 1 && rounded != 0) {
            return number(rounded * 1e3) + " mK";
        }
        return number(rounded) + " K";
    }

    /** In the largest unit from seconds to days that keeps it at least 1; {@code ∞} when it never ends. */
    public static String duration(double seconds) {
        if (seconds == Double.POSITIVE_INFINITY) {
            return "∞";
        }
        double size = Math.abs(seconds);
        if (size >= 86_400) {
            return number(seconds / 86_400) + " d";
        }
        if (size >= 3_600) {
            return number(seconds / 3_600) + " h";
        }
        if (size >= 60) {
            return number(seconds / 60) + " min";
        }
        return number(seconds) + " s";
    }

    public static String number(double value) {
        if (!Double.isFinite(value)) {
            return Double.toString(value);
        }
        return new BigDecimal(value).round(DIGITS).stripTrailingZeros().toPlainString();
    }

    public static String withPlaces(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    /** Both with as many decimals as the uncertainty's first significant digit needs: {@code 0.97 ± 0.03}. */
    public static String withError(double value, double error) {
        int decimals = (int) Math.max(1, Math.min(3, Math.ceil(-Math.log10(error))));
        String format = "%." + decimals + "f ± %." + decimals + "f";
        return String.format(Locale.ROOT, format, value, error);
    }

    private static double round(double value) {
        return Double.isFinite(value) ? new BigDecimal(value).round(DIGITS).doubleValue() : value;
    }
}
