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
 * The angle counts as the atoms see it, from the oven, whichever way the block faces: the block shows no angle, so a
 * magnet turned end to end must not quietly measure along a mirrored axis.
 */
public class SternGerlachMagnetBlockEntity extends BlockEntity implements MenuProvider {

    /** Field angles in degrees from vertical: 0° (z) to 165° in steps of 15°. */
    public static final SettingScale ANGLES = SettingScale.linear(0, 165, 15);
    /** A new magnet splits the beam, so the first one a player places shows the two spots. */
    public static final MagnetPort DEFAULT_PORT = MagnetPort.BOTH;

    public static final int DATA_ANGLE = 0;
    public static final int DATA_PORT = 1;
    public static final int DATA_COUNT = 2;

    private static final String TAG_ANGLE = "angle";
    private static final String TAG_PORT = "port";

    private int angle;
    private MagnetPort port = DEFAULT_PORT;
    private final ContainerData menuData = new MenuData();

    public SternGerlachMagnetBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.STERN_GERLACH_MAGNET.get(), pos, state);
    }

    public MagnetSetting setting() {
        return new MagnetSetting(angle, port);
    }

    public int angle() {
        return angle;
    }

    public MagnetPort port() {
        return port;
    }

    public void setAngle(int value) {
        int snapped = ANGLES.snap(value);
        if (snapped != angle) {
            angle = snapped;
            changed();
        }
    }

    public void stepAngle(int steps) {
        setAngle(ANGLES.step(angle, steps));
    }

    public void setPort(MagnetPort value) {
        if (value != port) {
            port = value;
            changed();
        }
    }

    public void cyclePort() {
        setPort(port.next());
    }

    private void changed() {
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

    public ContainerData menuData() {
        return menuData;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SternGerlachMagnetMenu(containerId, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_ANGLE, angle);
        tag.putString(TAG_PORT, port.getSerializedName());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_ANGLE)) {
            angle = ANGLES.snap(tag.getInt(TAG_ANGLE));
        }
        if (tag.contains(TAG_PORT)) {
            port = MagnetPort.bySerializedName(tag.getString(TAG_PORT), DEFAULT_PORT);
        }
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ANGLE -> ANGLES.indexOf(angle);
                case DATA_PORT -> port.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Server side: read from the magnet, never written by the menu.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
