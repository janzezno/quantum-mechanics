package qmech.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import qmech.common.qubit.QubitCellItem;

/**
 * Shift double-click on a Qubit Cell gathers every cell of its kind. Vanilla gathers only stacks whose components equal
 * the last shift-clicked one, and prepared cells never compare equal on a client ({@link QubitCellItem#sameKind}), so this
 * gathers by {@code sameKind} first and clears {@code lastQuickMoved}, leaving vanilla's pass nothing to move. The fields
 * come from the access transformer.
 */
final class CellGathering {

    private CellGathering() {
    }

    static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || event.getButton() != 0 || !screen.doubleclick || !Screen.hasShiftDown()) {
            return;
        }
        ItemStack moved = screen.lastQuickMoved;
        Slot clicked = screen.findSlot(event.getMouseX(), event.getMouseY());
        if (!(moved.getItem() instanceof QubitCellItem) || clicked == null || !screen.getMenu().canTakeItemForPickAll(ItemStack.EMPTY, clicked)) {
            return;
        }
        for (Slot slot : screen.getMenu().slots) {
            if (slot.mayPickup(Minecraft.getInstance().player) && slot.hasItem() && slot.isSameInventory(clicked)
                    && QubitCellItem.sameKind(moved, slot.getItem())) {
                screen.slotClicked(slot, slot.index, 0, ClickType.QUICK_MOVE);
            }
        }
        screen.lastQuickMoved = ItemStack.EMPTY;
    }
}
