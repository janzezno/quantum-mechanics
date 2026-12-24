package qmech.common.beamline;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;

/**
 * A snapshot of the gaps lit by one source. Only geometry and quantized intensity cross the wire.
 * Wavelength is in nm, or zero for an unfiltered lamp or a matter beam.
 */
public record BeamDisplay(int wavelengthNm, List<Segment> segments) {

    public static final BeamDisplay EMPTY = new BeamDisplay(0, List.of());
    private static final String TAG_WAVELENGTH = "beamNm";
    private static final String TAG_SEGMENTS = "beamSegments";
    private static final int BYTES_PER_SEGMENT = 5;
    private static final double DARK_TOLERANCE = 1e-12;

    public BeamDisplay {
        segments = List.copyOf(segments);
    }

    /** Block centres relative to the source, with power as a fraction of full output scaled to 0–255. */
    public record Segment(int x1, int z1, int x2, int z2, int power) {
    }

    static BeamDisplay straight(BlockPos source, BeamTrace trace, int wavelengthNm, double power) {
        if (trace.target() == null) {
            return EMPTY;
        }
        Builder builder = new Builder(source);
        // For a slit experiment distance() begins at the slits, but the beam begins at the source.
        builder.add(trace.target(), trace.direction(), trace.cells().length, power);
        return builder.build(wavelengthNm);
    }

    static final class Builder {
        private final BlockPos source;
        private final List<Segment> segments = new ArrayList<>();

        Builder(BlockPos source) {
            this.source = source;
        }

        void add(BlockPos end, Direction direction, int length, double power) {
            // Adjacent full cubes have no visible gap. Suppress numerical residue at a dark port, but keep
            // a faint trace of real light even when several filters leave less than one step of the display.
            if (length <= 1 || power <= DARK_TOLERANCE) {
                return;
            }
            int intensity = Math.clamp(Math.round(power * 255), 1, 255);
            int x = end.getX() - source.getX();
            int z = end.getZ() - source.getZ();
            segments.add(new Segment(x - direction.getStepX() * length, z - direction.getStepZ() * length, x, z, intensity));
        }

        BeamDisplay build(int wavelengthNm) {
            return segments.isEmpty() ? EMPTY : new BeamDisplay(wavelengthNm, segments);
        }
    }

    /** Include the whole path even when the source's section is outside the camera frustum. */
    AABB bounds(BlockPos source) {
        int minX = 0;
        int minZ = 0;
        int maxX = 0;
        int maxZ = 0;
        for (Segment segment : segments) {
            minX = Math.min(minX, Math.min(segment.x1, segment.x2));
            minZ = Math.min(minZ, Math.min(segment.z1, segment.z2));
            maxX = Math.max(maxX, Math.max(segment.x1, segment.x2));
            maxZ = Math.max(maxZ, Math.max(segment.z1, segment.z2));
        }
        return new AABB(minX, 0, minZ, maxX + 1, 1, maxZ + 1).move(source);
    }

    void write(CompoundTag tag) {
        if (segments.isEmpty()) {
            return;
        }
        tag.putInt(TAG_WAVELENGTH, wavelengthNm);
        // Every coordinate is within 32 blocks of the source, even on a folded route.
        byte[] data = new byte[segments.size() * BYTES_PER_SEGMENT];
        int i = 0;
        for (Segment segment : segments) {
            data[i++] = (byte) segment.x1;
            data[i++] = (byte) segment.z1;
            data[i++] = (byte) segment.x2;
            data[i++] = (byte) segment.z2;
            data[i++] = (byte) segment.power;
        }
        tag.putByteArray(TAG_SEGMENTS, data);
    }

    static BeamDisplay read(CompoundTag tag) {
        if (!tag.contains(TAG_SEGMENTS)) {
            return EMPTY;
        }
        byte[] data = tag.getByteArray(TAG_SEGMENTS);
        if (data.length % BYTES_PER_SEGMENT != 0 || data.length > Interferometer.MAX_CELLS * BYTES_PER_SEGMENT) {
            return EMPTY;
        }
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < data.length; i += BYTES_PER_SEGMENT) {
            segments.add(new Segment(data[i], data[i + 1], data[i + 2], data[i + 3], Byte.toUnsignedInt(data[i + 4])));
        }
        return new BeamDisplay(tag.getInt(TAG_WAVELENGTH), segments);
    }
}
