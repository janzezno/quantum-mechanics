package qmech.physics.electric;

import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;

/** Water filling: equal shares, never more than a receiver needs, with what small needs leave split among the rest. */
public final class EnergySplit {

    private EnergySplit() {
    }

    /** The shares, in the order of {@code needs}, adding up to {@code min(offered, Σ needs)}. */
    public static double[] share(double offered, double[] needs) {
        if (!(offered >= 0)) {
            throw new IllegalArgumentException("Offered energy is not negative, got " + offered);
        }
        for (double need : needs) {
            if (!(need >= 0)) {
                throw new IllegalArgumentException("A need is not negative, got " + need);
            }
        }
        Integer[] bySmallestNeed = IntStream.range(0, needs.length).boxed().toArray(Integer[]::new);
        Arrays.sort(bySmallestNeed, Comparator.comparingDouble(i -> needs[i]));
        double[] shares = new double[needs.length];
        double left = offered;
        for (int k = 0; k < bySmallestNeed.length; k++) {
            int i = bySmallestNeed[k];
            double share = Math.min(needs[i], left / (bySmallestNeed.length - k));
            shares[i] = share;
            left -= share;
        }
        return shares;
    }
}
