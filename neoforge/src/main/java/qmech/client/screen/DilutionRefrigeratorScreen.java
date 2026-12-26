package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.environment.DilutionRefrigeratorMenu;

public class DilutionRefrigeratorScreen extends MachineScreen<DilutionRefrigeratorMenu> {

    private static final int TEXT_X = 88;
    private static final int TEXT_Y = 19;
    private static final int LINE = 11;
    private static final int TEXT_WIDTH = 84;
    private static final double FEWEST_PHOTONS_SHOWN = 0.001;

    public DilutionRefrigeratorScreen(DilutionRefrigeratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        line(graphics, statusText(), x, y, 0);
        line(graphics, QMLang.STORAGE_TEMPERATURE.translate(Units.temperature(menu.temperature())), x, y, 1);
        double photons = menu.thermalPhotons();
        String shown = photons < FEWEST_PHOTONS_SHOWN ? "< " + Units.number(FEWEST_PHOTONS_SHOWN) : Units.number(photons);
        line(graphics, QMLang.FRIDGE_PHOTONS.translate(shown), x, y, 2);
        line(graphics, QMLang.STORAGE_T1.translate(Units.duration(menu.t1())), x, y, 3);
        line(graphics, QMLang.STORAGE_T2.translate(Units.duration(menu.t2())), x, y, 4);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case DilutionRefrigeratorBlockEntity.STATUS_STOPPED -> QMLang.FRIDGE_STOPPED.translate();
            case DilutionRefrigeratorBlockEntity.STATUS_PRECOOLING -> QMLang.FRIDGE_PRECOOLING.translate();
            case DilutionRefrigeratorBlockEntity.STATUS_DILUTING -> QMLang.FRIDGE_DILUTING.translate();
            default -> QMLang.FRIDGE_UNFORMED.translate();
        };
    }

    private Component statusHint() {
        return switch (menu.status()) {
            case DilutionRefrigeratorBlockEntity.STATUS_STOPPED -> QMLang.FRIDGE_STOPPED_HINT.translate();
            case DilutionRefrigeratorBlockEntity.STATUS_PRECOOLING ->
                    QMLang.FRIDGE_PRECOOLING_HINT.translate(Units.temperature(Cryogenics.BASE_TEMPERATURE), Units.temperature(Cryogenics.CONDENSING_TEMPERATURE));
            case DilutionRefrigeratorBlockEntity.STATUS_DILUTING -> QMLang.FRIDGE_DILUTING_HINT.translate(Units.temperature(Cryogenics.DILUTION_BASE_TEMPERATURE));
            default -> unformedHint();
        };
    }

    private Component unformedHint() {
        Block missing = menu.missingBlock();
        BlockPos pos = menu.missingPos();
        if (missing == null) {
            return QMLang.FRIDGE_UNFORMED.translate();
        }
        BlockPos other = menu.sharedWith();
        if (other != null) {
            return QMLang.FRIDGE_SHARED_HINT.translate(pos.getX(), pos.getY(), pos.getZ(), other.getX(), other.getY(), other.getZ());
        }
        if (missing.defaultBlockState().isAir()) {
            return QMLang.FRIDGE_CLEAR_HINT.translate(pos.getX(), pos.getY(), pos.getZ());
        }
        return QMLang.FRIDGE_MISSING_HINT.translate(missing.getName(), pos.getX(), pos.getY(), pos.getZ());
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int row) {
        graphics.drawString(font, text, x + TEXT_X, y + TEXT_Y + row * LINE, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        Component hint = switch (hoveredRow(mouseX, mouseY)) {
            case 0 -> statusHint();
            case 1 -> QMLang.FRIDGE_TEMPERATURE_HINT.translate();
            case 2 -> QMLang.FRIDGE_PHOTONS_HINT.translate();
            case 3 -> QMLang.STORAGE_T1_HINT.translate();
            case 4 -> QMLang.FRIDGE_T2_HINT.translate();
            default -> null;
        };
        if (hint != null) {
            graphics.renderTooltip(font, font.split(hint, 200), mouseX, mouseY);
        }
    }

    private int hoveredRow(int mouseX, int mouseY) {
        for (int row = 0; row < 5; row++) {
            if (isHovering(TEXT_X, TEXT_Y - 2 + row * LINE, TEXT_WIDTH, LINE, mouseX, mouseY)) {
                return row;
            }
        }
        return -1;
    }
}
