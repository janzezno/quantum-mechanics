package qmech.common.energy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMDataMaps;

/**
 * An item's entry in the {@code qmech:solar_cells} data map: it goes into a Photonic Generator's cell slots, and its
 * semiconductor has this band gap. Packs may add any item.
 *
 * @param bandGapEv the band gap, in eV: photons below it pass through the cell, photons above it give exactly this much
 */
public record SolarCell(double bandGapEv) {

    public static final Codec<SolarCell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.doubleRange(0.1, 10).fieldOf("band_gap").forGetter(SolarCell::bandGapEv)
    ).apply(instance, SolarCell::new));

    /**
     * The cell an item is, or null when it isn't one. Works on both sides: the data map is synced to clients.
     */
    @Nullable
    public static SolarCell of(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getItemHolder().getData(QMDataMaps.SOLAR_CELLS);
    }
}
