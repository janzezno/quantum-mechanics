package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.ScannerDockMenu;

public class ScannerDockScreen extends MachineScreen<ScannerDockMenu> {

    private static final int LABEL_Y = 17;
    private static final int CELLS_Y = 46;
    private static final int SCANS_Y = 55;
    private static final int INSIDE_Y = 64;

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
        centered(graphics, QMLang.CELL_PREPARED.translate(), x + ScannerDockMenu.INPUT_X + 8, y + LABEL_Y);
        centered(graphics, QMLang.DOCK_SCANNER.translate(), x + ScannerDockMenu.SCANNER_X + 8, y + LABEL_Y);
        centered(graphics, QMLang.CELL_EMPTY.translate(), x + ScannerDockMenu.OUTPUT_X + 8, y + LABEL_Y);
        centered(graphics, QMLang.DOCK_INSIDE.translate(Units.temperature(menu.temperature()), Units.duration(menu.t2())), center, y + INSIDE_Y);
        if (!menu.hasScanner()) {
            centered(graphics, QMLang.DOCK_INSERT.translate(), center, y + CELLS_Y);
            return;
        }
        ProbeMagazine magazine = menu.magazine();
        int prepared = magazine.prepared().size();
        centered(graphics, QMLang.SCANNER_CELLS_SHORT.translate(prepared, magazine.spent()), center, y + CELLS_Y);
        centered(graphics, QMLang.DOCK_SCANS.translate(prepared / QuantumScannerItem.SHOTS, ProbeMagazine.CAPACITY / QuantumScannerItem.SHOTS),
                center, y + SCANS_Y);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(20, INSIDE_Y, imageWidth - 40, 8, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.DOCK_INSIDE_HINT.translate(), 200), mouseX, mouseY);
        }
    }

    private void centered(GuiGraphics graphics, Component text, int center, int y) {
        graphics.drawString(font, text, center - font.width(text) / 2, y, GuiPanels.TEXT, false);
    }
}
