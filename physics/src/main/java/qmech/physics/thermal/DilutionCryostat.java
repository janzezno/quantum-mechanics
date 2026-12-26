package qmech.physics.thermal;

/**
 * A dilution refrigerator's mixing chamber. Above T_c one cold head of the precooler cools it; below, cooling ∝ T² against a
 * heat capacity ∝ T gives T(t)² = T_base² + (T₀² − T_base²)·e^(−t/τ). Stopped, it warms as the precooler does. The pieces
 * compose exactly, so an interval may be stepped in pieces or taken at once. Temperatures in K, τ in seconds.
 */
public record DilutionCryostat(Cryostat precooler, double condensingTemperature, double baseTemperature, double dilutionTime) {

    public DilutionCryostat {
        if (!(condensingTemperature > precooler.baseTemperature()) || condensingTemperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("The condensing point lies above the precooler's base of " + precooler.baseTemperature() + " K, got "
                    + condensingTemperature + " K");
        }
        if (!(baseTemperature >= 0) || !(baseTemperature < condensingTemperature)) {
            throw new IllegalArgumentException("The base temperature lies in [0, " + condensingTemperature + ") K, got " + baseTemperature + " K");
        }
        if (!(dilutionTime > 0) || dilutionTime == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("The dilution time is finite and positive, got " + dilutionTime + " s");
        }
    }

    public double temperatureAfter(double temperature, double ambient, boolean running, double seconds) {
        if (!(temperature >= 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A temperature is finite and ≥ 0 K, got " + temperature + " K");
        }
        if (!(seconds >= 0)) {
            throw new IllegalArgumentException("An interval is not negative, got " + seconds + " s");
        }
        if (!running) {
            return precooler.temperatureAfter(temperature, ambient, 0, seconds);
        }
        double condensing = secondsToCondense(temperature);
        if (seconds <= condensing) {
            return precooler.temperatureAfter(temperature, ambient, 1, seconds);
        }
        double start = Math.min(temperature, condensingTemperature);
        double base = baseTemperature * baseTemperature;
        return Math.sqrt(base + (start * start - base) * Math.exp(-(seconds - condensing) / dilutionTime));
    }

    /** After running for {@code runningSeconds} and standing for {@code idleSeconds} of one stretch, the running first. */
    public double temperatureAfterDuty(double temperature, double ambient, double runningSeconds, double idleSeconds) {
        return temperatureAfter(temperatureAfter(temperature, ambient, true, runningSeconds), ambient, false, idleSeconds);
    }

    public double secondsToCondense(double temperature) {
        if (temperature <= condensingTemperature) {
            return 0;
        }
        double precooled = precooler.baseTemperature();
        return precooler.coolingTime() * Math.log((temperature - precooled) / (condensingTemperature - precooled));
    }

    /** How long a running refrigerator at {@code temperature} K takes to reach {@code target} K; infinite at or below its base. */
    public double secondsToReach(double temperature, double target) {
        if (!(target >= 0)) {
            throw new IllegalArgumentException("A target temperature is ≥ 0 K, got " + target + " K");
        }
        if (temperature <= target) {
            return 0;
        }
        if (target <= baseTemperature) {
            return Double.POSITIVE_INFINITY;
        }
        if (target >= condensingTemperature) {
            double precooled = precooler.baseTemperature();
            return precooler.coolingTime() * Math.log((temperature - precooled) / (target - precooled));
        }
        double start = Math.min(temperature, condensingTemperature);
        double base = baseTemperature * baseTemperature;
        return secondsToCondense(temperature) + dilutionTime * Math.log((start * start - base) / (target * target - base));
    }
}
