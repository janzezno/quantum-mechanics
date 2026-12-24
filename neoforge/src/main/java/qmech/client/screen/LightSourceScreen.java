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
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSourceBlockEntity;
import qmech.common.beamline.LightSourceMenu;
import qmech.physics.optics.DeBroglie;

public class LightSourceScreen extends MachineScreen<LightSourceMenu> {

    private static final int CONTENT_X = 30;
    private static final int FILTER_Y = 26;
    private static final int LINE_Y = 48;
    private static final int ENERGY_Y = 60;
    private static final int INTENSITY_Y = 72;
    private static final int STATUS_Y = 96;
    private static final int STATUS_WIDTH = 140;
    private static final int STATUS_LINES = 2;
    private static final int ROW_WIDTH = 98;

    private Button filterDown;
    private Button filterUp;
    private Button intensityDown;
    private Button intensityUp;

    public LightSourceScreen(LightSourceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 122;
    }

    @Override
    protected void init() {
        super.init();
        filterDown = addRenderableWidget(GuiPanels.stepButton(menu, LightSourceMenu.BUTTON_FILTER_DOWN, false, leftPos + 130, topPos + FILTER_Y));
        filterUp = addRenderableWidget(GuiPanels.stepButton(menu, LightSourceMenu.BUTTON_FILTER_UP, true, leftPos + 150, topPos + FILTER_Y));
        intensityDown = addRenderableWidget(GuiPanels.stepButton(menu, LightSourceMenu.BUTTON_INTENSITY_DOWN, false, leftPos + 130, topPos + INTENSITY_Y));
        intensityUp = addRenderableWidget(GuiPanels.stepButton(menu, LightSourceMenu.BUTTON_INTENSITY_UP, true, leftPos + 150, topPos + INTENSITY_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        LightFilter filter = menu.filter();
        filterDown.active = filter.ordinal() > 0;
        filterUp.active = filter.ordinal() < LightFilter.values().length - 1;
        intensityDown.active = menu.intensity() > LightSourceBlockEntity.INTENSITIES.min();
        intensityUp.active = menu.intensity() < LightSourceBlockEntity.INTENSITIES.max();
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(CONTENT_X, FILTER_Y, ROW_WIDTH, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, QMLang.LIGHT_FILTER_HINT.translate(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        LightFilter filter = menu.filter();
        guiGraphics.drawString(font, QMLang.LIGHT_FILTER.translate(filter.displayName()), x + CONTENT_X, y + FILTER_Y + 5, GuiPanels.TEXT, false);

        int swatchX = x + CONTENT_X;
        int swatchY = y + LINE_Y - 1;
        GuiPanels.drawSlot(guiGraphics, swatchX, swatchY, 10, 10);
        int color = filter == LightFilter.NONE ? BeamColors.NONE : BeamColors.photon(filter.wavelengthNm());
        guiGraphics.fill(swatchX + 1, swatchY + 1, swatchX + 9, swatchY + 9, 0xFF000000 | color);
        if (filter == LightFilter.NONE) {
            guiGraphics.drawString(font, QMLang.LIGHT_ALL_LINES.translate(), swatchX + 13, y + LINE_Y, GuiPanels.TEXT_MUTED, false);
        } else {
            guiGraphics.drawString(font, QMLang.WAVELENGTH.translate(filter.wavelengthNm()), swatchX + 13, y + LINE_Y, GuiPanels.TEXT_MUTED, false);
            Component energy = QMLang.PHOTON_ENERGY.translate(Units.energy(DeBroglie.photonEnergyEv(filter.wavelengthNm() / 1e9)));
            guiGraphics.drawString(font, energy, x + CONTENT_X, y + ENERGY_Y, GuiPanels.TEXT_MUTED, false);
        }

        guiGraphics.drawString(font, QMLang.LIGHT_INTENSITY.translate(menu.intensity()), x + CONTENT_X, y + INTENSITY_Y + 5, GuiPanels.TEXT, false);

        BeamStatus status = menu.status();
        int statusColor = switch (status) {
            case LIT -> GuiPanels.TEXT_SUCCESS;
            case OFF -> GuiPanels.TEXT;
            default -> GuiPanels.TEXT_PROBLEM;
        };
        List<FormattedCharSequence> lines = font.split(status.describe(menu.distance()), STATUS_WIDTH);
        for (int i = 0; i < Math.min(STATUS_LINES, lines.size()); i++) {
            guiGraphics.drawString(font, lines.get(i), x + CONTENT_X, y + STATUS_Y + i * (font.lineHeight + 1), statusColor, false);
        }
    }
}
