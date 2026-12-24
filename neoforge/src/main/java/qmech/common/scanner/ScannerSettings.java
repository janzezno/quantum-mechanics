package qmech.common.scanner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import qmech.common.registries.QMRegistries;

/**
 * What a Quantum Scanner is tuned to. Every scan spends the same batch ({@link QuantumScannerItem#SHOTS}) and reads the
 * same range, so the target is the only setting.
 *
 * @param target the chosen target, or empty for the first one the registry lists ({@link ScannerTargets#resolve})
 */
public record ScannerSettings(Optional<ResourceKey<ScannerTarget>> target) {

    public static final ScannerSettings DEFAULT = new ScannerSettings(Optional.empty());

    private static final Codec<ResourceKey<ScannerTarget>> TARGET_CODEC = ResourceKey.codec(QMRegistries.SCANNER_TARGET);
    private static final StreamCodec<ByteBuf, ResourceKey<ScannerTarget>> TARGET_STREAM_CODEC = ResourceLocation.STREAM_CODEC
            .map(id -> ResourceKey.create(QMRegistries.SCANNER_TARGET, id), ResourceKey::location);

    // An older save's "shots" field is ignored.
    public static final Codec<ScannerSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TARGET_CODEC.optionalFieldOf("target").forGetter(ScannerSettings::target)
    ).apply(instance, ScannerSettings::new));

    public static final StreamCodec<ByteBuf, ScannerSettings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(TARGET_STREAM_CODEC), ScannerSettings::target,
            ScannerSettings::new);

    public ScannerSettings withTarget(ResourceKey<ScannerTarget> target) {
        return new ScannerSettings(Optional.of(target));
    }
}
