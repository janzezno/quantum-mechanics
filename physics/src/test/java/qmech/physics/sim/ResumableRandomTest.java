package qmech.physics.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class ResumableRandomTest {

    @Test
    void itDrawsWhatSplittableRandomDrawsFromTheSameSeed() {
        for (long seed : new long[] {0, 1, -7, 0x5DEECE66DL}) {
            SplittableRandom reference = new SplittableRandom(seed);
            ResumableRandom random = new ResumableRandom(seed);
            for (int i = 0; i < 1_000; i++) {
                switch (i % 5) {
                    case 0 -> assertEquals(reference.nextLong(), random.nextLong());
                    case 1 -> assertEquals(reference.nextInt(), random.nextInt());
                    case 2 -> assertEquals(reference.nextDouble(), random.nextDouble());
                    case 3 -> assertEquals(reference.nextInt(7), random.nextInt(7));
                    default -> assertEquals(reference.nextBoolean(), random.nextBoolean());
                }
            }
        }
    }

    @Test
    void aStreamRestoredAtItsPositionCarriesOnWithTheSameDraws() {
        ResumableRandom straight = new ResumableRandom(42);
        ResumableRandom first = new ResumableRandom(42);
        for (int i = 0; i < 300; i++) {
            assertEquals(straight.nextDouble(), first.nextDouble());
            assertEquals(straight.nextInt(3), first.nextInt(3));
        }
        ResumableRandom resumed = new ResumableRandom(first.seed(), first.position());
        for (int i = 0; i < 300; i++) {
            assertEquals(straight.nextDouble(), resumed.nextDouble());
            assertEquals(straight.nextLong(), resumed.nextLong());
        }
    }

    @Test
    void thePositionCountsDraws() {
        ResumableRandom random = new ResumableRandom(3, 10);
        random.nextLong();
        random.nextInt();
        random.nextDouble();
        assertEquals(13, random.position());
        assertThrows(IllegalArgumentException.class, () -> new ResumableRandom(3, -1));
    }
}
