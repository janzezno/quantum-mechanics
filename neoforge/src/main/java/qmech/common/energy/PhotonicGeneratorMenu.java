package qmech.common.energy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

/** The two cell slots, top above bottom, and what the cells make of the sunlight and of a beam. */
public class PhotonicGeneratorMenu extends MachineMenu {

    public static final int CELL_SLOT_X = 34;
    public static final int TOP_CELL_SLOT_Y = 22;
    public static final int BOTTOM_CELL_SLOT_Y = 48;
    /** Twelve pixels lower than other machines', to make room for the beam line. */
    public static final int INVENTORY_Y = 96;

    public PhotonicGeneratorMenu(int containerId, Inventory playerInventory, PhotonicGeneratorBlockEntity generator) {
        super(QMMenuTypes.PHOTONIC_GENERATOR.get(), containerId, generator);
        addSlots(playerInventory);
    }

    public PhotonicGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.PHOTONIC_GENERATOR.get(), containerId, PhotonicGeneratorBlockEntity.SLOTS, PhotonicGeneratorBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, CELL_SLOT_X, TOP_CELL_SLOT_Y);
        addMachineSlot(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT, CELL_SLOT_X, BOTTOM_CELL_SLOT_Y);
        addPlayerInventory(playerInventory, 8, INVENTORY_Y);
    }

    public int status() {
        return value(PhotonicGeneratorBlockEntity.DATA_STATUS);
    }

    public double sunlight() {
        return fraction(PhotonicGeneratorBlockEntity.DATA_SUNLIGHT);
    }

    public double cellShare(int slot) {
        return fraction(slot == PhotonicGeneratorBlockEntity.TOP_CELL_SLOT ? PhotonicGeneratorBlockEntity.DATA_TOP_SHARE
                : PhotonicGeneratorBlockEntity.DATA_BOTTOM_SHARE);
    }

    public double efficiency() {
        return cellShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT) + cellShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT);
    }

    public double output() {
        return value(PhotonicGeneratorBlockEntity.DATA_OUTPUT) / 1000.0;
    }

    /**
     * Whether a cell sits in the bottom slot under a top cell that leaves it nothing: its gap isn't the narrower one.
     */
    public boolean bottomCellIsDark() {
        return slots.get(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT).hasItem() && slots.get(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT).hasItem()
                && value(PhotonicGeneratorBlockEntity.DATA_BOTTOM_SHARE) == 0;
    }

    public int beamWavelengthNm() {
        return value(PhotonicGeneratorBlockEntity.DATA_BEAM_WAVELENGTH);
    }

    public double beamLight() {
        return value(PhotonicGeneratorBlockEntity.DATA_BEAM_LIGHT) / 1000.0;
    }

    public double beamShare(int slot) {
        return fraction(slot == PhotonicGeneratorBlockEntity.TOP_CELL_SLOT ? PhotonicGeneratorBlockEntity.DATA_BEAM_TOP_SHARE
                : PhotonicGeneratorBlockEntity.DATA_BEAM_BOTTOM_SHARE);
    }

    public double beamEfficiency() {
        return beamShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT) + beamShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT);
    }

    private double fraction(int index) {
        return (double) value(index) / PhotonicGeneratorBlockEntity.FRACTION_SCALE;
    }
}
