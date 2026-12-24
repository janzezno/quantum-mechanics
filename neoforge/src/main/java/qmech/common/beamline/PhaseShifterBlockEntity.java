package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.registries.QMBlockEntityTypes;

/** The phase added by one plate, stored in degrees. */
public class PhaseShifterBlockEntity extends BlockEntity implements MenuProvider {

    public static final SettingScale PHASES = SettingScale.linear(0, 345, 15);
    private static final String TAG_PHASE = "phase";
    private int phase;

    public PhaseShifterBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.PHASE_SHIFTER.get(), pos, state);
    }

    public int phase() {
        return phase;
    }

    public void stepPhase(int steps) {
        int next = PHASES.step(phase, steps);
        if (next != phase) {
            phase = next;
            setChanged();
            notifyBeamlines();
        }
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
        tag.putInt(TAG_PHASE, phase);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phase = PHASES.snap(tag.getInt(TAG_PHASE));
        notifyBeamlines();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new PhaseShifterMenu(containerId, this);
    }

    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return PHASES.indexOf(phase);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 1;
            }
        };
    }
}
