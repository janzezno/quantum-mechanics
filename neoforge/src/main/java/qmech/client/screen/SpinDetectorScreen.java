package qmech.client.screen;

import java.text.NumberFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.beamline.SpinDetectorMenu;
import qmech.common.research.SternGerlachResult;

public class SpinDetectorScreen extends AbstractContainerScreen<SpinDetectorMenu> {

    private static final int TEXT_X = 8;
    private static final int MAGNETS_Y = 20;
    private static final int ATOMS_Y = 31;
    private static final int BARS_Y = 46;
    private static final int LINE = 11;
    private static final int POLARIZATION_Y = BARS_Y + 2 * LINE + 2;
    private static final int CHECKLIST_Y = POLARIZATION_Y + LINE + 6;
    private static final int CHECKLIST_LINES = 3;
    private static final int WIDTH = 232;
    private static final int BAR_X = 96;
    private static final int BAR_HEIGHT = 7;
    private static final int BUTTON_WIDTH = 64;
    /** One colour for both beams: the labels tell them apart, so the bars read without colour vision. */
    private static final int BAR = 0xFF3A78B8;

    private final ResearchChecklistPanel checklist = new ResearchChecklistPanel(TEXT_X, CHECKLIST_Y, WIDTH - 2 * TEXT_X, CHECKLIST_LINES);
    private Button record;

    public SpinDetectorScreen(SpinDetectorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = CHECKLIST_Y + CHECKLIST_LINES * LINE + 30;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = topPos + imageHeight - 26;
        record = addRenderableWidget(GuiPanels.menuButton(menu, SpinDetectorMenu.BUTTON_RECORD, QMLang.RECORD.translate(),
                leftPos + imageWidth - 2 * BUTTON_WIDTH - 12, buttonY, BUTTON_WIDTH, 20, QMLang.RECORD_HINT.translate()));
        addRenderableWidget(GuiPanels.menuButton(menu, SpinDetectorMenu.BUTTON_CLEAR, QMLang.CLEAR.translate(),
                leftPos + imageWidth - BUTTON_WIDTH - 8, buttonY, BUTTON_WIDTH, 20, QMLang.CLEAR_COUNTS_HINT.translate()));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
        checklist.update(font, menu.result());
    }

    private void updateButtons() {
        SternGerlachResult result = menu.result();
        record.active = result != null && result.emitted() > 0;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        SternGerlachResult result = menu.result();
        if (result == null) {
            return;
        }
        Component magnets = SternGerlachResult.magnetsText(result.magnets());
        if (font.width(magnets) > imageWidth - 2 * TEXT_X && isHovering(TEXT_X, MAGNETS_Y - 1, imageWidth - 2 * TEXT_X, font.lineHeight + 2, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(magnets, 200), mouseX, mouseY);
            return;
        }
        if (!result.magnets().isEmpty() && isHovering(TEXT_X, POLARIZATION_Y - 1, imageWidth - 2 * TEXT_X, font.lineHeight + 2, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(QMLang.POLARIZATION_HINT.translate(), 200), mouseX, mouseY);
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
        SternGerlachResult result = menu.result();
        if (result == null || result.magnets().isEmpty()) {
            return;
        }
        int width = imageWidth - BAR_X - TEXT_X;
        long scale = Math.max(1, Math.max(result.up(), result.down()));
        drawBar(guiGraphics, leftPos + BAR_X, topPos + BARS_Y, width, result.up(), scale);
        drawBar(guiGraphics, leftPos + BAR_X, topPos + BARS_Y + LINE, width, result.down(), scale);
    }

    private static void drawBar(GuiGraphics guiGraphics, int x, int y, int width, long count, long scale) {
        GuiPanels.drawSlot(guiGraphics, x, y, width, BAR_HEIGHT + 2);
        int filled = (int) Math.round((double) (width - 2) * count / scale);
        if (filled > 0) {
            guiGraphics.fill(x + 1, y + 1, x + 1 + filled, y + 1 + BAR_HEIGHT, BAR);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        SternGerlachResult result = menu.result();
        if (result == null) {
            guiGraphics.drawString(font, QMLang.SPIN_NO_ATOMS.translate(), TEXT_X, MAGNETS_Y, GuiPanels.TEXT_MUTED, false);
            return;
        }
        NumberFormat format = NumberFormat.getIntegerInstance();
        guiGraphics.drawString(font, fit(SternGerlachResult.magnetsText(result.magnets())), TEXT_X, MAGNETS_Y, GuiPanels.TEXT_MUTED, false);
        guiGraphics.drawString(font, QMLang.SPIN_ATOMS.translate(format.format(result.emitted())), TEXT_X, ATOMS_Y, GuiPanels.TEXT_MUTED, false);
        if (result.magnets().isEmpty()) {
            guiGraphics.drawString(font, QMLang.SPIN_ARRIVED.translate(format.format(result.unsplit())), TEXT_X, BARS_Y, GuiPanels.TEXT, false);
            List<FormattedCharSequence> lines = font.split(QMLang.SPIN_ONE_SPOT.translate(), imageWidth - 2 * TEXT_X);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                guiGraphics.drawString(font, lines.get(i), TEXT_X, BARS_Y + (i + 1) * LINE, GuiPanels.TEXT_MUTED, false);
            }
        } else {
            guiGraphics.drawString(font, QMLang.SPIN_UP.translate(format.format(result.up())), TEXT_X, BARS_Y, GuiPanels.TEXT, false);
            guiGraphics.drawString(font, QMLang.SPIN_DOWN.translate(format.format(result.down())), TEXT_X, BARS_Y + LINE, GuiPanels.TEXT, false);
            guiGraphics.drawString(font, SternGerlachResult.polarizationText(result.polarization(), result.standardError()), TEXT_X, POLARIZATION_Y,
                    GuiPanels.TEXT, false);
        }
        checklist.render(guiGraphics, font);
    }

    private FormattedCharSequence fit(Component text) {
        int width = imageWidth - 2 * TEXT_X;
        if (font.width(text) <= width) {
            return text.getVisualOrderText();
        }
        Component ellipsis = Component.literal("…");
        FormattedText cut = font.substrByWidth(text, width - font.width(ellipsis));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, ellipsis));
    }
}
