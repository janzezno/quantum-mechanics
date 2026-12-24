package qmech.physics.electric;

/**
 * Loss that compounds block by block, the same share whatever the load: a path of attenuations
 * {@code αᵢ = −ln(1 − lossᵢ)} delivers {@code T = e^(−Σ αᵢ)}. Real resistive loss is I²R; a line here acts as if it
 * always ran at its rated current.
 */
public final class CableLine {

    private CableLine() {
    }

    /** {@code α = −ln(1 − loss)} for one block, with {@code lossPerBlock} from 0 to below 1. */
    public static double attenuation(double lossPerBlock) {
        if (!(lossPerBlock >= 0 && lossPerBlock < 1)) {
            throw new IllegalArgumentException("A loss per block is in [0, 1), got " + lossPerBlock);
        }
        return -Math.log1p(-lossPerBlock);
    }

    /** {@code T = e^(−α)}. */
    public static double transmission(double attenuation) {
        if (!(attenuation >= 0)) {
            throw new IllegalArgumentException("An attenuation is not negative, got " + attenuation);
        }
        return Math.exp(-attenuation);
    }
}
