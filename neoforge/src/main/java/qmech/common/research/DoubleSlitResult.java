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
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.physics.optics.SlitExperiment;
import qmech.physics.optics.VisibilityEstimate;

/**
 * A run on a Detection Screen, as recorded for research: the setup, and the fringe visibility fitted to its hits.
 *
 * @param energyEv          in eV
 * @param wavelength        {@code λ}, in metres
 * @param slitWidth         {@code a}, in metres
 * @param slitSeparation    {@code d}, in metres
 * @param distance          from the slits to the screen, in metres
 * @param distinguishability the which-path detectors' combined {@code D}; 0 without one
 * @param visibility        the fitted {@code V}, NaN without hits
 * @param standardError     infinite when the hits say nothing about the visibility
 * @param resolved          whether the screen's bins resolve the fringes
 */
public record DoubleSlitResult(BeamParticle particle, double energyEv, double wavelength, int slits, double slitWidth, double slitSeparation,
        double distance, double distinguishability, long hits, double visibility, double standardError, boolean resolved) implements ExperimentResult {

    /** A standard error above this says the hits don't pin the visibility down yet. */
    public static final double MAX_SHOWN_ERROR = 0.5;

    public static final MapCodec<DoubleSlitResult> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BeamParticle.CODEC.fieldOf("particle").forGetter(DoubleSlitResult::particle),
            Codec.DOUBLE.fieldOf("energy").forGetter(DoubleSlitResult::energyEv),
            Codec.DOUBLE.fieldOf("wavelength").forGetter(DoubleSlitResult::wavelength),
            Codec.INT.fieldOf("slits").forGetter(DoubleSlitResult::slits),
            Codec.DOUBLE.fieldOf("slit_width").forGetter(DoubleSlitResult::slitWidth),
            Codec.DOUBLE.fieldOf("slit_separation").forGetter(DoubleSlitResult::slitSeparation),
            Codec.DOUBLE.fieldOf("distance").forGetter(DoubleSlitResult::distance),
            Codec.DOUBLE.fieldOf("distinguishability").forGetter(DoubleSlitResult::distinguishability),
            Codec.LONG.fieldOf("hits").forGetter(DoubleSlitResult::hits),
            Codec.DOUBLE.fieldOf("visibility").forGetter(DoubleSlitResult::visibility),
            Codec.DOUBLE.fieldOf("standard_error").forGetter(DoubleSlitResult::standardError),
            Codec.BOOL.fieldOf("resolved").forGetter(DoubleSlitResult::resolved)
    ).apply(instance, DoubleSlitResult::new));

    /** Null before its first hit. */
    @Nullable
    public static DoubleSlitResult of(DetectionScreenBlockEntity screen) {
        BeamSetup setup = screen.setup();
        if (setup == null) {
            return null;
        }
        VisibilityEstimate estimate = screen.estimateVisibility();
        return of(setup, screen.hits(), estimate.visibility(), estimate.standardError());
    }

    public static DoubleSlitResult of(BeamSetup setup, long hits, double visibility, double standardError) {
        SlitExperiment experiment = setup.experiment();
        return new DoubleSlitResult(setup.particle(), setup.energyEv(), experiment.wavelength(), experiment.aperture().slitCount(),
                experiment.aperture().width(), experiment.aperture().separation(), experiment.screen().distance(), experiment.distinguishability(),
                hits, visibility, standardError, experiment.pattern().resolvesFringes());
    }

    @Override
    public ExperimentType type() {
        return ExperimentType.DOUBLE_SLIT;
    }

    @Override
    public void describe(List<Component> lines) {
        lines.add(particle == BeamParticle.PHOTON
                ? QMLang.RUN_PHOTONS.translate(Units.length(wavelength))
                : QMLang.RUN_ELECTRONS.translate(Units.energy(energyEv), Units.length(wavelength)));
        lines.add(slits == 2
                ? QMLang.RUN_SLITS_TWO.translate(Units.length(slitWidth), Units.length(slitSeparation))
                : QMLang.RUN_SLITS_ONE.translate(Units.length(slitWidth)));
        lines.add(QMLang.RUN_SCREEN.translate(Units.number(distance)));
        if (slits == 2) {
            lines.add(QMLang.RUN_WHICH_PATH.translate((int) Math.round(distinguishability * 100)));
        }
        lines.add(QMLang.HITS.translate(NumberFormat.getIntegerInstance().format(hits)));
        lines.add(visibilityText(visibility, standardError, resolved));
    }

    /** Or why there is none to show: no hits, fringes the screen can't resolve, or too few hits to pin it down. */
    public static Component visibilityText(double visibility, double standardError, boolean resolved) {
        if (!Double.isFinite(visibility)) {
            return QMLang.VISIBILITY_NONE.translate();
        }
        if (!resolved) {
            return QMLang.VISIBILITY_UNRESOLVED.translate();
        }
        if (!(standardError <= MAX_SHOWN_ERROR)) {
            return QMLang.VISIBILITY_MORE_HITS.translate();
        }
        return QMLang.VISIBILITY.translate(Units.withError(visibility, standardError));
    }
}
