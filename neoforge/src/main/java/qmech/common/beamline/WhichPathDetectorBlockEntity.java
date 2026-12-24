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

/**
 * The strength of a Which-Path Detector: the distinguishability {@code D} of the marker it leaves on each particle,
 * from 0 (learns nothing) to 100 % (tells the slits apart perfectly). Behind it the fringes keep visibility
 * {@code V = √(1 − D²)}.
 */
public class WhichPathDetectorBlockEntity extends BlockEntity implements MenuProvider {

    /** Strengths in percent. */
    public static final SettingScale STRENGTHS = SettingScale.linear(0, 100, 5);
    public static final int DEFAULT_STRENGTH = 100;

    public static final int DATA_STRENGTH = 0;
    public static final int DATA_COUNT = 1;

    private static final String TAG_STRENGTH = "strength";

    private int strength = DEFAULT_STRENGTH;
    private final ContainerData menuData = new MenuData();

    public WhichPathDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.WHICH_PATH_DETECTOR.get(), pos, state);
    }

    public int strength() {
        return strength;
    }

    /** {@code D}, between 0 and 1. */
    public double distinguishability() {
        return strength / 100.0;
    }

    public void stepStrength(int steps) {
        int next = STRENGTHS.step(strength, steps);
        if (next != strength) {
            strength = next;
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

    public ContainerData menuData() {
        return menuData;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WhichPathDetectorMenu(containerId, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_STRENGTH, strength);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_STRENGTH)) {
            strength = STRENGTHS.value(STRENGTHS.indexOf(Math.clamp(tag.getInt(TAG_STRENGTH), 0, 100)));
        }
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            return index == DATA_STRENGTH ? STRENGTHS.indexOf(strength) : 0;
        }

        @Override
        public void set(int index, int value) {
            // Server side: read from the detector, never written by the menu.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
