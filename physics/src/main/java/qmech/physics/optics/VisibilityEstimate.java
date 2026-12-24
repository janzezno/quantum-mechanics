package qmech.physics.optics;

/**
 * @param visibility    NaN when there is nothing to estimate
 * @param standardError infinite when the hits carry no information about {@code V}
 */
public record VisibilityEstimate(double visibility, double standardError, long hits) {

    static VisibilityEstimate unavailable(long hits) {
        return new VisibilityEstimate(Double.NaN, Double.POSITIVE_INFINITY, hits);
    }

    public boolean isAvailable() {
        return !Double.isNaN(visibility);
    }
}
