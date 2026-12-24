package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.ScannerDockMenu;

public class ScannerDockScreen extends MachineScreen<ScannerDockMenu> {

    public ScannerDockScreen(ScannerDockMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected boolean hasEnergyBar() {
        return false;
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        int center = x + imageWidth / 2;
        centered(graphics, QMLang.CELL_PREPARED.translate(), x + ScannerDockMenu.INPUT_X + 8, y + 19);
        centered(graphics, QMLang.DOCK_SCANNER.translate(), x + ScannerDockMenu.SCANNER_X + 8, y + 19);
        centered(graphics, QMLang.CELL_EMPTY.translate(), x + ScannerDockMenu.OUTPUT_X + 8, y + 19);
        if (!menu.hasScanner()) {
            centered(graphics, QMLang.DOCK_INSERT.translate(), center, y + 55);
            return;
        }
        ProbeMagazine magazine = menu.magazine();
        int prepared = magazine.prepared().size();
        centered(graphics, QMLang.SCANNER_CELLS_SHORT.translate(prepared, magazine.spent()), center, y + 50);
        centered(graphics, QMLang.DOCK_SCANS.translate(prepared / QuantumScannerItem.SHOTS, ProbeMagazine.CAPACITY / QuantumScannerItem.SHOTS),
                center, y + 61);
    }

    private void centered(GuiGraphics graphics, Component text, int center, int y) {
        graphics.drawString(font, text, center - font.width(text) / 2, y, GuiPanels.TEXT, false);
    }
}
