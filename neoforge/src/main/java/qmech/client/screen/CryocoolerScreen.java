package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.energy.cable.SuperconductingCableBlock;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.environment.CryocoolerMenu;
import qmech.physics.electric.SuperconductingLine;

public class CryocoolerScreen extends MachineScreen<CryocoolerMenu> {

    private static final int TEXT_X = 30;
    private static final int TEXT_Y = 30;
    private static final int LINE = 14;
    private static final int TEXT_WIDTH = 120;

    public CryocoolerScreen(CryocoolerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        line(graphics, statusText(), x, y, 0);
        double temperature = menu.temperature();
        if (!Double.isNaN(temperature)) {
            QMLang text = menu.load() == CryocoolerBlockEntity.LOAD_CABLE ? QMLang.COOLER_HEAD_TEMPERATURE : QMLang.COOLER_STORAGE_TEMPERATURE;
            line(graphics, text.translate(Units.temperature(temperature)), x, y, 1);
        }
    }

    private Component statusText() {
        return switch (menu.status()) {
            case CryocoolerBlockEntity.STATUS_COOLING -> QMLang.COOLER_COOLING.translate();
            case CryocoolerBlockEntity.STATUS_STOPPED -> QMLang.COOLER_STOPPED.translate();
            default -> QMLang.COOLER_NO_LOAD.translate();
        };
    }

    private Component statusHint() {
        return switch (menu.status()) {
            case CryocoolerBlockEntity.STATUS_COOLING -> QMLang.COOLER_STATUS_HINT.translate();
            case CryocoolerBlockEntity.STATUS_STOPPED -> QMLang.COOLER_STOPPED_HINT.translate();
            default -> QMLang.COOLER_NO_LOAD_HINT.translate();
        };
    }

    private Component temperatureHint() {
        if (menu.load() != CryocoolerBlockEntity.LOAD_CABLE) {
            return QMLang.COOLER_TEMPERATURE_HINT.translate();
        }
        String critical = Units.temperature(SuperconductingLine.NIOBIUM_CRITICAL_TEMPERATURE);
        return QMLang.COOLER_HEAD_HINT.translate(critical, critical, SuperconductingCableBlock.NIOBIUM_BLOCKS_PER_COLD_HEAD);
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int row) {
        graphics.drawString(font, text, x + TEXT_X, y + TEXT_Y + row * LINE, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(TEXT_X, TEXT_Y - 2, TEXT_WIDTH, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(statusHint(), 200), mouseX, mouseY);
        } else if (!Double.isNaN(menu.temperature()) && isHovering(TEXT_X, TEXT_Y - 2 + LINE, TEXT_WIDTH, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(temperatureHint(), 200), mouseX, mouseY);
        }
    }
}
