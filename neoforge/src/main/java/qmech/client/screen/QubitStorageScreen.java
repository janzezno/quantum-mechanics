package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.qubit.QubitStorageMenu;

public class QubitStorageScreen extends MachineScreen<QubitStorageMenu> {

    private static final int TEXT_X = 92;
    private static final int TEXT_Y = 22;
    private static final int LINE = 14;
    private static final int TEXT_WIDTH = 78;

    public QubitStorageScreen(QubitStorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected boolean hasEnergyBar() {
        return false;
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        line(graphics, QMLang.STORAGE_TEMPERATURE.translate(Units.temperature(menu.temperature())), x, y, 0);
        line(graphics, QMLang.STORAGE_T1.translate(Units.duration(menu.t1())), x, y, 1);
        line(graphics, QMLang.STORAGE_T2.translate(Units.duration(menu.t2())), x, y, 2);
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int row) {
        graphics.drawString(font, text, x + TEXT_X, y + TEXT_Y + row * LINE, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(TEXT_X, TEXT_Y - 2, TEXT_WIDTH, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.STORAGE_TEMPERATURE_HINT.translate(), 200), mouseX, mouseY);
        } else if (isHovering(TEXT_X, TEXT_Y - 2 + LINE, TEXT_WIDTH, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.STORAGE_T1_HINT.translate(), 200), mouseX, mouseY);
        } else if (isHovering(TEXT_X, TEXT_Y - 2 + 2 * LINE, TEXT_WIDTH, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.STORAGE_T2_HINT.translate(), 200), mouseX, mouseY);
        }
    }
}
