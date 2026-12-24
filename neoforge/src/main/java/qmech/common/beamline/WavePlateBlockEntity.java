package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * A birefringent plate: light polarized along the slow axis falls behind light along the fast axis by a quarter wave
 * (circular from linear at 45°) or a half wave (linear mirrored in the fast axis). It absorbs nothing.
 */
public class WavePlateBlockEntity extends OpticalPlateBlockEntity {

    public static final int DATA_AXIS = 0;
    public static final int DATA_HALF_WAVE = 1;
    private static final String TAG_HALF_WAVE = "halfWave";
    private boolean halfWave;

    public WavePlateBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.WAVE_PLATE.get(), pos, state);
    }

    /** True for a half-wave plate (retardance π), false for a quarter-wave plate (π/2), the placed default. */
    public boolean halfWave() {
        return halfWave;
    }

    public void toggleRetardance() {
        halfWave = !halfWave;
        settingsChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean(TAG_HALF_WAVE, halfWave);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        halfWave = tag.getBoolean(TAG_HALF_WAVE);
        // The superclass notifies the beamlines, so read our own setting first.
        super.loadAdditional(tag, registries);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new WavePlateMenu(containerId, this);
    }

    public ContainerData menuData() {
        return new SimpleContainerData(2) {
            @Override
            public int get(int index) {
                return index == DATA_AXIS ? AXES.indexOf(axis()) : halfWave ? 1 : 0;
            }
        };
    }
}
