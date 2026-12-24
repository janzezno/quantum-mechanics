package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.SlitPlateBlockEntity;
import qmech.common.beamline.SlitPlateMenu;

public class SlitPlateScreen extends AbstractContainerScreen<SlitPlateMenu> {

    private static final int WIDTH_Y = 44;
    private static final int SEPARATION_Y = 66;
    private static final int BUTTON_DOWN_X = 130;
    private static final int BUTTON_UP_X = 150;

    private Button slits;
    private Button widthDown;
    private Button widthUp;
    private Button separationDown;
    private Button separationUp;

    public SlitPlateScreen(SlitPlateMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 92;
    }

    @Override
    protected void init() {
        super.init();
        slits = addRenderableWidget(GuiPanels.menuButton(menu, SlitPlateMenu.BUTTON_TOGGLE_SLITS, slitsLabel(), leftPos + 8, topPos + 18, 160, 20, null));
        widthDown = addRenderableWidget(GuiPanels.stepButton(menu, SlitPlateMenu.BUTTON_WIDTH_DOWN, false, leftPos + BUTTON_DOWN_X, topPos + WIDTH_Y));
        widthUp = addRenderableWidget(GuiPanels.stepButton(menu, SlitPlateMenu.BUTTON_WIDTH_UP, true, leftPos + BUTTON_UP_X, topPos + WIDTH_Y));
        separationDown = addRenderableWidget(
                GuiPanels.stepButton(menu, SlitPlateMenu.BUTTON_SEPARATION_DOWN, false, leftPos + BUTTON_DOWN_X, topPos + SEPARATION_Y));
        separationUp = addRenderableWidget(GuiPanels.stepButton(menu, SlitPlateMenu.BUTTON_SEPARATION_UP, true, leftPos + BUTTON_UP_X, topPos + SEPARATION_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    /** Mirrors {@link SlitPlateBlockEntity#stepWidth} and {@link SlitPlateBlockEntity#stepSeparation}. */
    private void updateButtons() {
        int width = menu.widthNm();
        int separation = menu.separationNm();
        boolean twoSlits = menu.slitCount() == 2;
        int wider = SlitPlateBlockEntity.WIDTHS.step(width, 1);
        int closer = SlitPlateBlockEntity.SEPARATIONS.step(separation, -1);
        slits.setMessage(slitsLabel());
        widthDown.active = width > SlitPlateBlockEntity.WIDTHS.min();
        widthUp.active = wider != width && (!twoSlits || wider < separation);
        separationDown.active = twoSlits && closer != separation && closer > width;
        separationUp.active = twoSlits && separation < SlitPlateBlockEntity.SEPARATIONS.max();
    }

    private Component slitsLabel() {
        return QMLang.SLITS.translate((menu.slitCount() == 2 ? QMLang.SLITS_TWO : QMLang.SLITS_ONE).translate());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        guiGraphics.drawString(font, QMLang.SLIT_WIDTH.translate(Units.lengthNm(menu.widthNm())), 8, WIDTH_Y + 5, GuiPanels.TEXT, false);
        Component separation = menu.slitCount() == 2
                ? QMLang.SLIT_SEPARATION.translate(Units.lengthNm(menu.separationNm()))
                : QMLang.SLIT_SEPARATION_UNUSED.translate();
        guiGraphics.drawString(font, separation, 8, SEPARATION_Y + 5, menu.slitCount() == 2 ? GuiPanels.TEXT : GuiPanels.TEXT_MUTED, false);
    }
}
