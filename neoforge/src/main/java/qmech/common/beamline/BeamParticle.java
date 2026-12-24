package qmech.common.beamline;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;
import qmech.physics.optics.DeBroglie;

/**
 * What a beam carries. Each source's setting gives the particles' energy, and {@link DeBroglie} their wavelength.
 */
public enum BeamParticle implements StringRepresentable {
    PHOTON("photon", 0),
    ELECTRON("electron", DeBroglie.ELECTRON_REST_ENERGY_EV);

    public static final Codec<BeamParticle> CODEC = StringRepresentable.fromEnum(BeamParticle::values);

    private final String serializedName;
    private final double restEnergyEv;

    BeamParticle(String serializedName, double restEnergyEv) {
        this.serializedName = serializedName;
        this.restEnergyEv = restEnergyEv;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** In metres, for a kinetic energy in eV. */
    public double wavelength(double energyEv) {
        return DeBroglie.wavelength(restEnergyEv, energyEv);
    }

    @Nullable
    public static BeamParticle bySerializedName(String name) {
        for (BeamParticle particle : values()) {
            if (particle.serializedName.equals(name)) {
                return particle;
            }
        }
        return null;
    }
}
