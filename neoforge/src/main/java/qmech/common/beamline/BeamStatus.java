package qmech.common.beamline;

import net.minecraft.network.chat.Component;
import qmech.common.QMLang;

/** What a source's beam does, as its GUI shows it, with a distance: how far ahead, or the reach when nothing stops it. */
public enum BeamStatus {
    OFF(QMLang.BEAM_OFF),
    /** The number is the slit-to-screen distance. */
    OK(QMLang.BEAM_OK),
    NO_SCREEN(QMLang.BEAM_NO_SCREEN),
    BLOCKED(QMLang.BEAM_BLOCKED),
    MISALIGNED(QMLang.BEAM_MISALIGNED),
    NO_SLIT_PLATE(QMLang.BEAM_NO_SLIT_PLATE),
    EXTRA_SLIT_PLATE(QMLang.BEAM_EXTRA_SLIT_PLATE),
    UNLOADED(QMLang.BEAM_UNLOADED),
    LIT(QMLang.LIGHT_LIT),
    NO_CELL(QMLang.LIGHT_NO_CELL),
    ATOMS_DETECTED(QMLang.ATOMS_DETECTED),
    NO_DETECTOR(QMLang.ATOMS_NO_DETECTOR),
    PHOTONS(QMLang.BEAM_PHOTONS),
    /** Some route, including the shared portion after a splitter, exceeds the laser's reach. */
    NO_PHOTON_DETECTOR(QMLang.BEAM_NO_PHOTON_DETECTOR),
    LOOP(QMLang.BEAM_LOOP),
    TOO_MANY_OUTPUTS(QMLang.BEAM_TOO_MANY_OUTPUTS),
    POWERING(QMLang.BEAM_POWERING),
    NO_RECEIVER(QMLang.BEAM_NO_RECEIVER),
    BELOW_THRESHOLD(QMLang.BEAM_BELOW_THRESHOLD);

    private final QMLang message;

    BeamStatus(QMLang message) {
        this.message = message;
    }

    public Component describe(int distance) {
        return message.translate(distance);
    }

    public static BeamStatus byId(int id) {
        BeamStatus[] values = values();
        return id >= 0 && id < values.length ? values[id] : OFF;
    }
}
