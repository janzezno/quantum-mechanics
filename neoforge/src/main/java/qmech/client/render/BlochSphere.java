package qmech.client.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import qmech.common.qubit.QubitBasis;

public final class BlochSphere {

    public static final List<Axis> AXES = List.of(new Axis(QubitBasis.X, new Vec3(1, 0, 0)), new Axis(QubitBasis.Y, new Vec3(0, 1, 0)),
            new Axis(QubitBasis.Z, new Vec3(0, 0, 1)));
    public static final List<Segment> GRID = grid();
    public static final int GOLD = 0xFFFFCE52;

    private BlochSphere() {
    }

    private static List<Segment> grid() {
        List<Segment> lines = new ArrayList<>();
        int steps = 48;
        for (int i = 0; i < AXES.size(); i++) {
            Vec3 u = AXES.get(i).direction();
            Vec3 v = AXES.get((i + 1) % AXES.size()).direction();
            Vec3 previous = u;
            for (int step = 1; step <= steps; step++) {
                double angle = 2 * Math.PI * step / steps;
                Vec3 next = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
                lines.add(new Segment(previous, next));
                previous = next;
            }
        }
        return List.copyOf(lines);
    }

    /** The label belongs at the positive end. */
    public record Axis(QubitBasis basis, Vec3 direction) {
    }

    public record Segment(Vec3 start, Vec3 end) {
    }
}
