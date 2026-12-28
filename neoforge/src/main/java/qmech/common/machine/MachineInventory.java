package qmech.common.machine;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import qmech.common.qubit.QubitCellItem;

/**
 * A machine's item slots. This handler is the machine's own view, used by its menu; {@link #automation()} is what pipes
 * and hoppers get. Automation may take an item from an input only when the slot would reject it, such as the empty
 * bucket a burnt lava bucket leaves.
 * <p>
 * The before-removal callback runs while an item is still in its slot, so a machine can bring it up to date (the Qubit
 * Storage settles a cell's decoherence). It covers {@link #extractItem}, {@link #setStackInSlot} replacing a stack, and
 * {@link #prepareRemoval} for code that copies a stack out instead.
 */
public class MachineInventory extends ItemStackHandler {

    private final List<SlotSpec> slots;
    private final IntConsumer onChanged;
    private final IntConsumer beforeRemoval;
    private final BiPredicate<Integer, ItemStack> automationFilter;
    private final IItemHandler automation = new Automation(true, true, 0);
    private final IItemHandler insertOnly = new Automation(true, false, 0);
    private final IItemHandler extractOnly = new Automation(false, true, 0);
    private final IItemHandler firstOutput = new Automation(false, true, 1);
    private final IItemHandler secondOutput = new Automation(false, true, 2);

    public MachineInventory(List<SlotSpec> slots, IntConsumer onChanged) {
        this(slots, onChanged, slot -> {
        }, (slot, stack) -> true);
    }

    /** {@code automationFilter} is also asked on simulated insertions. */
    public MachineInventory(List<SlotSpec> slots, IntConsumer onChanged, IntConsumer beforeRemoval,
            BiPredicate<Integer, ItemStack> automationFilter) {
        super(slots.size());
        this.slots = List.copyOf(slots);
        this.onChanged = onChanged;
        this.beforeRemoval = beforeRemoval;
        this.automationFilter = automationFilter;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        SlotSpec spec = slots.get(slot);
        return spec.role() != SlotRole.OUTPUT && spec.filter().test(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return slots.get(slot).limit();
    }

    /** A machine reads one qubit at a time, so a stack of a new pair's two cells comes in one cell per slot. */
    @Override
    public int getStackLimit(int slot, ItemStack stack) {
        return QubitCellItem.isPrepared(stack) ? 1 : super.getStackLimit(slot, stack);
    }

    /**
     * Tells the machine that the item in {@code slot} is about to be copied out, for code that takes items without
     * {@link #extractItem}.
     */
    public void prepareRemoval(int slot) {
        if (!getStackInSlot(slot).isEmpty()) {
            beforeRemoval.accept(slot);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount > 0) {
            prepareRemoval(slot);
        }
        return super.extractItem(slot, amount, simulate);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        if (stacks.get(slot) != stack) {
            prepareRemoval(slot);
        }
        super.setStackInSlot(slot, stack);
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.accept(slot);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        int size = slots.size();
        super.deserializeNBT(provider, nbt);
        if (stacks.size() != size) {
            NonNullList<ItemStack> loaded = stacks;
            stacks = NonNullList.withSize(size, ItemStack.EMPTY);
            for (int slot = 0; slot < Math.min(size, loaded.size()); slot++) {
                stacks.set(slot, loaded.get(slot));
            }
        }
    }

    public ItemStack insertOutput(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = getStackInSlot(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) {
            return stack;
        }
        int room = limit - existing.getCount();
        if (room <= 0) {
            return stack;
        }
        int moved = Math.min(room, stack.getCount());
        if (!simulate) {
            setStackInSlot(slot, stack.copyWithCount(existing.getCount() + moved));
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    public SlotRole role(int slot) {
        return slots.get(slot).role();
    }

    /** 1 for the main output, 2 for a second one such as a byproduct, 0 for a slot that isn't an output. */
    public int outputNumber(int slot) {
        return slots.get(slot).outputNumber();
    }

    public static boolean hasSecondOutput(List<SlotSpec> slots) {
        return slots.stream().anyMatch(spec -> spec.outputNumber() == 2);
    }

    public IItemHandler automation() {
        return automation;
    }

    /** Null for {@link SideMode#NONE}. */
    @Nullable
    public IItemHandler automation(SideMode mode) {
        return switch (mode) {
            case NONE -> null;
            case INPUT -> insertOnly;
            case OUTPUT -> extractOnly;
            case OUTPUT_1 -> firstOutput;
            case OUTPUT_2 -> secondOutput;
            case BOTH -> automation;
        };
    }

    public boolean extractable(int slot) {
        SlotSpec spec = slots.get(slot);
        return switch (spec.role()) {
            case PLAYER_ONLY -> false;
            case INPUT -> !spec.filter().test(getStackInSlot(slot));
            case OUTPUT, STORAGE -> true;
        };
    }

    public enum SlotRole {
        INPUT,
        OUTPUT,
        STORAGE,
        PLAYER_ONLY
    }

    public record SlotSpec(SlotRole role, Predicate<ItemStack> filter, int limit, int outputNumber) {

        public static SlotSpec input(Predicate<ItemStack> filter) {
            return new SlotSpec(SlotRole.INPUT, filter, Item.ABSOLUTE_MAX_STACK_SIZE, 0);
        }

        public static SlotSpec input() {
            return input(stack -> true);
        }

        public static SlotSpec output() {
            return new SlotSpec(SlotRole.OUTPUT, stack -> false, Item.ABSOLUTE_MAX_STACK_SIZE, 1);
        }

        /** A second output, such as a byproduct, which faces set to {@link SideMode#OUTPUT_2} serve alone. */
        public static SlotSpec secondOutput() {
            return new SlotSpec(SlotRole.OUTPUT, stack -> false, Item.ABSOLUTE_MAX_STACK_SIZE, 2);
        }

        public static SlotSpec storage(Predicate<ItemStack> filter) {
            return new SlotSpec(SlotRole.STORAGE, filter, 1, 0);
        }

        public static SlotSpec playerOnly(Predicate<ItemStack> filter) {
            return new SlotSpec(SlotRole.PLAYER_ONLY, filter, 1, 0);
        }
    }

    private final class Automation implements IItemHandler {

        private final boolean insert;
        private final boolean extract;
        private final int output;

        Automation(boolean insert, boolean extract, int output) {
            this.insert = insert;
            this.extract = extract;
            this.output = output;
        }

        @Override
        public int getSlots() {
            return MachineInventory.this.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return MachineInventory.this.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // IItemHandler.isItemValid must ignore the current contents and state of the machine.
            if (!canInsert(slot) || !automationFilter.test(slot, stack)) {
                return stack;
            }
            return MachineInventory.this.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!extract || !extractable(slot) || (output != 0 && outputNumber(slot) != output)) {
                return ItemStack.EMPTY;
            }
            return MachineInventory.this.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MachineInventory.this.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canInsert(slot) && MachineInventory.this.isItemValid(slot, stack);
        }

        private boolean canInsert(int slot) {
            return insert && role(slot) != SlotRole.PLAYER_ONLY && role(slot) != SlotRole.OUTPUT;
        }
    }
}
