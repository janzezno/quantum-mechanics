package qmech.common.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import qmech.common.QMTags;
import qmech.physics.quantum.Environment;
import qmech.physics.thermal.Cryostat;
import qmech.physics.thermal.DilutionCryostat;

/**
 * Cooling and shielding of an enclosure that holds qubits, such as the Qubit Storage. Each tick a Cryocooler whose cold head
 * touches it runs, it pulls its temperature toward {@link #BASE_TEMPERATURE} along {@link #CRYOSTAT}; while none runs it
 * warms back toward its surroundings. Each further cooler cools as much faster again, toward the same base. A block in
 * {@code qmech:decoherence_shields} touching it lets in {@link #SHIELD_TRANSMISSION} of the noise outside, however many
 * there are, and does nothing against radiation.
 */
public final class Cryogenics {

    /** The cold head's base temperature in K: a two-stage helium cryocooler's. */
    public static final double BASE_TEMPERATURE = 4;
    /** In seconds: within 1 K of the base after about 3 min. */
    public static final double COOLING_TIME = 30;
    /** Once cooling stops, in seconds. */
    public static final double WARMING_TIME = 120;
    public static final Cryostat CRYOSTAT = new Cryostat(BASE_TEMPERATURE, COOLING_TIME, WARMING_TIME);
    /** Where liquid helium boils, in K: below it the refrigerator's mixture condenses and dilution starts. */
    public static final double CONDENSING_TEMPERATURE = 4.2;
    /** The Dilution Refrigerator's base in K. */
    public static final double DILUTION_BASE_TEMPERATURE = 0.01;
    /** In seconds: from condensing, about 2⅓ min to 130 mK and 3⅔ min to 20 mK. */
    public static final double DILUTION_TIME = 20;
    public static final DilutionCryostat DILUTION = new DilutionCryostat(CRYOSTAT, CONDENSING_TEMPERATURE, DILUTION_BASE_TEMPERATURE, DILUTION_TIME);
    /** A hundredfold, what a mu-metal and superconducting shield gives at low frequencies. */
    public static final double SHIELD_TRANSMISSION = 0.01;

    private static final Direction[] DIRECTIONS = Direction.values();

    private Cryogenics() {
    }

    public static boolean isShielded(ServerLevel level, BlockPos pos) {
        for (Direction direction : DIRECTIONS) {
            if (level.getBlockState(pos.relative(direction)).is(QMTags.Blocks.DECOHERENCE_SHIELDS)) {
                return true;
            }
        }
        return false;
    }

    public static Environment interior(Environment ambient, double temperature, boolean shielded) {
        double noise = shielded ? ambient.noise() * SHIELD_TRANSMISSION : ambient.noise();
        return new Environment(temperature, noise, ambient.radiation());
    }
}
