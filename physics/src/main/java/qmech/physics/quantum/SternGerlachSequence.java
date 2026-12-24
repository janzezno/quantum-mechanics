package qmech.physics.quantum;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Unpolarized atoms through a row of Stern–Gerlach magnets. Each magnet measures the spin along
 * {@code n = (sin θ, 0, cos θ)}, with z up, x to the right seen from the oven and y along the beam. A filter absorbs one
 * beam; a magnet that passes both still measures.
 */
public final class SternGerlachSequence {

    private final List<Magnet> magnets;
    // Each magnet's two eigenstates, so an atom allocates nothing on its way.
    private final BlochVector[] up;
    private final BlochVector[] down;

    public SternGerlachSequence(List<Magnet> magnets) {
        this.magnets = List.copyOf(magnets);
        this.up = new BlochVector[this.magnets.size()];
        this.down = new BlochVector[this.magnets.size()];
        for (int i = 0; i < up.length; i++) {
            up[i] = axis(this.magnets.get(i).angle());
            down[i] = new BlochVector(-up[i].x(), -up[i].y(), -up[i].z());
        }
    }

    public static BlochVector axis(double angle) {
        return new BlochVector(Math.sin(angle), 0, Math.cos(angle));
    }

    public List<Magnet> magnets() {
        return magnets;
    }

    public Outcome sendAtom(RandomGenerator random) {
        if (up.length == 0) {
            return Outcome.UNSPLIT;
        }
        BlochVector state = BlochVector.MIXED;
        boolean spinUp = false;
        for (int i = 0; i < up.length; i++) {
            spinUp = random.nextDouble() < state.probabilityAlong(up[i], 0);
            Port port = magnets.get(i).port();
            if (port == Port.UP && !spinUp || port == Port.DOWN && spinUp) {
                return Outcome.ABSORBED;
            }
            state = spinUp ? up[i] : down[i];
        }
        return spinUp ? Outcome.UP : Outcome.DOWN;
    }

    /** Exact probability over the whole beam: a magnet passing both beams leaves the mixture {@code r → (r·n) n}. */
    public double probability(Outcome outcome) {
        return probability(outcome, null);
    }

    /** Fraction of the oven's flux in each gap, starting with 1 before the first magnet. */
    public double[] transmission() {
        double[] flux = new double[up.length + 1];
        flux[0] = 1;
        probability(Outcome.ABSORBED, flux);
        return flux;
    }

    private double probability(Outcome outcome, double[] flux) {
        if (up.length == 0) {
            return outcome == Outcome.UNSPLIT ? 1 : 0;
        }
        BlochVector state = BlochVector.MIXED;
        double arriving = 1;
        int last = up.length - 1;
        for (int i = 0; i < last; i++) {
            switch (magnets.get(i).port()) {
                case UP -> {
                    arriving *= state.probabilityAlong(up[i], 0);
                    state = up[i];
                }
                case DOWN -> {
                    arriving *= state.probabilityAlong(up[i], 1);
                    state = down[i];
                }
                case BOTH -> {
                    double projection = state.x() * up[i].x() + state.y() * up[i].y() + state.z() * up[i].z();
                    state = new BlochVector(projection * up[i].x(), projection * up[i].y(), projection * up[i].z());
                }
            }
            if (flux != null) {
                flux[i + 1] = arriving;
            }
        }
        Port analyzer = magnets.get(last).port();
        double spinUp = analyzer == Port.DOWN ? 0 : arriving * state.probabilityAlong(up[last], 0);
        double spinDown = analyzer == Port.UP ? 0 : arriving * state.probabilityAlong(up[last], 1);
        if (flux != null) {
            flux[last + 1] = spinUp + spinDown;
        }
        return switch (outcome) {
            case UP -> spinUp;
            case DOWN -> spinDown;
            case UNSPLIT -> 0;
            case ABSORBED -> Math.max(0, 1 - spinUp - spinDown);
        };
    }

    @Override
    public String toString() {
        return "SternGerlachSequence" + magnets;
    }

    public enum Port {
        UP,
        DOWN,
        BOTH
    }

    public enum Outcome {
        ABSORBED,
        UP,
        DOWN,
        /** It reached the detector without passing a magnet, in a single spot. */
        UNSPLIT
    }

    /** @param angle radians from vertical, turning right as seen from the oven */
    public record Magnet(double angle, Port port) {

        public Magnet {
            if (!Double.isFinite(angle)) {
                throw new IllegalArgumentException("A magnet's angle must be finite, not " + angle);
            }
            Objects.requireNonNull(port, "port");
        }
    }
}
