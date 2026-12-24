package qmech.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.beamline.AtomOvenBlockEntity;
import qmech.common.beamline.AtomOvenMenu;
import qmech.common.beamline.BeamStatus;

public class AtomOvenScreen extends MachineScreen<AtomOvenMenu> {

    private static final int CONTENT_X = 30;
    private static final int CONTENT_WIDTH = 140;
    private static final int ATOMS_Y = 24;
    private static final int STATUS_Y = 50;
    private static final int LINES = 2;

    public AtomOvenScreen(AtomOvenMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 80;
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        drawLines(guiGraphics, QMLang.OVEN_ATOMS.translate(AtomOvenBlockEntity.ATOMS_PER_TICK), x + CONTENT_X, y + ATOMS_Y, GuiPanels.TEXT_MUTED);
        BeamStatus status = menu.status();
        int color = switch (status) {
            case ATOMS_DETECTED -> GuiPanels.TEXT_SUCCESS;
            case OFF -> GuiPanels.TEXT;
            default -> GuiPanels.TEXT_PROBLEM;
        };
        drawLines(guiGraphics, status.describe(menu.distance()), x + CONTENT_X, y + STATUS_Y, color);
    }

    private void drawLines(GuiGraphics guiGraphics, Component text, int x, int y, int color) {
        List<FormattedCharSequence> lines = font.split(text, CONTENT_WIDTH);
        for (int i = 0; i < Math.min(LINES, lines.size()); i++) {
            guiGraphics.drawString(font, lines.get(i), x, y + i * (font.lineHeight + 1), color, false);
        }
    }
}
