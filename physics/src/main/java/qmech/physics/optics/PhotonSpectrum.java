package qmech.physics.optics;

/** Light as its photons spread over energy (eV): all a stack of photovoltaic cells needs to know of it. */
public interface PhotonSpectrum {

    double photonsAbove(double energyEv);

    /** The light's power divided by its photon flux. */
    double meanPhotonEnergyEv();
}
