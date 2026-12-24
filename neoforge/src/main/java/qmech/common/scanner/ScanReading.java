package qmech.common.scanner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import qmech.common.QMLang;
import qmech.common.registries.QMRegistries;
import qmech.physics.quantum.RamseySensing;

/**
 * A Quantum Scanner's last scan: what it was tuned to, its batch size, and how many shots of each group read up
 * ({@link RamseySensing#probe} deals the batch). The axis probes sense the world axes, so the reading carries the
 * direction of the field where it was taken, which the needle shows. A classical record, so clients see all of it.
 */
public record ScanReading(ResourceKey<ScannerTarget> target, int shots, int strengthPlus, int contrastPlus, int axisPlusX, int axisPlusY,
        int axisPlusZ) {

    /** A target this far above or below the horizon, in degrees, is "above you" or "below you". */
    public static final double STEEP = 30;

    public static final Codec<ScanReading> CODEC = RecordCodecBuilder.<ScanReading>create(instance -> instance.group(
            ResourceKey.codec(QMRegistries.SCANNER_TARGET).fieldOf("target").forGetter(ScanReading::target),
            Codec.intRange(RamseySensing.MIN_SHOTS, ProbeMagazine.CAPACITY).fieldOf("shots").forGetter(ScanReading::shots),
            Codec.intRange(0, ProbeMagazine.CAPACITY).fieldOf("strength_plus").forGetter(ScanReading::strengthPlus),
            Codec.intRange(0, ProbeMagazine.CAPACITY).fieldOf("contrast_plus").forGetter(ScanReading::contrastPlus),
            Codec.intRange(0, ProbeMagazine.CAPACITY).fieldOf("axis_plus_x").forGetter(ScanReading::axisPlusX),
            Codec.intRange(0, ProbeMagazine.CAPACITY).fieldOf("axis_plus_y").forGetter(ScanReading::axisPlusY),
            Codec.intRange(0, ProbeMagazine.CAPACITY).fieldOf("axis_plus_z").forGetter(ScanReading::axisPlusZ)
    ).apply(instance, ScanReading::new)).validate(reading -> fits(reading.shots, reading.strengthPlus, reading.contrastPlus, reading.axisPlusX,
            reading.axisPlusY, reading.axisPlusZ) ? DataResult.success(reading) : DataResult.error(() -> "More shots up than read: " + reading));

    private static final StreamCodec<ByteBuf, ResourceKey<ScannerTarget>> TARGET_STREAM_CODEC = ResourceLocation.STREAM_CODEC
            .map(id -> ResourceKey.create(QMRegistries.SCANNER_TARGET, id), ResourceKey::location);

    // Seven fields, one more than StreamCodec.composite takes. Java evaluates the decoder's arguments left to right.
    public static final StreamCodec<ByteBuf, ScanReading> STREAM_CODEC = StreamCodec.of((buffer, reading) -> {
        TARGET_STREAM_CODEC.encode(buffer, reading.target);
        for (int value : new int[] {reading.shots, reading.strengthPlus, reading.contrastPlus, reading.axisPlusX, reading.axisPlusY, reading.axisPlusZ}) {
            ByteBufCodecs.VAR_INT.encode(buffer, value);
        }
    }, buffer -> new ScanReading(TARGET_STREAM_CODEC.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer),
            ByteBufCodecs.VAR_INT.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer),
            ByteBufCodecs.VAR_INT.decode(buffer)));

    public ScanReading {
        // A packet or a hand-edited item can't make a reading the physics would refuse.
        if (!fits(shots, strengthPlus, contrastPlus, axisPlusX, axisPlusY, axisPlusZ)) {
            shots = Math.clamp(shots, RamseySensing.MIN_SHOTS, ProbeMagazine.CAPACITY);
            strengthPlus = Math.clamp(strengthPlus, 0, RamseySensing.groupShots(shots, RamseySensing.STRENGTH_GROUP));
            contrastPlus = Math.clamp(contrastPlus, 0, RamseySensing.groupShots(shots, RamseySensing.CONTRAST_GROUP));
            axisPlusX = Math.clamp(axisPlusX, 0, RamseySensing.groupShots(shots, 0));
            axisPlusY = Math.clamp(axisPlusY, 0, RamseySensing.groupShots(shots, 1));
            axisPlusZ = Math.clamp(axisPlusZ, 0, RamseySensing.groupShots(shots, 2));
        }
    }

    private static boolean fits(int shots, int strengthPlus, int contrastPlus, int axisPlusX, int axisPlusY, int axisPlusZ) {
        return shots >= RamseySensing.MIN_SHOTS && shots <= ProbeMagazine.CAPACITY
                && RamseySensing.Reading.fits(shots, strengthPlus, contrastPlus, axisPlusX, axisPlusY, axisPlusZ);
    }

    public RamseySensing.Reading reading() {
        return new RamseySensing.Reading(shots, strengthPlus, contrastPlus, axisPlusX, axisPlusY, axisPlusZ);
    }

    /**
     * The verdict against the reference vein of the target's strength, or of strength 1 if a datapack has removed it.
     */
    public RamseySensing.Verdict verdict(HolderLookup.Provider registries) {
        double strength = registries.lookup(QMRegistries.SCANNER_TARGET).flatMap(lookup -> lookup.get(target))
                .map(holder -> holder.value().strength()).orElse(1.0);
        return verdict(strength);
    }

    public RamseySensing.Verdict verdict(double strength) {
        return reading().verdict(QuantumScannerItem.referencePhase(strength));
    }

    /** Above the horizon in degrees, negative below: the probes' {@link RamseySensing.Reading#lean}, 45° straight above. */
    public double elevation() {
        return Math.toDegrees(reading().lean());
    }

    /**
     * The bearing towards the target in degrees, in Minecraft's yaw: 0 faces south (+z) and the angle grows turning
     * right, through west (90). A needle held facing {@code yaw} points {@code bearing − yaw} clockwise from ahead.
     */
    public double bearing() {
        RamseySensing.Reading reading = reading();
        return Math.toDegrees(Math.atan2(-reading.sine(0), reading.sine(2)));
    }

    /** In radians, at most π. */
    public double bearingError() {
        return reading().bearingError();
    }

    /** False when the horizontal probes read no signal, as for a target straight above or below. */
    public boolean hasBearing() {
        return reading().horizontal() > 0;
    }

    /**
     * Where the needle points for a holder facing {@code yaw} degrees, as a share of a turn clockwise from straight ahead.
     * With a bearing it holds still, turning only as its holder turns; without one it swings wide, {@code ticks} driving it.
     */
    public float needle(double yaw, long ticks) {
        double swing = hasBearing() ? 0 : Math.PI * (0.6 * Math.sin(ticks * 0.13) + 0.4 * Math.sin(ticks * 0.31 + 1.7));
        return Mth.positiveModulo((float) ((bearing() - yaw) / 360 + swing / (2 * Math.PI)), 1);
    }

    public Component describe(HolderLookup.Provider registries) {
        Component name = ScannerTargets.name(registries, target);
        int range = QuantumScannerItem.RANGE;
        return switch (verdict(registries)) {
            case DETECTED -> {
                double elevation = elevation();
                QMLang height = elevation >= STEEP ? QMLang.SCAN_ABOVE : elevation <= -STEEP ? QMLang.SCAN_BELOW : QMLang.SCAN_LEVEL;
                yield QMLang.SCAN_DETECTED.translate(name, range, height.translate()).withStyle(ChatFormatting.GREEN);
            }
            case NOTHING -> QMLang.SCAN_NOTHING.translate(name, range).withStyle(ChatFormatting.AQUA);
            case LOW_COHERENCE -> QMLang.SCAN_LOW_COHERENCE.translate(percent(reading().coherence())).withStyle(ChatFormatting.YELLOW);
            case TOO_FAINT -> QMLang.SCAN_TOO_FAINT.translate(name).withStyle(ChatFormatting.YELLOW);
            case PROBE_FAULT -> QMLang.SCAN_PROBE_FAULT.translate().withStyle(ChatFormatting.RED);
        };
    }

    public Component detail() {
        RamseySensing.Reading reading = reading();
        return QMLang.SCAN_DETAIL.translate(String.format(Locale.ROOT, "%.2f", reading.strength()), percent(reading.coherence()), shots,
                Math.round(Math.toDegrees(reading.bearingError())));
    }

    private static String percent(double share) {
        return Math.round(share * 10) * 10 + " %";
    }
}
