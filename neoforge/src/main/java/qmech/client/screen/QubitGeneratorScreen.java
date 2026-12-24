package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitGeneratorMenu;

public class QubitGeneratorScreen extends MachineScreen<QubitGeneratorMenu> {

    public QubitGeneratorScreen(QubitGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        Component label = QMLang.CELL_PREPARE.translate();
        guiGraphics.drawString(font, label, x + 96 - font.width(label) / 2, y + 19, GuiPanels.TEXT, false);
        guiGraphics.blit(FURNACE_TEXTURE, x + 84, y + 34, 79, 34, 24, 17);
        Component cost = QMLang.CELL_COST.translate(QubitGeneratorBlockEntity.ENERGY_PER_CELL);
        guiGraphics.drawString(font, cost, x + 96 - font.width(cost) / 2, y + 57, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(52, 34, 16, 16, mouseX, mouseY) && !menu.getSlot(QubitGeneratorBlockEntity.INPUT).hasItem()) {
            guiGraphics.renderTooltip(font, QMLang.CELL_INPUT.translate(), mouseX, mouseY);
        } else if (isHovering(64, 18, 64, 10, mouseX, mouseY) || isHovering(84, 34, 24, 17, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, QMLang.CELL_RESET.translate(), mouseX, mouseY);
        }
    }
}
