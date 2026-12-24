package qmech.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import qmech.client.render.BeamColors;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.PowerLaserBlockEntity;
import qmech.common.beamline.PowerLaserMenu;
import qmech.physics.optics.DeBroglie;

public class PowerLaserScreen extends MachineScreen<PowerLaserMenu> {

    private static final int CONTENT_X = 30;
    private static final int WAVELENGTH_Y = 26;
    private static final int DETAIL_Y = 47;
    private static final int DRAW_Y = 60;
    private static final int LIGHT_Y = 72;
    private static final int STATUS_Y = 88;
    private static final int STATUS_WIDTH = 140;
    private static final int STATUS_LINES = 2;
    private static final int ROW_WIDTH = 98;
    private static final int TOOLTIP_WIDTH = 200;

    private Button down;
    private Button up;

    public PowerLaserScreen(PowerLaserMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 114;
    }

    @Override
    protected void init() {
        super.init();
        down = addRenderableWidget(GuiPanels.stepButton(menu, PowerLaserMenu.BUTTON_WAVELENGTH_DOWN, false, leftPos + 130, topPos + WAVELENGTH_Y));
        up = addRenderableWidget(GuiPanels.stepButton(menu, PowerLaserMenu.BUTTON_WAVELENGTH_UP, true, leftPos + 150, topPos + WAVELENGTH_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        down.active = menu.wavelengthNm() > PowerLaserBlockEntity.WAVELENGTHS.min();
        up.active = menu.wavelengthNm() < PowerLaserBlockEntity.WAVELENGTHS.max();
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        Component hint = null;
        if (isHovering(CONTENT_X, WAVELENGTH_Y, ROW_WIDTH, 18, mouseX, mouseY) || isHovering(CONTENT_X, DETAIL_Y - 2, ROW_WIDTH, 12, mouseX, mouseY)) {
            hint = QMLang.POWER_LASER_WAVELENGTH_HINT.translate();
        } else if (isHovering(CONTENT_X, DRAW_Y - 2, ROW_WIDTH, 24, mouseX, mouseY)) {
            hint = QMLang.POWER_LASER_LIGHT_HINT.translate(PowerLaserBlockEntity.ENERGY_PER_TICK,
                    Units.withPlaces(PowerLaserBlockEntity.WALL_PLUG_EFFICIENCY * 100, 0) + " %", PowerLaserBlockEntity.LASING_THRESHOLD);
        } else if (menu.status() == BeamStatus.BELOW_THRESHOLD && isHovering(CONTENT_X, STATUS_Y - 2, STATUS_WIDTH, 12, mouseX, mouseY)) {
            hint = QMLang.POWER_LASER_BELOW_THRESHOLD_HINT.translate(PowerLaserBlockEntity.LASING_THRESHOLD);
        }
        if (hint != null) {
            guiGraphics.renderTooltip(font, font.split(hint, TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        int nm = menu.wavelengthNm();
        guiGraphics.drawString(font, QMLang.WAVELENGTH.translate(nm), x + CONTENT_X, y + WAVELENGTH_Y + 5, GuiPanels.TEXT, false);
        int swatchX = x + CONTENT_X;
        int swatchY = y + DETAIL_Y - 1;
        GuiPanels.drawSlot(guiGraphics, swatchX, swatchY, 10, 10);
        guiGraphics.fill(swatchX + 1, swatchY + 1, swatchX + 9, swatchY + 9, 0xFF000000 | BeamColors.photon(nm));
        Component energy = QMLang.PHOTON_ENERGY.translate(Units.energy(DeBroglie.photonEnergyEv(nm / 1e9)));
        guiGraphics.drawString(font, energy, swatchX + 13, y + DETAIL_Y, GuiPanels.TEXT, false);
        Component draw = QMLang.POWER_LASER_DRAW.translate(menu.draw(), PowerLaserBlockEntity.ENERGY_PER_TICK);
        guiGraphics.drawString(font, draw, x + CONTENT_X, y + DRAW_Y, GuiPanels.TEXT_MUTED, false);
        Component light = QMLang.POWER_LASER_LIGHT.translate(Units.withPlaces(menu.light(), 1));
        guiGraphics.drawString(font, light, x + CONTENT_X, y + LIGHT_Y, GuiPanels.TEXT_MUTED, false);

        BeamStatus status = menu.status();
        int statusColor = switch (status) {
            case POWERING -> GuiPanels.TEXT_SUCCESS;
            case OFF -> GuiPanels.TEXT;
            default -> GuiPanels.TEXT_PROBLEM;
        };
        List<FormattedCharSequence> lines = font.split(status.describe(menu.distance()), STATUS_WIDTH);
        for (int i = 0; i < Math.min(STATUS_LINES, lines.size()); i++) {
            guiGraphics.drawString(font, lines.get(i), x + CONTENT_X, y + STATUS_Y + i * (font.lineHeight + 1), statusColor, false);
        }
    }
}
