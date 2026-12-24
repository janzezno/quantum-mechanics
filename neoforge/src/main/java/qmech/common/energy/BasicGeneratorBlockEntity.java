package qmech.common.energy;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * Burns furnace fuel for as long as a furnace would, at {@value #GENERATION} FE per tick. When the buffer has no room for a
 * tick's output, the burn pauses and no fuel is lost.
 */
public class BasicGeneratorBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 40_000;
    public static final int GENERATION = 40;
    public static final int MAX_OUTPUT = 80;

    public static final int FUEL_SLOT = 0;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(MachineInventory.SlotSpec.input(BasicGeneratorBlockEntity::isFuel));

    public static final int DATA_BURN_TIME = BASE_DATA_COUNT;
    public static final int DATA_BURN_DURATION = BASE_DATA_COUNT + 1;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 2;

    private static final String TAG_BURN_TIME = "burn_time";
    private static final String TAG_BURN_DURATION = "burn_duration";

    private int burnTime;
    private int burnDuration;
    private final EnergyOutput output = new EnergyOutput(this);

    public BasicGeneratorBlockEntity(BlockPos pos, BlockState state) {
        // Neighbours may pull up to MAX_OUTPUT per call but can't push energy in.
        super(QMBlockEntityTypes.BASIC_GENERATOR.get(), pos, state, CAPACITY, 0, MAX_OUTPUT, SLOTS);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        boolean generated = false;
        if (mayWork && energy().room() >= GENERATION) {
            if (burnTime <= 0) {
                igniteNextFuel();
            }
            if (burnTime > 0) {
                energy().generate(GENERATION);
                burnTime--;
                generated = true;
            }
        }
        output.push(level, pos, MAX_OUTPUT);
        return generated;
    }

    private void igniteNextFuel() {
        ItemStack fuel = inventory().getStackInSlot(FUEL_SLOT);
        int fuelTicks = fuel.getBurnTime(RecipeType.SMELTING);
        if (fuelTicks <= 0) {
            return;
        }
        ItemStack remainder = fuel.getCraftingRemainingItem();
        inventory().extractItem(FUEL_SLOT, 1, false);
        if (inventory().getStackInSlot(FUEL_SLOT).isEmpty() && !remainder.isEmpty()) {
            inventory().setStackInSlot(FUEL_SLOT, remainder);
        }
        burnTime = fuelTicks;
        burnDuration = fuelTicks;
        setChanged();
    }

    public int burnTime() {
        return burnTime;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_BURN_TIME -> burnTime;
            case DATA_BURN_DURATION -> burnDuration;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BasicGeneratorMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_BURN_TIME, burnTime);
        tag.putInt(TAG_BURN_DURATION, burnDuration);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_BURN_TIME)) {
            burnTime = tag.getInt(TAG_BURN_TIME);
            burnDuration = tag.getInt(TAG_BURN_DURATION);
        }
    }
}
