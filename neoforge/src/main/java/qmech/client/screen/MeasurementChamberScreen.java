package qmech.client.screen;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.MeasurementChamberMenu;
import qmech.common.qubit.QubitBasis;
import qmech.common.research.QubitMeasurementResult;

public class MeasurementChamberScreen extends MachineScreen<MeasurementChamberMenu> {

    private static final int BASIS_X = 30;
    private static final int BASIS_Y = 17;
    private static final int BASIS_BUTTONS_X = 58;
    private static final int STATS_X = 122;
    private static final int STATS_WIDTH = MeasurementChamberMenu.WIDTH - STATS_X - 8;
    private static final int LINE = 11;
    private static final int ZERO_Y = 18;
    private static final int ONE_Y = ZERO_Y + LINE;
    private static final int BAR_Y = ONE_Y + LINE;
    private static final int BAR_HEIGHT = 9;
    private static final int EXPECTATION_Y = BAR_Y + BAR_HEIGHT + 4;
    private static final int LAST_Y = EXPECTATION_Y + LINE;
    private static final int NOT_COUNTED_Y = LAST_Y + LINE;
    private static final int CHECKLIST_Y = NOT_COUNTED_Y + LINE + 6;
    private static final int CHECKLIST_LINES = 3;
    private static final int BUTTON_WIDTH = 64;
    private static final int BAR = 0xFF3A78B8;

    private final ResearchChecklistPanel checklist = new ResearchChecklistPanel(8, CHECKLIST_Y, MeasurementChamberMenu.WIDTH - 16, CHECKLIST_LINES);
    private final List<Button> bases = new ArrayList<>();
    private Button record;

    public MeasurementChamberScreen(MeasurementChamberMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = MeasurementChamberMenu.WIDTH;
        imageHeight = MeasurementChamberMenu.HEIGHT;
        inventoryLabelX = (imageWidth - 162) / 2;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        bases.clear();
        for (QubitBasis basis : QubitBasis.values()) {
            Button button = GuiPanels.menuButton(menu, MeasurementChamberMenu.BUTTON_BASIS + basis.ordinal(), Component.literal(basis.symbol()),
                    leftPos + BASIS_BUTTONS_X + 20 * basis.ordinal(), topPos + BASIS_Y, 18, 18, null);
            button.setTooltip(Tooltip.create(basis.hint()));
            bases.add(addRenderableWidget(button));
        }
        int buttonY = topPos + CHECKLIST_Y + CHECKLIST_LINES * LINE + 3;
        record = addRenderableWidget(GuiPanels.menuButton(menu, MeasurementChamberMenu.BUTTON_RECORD, QMLang.RECORD.translate(),
                leftPos + imageWidth - 2 * BUTTON_WIDTH - 12, buttonY, BUTTON_WIDTH, 20, QMLang.RECORD_HINT.translate()));
        addRenderableWidget(GuiPanels.menuButton(menu, MeasurementChamberMenu.BUTTON_CLEAR, QMLang.CLEAR.translate(),
                leftPos + imageWidth - BUTTON_WIDTH - 8, buttonY, BUTTON_WIDTH, 20, QMLang.CLEAR_COUNTS_HINT.translate()));
        updateWidgets();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateWidgets();
    }

    private void updateWidgets() {
        QubitBasis selected = menu.basis();
        for (int i = 0; i < bases.size(); i++) {
            // The chosen basis can't be chosen again, which also marks it.
            bases.get(i).active = i != selected.ordinal();
        }
        QubitMeasurementResult result = menu.result();
        record.active = result.counted() > 0;
        checklist.update(font, measured() ? result : null);
    }

    private boolean measured() {
        return menu.lastOutcome() != MeasurementChamberBlockEntity.NO_OUTCOME;
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.drawString(font, QMLang.CHAMBER_BASIS.translate(), x + BASIS_X, y + BASIS_Y + 5, GuiPanels.TEXT, false);
        guiGraphics.blit(FURNACE_TEXTURE, x + 59, y + 48, 79, 34, 24, 17);
        Component cost = QMLang.CELL_COST.translate(MeasurementChamberBlockEntity.ENERGY_PER_CELL);
        guiGraphics.drawString(font, cost, x + 71 - font.width(cost) / 2, y + 70, GuiPanels.TEXT, false);

        if (!measured()) {
            guiGraphics.drawString(font, QMLang.CHAMBER_NO_MEASUREMENTS.translate(), x + STATS_X, y + ZERO_Y, GuiPanels.TEXT_MUTED, false);
            return;
        }
        QubitBasis basis = menu.basis();
        QubitMeasurementResult result = menu.result();
        NumberFormat format = NumberFormat.getIntegerInstance();
        drawStat(guiGraphics, QMLang.OUTCOME_COUNT.translate(basis.ket(0), format.format(result.zeros())), x, y + ZERO_Y, GuiPanels.TEXT);
        drawStat(guiGraphics, QMLang.OUTCOME_COUNT.translate(basis.ket(1), format.format(result.ones())), x, y + ONE_Y, GuiPanels.TEXT);
        GuiPanels.drawSlot(guiGraphics, x + STATS_X, y + BAR_Y, STATS_WIDTH, BAR_HEIGHT);
        if (result.counted() > 0) {
            int filled = (int) Math.round((double) (STATS_WIDTH - 2) * result.zeros() / result.counted());
            guiGraphics.fill(x + STATS_X + 1, y + BAR_Y + 1, x + STATS_X + 1 + filled, y + BAR_Y + BAR_HEIGHT - 1, BAR);
        }
        drawStat(guiGraphics, QubitMeasurementResult.expectationText(basis, result.expectation(), result.standardError()), x, y + EXPECTATION_Y,
                GuiPanels.TEXT);
        drawStat(guiGraphics, QMLang.LAST_OUTCOME.translate(basis.ket(menu.lastOutcome())), x, y + LAST_Y, GuiPanels.TEXT_MUTED);
        drawStat(guiGraphics, QMLang.NOT_COUNTED.translate(format.format(menu.notCounted())), x, y + NOT_COUNTED_Y, GuiPanels.TEXT_MUTED);
    }

    private void drawStat(GuiGraphics guiGraphics, Component text, int x, int y, int color) {
        guiGraphics.drawString(font, fit(text), x + STATS_X, y, color, false);
    }

    private FormattedCharSequence fit(Component text) {
        if (font.width(text) <= STATS_WIDTH) {
            return text.getVisualOrderText();
        }
        Component ellipsis = Component.literal("…");
        FormattedText cut = font.substrByWidth(text, STATS_WIDTH - font.width(ellipsis));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, ellipsis));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderLabels(guiGraphics, mouseX, mouseY);
        checklist.render(guiGraphics, font);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(34, 48, 16, 16, mouseX, mouseY) && !menu.getSlot(MeasurementChamberBlockEntity.INPUT).hasItem()) {
            guiGraphics.renderTooltip(font, QMLang.GATE_INPUT.translate(), mouseX, mouseY);
            return;
        }
        if (measured()) {
            Component hint = statHint(mouseX, mouseY);
            if (hint != null) {
                guiGraphics.renderTooltip(font, font.split(hint, 200), mouseX, mouseY);
                return;
            }
        }
        List<FormattedCharSequence> research = checklist.tooltip(font, mouseX - leftPos, mouseY - topPos);
        if (!research.isEmpty()) {
            guiGraphics.renderTooltip(font, research, mouseX, mouseY);
        }
    }

    @Nullable
    private Component statHint(int mouseX, int mouseY) {
        if (isHovering(STATS_X, EXPECTATION_Y - 1, STATS_WIDTH, LINE, mouseX, mouseY)) {
            return QMLang.EXPECTATION_HINT.translate();
        }
        if (isHovering(STATS_X, LAST_Y - 1, STATS_WIDTH, LINE, mouseX, mouseY)) {
            return QMLang.LAST_OUTCOME_HINT.translate();
        }
        if (isHovering(STATS_X, NOT_COUNTED_Y - 1, STATS_WIDTH, LINE, mouseX, mouseY)) {
            return QMLang.NOT_COUNTED_HINT.translate();
        }
        return null;
    }
}
