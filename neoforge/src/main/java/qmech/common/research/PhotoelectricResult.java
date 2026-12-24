package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.text.NumberFormat;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSetup;
import qmech.common.beamline.PhotoelectricCellBlockEntity;

/**
 * A run on a Photoelectric Cell, as recorded for research.
 *
 * @param intensity the Light Source's intensity, in percent
 * @param photons   photons that fell on the cathode
 * @param electrons electrons that reached the anode
 * @param voltage   the electrometer's reading, in volts
 */
public record PhotoelectricResult(LightFilter filter, int intensity, long photons, long electrons, double voltage) implements ExperimentResult {

    public static final MapCodec<PhotoelectricResult> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LightFilter.CODEC.fieldOf("filter").forGetter(PhotoelectricResult::filter),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("intensity").forGetter(PhotoelectricResult::intensity),
            Codec.LONG.fieldOf("photons").forGetter(PhotoelectricResult::photons),
            Codec.LONG.fieldOf("electrons").forGetter(PhotoelectricResult::electrons),
            Codec.DOUBLE.fieldOf("voltage").forGetter(PhotoelectricResult::voltage)
    ).apply(instance, PhotoelectricResult::new));

    /** Null before its first photon. */
    @Nullable
    public static PhotoelectricResult of(PhotoelectricCellBlockEntity cell) {
        LightSetup light = cell.setup();
        if (light == null) {
            return null;
        }
        return new PhotoelectricResult(light.filter(), light.intensity(), cell.photons(), cell.electrons(), cell.voltage());
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.PHOTOELECTRIC;
    }

    @Override
    public void describe(List<Component> lines) {
        NumberFormat format = NumberFormat.getIntegerInstance();
        lines.add(new LightSetup(filter, intensity).describe());
        lines.add(QMLang.CELL_PHOTONS.translate(format.format(photons)));
        lines.add(QMLang.CELL_ELECTRONS.translate(format.format(electrons)));
        lines.add(QMLang.ELECTROMETER.translate(Units.withPlaces(voltage, 3)));
    }
}
