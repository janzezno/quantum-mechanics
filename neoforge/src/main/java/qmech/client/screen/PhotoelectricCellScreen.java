package qmech.client.screen;

import java.text.NumberFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.LightSetup;
import qmech.common.beamline.PhotoelectricCellMenu;

public class PhotoelectricCellScreen extends AbstractContainerScreen<PhotoelectricCellMenu> {

    private static final int TEXT_X = 8;
    private static final int LIGHT_Y = 20;
    private static final int COUNTS_Y = 46;
    private static final int LINE = 11;
    private static final int ELECTROMETER_Y = COUNTS_Y + 2 * LINE + 2;
    private static final int CHECKLIST_Y = ELECTROMETER_Y + LINE + 6;
    private static final int CHECKLIST_LINES = 3;
    private static final int WIDTH = 232;
    private static final int BUTTON_WIDTH = 64;

    private final ResearchChecklistPanel checklist = new ResearchChecklistPanel(TEXT_X, CHECKLIST_Y, WIDTH - 2 * TEXT_X, CHECKLIST_LINES);
    private Button record;

    public PhotoelectricCellScreen(PhotoelectricCellMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = CHECKLIST_Y + CHECKLIST_LINES * LINE + 30;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = topPos + imageHeight - 26;
        record = addRenderableWidget(GuiPanels.menuButton(menu, PhotoelectricCellMenu.BUTTON_RECORD, QMLang.RECORD.translate(),
                leftPos + imageWidth - 2 * BUTTON_WIDTH - 12, buttonY, BUTTON_WIDTH, 20, QMLang.RECORD_HINT.translate()));
        addRenderableWidget(GuiPanels.menuButton(menu, PhotoelectricCellMenu.BUTTON_DISCHARGE, QMLang.DISCHARGE.translate(),
                leftPos + imageWidth - BUTTON_WIDTH - 8, buttonY, BUTTON_WIDTH, 20, QMLang.DISCHARGE_HINT.translate()));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
        checklist.update(font, menu.result());
    }

    private void updateButtons() {
        record.active = menu.light() != null && menu.photons() > 0;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        if (menu.light() != null && isHovering(TEXT_X, ELECTROMETER_Y - 1, imageWidth - 2 * TEXT_X, font.lineHeight + 2, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(QMLang.ELECTROMETER_HINT.translate(), 200), mouseX, mouseY);
            return;
        }
        List<FormattedCharSequence> research = checklist.tooltip(font, mouseX - leftPos, mouseY - topPos);
        if (!research.isEmpty()) {
            guiGraphics.renderTooltip(font, research, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        LightSetup light = menu.light();
        if (light == null) {
            guiGraphics.drawString(font, QMLang.CELL_NO_LIGHT.translate(), TEXT_X, LIGHT_Y, GuiPanels.TEXT_MUTED, false);
            return;
        }
        guiGraphics.drawString(font, QMLang.LIGHT_FILTER.translate(light.filter().describe()), TEXT_X, LIGHT_Y, GuiPanels.TEXT_MUTED, false);
        guiGraphics.drawString(font, QMLang.LIGHT_INTENSITY.translate(light.intensity()), TEXT_X, LIGHT_Y + LINE, GuiPanels.TEXT_MUTED, false);
        NumberFormat format = NumberFormat.getIntegerInstance();
        guiGraphics.drawString(font, QMLang.CELL_PHOTONS.translate(format.format(menu.photons())), TEXT_X, COUNTS_Y, GuiPanels.TEXT, false);
        guiGraphics.drawString(font, QMLang.CELL_ELECTRONS.translate(format.format(menu.electrons())), TEXT_X, COUNTS_Y + LINE, GuiPanels.TEXT, false);
        guiGraphics.drawString(font, QMLang.ELECTROMETER.translate(Units.withPlaces(menu.voltage(), 3)), TEXT_X, ELECTROMETER_Y, GuiPanels.TEXT, false);
        checklist.render(guiGraphics, font);
    }
}
