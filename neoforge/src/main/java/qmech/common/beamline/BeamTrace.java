package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.physics.optics.SlitAperture;

/**
 * Where a beam went the last time it was traced, and the cells it crossed, so the source can tell cheaply whether the
 * layout is still the same.
 *
 * @param distance           for {@link BeamStatus#OK} the slit-to-screen distance in blocks, for {@link BeamStatus#LIT},
 *                           {@link BeamStatus#ATOMS_DETECTED} and {@link BeamStatus#POWERING} the distance from the
 *                           source, for {@link BeamStatus#PHOTONS} the longest route, otherwise how far ahead the beam
 *                           stopped
 * @param target             where the beam ends: the Detection Screen for OK, the Photoelectric Cell for LIT, the Spin
 *                           Detector for ATOMS_DETECTED, the Photonic Generator for POWERING; otherwise null
 * @param aperture           the Slit Plate's slits, or null unless the status is OK
 * @param distinguishability the which-path detectors between the slits and the screen, combined
 * @param epoch              {@link Beamline#componentEpoch()} when traced
 * @param cells              the cells the beam crossed, in traversal order across all branches
 * @param states             the state of each cell when traced; null for a cell that wasn't loaded
 */
public record BeamTrace(BeamStatus status, Direction direction, int distance, @Nullable BlockPos target, @Nullable SlitAperture aperture,
        double distinguishability, int epoch, BlockPos[] cells, @Nullable BlockState[] states) {

    /** Whether no component changed since and every crossed cell holds the same state: identity comparisons, no allocation. */
    public boolean isCurrent(Level level, Direction facing) {
        if (facing != direction || epoch != Beamline.componentEpoch()) {
            return false;
        }
        for (int i = 0; i < cells.length; i++) {
            BlockPos cell = cells[i];
            BlockState state = states[i];
            boolean loaded = level.isLoaded(cell);
            if (state == null ? loaded : !loaded || level.getBlockState(cell) != state) {
                return false;
            }
        }
        return true;
    }
}
