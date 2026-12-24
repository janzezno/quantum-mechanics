package qmech.physics.optics;

/**
 * A flat screen facing the slits: {@code x} runs from {@code −width/2} to {@code +width/2}, and
 * {@code sin θ = x / √(x² + L²)}.
 *
 * @param distance {@code L}
 */
public record ScreenGeometry(double distance, double width, int bins) {

    public ScreenGeometry {
        if (!(distance > 0) || Double.isInfinite(distance)) {
            throw new IllegalArgumentException("A screen distance is finite and positive, got " + distance);
        }
        if (!(width > 0) || Double.isInfinite(width)) {
            throw new IllegalArgumentException("A screen width is finite and positive, got " + width);
        }
        if (bins < 1) {
            throw new IllegalArgumentException("A screen has at least one bin, got " + bins);
        }
    }

    public double binWidth() {
        return width / bins;
    }

    /** Edge {@code i} is the left edge of bin {@code i}. */
    public double edgePosition(int edge) {
        return width * ((double) edge / bins - 0.5);
    }

    public double edgeSine(int edge) {
        double x = edgePosition(edge);
        return x / Math.sqrt(x * x + distance * distance);
    }

    public double binCentre(int bin) {
        return width * ((bin + 0.5) / bins - 0.5);
    }

    /** −1 off the screen. */
    public int binAt(double position) {
        double fraction = position / width + 0.5;
        if (!(fraction >= 0 && fraction < 1)) {
            return -1;
        }
        return Math.min(bins - 1, (int) (fraction * bins));
    }
}
