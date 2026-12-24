package qmech.common.beamline;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import qmech.physics.quantum.SternGerlachSequence;

/**
 * How a Stern–Gerlach Magnet is set: its field's angle across the beam and the beams it lets through.
 *
 * @param angle the field's direction in degrees from vertical, turning clockwise as seen from the oven: 0° measures spin
 *              along z (up or down), 90° along x (right or left). From 0 up to 180, since 180° is 0° with its beams
 *              swapped.
 */
public record MagnetSetting(int angle, MagnetPort port) {

    /** A magnet's angle is less than this; a criterion's angles are compared modulo it. */
    public static final int HALF_TURN = 180;

    public static final Codec<MagnetSetting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, HALF_TURN - 1).fieldOf("angle").forGetter(MagnetSetting::angle),
            MagnetPort.CODEC.fieldOf("port").forGetter(MagnetSetting::port)
    ).apply(instance, MagnetSetting::new));

    public MagnetSetting {
        if (angle < 0 || angle >= HALF_TURN) {
            throw new IllegalArgumentException("A magnet's angle lies in [0°, 180°), not " + angle + "°");
        }
    }

    public SternGerlachSequence.Magnet physics() {
        return new SternGerlachSequence.Magnet(Math.toRadians(angle), port.physics());
    }

    public String symbol() {
        return angle + "°" + port.symbol();
    }

    public static String symbols(List<MagnetSetting> magnets) {
        StringBuilder text = new StringBuilder();
        for (MagnetSetting magnet : magnets) {
            if (!text.isEmpty()) {
                text.append(' ');
            }
            text.append(magnet.symbol());
        }
        return text.toString();
    }

    /** {@code angle × 3 + port}, within 16 bits. */
    public int menuValue() {
        return angle * MagnetPort.values().length + port.ordinal();
    }

    public static MagnetSetting fromMenuValue(int value) {
        int ports = MagnetPort.values().length;
        return new MagnetSetting(Math.floorMod(value / ports, HALF_TURN), MagnetPort.byId(value % ports));
    }

    @Override
    public String toString() {
        return "MagnetSetting[" + symbol() + "]";
    }
}
