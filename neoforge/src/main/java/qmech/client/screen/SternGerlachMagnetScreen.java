package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.beamline.SternGerlachMagnetBlockEntity;
import qmech.common.beamline.SternGerlachMagnetMenu;

/** The dial shows the field as the atoms see it, looking along the beam from the oven. */
public class SternGerlachMagnetScreen extends AbstractContainerScreen<SternGerlachMagnetMenu> {

    private static final int ANGLE_Y = 44;
    private static final int DIAL_X = 100;
    private static final int BUTTON_DOWN_X = 130;
    private static final int BUTTON_UP_X = 150;

    private Button port;
    private Button angleDown;
    private Button angleUp;

    public SternGerlachMagnetScreen(SternGerlachMagnetMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 70;
    }

    @Override
    protected void init() {
        super.init();
        port = addRenderableWidget(GuiPanels.menuButton(menu, SternGerlachMagnetMenu.BUTTON_PORT, portLabel(), leftPos + 8, topPos + 18, 160, 20,
                QMLang.MAGNET_PASSES_HINT.translate()));
        angleDown = addRenderableWidget(GuiPanels.stepButton(menu, SternGerlachMagnetMenu.BUTTON_ANGLE_DOWN, false, leftPos + BUTTON_DOWN_X, topPos + ANGLE_Y));
        angleUp = addRenderableWidget(GuiPanels.stepButton(menu, SternGerlachMagnetMenu.BUTTON_ANGLE_UP, true, leftPos + BUTTON_UP_X, topPos + ANGLE_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        port.setMessage(portLabel());
        angleDown.active = menu.angle() > SternGerlachMagnetBlockEntity.ANGLES.min();
        angleUp.active = menu.angle() < SternGerlachMagnetBlockEntity.ANGLES.max();
    }

    private Component portLabel() {
        return QMLang.MAGNET_PASSES.translate(menu.port().describe());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(8, ANGLE_Y, BUTTON_DOWN_X - 10, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(QMLang.MAGNET_ANGLE_HINT.translate(), 200), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        GuiPanels.drawDial(guiGraphics, leftPos + DIAL_X, topPos + ANGLE_Y + 9, menu.angle());
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        guiGraphics.drawString(font, QMLang.MAGNET_ANGLE.translate(menu.angle()), 8, ANGLE_Y + 5, GuiPanels.TEXT, false);
    }
}
