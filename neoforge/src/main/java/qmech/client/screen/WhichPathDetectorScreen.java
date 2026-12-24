package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.WhichPathDetectorBlockEntity;
import qmech.common.beamline.WhichPathDetectorMenu;
import qmech.physics.optics.Complementarity;

public class WhichPathDetectorScreen extends AbstractContainerScreen<WhichPathDetectorMenu> {

    private static final int STRENGTH_Y = 20;
    private static final int VISIBILITY_Y = 44;

    private Button down;
    private Button up;

    public WhichPathDetectorScreen(WhichPathDetectorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 62;
    }

    @Override
    protected void init() {
        super.init();
        down = addRenderableWidget(GuiPanels.stepButton(menu, WhichPathDetectorMenu.BUTTON_STRENGTH_DOWN, false, leftPos + 130, topPos + STRENGTH_Y));
        up = addRenderableWidget(GuiPanels.stepButton(menu, WhichPathDetectorMenu.BUTTON_STRENGTH_UP, true, leftPos + 150, topPos + STRENGTH_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        down.active = menu.strength() > WhichPathDetectorBlockEntity.STRENGTHS.min();
        up.active = menu.strength() < WhichPathDetectorBlockEntity.STRENGTHS.max();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(8, STRENGTH_Y, 118, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, QMLang.WHICH_PATH_HINT.translate(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        guiGraphics.drawString(font, QMLang.WHICH_PATH_STRENGTH.translate(menu.strength()), 8, STRENGTH_Y + 5, GuiPanels.TEXT, false);
        double visibility = Complementarity.visibility(menu.strength() / 100.0);
        guiGraphics.drawString(font, QMLang.WHICH_PATH_VISIBILITY.translate(Units.withPlaces(visibility, 2)), 8, VISIBILITY_Y, GuiPanels.TEXT_MUTED, false);
    }
}
