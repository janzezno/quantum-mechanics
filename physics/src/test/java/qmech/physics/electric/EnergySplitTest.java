package qmech.physics.electric;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class EnergySplitTest {

    @Test
    void enoughForEveryoneFillsEveryNeed() {
        assertArrayEquals(new double[] {10, 20, 5}, EnergySplit.share(100, new double[] {10, 20, 5}), 1e-12);
    }

    @Test
    void tooLittleIsSplitEvenly() {
        assertArrayEquals(new double[] {10, 10, 10}, EnergySplit.share(30, new double[] {50, 40, 60}), 1e-12);
    }

    @Test
    void whatASmallNeedLeavesGoesToTheOthers() {
        assertArrayEquals(new double[] {10, 40, 40}, EnergySplit.share(90, new double[] {10, 100, 100}), 1e-12);
        assertArrayEquals(new double[] {40, 10, 40}, EnergySplit.share(90, new double[] {100, 10, 100}), 1e-12);
    }

    @Test
    void neverGivesMoreThanOfferedOrNeeded() {
        double[] needs = {3, 7.5, 0, 12, 1e9};
        for (double offered : new double[] {0, 1, 5, 17, 22.5, 1e3, 2e9}) {
            double[] shares = EnergySplit.share(offered, needs);
            assertEquals(Math.min(offered, Arrays.stream(needs).sum()), Arrays.stream(shares).sum(), 1e-6);
            for (int i = 0; i < needs.length; i++) {
                assertEquals(true, shares[i] >= 0 && shares[i] <= needs[i] + 1e-12, "share " + i + " of " + offered);
            }
        }
    }

    @Test
    void nobodyNeedingAnythingGetsNothing() {
        assertArrayEquals(new double[] {0, 0}, EnergySplit.share(50, new double[] {0, 0}), 0);
        assertArrayEquals(new double[0], EnergySplit.share(50, new double[0]), 0);
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> EnergySplit.share(-1, new double[] {1}));
        assertThrows(IllegalArgumentException.class, () -> EnergySplit.share(1, new double[] {-1}));
    }
}
