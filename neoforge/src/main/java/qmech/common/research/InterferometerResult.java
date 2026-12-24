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
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;

/**
 * One output of a laser interferometer, as recorded for research at its Single-Photon Detector: the apparatus, the
 * photons the laser sent through it, and how many of them this port counted.
 *
 * @param wavelengthNm the laser's wavelength in nanometres
 * @param splitters    Beam Splitters in the apparatus
 * @param outputs      Single-Photon Detectors terminating it, this one included
 * @param emitted      photons the laser sent, each counted at exactly one detector or absorbed
 * @param hits         photons this detector counted
 * @param absorbed     photons no detector counted, because a component along their path absorbed them
 * @param distinguishability which-path distinguishability D = √(1 − V²) where the last two beams meet, from the
 *                           visibility V their polarizations allow; 1 when no two beams meet
 * @param eraser       whether every detector sees the beam through exactly one Polarizer after the last Beam Splitter,
 *                     all passing the same polarization, with no Wave Plate there: a measurement that erases which-path
 *                     marking alike at every port
 */
public record InterferometerResult(int wavelengthNm, int splitters, int outputs, long emitted, long hits, long absorbed, double distinguishability,
        boolean eraser) implements ExperimentResult {

    public static final MapCodec<InterferometerResult> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("wavelength_nm").forGetter(InterferometerResult::wavelengthNm),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("splitters").forGetter(InterferometerResult::splitters),
            ExtraCodecs.POSITIVE_INT.fieldOf("outputs").forGetter(InterferometerResult::outputs),
            Codec.LONG.fieldOf("emitted").forGetter(InterferometerResult::emitted),
            Codec.LONG.fieldOf("hits").forGetter(InterferometerResult::hits),
            Codec.LONG.fieldOf("absorbed").forGetter(InterferometerResult::absorbed),
            // Results recorded before polarization optics came from unmarked, eraser-free apparatus.
            Codec.doubleRange(0, 1).optionalFieldOf("distinguishability", 0.0).forGetter(InterferometerResult::distinguishability),
            Codec.BOOL.optionalFieldOf("eraser", false).forGetter(InterferometerResult::eraser)
    ).apply(instance, InterferometerResult::new));

    /** Without polarization optics: unmarked, no eraser. */
    public InterferometerResult(int wavelengthNm, int splitters, int outputs, long emitted, long hits, long absorbed) {
        this(wavelengthNm, splitters, outputs, emitted, hits, absorbed, 0, false);
    }

    /** Null while the detector belongs to no run. */
    @Nullable
    public static InterferometerResult of(SinglePhotonDetectorBlockEntity detector) {
        int outputs = detector.outputs();
        if (outputs == 0) {
            return null;
        }
        return new InterferometerResult(detector.wavelengthNm(), detector.splitters(), outputs, detector.emitted(), detector.hits(), detector.absorbed(),
                detector.distinguishability(), detector.eraser());
    }

    /** 0 to 1; NaN before the first photon. */
    public double share() {
        return emitted == 0 ? Double.NaN : (double) hits / emitted;
    }

    /**
     * The binomial standard error of {@link #share()}, {@code √(s(1 − s) / N)}. Infinite before the first photon.
     */
    public double standardError() {
        if (emitted == 0) {
            return Double.POSITIVE_INFINITY;
        }
        double share = share();
        return Math.sqrt(Math.max(0, share * (1 - share)) / emitted);
    }

    public long detected() {
        return emitted - absorbed;
    }

    /** 0 to 1, the fringe an eraser selects; NaN before the first detected photon. */
    public double detectedShare() {
        return detected() <= 0 ? Double.NaN : (double) hits / detected();
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.INTERFEROMETER;
    }

    @Override
    public void describe(List<Component> lines) {
        NumberFormat format = NumberFormat.getIntegerInstance();
        lines.add(setupText(wavelengthNm, splitters, outputs));
        lines.add(markingText(distinguishability, eraser));
        lines.add(QMLang.PORT_EMITTED.translate(format.format(emitted)));
        lines.add(QMLang.HITS.translate(format.format(hits)));
        lines.add(shareText(share()));
        if (absorbed > 0) {
            lines.add(QMLang.PORT_ABSORBED.translate(format.format(absorbed)));
            lines.add(detectedShareText(detectedShare()));
        }
    }

    /** For example "Which-path: 100% · eraser: on". */
    public static Component markingText(double distinguishability, boolean eraser) {
        return QMLang.PORT_MARKING.translate(Units.withPlaces(100 * distinguishability, 0), (eraser ? QMLang.CHECK_ON : QMLang.CHECK_OFF).translate());
    }

    /** For example "Share of detected photons: 0.00%", with "—" before the first detected photon. */
    public static Component detectedShareText(double share) {
        return QMLang.PORT_DETECTED_SHARE.translate(Double.isFinite(share) ? Units.withPlaces(100 * share, 2) : "—");
    }

    /** For example "650 nm · splitters: 2 · outputs: 2". */
    public static Component setupText(int wavelengthNm, int splitters, int outputs) {
        return QMLang.PORT_SETUP.translate(wavelengthNm, splitters, outputs);
    }

    /** For example "Share of photons: 49.87%", with "—" before the first photon. */
    public static Component shareText(double share) {
        return QMLang.PORT_SHARE.translate(Double.isFinite(share) ? Units.withPlaces(100 * share, 2) : "—");
    }
}
