package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A passive plate with an optical axis across the beam: a Polarizer's transmission axis or a Wave Plate's fast axis.
 * The angle is read looking at the block's front, clockwise from up, so a beam through the back sees it mirrored
 * ({@link Interferometer#frameAngle}).
 */
public abstract class OpticalPlateBlockEntity extends BlockEntity implements MenuProvider {

    /** Axis angles in degrees. An axis repeats after half a turn. */
    public static final SettingScale AXES = SettingScale.linear(0, 165, 15);
    private static final String TAG_AXIS = "axis";
    private int axis;

    protected OpticalPlateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int axis() {
        return axis;
    }

    public void stepAxis(int steps) {
        int next = AXES.step(axis, steps);
        if (next != axis) {
            axis = next;
            settingsChanged();
        }
    }

    protected void settingsChanged() {
        setChanged();
        notifyBeamlines();
    }

    private void notifyBeamlines() {
        if (level != null && !level.isClientSide) {
            Beamline.componentsChanged();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        notifyBeamlines();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        notifyBeamlines();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_AXIS, axis);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        axis = AXES.snap(tag.getInt(TAG_AXIS));
        notifyBeamlines();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }
}
