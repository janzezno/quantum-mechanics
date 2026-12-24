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
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSourceMenu;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.SettingScale;
import qmech.physics.optics.DeBroglie;

public class BeamSourceScreen extends MachineScreen<BeamSourceMenu> {

    private static final int CONTENT_X = 30;
    private static final int SETTING_Y = 26;
    private static final int DETAIL_Y = 47;
    private static final int STATUS_Y = 62;
    private static final int STATUS_WIDTH = 140;
    private static final int STATUS_LINES = 2;

    private Button down;
    private Button up;

    public BeamSourceScreen(BeamSourceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 88;
    }

    @Override
    protected void init() {
        super.init();
        down = addRenderableWidget(GuiPanels.stepButton(menu, BeamSourceMenu.BUTTON_SETTING_DOWN, false, leftPos + 130, topPos + SETTING_Y));
        up = addRenderableWidget(GuiPanels.stepButton(menu, BeamSourceMenu.BUTTON_SETTING_UP, true, leftPos + 150, topPos + SETTING_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        SettingScale scale = menu.settingScale();
        down.active = menu.setting() > scale.min();
        up.active = menu.setting() < scale.max();
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        int setting = menu.setting();
        int labelY = y + SETTING_Y + 5;
        if (menu.particle() == BeamParticle.PHOTON) {
            guiGraphics.drawString(font, QMLang.WAVELENGTH.translate(setting), x + CONTENT_X, labelY, GuiPanels.TEXT, false);
            int swatchX = x + CONTENT_X;
            int swatchY = y + DETAIL_Y - 1;
            GuiPanels.drawSlot(guiGraphics, swatchX, swatchY, 10, 10);
            guiGraphics.fill(swatchX + 1, swatchY + 1, swatchX + 9, swatchY + 9, 0xFF000000 | BeamColors.photon(setting));
            Component energy = QMLang.PHOTON_ENERGY.translate(Units.energy(DeBroglie.photonEnergyEv(setting / 1e9)));
            guiGraphics.drawString(font, energy, swatchX + 13, y + DETAIL_Y, GuiPanels.TEXT, false);
        } else {
            guiGraphics.drawString(font, QMLang.ELECTRON_ENERGY.translate(Units.energy(setting)), x + CONTENT_X, labelY, GuiPanels.TEXT, false);
            Component wavelength = QMLang.DE_BROGLIE_WAVELENGTH.translate(Units.length(DeBroglie.electronWavelength(setting)));
            guiGraphics.drawString(font, wavelength, x + CONTENT_X, y + DETAIL_Y, GuiPanels.TEXT, false);
        }
        BeamStatus status = menu.status();
        int color = switch (status) {
            case OK, PHOTONS -> GuiPanels.TEXT_SUCCESS;
            case OFF -> GuiPanels.TEXT;
            default -> GuiPanels.TEXT_PROBLEM;
        };
        List<FormattedCharSequence> lines = font.split(status.describe(menu.distance()), STATUS_WIDTH);
        for (int i = 0; i < Math.min(STATUS_LINES, lines.size()); i++) {
            guiGraphics.drawString(font, lines.get(i), x + CONTENT_X, y + STATUS_Y + i * (font.lineHeight + 1), color, false);
        }
    }
}
