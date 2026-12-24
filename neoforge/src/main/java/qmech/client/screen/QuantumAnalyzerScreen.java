package qmech.client.screen;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.client.render.BeamColors;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.beamline.AnalyzerSnapshot;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.QuantumAnalyzerMenu;
import qmech.common.research.DoubleSlitResult;
import qmech.physics.optics.BinnedPattern;
import qmech.physics.optics.SlitExperiment;

public class QuantumAnalyzerScreen extends AbstractContainerScreen<QuantumAnalyzerMenu> {

    private static final int WIDTH = 232;
    private static final int HISTOGRAM_X = (WIDTH - DetectionScreenBlockEntity.BINS) / 2;
    private static final int HISTOGRAM_Y = 18;
    private static final int HISTOGRAM_HEIGHT = 60;
    private static final int TEXT_X = 8;
    private static final int TEXT_Y = 84;
    private static final int LINE = 11;
    private static final int CHECKLIST_Y = TEXT_Y + 6 * LINE + 6;
    private static final int CHECKLIST_LINES = 3;
    private static final int TOOLTIP_WIDTH = 200;

    private static final int HISTOGRAM_BACKGROUND = 0xFF14161A;
    private static final int PREDICTION = 0xFFE8E8E8;
    private static final int PREVIOUS_RUN = 0xFF555B66;

    @Nullable
    private AnalyzerSnapshot shown;
    private double[] expected = new double[0];
    private double[] previous = new double[0];
    private boolean resolved;
    @Nullable
    private DoubleSlitResult result;
    private final ResearchChecklistPanel checklist = new ResearchChecklistPanel(TEXT_X, CHECKLIST_Y, WIDTH - 2 * TEXT_X, CHECKLIST_LINES);
    private Button record;

    public QuantumAnalyzerScreen(QuantumAnalyzerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = CHECKLIST_Y + CHECKLIST_LINES * LINE + 30;
    }

    @Override
    protected void init() {
        super.init();
        record = addRenderableWidget(GuiPanels.menuButton(menu, QuantumAnalyzerMenu.BUTTON_RECORD, QMLang.RECORD.translate(), leftPos + imageWidth - 132,
                topPos + imageHeight - 26, 60, 20, QMLang.RECORD_HINT.translate()));
        addRenderableWidget(GuiPanels.menuButton(menu, QuantumAnalyzerMenu.BUTTON_CLEAR, QMLang.CLEAR.translate(), leftPos + imageWidth - 68,
                topPos + imageHeight - 26, 60, 20, QMLang.CLEAR_HINT.translate()));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
        AnalyzerSnapshot snapshot = menu.snapshot();
        if (snapshot != null && snapshot.setup() != null) {
            updatePrediction(snapshot);
        }
        // Every tick: research synced in between changes the checklist too.
        checklist.update(font, snapshot != null ? result : null);
    }

    private void updateButtons() {
        AnalyzerSnapshot snapshot = menu.snapshot();
        record.active = snapshot != null && snapshot.setup() != null && snapshot.hits() > 0;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        AnalyzerSnapshot snapshot = menu.snapshot();
        // Not isHovering: it adds a pixel on every side for slots, and the histogram's frame pixels have no column.
        int column = mouseX - leftPos - HISTOGRAM_X;
        int row = mouseY - topPos - HISTOGRAM_Y;
        if (snapshot != null && snapshot.setup() != null && column >= 0 && column < snapshot.bins().length && row >= 0 && row < HISTOGRAM_HEIGHT) {
            List<Component> lines = new ArrayList<>();
            lines.add(QMLang.HISTOGRAM_COLUMN.translate(column + 1, snapshot.bins()[column], Units.number(expected[column])));
            if (snapshot.previousHits() > 0 && column < previous.length) {
                lines.add(snapshot.hits() == 0
                        ? QMLang.HISTOGRAM_COLUMN_UNSCALED.translate(snapshot.previousBins()[column])
                        : QMLang.HISTOGRAM_COLUMN_PREVIOUS.translate(Units.number(previous[column])));
            }
            guiGraphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (snapshot != null && snapshot.setup() != null && !resolved && Double.isFinite(snapshot.visibility())
                && snapshot.setup().experiment().aperture().isDouble()
                && isHovering(TEXT_X, TEXT_Y + LINE - 1, imageWidth - 2 * TEXT_X, LINE, mouseX, mouseY)) {
            SlitExperiment experiment = snapshot.setup().experiment();
            Component hint = QMLang.VISIBILITY_UNRESOLVED_HINT.translate(Units.length(experiment.fringeSpacing()),
                    Units.length(experiment.screen().binWidth()));
            guiGraphics.renderTooltip(font, font.split(hint, TOOLTIP_WIDTH), mouseX, mouseY);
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
        int bins = menu.snapshot() != null ? menu.snapshot().bins().length : 128;
        GuiPanels.drawSlot(guiGraphics, leftPos + HISTOGRAM_X - 1, topPos + HISTOGRAM_Y - 1, bins + 2, HISTOGRAM_HEIGHT + 2);
        guiGraphics.fill(leftPos + HISTOGRAM_X, topPos + HISTOGRAM_Y, leftPos + HISTOGRAM_X + bins, topPos + HISTOGRAM_Y + HISTOGRAM_HEIGHT,
                HISTOGRAM_BACKGROUND);
        AnalyzerSnapshot snapshot = menu.snapshot();
        if (snapshot != null && snapshot.setup() != null) {
            updatePrediction(snapshot);
            drawHistogram(guiGraphics, snapshot);
        }
    }

    private void updatePrediction(AnalyzerSnapshot snapshot) {
        if (snapshot == shown) {
            return;
        }
        shown = snapshot;
        SlitExperiment experiment = snapshot.setup().experiment();
        BinnedPattern pattern = experiment.pattern();
        double[] probabilities = pattern.probabilities(experiment.visibility());
        expected = new double[probabilities.length];
        for (int bin = 0; bin < probabilities.length; bin++) {
            expected[bin] = probabilities[bin] * snapshot.hits();
        }
        // Fringes the columns can't resolve leave the visibility's error near 1 however many hits arrive.
        resolved = pattern.resolvesFringes();
        result = snapshot.result();
        // Scaled to this run's hits, so the two compare as patterns of equally many particles.
        long previousHits = snapshot.previousHits();
        double scale = previousHits > 0 && snapshot.hits() > 0 ? (double) snapshot.hits() / previousHits : 1;
        previous = new double[Math.min(snapshot.previousBins().length, probabilities.length)];
        for (int bin = 0; bin < previous.length; bin++) {
            previous[bin] = snapshot.previousBins()[bin] * scale;
        }
    }

    private void drawHistogram(GuiGraphics guiGraphics, AnalyzerSnapshot snapshot) {
        int[] counts = snapshot.bins();
        double scale = 1;
        for (int bin = 0; bin < counts.length; bin++) {
            scale = Math.max(scale, Math.max(counts[bin], expected[bin]));
        }
        for (double count : this.previous) {
            scale = Math.max(scale, count);
        }
        int left = leftPos + HISTOGRAM_X;
        int bottom = topPos + HISTOGRAM_Y + HISTOGRAM_HEIGHT;
        for (int bin = 0; bin < this.previous.length; bin++) {
            int height = (int) Math.round(this.previous[bin] / scale * HISTOGRAM_HEIGHT);
            if (height > 0) {
                guiGraphics.fill(left + bin, bottom - height, left + bin + 1, bottom, PREVIOUS_RUN);
            }
        }
        int bar = 0xFF000000 | BeamColors.of(snapshot.setup());
        int previous = -1;
        for (int bin = 0; bin < counts.length; bin++) {
            int height = (int) Math.round(counts[bin] / scale * HISTOGRAM_HEIGHT);
            if (height > 0) {
                guiGraphics.fill(left + bin, bottom - height, left + bin + 1, bottom, bar);
            }
            int line = (int) Math.round(expected[bin] / scale * (HISTOGRAM_HEIGHT - 1));
            int from = previous < 0 ? line : previous;
            guiGraphics.fill(left + bin, bottom - 1 - Math.max(line, from), left + bin + 1, bottom - Math.min(line, from), PREDICTION);
            previous = line;
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        AnalyzerSnapshot snapshot = menu.snapshot();
        if (snapshot == null || snapshot.setup() == null) {
            guiGraphics.drawString(font, QMLang.NO_RUN.translate(), TEXT_X, TEXT_Y, GuiPanels.TEXT_MUTED, false);
            return;
        }
        BeamSetup setup = snapshot.setup();
        SlitExperiment experiment = setup.experiment();
        int y = TEXT_Y;
        guiGraphics.drawString(font, QMLang.HITS.translate(NumberFormat.getIntegerInstance().format(snapshot.hits())), 8, y, GuiPanels.TEXT, false);
        Component visibility = DoubleSlitResult.visibilityText(snapshot.visibility(), snapshot.standardError(), resolved);
        guiGraphics.drawString(font, visibility, 8, y += LINE, GuiPanels.TEXT, false);
        Component particle = setup.particle() == BeamParticle.PHOTON
                ? QMLang.RUN_PHOTONS.translate(Units.length(setup.wavelength()))
                : QMLang.RUN_ELECTRONS.translate(Units.energy(setup.energyEv()), Units.length(setup.wavelength()));
        guiGraphics.drawString(font, particle, 8, y += LINE, GuiPanels.TEXT_MUTED, false);
        Component slits = experiment.aperture().isDouble()
                ? QMLang.RUN_SLITS_TWO.translate(Units.length(experiment.aperture().width()), Units.length(experiment.aperture().separation()))
                : QMLang.RUN_SLITS_ONE.translate(Units.length(experiment.aperture().width()));
        guiGraphics.drawString(font, slits, 8, y += LINE, GuiPanels.TEXT_MUTED, false);
        guiGraphics.drawString(font, QMLang.RUN_SCREEN.translate(Units.number(experiment.screen().distance())), 8, y += LINE, GuiPanels.TEXT_MUTED, false);
        if (experiment.aperture().isDouble()) {
            int strength = (int) Math.round(experiment.distinguishability() * 100);
            guiGraphics.drawString(font, QMLang.RUN_WHICH_PATH.translate(strength), 8, y + LINE, GuiPanels.TEXT_MUTED, false);
        }
        checklist.render(guiGraphics, font);
    }
}
