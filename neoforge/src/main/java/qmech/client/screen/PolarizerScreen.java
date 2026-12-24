package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.beamline.OpticalPlateBlockEntity;
import qmech.common.beamline.PolarizerMenu;

public class PolarizerScreen extends AbstractContainerScreen<PolarizerMenu> {

    private static final int AXIS_Y = 24;
    private Button down;
    private Button up;

    public PolarizerScreen(PolarizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 52;
    }

    @Override
    protected void init() {
        super.init();
        down = addRenderableWidget(GuiPanels.stepButton(menu, PolarizerMenu.BUTTON_DOWN, false, leftPos + 130, topPos + AXIS_Y));
        up = addRenderableWidget(GuiPanels.stepButton(menu, PolarizerMenu.BUTTON_UP, true, leftPos + 150, topPos + AXIS_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        down.active = menu.axis() > OpticalPlateBlockEntity.AXES.min();
        up.active = menu.axis() < OpticalPlateBlockEntity.AXES.max();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(8, AXIS_Y, 118, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.POLARIZER_HINT.translate(), 200), mouseX, mouseY);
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
        graphics.drawString(font, QMLang.POLARIZER_AXIS.translate(menu.axis()), 8, AXIS_Y + 5, GuiPanels.TEXT, false);
    }
}
