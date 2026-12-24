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
import qmech.common.beamline.SinglePhotonDetectorMenu;
import qmech.common.research.InterferometerResult;

public class SinglePhotonDetectorScreen extends AbstractContainerScreen<SinglePhotonDetectorMenu> {

    private static final int TEXT_X = 8;
    private static final int SETUP_Y = 20;
    private static final int MARKING_Y = 31;
    private static final int EMITTED_Y = 42;
    private static final int HITS_Y = 53;
    private static final int SHARE_Y = 64;
    private static final int DETECTED_SHARE_Y = 75;
    private static final int BAR_Y = 86;
    private static final int LINE = 11;
    private static final int CHECKLIST_Y = BAR_Y + 14;
    private static final int CHECKLIST_LINES = 3;
    private static final int WIDTH = 232;
    private static final int BUTTON_WIDTH = 64;
    private static final int BAR = 0xFF205D92;

    private final ResearchChecklistPanel checklist = new ResearchChecklistPanel(TEXT_X, CHECKLIST_Y, WIDTH - 2 * TEXT_X, CHECKLIST_LINES);
    private Button record;
    private Button clear;

    public SinglePhotonDetectorScreen(SinglePhotonDetectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = CHECKLIST_Y + CHECKLIST_LINES * LINE + 30;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = topPos + imageHeight - 26;
        record = addRenderableWidget(GuiPanels.menuButton(menu, SinglePhotonDetectorMenu.BUTTON_RECORD, QMLang.RECORD.translate(),
                leftPos + imageWidth - 2 * BUTTON_WIDTH - 12, buttonY, BUTTON_WIDTH, 20, QMLang.RECORD_HINT.translate()));
        clear = addRenderableWidget(GuiPanels.menuButton(menu, SinglePhotonDetectorMenu.BUTTON_CLEAR, QMLang.CLEAR.translate(),
                leftPos + imageWidth - BUTTON_WIDTH - 8, buttonY, BUTTON_WIDTH, 20, QMLang.PORT_CLEAR_HINT.translate()));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
        checklist.update(font, menu.result());
    }

    private void updateButtons() {
        boolean counted = menu.emitted() > 0;
        record.active = counted && menu.result() != null;
        clear.active = counted;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.result() != null && isHovering(TEXT_X, MARKING_Y, imageWidth - 2 * TEXT_X, LINE, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.PORT_MARKING_HINT.translate(), 220), mouseX, mouseY);
        }
        List<FormattedCharSequence> research = checklist.tooltip(font, mouseX - leftPos, mouseY - topPos);
        if (!research.isEmpty()) {
            graphics.renderTooltip(font, research, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        InterferometerResult result = menu.result();
        if (result == null || result.emitted() == 0) {
            if (result != null) {
                drawSetup(graphics, result);
            }
            graphics.drawString(font, QMLang.PORT_EMPTY.translate(), TEXT_X, result == null ? SETUP_Y : EMITTED_Y, GuiPanels.TEXT_MUTED, false);
            checklist.render(graphics, font);
            return;
        }
        NumberFormat format = NumberFormat.getIntegerInstance();
        double share = Math.clamp(result.share(), 0, 1);
        drawSetup(graphics, result);
        Component emitted = QMLang.PORT_EMITTED.translate(format.format(result.emitted()));
        if (result.absorbed() > 0) {
            emitted = emitted.copy().append("   ").append(QMLang.PORT_ABSORBED.translate(format.format(result.absorbed())));
        }
        graphics.drawString(font, emitted, TEXT_X, EMITTED_Y, GuiPanels.TEXT_MUTED, false);
        graphics.drawString(font, QMLang.HITS.translate(format.format(result.hits())), TEXT_X, HITS_Y, GuiPanels.TEXT, false);
        graphics.drawString(font, InterferometerResult.shareText(share), TEXT_X, SHARE_Y, GuiPanels.TEXT, false);
        if (result.absorbed() > 0) {
            // Behind an eraser the fringes are in the detected photons, half of all those sent.
            graphics.drawString(font, InterferometerResult.detectedShareText(result.detectedShare()), TEXT_X, DETECTED_SHARE_Y, GuiPanels.TEXT, false);
        }
        GuiPanels.drawSlot(graphics, TEXT_X, BAR_Y, imageWidth - 2 * TEXT_X, 8);
        int filled = (int) Math.round((imageWidth - 2 * TEXT_X - 2) * share);
        if (filled > 0) {
            graphics.fill(TEXT_X + 1, BAR_Y + 1, TEXT_X + 1 + filled, BAR_Y + 7, BAR);
        }
        checklist.render(graphics, font);
    }

    private void drawSetup(GuiGraphics graphics, InterferometerResult result) {
        graphics.drawString(font, InterferometerResult.setupText(result.wavelengthNm(), result.splitters(), result.outputs()), TEXT_X, SETUP_Y,
                GuiPanels.TEXT_MUTED, false);
        graphics.drawString(font, InterferometerResult.markingText(result.distinguishability(), result.eraser()), TEXT_X, MARKING_Y,
                GuiPanels.TEXT_MUTED, false);
    }
}
