package qmech.common.environment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A block's entry in the {@code qmech:em_noise_sources} data map: the electromagnetic noise it makes one block away, in
 * units where a running machine of this mod makes {@code 1}. The noise falls off as {@code 1/d²} and stops beyond
 * {@link Environments#SOURCE_RANGE}. A block with a {@code lit}, {@code active} or {@code powered} property counts only
 * while that property is true. An entry replaces the guess for blocks that offer FE
 * ({@link Environments#ENERGY_HOLDER_NOISE}), so {@code 0} silences a block that holds FE but runs nothing, like a cable.
 *
 * @param noise the noise power one block away
 */
public record NoiseSource(double noise) {

    public static final Codec<NoiseSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.doubleRange(0, 1_000_000).fieldOf("noise").forGetter(NoiseSource::noise)
    ).apply(instance, NoiseSource::new));
}
