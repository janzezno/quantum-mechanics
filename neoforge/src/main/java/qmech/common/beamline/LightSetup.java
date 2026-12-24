package qmech.common.beamline;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import qmech.common.QMLang;

/**
 * Everything that defines a run on a Photoelectric Cell.
 *
 * @param intensity in percent, which is also the photons the Light Source sends per tick
 */
public record LightSetup(LightFilter filter, int intensity) {

    private static final String TAG_FILTER = "filter";
    private static final String TAG_INTENSITY = "intensity";

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_FILTER, filter.getSerializedName());
        tag.putInt(TAG_INTENSITY, intensity);
        return tag;
    }

    public static LightSetup load(CompoundTag tag) {
        return new LightSetup(LightFilter.bySerializedName(tag.getString(TAG_FILTER)), LightSourceBlockEntity.INTENSITIES.snap(tag.getInt(TAG_INTENSITY)));
    }

    public Component describe() {
        return QMLang.CELL_LIGHT.translate(filter.describe(), intensity);
    }
}
