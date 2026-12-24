package qmech.client.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.energy.PhotonicGeneratorBlockEntity;
import qmech.common.energy.PhotonicGeneratorMenu;
import qmech.physics.optics.DeBroglie;

public class PhotonicGeneratorScreen extends MachineScreen<PhotonicGeneratorMenu> {

    private static final int TEXT_X = 58;
    private static final int TEXT_Y = 20;
    private static final int LINE = 12;
    private static final int SUNLIGHT_ROW = 1;
    private static final int CELLS_ROW = 2;
    private static final int BEAM_ROW = 3;
    private static final int OUTPUT_ROW = 4;
    private static final int WARNING_ROW = 5;
    private static final int TEXT_WIDTH = 112;
    private static final int TOOLTIP_WIDTH = 200;
    private static final int WARNING = 0xFFB3200C;

    public PhotonicGeneratorScreen(PhotonicGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = PhotonicGeneratorMenu.INVENTORY_Y + 82;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        line(graphics, statusText(), x, y, 0, GuiPanels.TEXT);
        line(graphics, QMLang.PHOTONIC_SUNLIGHT.translate(percent(menu.sunlight())), x, y, SUNLIGHT_ROW, GuiPanels.TEXT);
        line(graphics, QMLang.PHOTONIC_EFFICIENCY.translate(percent(menu.efficiency())), x, y, CELLS_ROW, GuiPanels.TEXT);
        if (menu.beamWavelengthNm() > 0) {
            int colour = menu.beamEfficiency() > 0 ? GuiPanels.TEXT : WARNING;
            line(graphics, QMLang.PHOTONIC_BEAM.translate(menu.beamWavelengthNm(), percent(menu.beamEfficiency())), x, y, BEAM_ROW, colour);
        } else {
            line(graphics, QMLang.PHOTONIC_NO_BEAM.translate(), x, y, BEAM_ROW, GuiPanels.TEXT_MUTED);
        }
        line(graphics, QMLang.PHOTONIC_OUTPUT.translate(Units.withPlaces(menu.output(), 1)), x, y, OUTPUT_ROW, GuiPanels.TEXT);
        if (menu.bottomCellIsDark()) {
            line(graphics, QMLang.PHOTONIC_BOTTOM_DARK.translate(), x, y, WARNING_ROW, WARNING);
        }
    }

    private Component statusText() {
        return switch (menu.status()) {
            case PhotonicGeneratorBlockEntity.STATUS_GENERATING -> QMLang.PHOTONIC_GENERATING.translate();
            case PhotonicGeneratorBlockEntity.STATUS_NO_SKY -> QMLang.PHOTONIC_NO_SKY.translate();
            case PhotonicGeneratorBlockEntity.STATUS_NIGHT -> QMLang.PHOTONIC_NIGHT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_STOPPED -> QMLang.PHOTONIC_STOPPED.translate();
            case PhotonicGeneratorBlockEntity.STATUS_FULL -> QMLang.PHOTONIC_FULL.translate();
            case PhotonicGeneratorBlockEntity.STATUS_BEAM_BELOW_GAP -> QMLang.PHOTONIC_BEAM_BELOW_GAP.translate();
            default -> QMLang.PHOTONIC_NO_CELLS.translate();
        };
    }

    private Component statusHint() {
        return switch (menu.status()) {
            case PhotonicGeneratorBlockEntity.STATUS_GENERATING -> QMLang.PHOTONIC_STATUS_HINT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_NO_SKY -> QMLang.PHOTONIC_NO_SKY_HINT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_NIGHT -> QMLang.PHOTONIC_NIGHT_HINT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_STOPPED -> QMLang.PHOTONIC_STOPPED_HINT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_FULL -> QMLang.PHOTONIC_FULL_HINT.translate();
            case PhotonicGeneratorBlockEntity.STATUS_BEAM_BELOW_GAP -> QMLang.PHOTONIC_BEAM_BELOW_GAP_HINT.translate();
            default -> QMLang.PHOTONIC_NO_CELLS_HINT.translate();
        };
    }

    private Component beamHint() {
        int nm = menu.beamWavelengthNm();
        if (nm == 0) {
            return QMLang.PHOTONIC_NO_BEAM_HINT.translate();
        }
        return QMLang.PHOTONIC_BEAM_HINT.translate(Units.withPlaces(menu.beamLight(), 1), Units.energy(DeBroglie.photonEnergyEv(nm / 1e9)),
                percent(menu.beamShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT)), percent(menu.beamShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT)))
                .append("\n").append(QMLang.PHOTONIC_BEAM_EXPLAIN.translate().withStyle(ChatFormatting.GRAY));
    }

    private static String percent(double fraction) {
        return Units.withPlaces(fraction * 100, 1) + " %";
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int row, int colour) {
        graphics.drawString(font, text, x + TEXT_X, y + TEXT_Y + row * LINE, colour, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty()) {
            emptySlotTooltip(graphics, PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, PhotonicGeneratorMenu.TOP_CELL_SLOT_Y, QMLang.PHOTONIC_TOP_CELL, mouseX,
                    mouseY);
            emptySlotTooltip(graphics, PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT, PhotonicGeneratorMenu.BOTTOM_CELL_SLOT_Y, QMLang.PHOTONIC_BOTTOM_CELL,
                    mouseX, mouseY);
        }
        Component hint = null;
        if (isTextRow(0, mouseX, mouseY)) {
            hint = statusHint();
        } else if (isTextRow(SUNLIGHT_ROW, mouseX, mouseY)) {
            hint = QMLang.PHOTONIC_SUNLIGHT_HINT.translate();
        } else if (isTextRow(CELLS_ROW, mouseX, mouseY)) {
            hint = QMLang.PHOTONIC_CELL_SHARE.translate(percent(menu.cellShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT)),
                    percent(menu.cellShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT)))
                    .append("\n").append(QMLang.PHOTONIC_EFFICIENCY_HINT.translate().withStyle(ChatFormatting.GRAY));
        } else if (isTextRow(BEAM_ROW, mouseX, mouseY)) {
            hint = beamHint();
        } else if (menu.bottomCellIsDark() && isTextRow(WARNING_ROW, mouseX, mouseY)) {
            hint = QMLang.PHOTONIC_BOTTOM_DARK_HINT.translate();
        }
        if (hint != null) {
            graphics.renderTooltip(font, font.split(hint, TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    private void emptySlotTooltip(GuiGraphics graphics, int slot, int slotY, QMLang text, int mouseX, int mouseY) {
        if (!menu.slots.get(slot).hasItem() && isHovering(PhotonicGeneratorMenu.CELL_SLOT_X, slotY, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(text.translate(), TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    private boolean isTextRow(int row, int mouseX, int mouseY) {
        return isHovering(TEXT_X, TEXT_Y - 2 + row * LINE, TEXT_WIDTH, LINE, mouseX, mouseY);
    }
}
