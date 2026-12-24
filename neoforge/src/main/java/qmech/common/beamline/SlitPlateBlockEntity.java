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
import qmech.physics.optics.SlitAperture;

/**
 * The slits of a Slit Plate: one or two, their width {@code a} and, for two, their separation {@code d}, which stays
 * larger than {@code a}. One plate covers light (micrometres) and electrons (nanometres).
 */
public class SlitPlateBlockEntity extends BlockEntity implements MenuProvider {

    /** Slit widths in nanometres: 10 nm to 100 µm. */
    public static final SettingScale WIDTHS = SettingScale.decades(10, 100_000);
    /** Slit separations in nanometres: 20 nm to 1 mm. */
    public static final SettingScale SEPARATIONS = SettingScale.decades(20, 1_000_000);
    public static final int DEFAULT_WIDTH_NM = 20_000;
    public static final int DEFAULT_SEPARATION_NM = 70_000;

    public static final int DATA_SLITS = 0;
    public static final int DATA_WIDTH = 1;
    public static final int DATA_SEPARATION = 2;
    public static final int DATA_COUNT = 3;

    private static final String TAG_SLITS = "slits";
    private static final String TAG_WIDTH = "width_nm";
    private static final String TAG_SEPARATION = "separation_nm";

    private int slitCount = 2;
    private int widthNm = DEFAULT_WIDTH_NM;
    private int separationNm = DEFAULT_SEPARATION_NM;
    private final ContainerData menuData = new MenuData();

    public SlitPlateBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.SLIT_PLATE.get(), pos, state);
    }

    public SlitAperture aperture() {
        return slitCount == 1 ? SlitAperture.single(metres(widthNm)) : SlitAperture.doubleSlit(metres(widthNm), metres(separationNm));
    }

    /** 1e9 is exact in a double, so dividing rounds correctly: 70,000 nm gives exactly {@code 70e-6}; multiplying by {@code 1e-9} doesn't. */
    private static double metres(int nanometres) {
        return nanometres / 1e9;
    }

    public int slitCount() {
        return slitCount;
    }

    public int widthNm() {
        return widthNm;
    }

    public int separationNm() {
        return separationNm;
    }

    public void toggleSlitCount() {
        slitCount = slitCount == 1 ? 2 : 1;
        keepSlitsApart();
        changed();
    }

    public void stepWidth(int steps) {
        int width = WIDTHS.step(widthNm, steps);
        if (width != widthNm && (slitCount == 1 || width < separationNm)) {
            widthNm = width;
            changed();
        }
    }

    public void stepSeparation(int steps) {
        int separation = SEPARATIONS.step(separationNm, steps);
        if (separation != separationNm && separation > widthNm) {
            separationNm = separation;
            changed();
        }
    }

    private void keepSlitsApart() {
        while (separationNm <= widthNm && separationNm < SEPARATIONS.max()) {
            separationNm = SEPARATIONS.step(separationNm, 1);
        }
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
        return new SlitPlateMenu(containerId, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_SLITS, slitCount);
        tag.putInt(TAG_WIDTH, widthNm);
        tag.putInt(TAG_SEPARATION, separationNm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_SLITS)) {
            slitCount = tag.getInt(TAG_SLITS) == 1 ? 1 : 2;
            widthNm = WIDTHS.snap(tag.getInt(TAG_WIDTH));
            separationNm = SEPARATIONS.snap(tag.getInt(TAG_SEPARATION));
            keepSlitsApart();
        }
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_SLITS -> slitCount;
                case DATA_WIDTH -> WIDTHS.indexOf(widthNm);
                case DATA_SEPARATION -> SEPARATIONS.indexOf(separationNm);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Server side: read from the plate, never written by the menu.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
