package qmech.common.environment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A block's entry in the {@code qmech:heat_sources} data map: how much it warms the surroundings one block away, or
 * cools them when negative. The change falls off as {@code 1/d²} and stops beyond {@link Environments#SOURCE_RANGE}.
 * A block with a {@code lit}, {@code active} or {@code powered} property counts only while that property is true.
 *
 * @param temperatureChange the temperature change one block away, in K
 */
public record HeatSource(double temperatureChange) {

    public static final Codec<HeatSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.doubleRange(-1_000, 1_000).fieldOf("temperature_change").forGetter(HeatSource::temperatureChange)
    ).apply(instance, HeatSource::new));
}
