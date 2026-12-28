package qmech.client.screen;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.environment.Environments;
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.EntanglementSourceMenu;
import qmech.common.qubit.PairSavedData;
import qmech.physics.thermal.ThermalCoupler;

public class EntanglementSourceScreen extends MachineScreen<EntanglementSourceMenu> {

    private static final int TEXT_X = 58;
    private static final int TEXT_Y = 25;
    private static final int LINE = 12;
    private static final int TEXT_WIDTH = 110;
    private static final int ROWS = 4;
    private static final int BAR_X = EntanglementSourceMenu.INPUT_X + 6;
    private static final int BAR_Y = EntanglementSourceMenu.INPUT_Y + 19;
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = EntanglementSourceMenu.OUTPUT_Y - BAR_Y - 3;
    private static final int BAR_COLOUR = 0xFFB16CE0;
    private static final double BELL_VISIBILITY = 1 / Math.sqrt(2);

    public EntanglementSourceScreen(EntanglementSourceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        GuiPanels.drawSlot(graphics, x + BAR_X, y + BAR_Y, BAR_WIDTH, BAR_HEIGHT);
        int filled = Mth.ceil(menu.progress() * (BAR_HEIGHT - 2));
        if (filled > 0) {
            graphics.fill(x + BAR_X + 1, y + BAR_Y + 1, x + BAR_X + BAR_WIDTH - 1, y + BAR_Y + 1 + filled, BAR_COLOUR);
        }
        line(graphics, statusText(), x, y, 0);
        double temperature = menu.temperature();
        if (Double.isNaN(temperature)) {
            return;
        }
        line(graphics, QMLang.STORAGE_TEMPERATURE.translate(Units.temperature(temperature)), x, y, 1);
        double visibility = menu.visibility();
        line(graphics, QMLang.SOURCE_QUALITY.translate(String.format(Locale.ROOT, "%.1f", 100 * visibility)), x, y, 2);
        boolean ready = visibility > BELL_VISIBILITY;
        Component bell = (ready ? QMLang.SOURCE_BELL_READY : QMLang.SOURCE_TOO_WARM).translate()
                .withStyle(ready ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED);
        line(graphics, bell, x, y, 3);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case EntanglementSourceBlockEntity.STATUS_STOPPED -> QMLang.SOURCE_STOPPED.translate();
            case EntanglementSourceBlockEntity.STATUS_NO_CELLS -> QMLang.SOURCE_NO_CELLS.translate(EntanglementSourceBlockEntity.CELLS_PER_PAIR);
            case EntanglementSourceBlockEntity.STATUS_OUTPUT_FULL -> QMLang.SOURCE_OUTPUT_FULL.translate();
            case EntanglementSourceBlockEntity.STATUS_NO_POWER -> QMLang.SOURCE_NO_POWER.translate();
            case EntanglementSourceBlockEntity.STATUS_PAUSED -> QMLang.SOURCE_PAUSED.translate();
            case EntanglementSourceBlockEntity.STATUS_ENTANGLING -> QMLang.SOURCE_ENTANGLING.translate();
            case EntanglementSourceBlockEntity.STATUS_FULL -> QMLang.SOURCE_FULL.translate();
            default -> QMLang.SOURCE_UNLINKED.translate();
        };
    }

    private Component statusHint() {
        return switch (menu.status()) {
            case EntanglementSourceBlockEntity.STATUS_STOPPED -> QMLang.SOURCE_STOPPED_HINT.translate();
            case EntanglementSourceBlockEntity.STATUS_NO_CELLS -> QMLang.SOURCE_NO_CELLS_HINT.translate();
            case EntanglementSourceBlockEntity.STATUS_OUTPUT_FULL -> QMLang.SOURCE_OUTPUT_FULL_HINT.translate();
            case EntanglementSourceBlockEntity.STATUS_NO_POWER -> QMLang.SOURCE_NO_POWER_HINT.translate(EntanglementSourceBlockEntity.ENERGY_PER_TICK);
            case EntanglementSourceBlockEntity.STATUS_PAUSED -> QMLang.SOURCE_PAUSED_HINT.translate();
            case EntanglementSourceBlockEntity.STATUS_ENTANGLING -> QMLang.SOURCE_ENTANGLING_HINT.translate();
            case EntanglementSourceBlockEntity.STATUS_FULL -> QMLang.SOURCE_FULL_HINT.translate(PairSavedData.MAX_PAIRS);
            default -> QMLang.SOURCE_UNLINKED_HINT.translate();
        };
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int row) {
        graphics.drawString(font, text, x + TEXT_X, y + TEXT_Y + row * LINE, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        Component hint = hint(hoveredRow(mouseX, mouseY));
        if (hint != null) {
            graphics.renderTooltip(font, font.split(hint, 200), mouseX, mouseY);
        } else if (isHovering(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(font, QMLang.PROGRESS.translate(Math.round(menu.progress() * 100)), mouseX, mouseY);
        }
    }

    @Nullable
    private Component hint(int row) {
        if (row > 0 && Double.isNaN(menu.temperature())) {
            return null;
        }
        return switch (row) {
            case 0 -> statusHint();
            case 1 -> QMLang.FRIDGE_TEMPERATURE_HINT.translate();
            case 2 -> QMLang.SOURCE_QUALITY_HINT.translate();
            case 3 -> QMLang.SOURCE_BELL_HINT.translate(Units.temperature(ThermalCoupler.bellLimitTemperature(Environments.QUBIT_FREQUENCY)));
            default -> null;
        };
    }

    private int hoveredRow(int mouseX, int mouseY) {
        for (int row = 0; row < ROWS; row++) {
            if (isHovering(TEXT_X, TEXT_Y - 2 + row * LINE, TEXT_WIDTH, LINE, mouseX, mouseY)) {
                return row;
            }
        }
        return -1;
    }
}
