package qmech.common.machine;

import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * The base of every machine menu. Subclasses add the machine's slots in slot order with {@link #addMachineSlot}, then
 * call {@link #addPlayerInventory}. The client-side menu holds a stand-in inventory with the same slot rules, so the
 * client predicts clicks the way the server decides them.
 */
public abstract class MachineMenu extends AbstractContainerMenu {

    public static final int PLAYER_SLOTS = 36;

    @Nullable
    private final MachineBlockEntity machine;
    private final MachineInventory inventory;
    private final ContainerData data;

    /** Server side. */
    protected MachineMenu(MenuType<?> type, int containerId, MachineBlockEntity machine) {
        this(type, containerId, machine, machine.inventory(), machine.menuData());
    }

    /** Client side. */
    protected MachineMenu(MenuType<?> type, int containerId, List<MachineInventory.SlotSpec> slots, int dataCount) {
        this(type, containerId, null, new MachineInventory(slots, slot -> {
        }), new SimpleContainerData(dataCount));
    }

    private MachineMenu(MenuType<?> type, int containerId, @Nullable MachineBlockEntity machine, MachineInventory inventory, ContainerData data) {
        super(type, containerId);
        this.machine = machine;
        this.inventory = inventory;
        this.data = data;
        addDataSlots(new WideContainerData(data));
    }

    protected void addMachineSlot(int slot, int x, int y) {
        addSlot(new SlotItemHandler(inventory, slot, x, y) {
            @Override
            public int getMaxStackSize(ItemStack stack) {
                return Math.min(inventory.getStackLimit(slot, stack), inventory.getSlotLimit(slot));
            }
        });
    }

    protected void addPlayerInventory(Inventory playerInventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, x + column * 18, y + 58));
        }
    }

    public int value(int index) {
        return data.get(index);
    }

    public int energy() {
        return value(MachineBlockEntity.DATA_ENERGY);
    }

    public int energyCapacity() {
        return value(MachineBlockEntity.DATA_CAPACITY);
    }

    public RedstoneControl redstoneControl() {
        return RedstoneControl.byId(value(MachineBlockEntity.DATA_REDSTONE));
    }

    public void setRedstoneControl(RedstoneControl mode) {
        if (machine != null) {
            machine.setRedstoneControl(mode);
        }
    }

    /** A detached copy: changing it changes nothing on the server, so send its {@link SideConfig#pack packed} value instead. */
    public SideConfig sideConfig() {
        return SideConfig.unpack(value(MachineBlockEntity.DATA_SIDE_CONFIG), value(MachineBlockEntity.DATA_SIDE_ABILITIES));
    }

    public void setSideConfig(int packed) {
        if (machine != null) {
            machine.sideConfig().apply(packed);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || Container.stillValidBlockEntity(machine, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int machineSlots = inventory.getSlots();
        if (index < machineSlots) {
            // The stack is copied into the player's inventory below, not extracted, so the machine hears of it now.
            inventory.prepareRemoval(index);
        }
        int inventoryEnd = machineSlots + PLAYER_SLOTS - 9;
        int hotbarEnd = machineSlots + PLAYER_SLOTS;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, hotbarEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveIntoMachine(stack)) {
            // Nothing in the machine takes it: move between the main inventory and the hotbar instead.
            boolean moved = index < inventoryEnd
                    ? moveItemStackTo(stack, inventoryEnd, hotbarEnd, false)
                    : moveItemStackTo(stack, machineSlots, inventoryEnd, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            // Shrunk in place: setting the same stack is what tells a machine slot's inventory.
            slot.set(stack);
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    /**
     * Goes through the inventory, not {@link #moveItemStackTo}: that merges into any slot holding the same item without
     * asking it, so it would fill outputs, and it changes counts in place, so the machine never hears of it.
     */
    private boolean moveIntoMachine(ItemStack stack) {
        int before = stack.getCount();
        insertIntoMachine(stack, false);
        insertIntoMachine(stack, true);
        return stack.getCount() < before;
    }

    private void insertIntoMachine(ItemStack stack, boolean emptySlots) {
        for (int slot = 0; slot < inventory.getSlots() && !stack.isEmpty(); slot++) {
            if (inventory.getStackInSlot(slot).isEmpty() == emptySlots) {
                // insertItem may keep the stack it is given, so it gets a copy.
                ItemStack rest = inventory.insertItem(slot, stack.copy(), false);
                stack.setCount(rest.getCount());
            }
        }
    }
}
