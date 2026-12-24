package qmech.common.beamline;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitAperture;
import qmech.physics.optics.SlitExperiment;

/**
 * Everything that defines a run on a Detection Screen.
 *
 * @param energyEv the particles' kinetic energy in eV; for photons {@code hc/λ}
 */
public record BeamSetup(BeamParticle particle, double energyEv, SlitExperiment experiment) {

    private static final String TAG_PARTICLE = "particle";
    private static final String TAG_ENERGY = "energy";
    private static final String TAG_WAVELENGTH = "wavelength";
    private static final String TAG_SLITS = "slits";
    private static final String TAG_SLIT_WIDTH = "slit_width";
    private static final String TAG_SLIT_SEPARATION = "slit_separation";
    private static final String TAG_DISTANCE = "distance";
    private static final String TAG_SCREEN_WIDTH = "screen_width";
    private static final String TAG_BINS = "bins";
    private static final String TAG_DISTINGUISHABILITY = "distinguishability";

    public static final StreamCodec<FriendlyByteBuf, BeamSetup> STREAM_CODEC = StreamCodec.of(BeamSetup::write, BeamSetup::read);

    public double wavelength() {
        return experiment.wavelength();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_PARTICLE, particle.getSerializedName());
        tag.putDouble(TAG_ENERGY, energyEv);
        tag.putDouble(TAG_WAVELENGTH, experiment.wavelength());
        tag.putInt(TAG_SLITS, experiment.aperture().slitCount());
        tag.putDouble(TAG_SLIT_WIDTH, experiment.aperture().width());
        tag.putDouble(TAG_SLIT_SEPARATION, experiment.aperture().separation());
        tag.putDouble(TAG_DISTANCE, experiment.screen().distance());
        tag.putDouble(TAG_SCREEN_WIDTH, experiment.screen().width());
        tag.putInt(TAG_BINS, experiment.screen().bins());
        tag.putDouble(TAG_DISTINGUISHABILITY, experiment.distinguishability());
        return tag;
    }

    /** Null if the data is missing or describes an impossible experiment. */
    @Nullable
    public static BeamSetup load(CompoundTag tag) {
        BeamParticle particle = BeamParticle.bySerializedName(tag.getString(TAG_PARTICLE));
        if (particle == null) {
            return null;
        }
        try {
            SlitAperture aperture = new SlitAperture(tag.getInt(TAG_SLITS), tag.getDouble(TAG_SLIT_WIDTH), tag.getDouble(TAG_SLIT_SEPARATION));
            ScreenGeometry screen = new ScreenGeometry(tag.getDouble(TAG_DISTANCE), tag.getDouble(TAG_SCREEN_WIDTH), tag.getInt(TAG_BINS));
            SlitExperiment experiment = new SlitExperiment(tag.getDouble(TAG_WAVELENGTH), aperture, screen, tag.getDouble(TAG_DISTINGUISHABILITY));
            return new BeamSetup(particle, tag.getDouble(TAG_ENERGY), experiment);
        } catch (IllegalArgumentException e) {
            QuantumMechanics.LOGGER.warn("Ignoring an invalid saved beam setup {}: {}", tag, e.getMessage());
            return null;
        }
    }

    private static void write(FriendlyByteBuf buf, BeamSetup setup) {
        SlitExperiment experiment = setup.experiment;
        buf.writeEnum(setup.particle);
        buf.writeDouble(setup.energyEv);
        buf.writeDouble(experiment.wavelength());
        buf.writeVarInt(experiment.aperture().slitCount());
        buf.writeDouble(experiment.aperture().width());
        buf.writeDouble(experiment.aperture().separation());
        buf.writeDouble(experiment.screen().distance());
        buf.writeDouble(experiment.screen().width());
        buf.writeVarInt(experiment.screen().bins());
        buf.writeDouble(experiment.distinguishability());
    }

    private static BeamSetup read(FriendlyByteBuf buf) {
        BeamParticle particle = buf.readEnum(BeamParticle.class);
        double energy = buf.readDouble();
        double wavelength = buf.readDouble();
        SlitAperture aperture = new SlitAperture(buf.readVarInt(), buf.readDouble(), buf.readDouble());
        ScreenGeometry screen = new ScreenGeometry(buf.readDouble(), buf.readDouble(), buf.readVarInt());
        return new BeamSetup(particle, energy, new SlitExperiment(wavelength, aperture, screen, buf.readDouble()));
    }
}
