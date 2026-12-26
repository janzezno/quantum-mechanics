package qmech.common.environment;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * Passes FE and Qubit Cells to the formed refrigerator that linked it. The controller links its ports at each formation
 * check and unlinks them when the structure breaks or the controller goes; the link is not saved. The handlers look the
 * link up on every call, so a neighbour's cached handler goes quiet as soon as the port is unlinked.
 */
public class CryostatPortBlockEntity extends BlockEntity {

    private final IEnergyStorage energy = new PortEnergy();
    private final IItemHandler items = new PortItems();
    @Nullable
    private BlockPos controller;

    public CryostatPortBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.CRYOSTAT_PORT.get(), pos, state);
    }

    /** The controller of the formed structure this port belongs to, or null when it belongs to none. */
    public void link(@Nullable BlockPos controller) {
        if (Objects.equals(this.controller, controller)) {
            return;
        }
        this.controller = controller;
        if (level != null && !level.isClientSide) {
            level.invalidateCapabilities(worldPosition);
            // Cables connect only to faces that offer FE; the update makes them look again.
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Nullable
    public BlockPos controller() {
        return controller;
    }

    @Nullable
    public IEnergyStorage energyCapability(@Nullable Direction side) {
        return controller == null ? null : energy;
    }

    @Nullable
    public IItemHandler itemCapability(@Nullable Direction side) {
        return controller == null ? null : items;
    }

    @Nullable
    private DilutionRefrigeratorBlockEntity refrigerator() {
        if (controller == null || level == null || !level.isLoaded(controller)) {
            return null;
        }
        return level.getBlockEntity(controller) instanceof DilutionRefrigeratorBlockEntity refrigerator ? refrigerator : null;
    }

    private final class PortEnergy implements IEnergyStorage {

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
            return refrigerator == null ? 0 : refrigerator.portEnergy().receiveEnergy(toReceive, simulate);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
            return refrigerator == null ? 0 : refrigerator.portEnergy().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
            return refrigerator == null ? 0 : refrigerator.portEnergy().getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return refrigerator() != null;
        }
    }

    private final class PortItems implements IItemHandler {

        @Nullable
        private IItemHandler target() {
            DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
            return refrigerator == null ? null : refrigerator.portItems();
        }

        @Override
        public int getSlots() {
            IItemHandler target = target();
            return target == null ? 0 : target.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            IItemHandler target = target();
            return target == null || slot >= target.getSlots() ? ItemStack.EMPTY : target.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler target = target();
            return target == null || slot >= target.getSlots() ? stack : target.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler target = target();
            return target == null || slot >= target.getSlots() ? ItemStack.EMPTY : target.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            IItemHandler target = target();
            return target == null || slot >= target.getSlots() ? 0 : target.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler target = target();
            return target != null && slot < target.getSlots() && target.isItemValid(slot, stack);
        }
    }
}
