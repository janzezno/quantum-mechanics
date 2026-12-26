package qmech.physics.thermal;

/**
 * Newton's law of cooling toward one temperature at a time:
 * <pre>
 * cooling   T(t) = T_base + (T₀ − T_base)·e^(−n·t/τ_cool)
 * warming   T(t) = T_amb  + (T₀ − T_amb)·e^(−t/τ_warm)
 * </pre>
 * with {@code n} cold heads, whose cooling power adds. Heat leaking in while cooling is left out. The closed forms
 * compose, so an interval may be stepped in pieces or taken at once.
 *
 * @param baseTemperature K
 * @param coolingTime     τ_cool in seconds
 * @param warmingTime     τ_warm in seconds
 */
public record Cryostat(double baseTemperature, double coolingTime, double warmingTime) {

    public Cryostat {
        requireTemperature(baseTemperature, "base temperature");
        if (!(coolingTime > 0) || coolingTime == Double.POSITIVE_INFINITY || !(warmingTime > 0) || warmingTime == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("Time constants are finite and positive, got " + coolingTime + " s and " + warmingTime + " s");
        }
    }

    /** @param coldHeads how many cooled it for the whole interval; 0 while it warms */
    public double temperatureAfter(double temperature, double ambient, int coldHeads, double seconds) {
        requireTemperature(temperature, "temperature");
        requireTemperature(ambient, "ambient temperature");
        if (!(seconds >= 0)) {
            throw new IllegalArgumentException("An interval is not negative, got " + seconds + " s");
        }
        if (coldHeads < 0) {
            throw new IllegalArgumentException("A number of cold heads is not negative, got " + coldHeads);
        }
        boolean cooling = coldHeads > 0;
        double target = cooling ? baseTemperature : ambient;
        double timeConstant = cooling ? coolingTime / coldHeads : warmingTime;
        return target + (temperature - target) * Math.exp(-seconds / timeConstant);
    }

    /**
     * After a stretch in which cold heads ran for {@code headSeconds} in all (two heads for a second count two) and none
     * ran for {@code idleSeconds}. The order within the stretch is unknown; cooling first errs warm.
     */
    public double temperatureAfterDuty(double temperature, double ambient, double headSeconds, double idleSeconds) {
        return temperatureAfter(temperatureAfter(temperature, ambient, 1, headSeconds), ambient, 0, idleSeconds);
    }

    private static void requireTemperature(double temperature, String name) {
        if (!(temperature >= 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A " + name + " is finite and ≥ 0 K, got " + temperature + " K");
        }
    }
}
