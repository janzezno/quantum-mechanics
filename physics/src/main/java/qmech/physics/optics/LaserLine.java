package qmech.physics.optics;

/** One line, every photon at {@code E = hc/λ}: a cell whose gap it clears keeps {@code E_g / E}, any other nothing. */
public record LaserLine(double photonEnergyEv) implements PhotonSpectrum {

    public LaserLine {
        if (!(photonEnergyEv > 0) || photonEnergyEv == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A photon energy is finite and positive, got " + photonEnergyEv + " eV");
        }
    }

    public static LaserLine ofWavelength(double wavelength) {
        return new LaserLine(DeBroglie.photonEnergyEv(wavelength));
    }

    @Override
    public double photonsAbove(double energyEv) {
        return energyEv <= photonEnergyEv ? 1 : 0;
    }

    @Override
    public double meanPhotonEnergyEv() {
        return photonEnergyEv;
    }
}
