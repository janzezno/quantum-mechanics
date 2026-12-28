package qmech.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.BellTestApparatusMenu;
import qmech.physics.quantum.Chsh;

public class BellTestApparatusScreen extends MachineScreen<BellTestApparatusMenu> {

    private static final String[] ANGLE_NAMES = {"A1", "A2", "B1", "B2"};
    private static final double SIGNIFICANCE = 3;
    private static final int SETTINGS_X = 80;
    private static final int SETTINGS_Y = 26;
    private static final int ROW = 19;
    private static final int COLUMN = 92;
    private static final int LABEL_WIDTH = 50;
    private static final int VALUE_RIGHT = LABEL_WIDTH - 4;
    private static final int BUTTON = 16;
    private static final int LEFT = 10;
    private static final int STATUS_Y = 85;
    private static final int BAR_Y = 96;
    private static final int BAR_WIDTH = 166;
    private static final int BAR_HEIGHT = 8;
    private static final int BAR_COLOUR = 0xFF3A78B8;
    private static final int RESULT_Y = 110;
    private static final int LINE = 11;
    private static final int CORRELATION_WIDTH = 70;
    private static final int S_X = 160;
    private static final int S_WIDTH = BellTestApparatusMenu.WIDTH - S_X - 8;
    private static final int NEW_BATCH_WIDTH = 72;

    private final List<Button> down = new ArrayList<>();
    private final List<Button> up = new ArrayList<>();
    private Button batchDown;
    private Button batchUp;

    public BellTestApparatusScreen(BellTestApparatusMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = BellTestApparatusMenu.WIDTH;
        imageHeight = BellTestApparatusMenu.HEIGHT;
        inventoryLabelX = (imageWidth - 162) / 2;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        down.clear();
        up.clear();
        for (int angle = 0; angle < ANGLE_NAMES.length; angle++) {
            int x = angleX(angle) + LABEL_WIDTH;
            down.add(step(BellTestApparatusMenu.BUTTON_ANGLES + 2 * angle, false, x, angleY(angle)));
            up.add(step(BellTestApparatusMenu.BUTTON_ANGLES + 2 * angle + 1, true, x + BUTTON, angleY(angle)));
        }
        int batchX = SETTINGS_X + COLUMN + LABEL_WIDTH;
        batchDown = step(BellTestApparatusMenu.BUTTON_BATCH_DOWN, false, batchX, SETTINGS_Y + 2 * ROW);
        batchUp = step(BellTestApparatusMenu.BUTTON_BATCH_UP, true, batchX + BUTTON, SETTINGS_Y + 2 * ROW);
        addRenderableWidget(GuiPanels.menuButton(menu, BellTestApparatusMenu.BUTTON_NEW_BATCH, QMLang.BELL_NEW_BATCH.translate(),
                leftPos + imageWidth - NEW_BATCH_WIDTH - 8, topPos + STATUS_Y, NEW_BATCH_WIDTH, 18, QMLang.BELL_NEW_BATCH_HINT.translate()));
        updateButtons();
    }

    private Button step(int button, boolean isUp, int x, int y) {
        return addRenderableWidget(GuiPanels.menuButton(menu, button, Component.literal(isUp ? "+" : "−"), leftPos + x, topPos + y, BUTTON, BUTTON, null));
    }

    private static int angleX(int angle) {
        return SETTINGS_X + angle / 2 * COLUMN;
    }

    private static int angleY(int angle) {
        return SETTINGS_Y + angle % 2 * ROW;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        boolean open = menu.measured() == 0;
        for (int angle = 0; angle < ANGLE_NAMES.length; angle++) {
            down.get(angle).active = open && menu.angle(angle) > BellTestApparatusBlockEntity.ANGLES.min();
            up.get(angle).active = open && menu.angle(angle) < BellTestApparatusBlockEntity.ANGLES.max();
        }
        batchDown.active = open && menu.batchIndex() > 0;
        batchUp.active = open && menu.batchIndex() < BellTestApparatusBlockEntity.batchSizes() - 1;
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        for (int angle = 0; angle < ANGLE_NAMES.length; angle++) {
            int labelX = x + angleX(angle);
            int labelY = y + angleY(angle) + 4;
            Component value = QMLang.BELL_ANGLE.translate(signed(menu.angle(angle)));
            text(graphics, Component.literal(ANGLE_NAMES[angle]), labelX, labelY, GuiPanels.TEXT);
            text(graphics, value, labelX + VALUE_RIGHT - font.width(value), labelY, GuiPanels.TEXT);
        }
        text(graphics, QMLang.BELL_BATCH.translate(menu.pairs()), x + SETTINGS_X, y + SETTINGS_Y + 2 * ROW + 4, GuiPanels.TEXT);
        text(graphics, statusText(), x + LEFT, y + STATUS_Y, GuiPanels.TEXT);
        GuiPanels.drawSlot(graphics, x + LEFT, y + BAR_Y, BAR_WIDTH, BAR_HEIGHT);
        int filled = Mth.ceil((float) menu.measured() / menu.pairs() * (BAR_WIDTH - 2));
        if (filled > 0) {
            graphics.fill(x + LEFT + 1, y + BAR_Y + 1, x + LEFT + 1 + filled, y + BAR_Y + BAR_HEIGHT - 1, BAR_COLOUR);
        }
        Chsh.Correlations result = menu.result();
        if (result == null) {
            text(graphics, QMLang.BELL_PENDING.translate(), x + LEFT, y + RESULT_Y, GuiPanels.TEXT_MUTED);
            return;
        }
        double[] correlations = {result.e00(), result.e01(), result.e10(), result.e11()};
        for (int i = 0; i < correlations.length; i++) {
            Component line = QMLang.BELL_CORRELATION.translate(ANGLE_NAMES[i / 2], ANGLE_NAMES[2 + i % 2], decimal(correlations[i]));
            text(graphics, line, x + LEFT + i % 2 * CORRELATION_WIDTH, y + RESULT_Y + i / 2 * LINE, GuiPanels.TEXT);
        }
        Component s = QMLang.BELL_S.translate(decimal(result.s()), decimal(result.standardError(menu.pairsPerSetting())));
        text(graphics, s, x + S_X, y + RESULT_Y, GuiPanels.TEXT);
        Verdict verdict = verdict(result);
        text(graphics, verdict.text.translate(), x + S_X, y + RESULT_Y + LINE, verdict.colour);
    }

    private void text(GuiGraphics graphics, Component text, int x, int y, int colour) {
        graphics.drawString(font, text, x, y, colour, false);
    }

    private static String signed(int degrees) {
        return degrees < 0 ? "−" + -degrees : Integer.toString(degrees);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replace('-', '−');
    }

    private Verdict verdict(Chsh.Correlations result) {
        double excess = result.s() - Chsh.CLASSICAL_LIMIT;
        if (excess <= 0) {
            return Verdict.WITHIN;
        }
        return excess >= SIGNIFICANCE * result.standardError(menu.pairsPerSetting()) ? Verdict.VIOLATED : Verdict.UNSETTLED;
    }

    private Component statusText() {
        return switch (menu.status()) {
            case BellTestApparatusBlockEntity.STATUS_COMPLETE -> QMLang.BELL_COMPLETE.translate();
            case BellTestApparatusBlockEntity.STATUS_MISMATCH -> QMLang.BELL_MISMATCH.translate();
            case BellTestApparatusBlockEntity.STATUS_OUTPUT_FULL -> QMLang.SOURCE_OUTPUT_FULL.translate();
            case BellTestApparatusBlockEntity.STATUS_NO_POWER -> QMLang.SOURCE_NO_POWER.translate();
            case BellTestApparatusBlockEntity.STATUS_PAUSED -> QMLang.SOURCE_PAUSED.translate();
            default -> QMLang.BELL_WAITING.translate();
        };
    }

    private Component statusHint() {
        return switch (menu.status()) {
            case BellTestApparatusBlockEntity.STATUS_COMPLETE -> QMLang.BELL_COMPLETE_HINT.translate();
            case BellTestApparatusBlockEntity.STATUS_MISMATCH -> QMLang.BELL_MISMATCH_HINT.translate();
            case BellTestApparatusBlockEntity.STATUS_OUTPUT_FULL -> QMLang.BELL_OUTPUT_FULL_HINT.translate();
            case BellTestApparatusBlockEntity.STATUS_NO_POWER -> QMLang.BELL_NO_POWER_HINT.translate(BellTestApparatusBlockEntity.ENERGY_PER_PAIR);
            case BellTestApparatusBlockEntity.STATUS_PAUSED -> QMLang.BELL_PAUSED_HINT.translate();
            default -> QMLang.BELL_WAITING_HINT.translate();
        };
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        Component hint = hint(mouseX, mouseY);
        if (hint != null) {
            graphics.renderTooltip(font, font.split(hint, 200), mouseX, mouseY);
        }
    }

    @Nullable
    private Component hint(int mouseX, int mouseY) {
        boolean locked = menu.measured() > 0;
        for (int angle = 0; angle < ANGLE_NAMES.length; angle++) {
            if (isHovering(angleX(angle), angleY(angle), LABEL_WIDTH, BUTTON, mouseX, mouseY)) {
                return locked ? QMLang.BELL_LOCKED_HINT.translate() : QMLang.BELL_ANGLE_HINT.translate(ANGLE_NAMES[angle].substring(0, 1));
            }
        }
        if (isHovering(SETTINGS_X, SETTINGS_Y + 2 * ROW, COLUMN + LABEL_WIDTH, BUTTON, mouseX, mouseY)) {
            return (locked ? QMLang.BELL_LOCKED_HINT : QMLang.BELL_BATCH_HINT).translate();
        }
        if (isHovering(LEFT, STATUS_Y - 1, BAR_WIDTH, LINE, mouseX, mouseY)) {
            return statusHint();
        }
        if (isHovering(LEFT, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            return QMLang.BELL_PROGRESS.translate(menu.measured(), menu.pairs());
        }
        Chsh.Correlations result = menu.result();
        if (result == null) {
            return null;
        }
        if (isHovering(LEFT, RESULT_Y, 2 * CORRELATION_WIDTH, 2 * LINE, mouseX, mouseY)) {
            return QMLang.BELL_CORRELATION_HINT.translate();
        }
        if (isHovering(S_X, RESULT_Y, S_WIDTH, LINE, mouseX, mouseY)) {
            return QMLang.BELL_S_HINT.translate();
        }
        return isHovering(S_X, RESULT_Y + LINE, S_WIDTH, LINE, mouseX, mouseY) ? verdict(result).hint.translate() : null;
    }

    private enum Verdict {
        VIOLATED(QMLang.BELL_VIOLATED, QMLang.BELL_VIOLATED_HINT, GuiPanels.TEXT_SUCCESS),
        UNSETTLED(QMLang.BELL_UNSETTLED, QMLang.BELL_UNSETTLED_HINT, GuiPanels.TEXT_WARNING),
        WITHIN(QMLang.BELL_WITHIN, QMLang.BELL_WITHIN_HINT, GuiPanels.TEXT_PROBLEM);

        private final QMLang text;
        private final QMLang hint;
        private final int colour;

        Verdict(QMLang text, QMLang hint, int colour) {
            this.text = text;
            this.hint = hint;
            this.colour = colour;
        }
    }
}
