package qmech.physics.optics;

/**
 * The ultimate efficiency of Shockley and Queisser (1961), J. Appl. Phys. 32, 510: a photon at or above a cell's gap
 * gives exactly {@code E_g}, one below passes through. In a stack, top first, each photon goes to the first cell whose
 * gap it clears.
 */
public final class Photovoltaics {

    private Photovoltaics() {
    }

    /** @param bandGapsEv top first; none gives 0 */
    public static double efficiency(PhotonSpectrum light, double... bandGapsEv) {
        double sum = 0;
        for (double contribution : contributions(light, bandGapsEv)) {
            sum += contribution;
        }
        return sum;
    }

    /** {@code E_g · (N(≥ E_g) − N(≥ E_above)) / ⟨E⟩} per cell, with {@code E_above} the narrowest gap above it. */
    public static double[] contributions(PhotonSpectrum light, double... bandGapsEv) {
        double[] shares = new double[bandGapsEv.length];
        double meanEnergy = light.meanPhotonEnergyEv();
        double narrowestAbove = Double.POSITIVE_INFINITY;
        double takenAbove = 0;
        for (int i = 0; i < bandGapsEv.length; i++) {
            double gap = bandGapsEv[i];
            if (!(gap > 0) || gap == Double.POSITIVE_INFINITY) {
                throw new IllegalArgumentException("A band gap is finite and positive, got " + gap + " eV");
            }
            if (gap < narrowestAbove) {
                double above = light.photonsAbove(gap);
                shares[i] = gap * (above - takenAbove) / meanEnergy;
                narrowestAbove = gap;
                takenAbove = above;
            }
        }
        return shares;
    }
}
