package qmech.client.render;

import org.jetbrains.annotations.Nullable;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;

/** Electrons have no colour of their own, so their hits are phosphor green, as a real electron screen glows. */
public final class BeamColors {

    public static final int ELECTRON = 0x4CFF7A;
    public static final int NONE = 0xFFFFFF;

    /** Brightness at the ends of the visible range, so violet and deep red hits stay visible on a dark screen. */
    private static final double EDGE_BRIGHTNESS = 0.6;

    private BeamColors() {
    }

    public static int of(@Nullable BeamSetup setup) {
        if (setup == null) {
            return NONE;
        }
        return setup.particle() == BeamParticle.PHOTON ? photon(setup.wavelength() * 1e9) : ELECTRON;
    }

    /** Dan Bruton's piecewise-linear approximation of the visible spectrum, 380 to 780 nm; clamps outside it. */
    public static int photon(double wavelengthNm) {
        double nm = Math.clamp(wavelengthNm, 380, 780);
        double red;
        double green;
        double blue;
        if (nm < 440) {
            red = (440 - nm) / 60;
            green = 0;
            blue = 1;
        } else if (nm < 490) {
            red = 0;
            green = (nm - 440) / 50;
            blue = 1;
        } else if (nm < 510) {
            red = 0;
            green = 1;
            blue = (510 - nm) / 20;
        } else if (nm < 580) {
            red = (nm - 510) / 70;
            green = 1;
            blue = 0;
        } else if (nm < 645) {
            red = 1;
            green = (645 - nm) / 65;
            blue = 0;
        } else {
            red = 1;
            green = 0;
            blue = 0;
        }
        double brightness;
        if (nm < 420) {
            brightness = EDGE_BRIGHTNESS + (1 - EDGE_BRIGHTNESS) * (nm - 380) / 40;
        } else if (nm > 700) {
            brightness = EDGE_BRIGHTNESS + (1 - EDGE_BRIGHTNESS) * (780 - nm) / 80;
        } else {
            brightness = 1;
        }
        return channel(red * brightness) << 16 | channel(green * brightness) << 8 | channel(blue * brightness);
    }

    public static int blend(int from, int to, double amount) {
        int red = (int) Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
        int green = (int) Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
        int blue = (int) Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
        return red << 16 | green << 8 | blue;
    }

    private static int channel(double value) {
        // Gamma 0.8, as in Bruton's original.
        return (int) Math.round(255 * Math.pow(Math.clamp(value, 0, 1), 0.8));
    }
}
