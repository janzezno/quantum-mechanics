package qmech.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.QuantumScannerMenu;
import qmech.common.scanner.ScanReading;
import qmech.common.scanner.ScannerTarget;

/** Reads the menu's data: the scanner in the client's hand is only brought up to date once the menu closes. */
public class QuantumScannerScreen extends AbstractContainerScreen<QuantumScannerMenu> {

    private static final int TARGET_Y = 20;
    private static final int RANGE_Y = 42;
    private static final int CELLS_Y = 66;
    private static final int BUTTONS_Y = 80;
    private static final int READING_Y = 106;
    private static final int READING_LINES = 3;
    private static final int READING_HEIGHT = 4 + READING_LINES * 10;
    private static final int TEXT_WIDTH = 160;
    private static final int NAME_WIDTH = 96;
    private Button targetDown;
    private Button targetUp;
    private Button unload;

    public QuantumScannerScreen(QuantumScannerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 142;
    }

    @Override
    protected void init() {
        super.init();
        targetDown = addRenderableWidget(GuiPanels.stepButton(menu, QuantumScannerMenu.BUTTON_TARGET_DOWN, false, leftPos + 130, topPos + TARGET_Y));
        targetUp = addRenderableWidget(GuiPanels.stepButton(menu, QuantumScannerMenu.BUTTON_TARGET_UP, true, leftPos + 150, topPos + TARGET_Y));
        addRenderableWidget(GuiPanels.menuButton(menu, QuantumScannerMenu.BUTTON_LOAD, QMLang.SCANNER_LOAD.translate(), leftPos + 8, topPos + BUTTONS_Y,
                78, 20, QMLang.SCANNER_LOAD_HINT.translate()));
        unload = addRenderableWidget(GuiPanels.menuButton(menu, QuantumScannerMenu.BUTTON_UNLOAD, QMLang.SCANNER_UNLOAD.translate(), leftPos + 90,
                topPos + BUTTONS_Y, 78, 20, QMLang.SCANNER_UNLOAD_HINT.translate()));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        boolean several = menu.targetCount(minecraft.level.registryAccess()) > 1;
        targetDown.active = several;
        targetUp.active = several;
        unload.active = menu.prepared() + menu.spent() > 0;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        GuiPanels.drawSlot(guiGraphics, leftPos + 7, topPos + TARGET_Y, 18, 18);
        GuiPanels.drawSlot(guiGraphics, leftPos + 7, topPos + READING_Y - 3, imageWidth - 14, READING_HEIGHT);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        HolderLookup.Provider registries = minecraft.level.registryAccess();
        Holder.Reference<ScannerTarget> target = menu.target(registries);
        if (target != null) {
            guiGraphics.renderItem(target.value().iconStack(), 8, TARGET_Y + 1);
            guiGraphics.drawString(font, fitted(target.value().name(), NAME_WIDTH), 30, TARGET_Y + 5, GuiPanels.TEXT, false);
        } else {
            guiGraphics.drawString(font, QMLang.SCAN_NO_TARGETS.translate(), 30, TARGET_Y + 5, GuiPanels.TEXT_PROBLEM, false);
        }
        Component range = QMLang.SCANNER_RANGE_SHORT.translate(QuantumScannerItem.RANGE, QuantumScannerItem.SHOTS);
        guiGraphics.drawString(font, fitted(range, TEXT_WIDTH), 8, RANGE_Y + 5, GuiPanels.TEXT, false);
        Component cells = QMLang.SCANNER_CELLS_SHORT.translate(menu.prepared(), menu.spent());
        int cellsColor = menu.prepared() < QuantumScannerItem.SHOTS ? GuiPanels.TEXT_PROBLEM : GuiPanels.TEXT;
        guiGraphics.drawString(font, fitted(cells, TEXT_WIDTH), 8, CELLS_Y, cellsColor, false);

        ScanReading reading = menu.reading(registries);
        Component last = reading == null ? QMLang.SCANNER_NO_SCAN.translate() : reading.describe(registries);
        List<FormattedCharSequence> lines = font.split(last, TEXT_WIDTH);
        for (int line = 0; line < Math.min(READING_LINES, lines.size()); line++) {
            guiGraphics.drawString(font, lines.get(line), 10, READING_Y + line * 10, GuiPanels.TEXT, false);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (isHovering(7, TARGET_Y, 120, 18, mouseX, mouseY)) {
            Holder.Reference<ScannerTarget> target = menu.target(minecraft.level.registryAccess());
            List<Component> lines = target == null ? List.of(QMLang.SCANNER_TARGET_HINT.translate())
                    : List.of(target.value().name(), QMLang.SCANNER_TARGET_HINT.translate());
            guiGraphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (isHovering(7, RANGE_Y, TEXT_WIDTH, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(QMLang.SCANNER_RANGE_HINT.translate(QuantumScannerItem.SHOTS, QuantumScannerItem.RANGE), 200),
                    mouseX, mouseY);
        } else if (isHovering(7, CELLS_Y - 2, TEXT_WIDTH, 12, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(QMLang.SCANNER_CELLS_HINT.translate(ProbeMagazine.CAPACITY, QuantumScannerItem.SHOTS), 200),
                    mouseX, mouseY);
        } else if (isHovering(7, READING_Y - 3, imageWidth - 14, READING_HEIGHT, mouseX, mouseY)) {
            ScanReading reading = menu.reading(minecraft.level.registryAccess());
            if (reading != null) {
                guiGraphics.renderTooltip(font, reading.detail(), mouseX, mouseY);
            }
        }
    }

    private FormattedCharSequence fitted(Component text, int width) {
        if (font.width(text) <= width) {
            return text.getVisualOrderText();
        }
        String ellipsis = "…";
        String cut = font.plainSubstrByWidth(text.getString(), width - font.width(ellipsis));
        return Component.literal(cut + ellipsis).withStyle(text.getStyle()).getVisualOrderText();
    }
}
