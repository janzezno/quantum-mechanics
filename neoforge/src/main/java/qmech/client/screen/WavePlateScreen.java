package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.beamline.OpticalPlateBlockEntity;
import qmech.common.beamline.WavePlateMenu;

public class WavePlateScreen extends AbstractContainerScreen<WavePlateMenu> {

    private static final int AXIS_Y = 24;
    private static final int RETARDANCE_Y = 46;
    private Button down;
    private Button up;
    private Button retardance;

    public WavePlateScreen(WavePlateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 74;
    }

    @Override
    protected void init() {
        super.init();
        down = addRenderableWidget(GuiPanels.stepButton(menu, WavePlateMenu.BUTTON_DOWN, false, leftPos + 130, topPos + AXIS_Y));
        up = addRenderableWidget(GuiPanels.stepButton(menu, WavePlateMenu.BUTTON_UP, true, leftPos + 150, topPos + AXIS_Y));
        retardance = addRenderableWidget(GuiPanels.menuButton(menu, WavePlateMenu.BUTTON_RETARDANCE, retardanceLabel(), leftPos + 8, topPos + RETARDANCE_Y,
                imageWidth - 16, 20, QMLang.WAVE_PLATE_RETARDANCE_HINT.translate()));
        updateButtons();
    }

    private Component retardanceLabel() {
        return (menu.halfWave() ? QMLang.WAVE_PLATE_HALF : QMLang.WAVE_PLATE_QUARTER).translate();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        down.active = menu.axis() > OpticalPlateBlockEntity.AXES.min();
        up.active = menu.axis() < OpticalPlateBlockEntity.AXES.max();
        retardance.setMessage(retardanceLabel());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(8, AXIS_Y, 118, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.WAVE_PLATE_HINT.translate(), 200), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
        GuiPanels.drawDial(graphics, leftPos + 110, topPos + AXIS_Y + 9, menu.axis());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        graphics.drawString(font, QMLang.WAVE_PLATE_AXIS.translate(menu.axis()), 8, AXIS_Y + 5, GuiPanels.TEXT, false);
    }
}
