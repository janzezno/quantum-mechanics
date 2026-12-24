package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.text.NumberFormat;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.MagnetSetting;
import qmech.common.beamline.SpinDetectorBlockEntity;
import qmech.common.beamline.SpinSetup;
import qmech.physics.quantum.SternGerlachSequence.Outcome;

/**
 * A run on a Spin Detector, as recorded for research.
 *
 * @param magnets in order from the oven; the last one's beams are the two spots
 * @param emitted atoms the oven sent, including those a filter stopped
 * @param unsplit atoms that arrived in one spot because no magnet split the beam
 */
public record SternGerlachResult(List<MagnetSetting> magnets, long emitted, long up, long down, long unsplit) implements ExperimentResult {

    public static final MapCodec<SternGerlachResult> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            MagnetSetting.CODEC.listOf().fieldOf("magnets").forGetter(SternGerlachResult::magnets),
            Codec.LONG.fieldOf("emitted").forGetter(SternGerlachResult::emitted),
            Codec.LONG.fieldOf("up").forGetter(SternGerlachResult::up),
            Codec.LONG.fieldOf("down").forGetter(SternGerlachResult::down),
            Codec.LONG.fieldOf("unsplit").forGetter(SternGerlachResult::unsplit)
    ).apply(instance, SternGerlachResult::new));

    public SternGerlachResult {
        magnets = List.copyOf(magnets);
    }

    /** Null before its first atom. */
    @Nullable
    public static SternGerlachResult of(SpinDetectorBlockEntity detector) {
        SpinSetup setup = detector.setup();
        if (setup == null) {
            return null;
        }
        return new SternGerlachResult(setup.magnets(), detector.emitted(), detector.count(Outcome.UP), detector.count(Outcome.DOWN),
                detector.count(Outcome.UNSPLIT));
    }

    public long split() {
        return up + down;
    }

    /** {@code P = (N↑ − N↓) / (N↑ + N↓)} along the last magnet's axis: the Bloch vector's component on it. NaN before any atom lands in either beam. */
    public double polarization() {
        return split() == 0 ? Double.NaN : (double) (up - down) / split();
    }

    /** {@code √((1 − P²) / N)}, at most {@code 1/√N}; infinite without atoms. */
    public double standardError() {
        if (split() == 0) {
            return Double.POSITIVE_INFINITY;
        }
        double p = polarization();
        return Math.sqrt(Math.max(0, 1 - p * p) / split());
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.STERN_GERLACH;
    }

    @Override
    public void describe(List<Component> lines) {
        NumberFormat format = NumberFormat.getIntegerInstance();
        lines.add(magnetsText(magnets));
        lines.add(QMLang.SPIN_ATOMS.translate(format.format(emitted)));
        if (magnets.isEmpty()) {
            lines.add(QMLang.SPIN_ARRIVED.translate(format.format(unsplit)));
            return;
        }
        lines.add(QMLang.SPIN_UP.translate(format.format(up)));
        lines.add(QMLang.SPIN_DOWN.translate(format.format(down)));
        lines.add(polarizationText(polarization(), standardError()));
    }

    /** For example "Magnets: 0°↑ 90°↑ 0°↕", or "Magnets: none". */
    public static Component magnetsText(List<MagnetSetting> magnets) {
        return magnets.isEmpty() ? QMLang.SPIN_NO_MAGNETS.translate() : QMLang.SPIN_MAGNETS.translate(MagnetSetting.symbols(magnets));
    }

    /** For example "Polarization: 0.02 ± 0.04", or "Polarization: —" before any atom lands in either beam. */
    public static Component polarizationText(double polarization, double standardError) {
        return Double.isFinite(polarization) ? QMLang.POLARIZATION.translate(Units.withError(polarization, standardError)) : QMLang.POLARIZATION_NONE.translate();
    }
}
