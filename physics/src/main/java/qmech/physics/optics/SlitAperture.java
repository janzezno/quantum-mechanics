package qmech.physics.optics;

/** @param separation between the slit centres, at least the width; 0 for one slit */
public record SlitAperture(int slitCount, double width, double separation) {

    public SlitAperture {
        if (slitCount != 1 && slitCount != 2) {
            throw new IllegalArgumentException("An aperture has 1 or 2 slits, got " + slitCount);
        }
        if (!(width > 0) || Double.isInfinite(width)) {
            throw new IllegalArgumentException("A slit width is finite and positive, got " + width);
        }
        if (slitCount == 1) {
            separation = 0;
        } else if (!(separation >= width) || Double.isInfinite(separation)) {
            throw new IllegalArgumentException("Two slits " + width + " m wide are at least that far apart, got " + separation + " m");
        }
    }

    public static SlitAperture single(double width) {
        return new SlitAperture(1, width, 0);
    }

    public static SlitAperture doubleSlit(double width, double separation) {
        return new SlitAperture(2, width, separation);
    }

    public boolean isDouble() {
        return slitCount == 2;
    }
}
