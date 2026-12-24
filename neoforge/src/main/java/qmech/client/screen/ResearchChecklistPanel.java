package qmech.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.research.Check;
import qmech.common.research.ClientResearch;
import qmech.common.research.Diagnosis;
import qmech.common.research.ExperimentResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchChecklist;
import qmech.common.research.ResearchDefinition;

/** What the run on show would do for the viewer's research, its failures coloured by {@link Diagnosis} cause. */
final class ResearchChecklistPanel {

    private static final int LINE = 11;
    private static final int TOOLTIP_WIDTH = 200;
    private static final int DIVIDER = 0xFF8B8B8B;
    private static final Component ELLIPSIS = Component.literal("…");

    private final int x;
    private final int y;
    private final int width;
    private final int maxLines;
    private List<Line> lines = List.of();

    ResearchChecklistPanel(int x, int y, int width, int maxLines) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.maxLines = maxLines;
    }

    void update(Font font, @Nullable ExperimentResult result) {
        Minecraft minecraft = Minecraft.getInstance();
        if (result == null || minecraft.level == null) {
            lines = List.of();
            return;
        }
        ResearchChecklist checklist = ResearchChecklist.of(Research.definitions(minecraft.level.registryAccess()), ClientResearch.progress(), result);
        lines = layout(font, checklist);
    }

    private List<Line> layout(Font font, ResearchChecklist checklist) {
        List<Line> all = new ArrayList<>();
        for (ResearchChecklist.Entry entry : checklist.open()) {
            Component name = ResearchDefinition.name(entry.research());
            Component description = ResearchDefinition.description(entry.research());
            List<FormattedCharSequence> tooltip = description.getString().isEmpty()
                    ? List.of()
                    : font.split(description.copy().withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH);
            all.add(new Line(QMLang.CHECKLIST_RESEARCH.translate(name, entry.met(), entry.needed()), GuiPanels.TEXT, tooltip));
            for (ResearchChecklist.Row row : entry.rows()) {
                all.add(row(font, row));
            }
        }
        if (all.isEmpty()) {
            for (FormattedCharSequence part : font.split(nothingOpen(checklist), width)) {
                all.add(new Line(part, GuiPanels.TEXT_MUTED, List.of()));
            }
        }
        if (all.size() <= maxLines) {
            return all;
        }
        List<Line> shown = new ArrayList<>(all.subList(0, maxLines - 1));
        shown.add(new Line(QMLang.CHECKLIST_MORE.translate(all.size() - shown.size()), GuiPanels.TEXT_MUTED, List.of()));
        return shown;
    }

    private static Component nothingOpen(ResearchChecklist checklist) {
        if (!checklist.locked().isEmpty()) {
            ResearchChecklist.Locked next = checklist.locked().getFirst();
            List<Component> missing = next.missing().stream().map(research -> (Component) ResearchDefinition.name(research)).toList();
            return QMLang.CHECKLIST_LOCKED.translate(ResearchDefinition.name(next.research()), ComponentUtils.formatList(missing, Component.literal(", ")));
        }
        return (checklist.completed() > 0 ? QMLang.CHECKLIST_ALL_COMPLETE : QMLang.CHECKLIST_NONE).translate();
    }

    private static Line row(Font font, ResearchChecklist.Row row) {
        int number = row.index() + 1;
        List<FormattedCharSequence> tooltip = new ArrayList<>(font.split(row.criterion().describe().copy().withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH));
        for (Check check : row.checks()) {
            Component line = check.passed()
                    ? QMLang.CHECK_PASSED.translate(check.text()).withStyle(ChatFormatting.DARK_GREEN)
                    : QMLang.CHECK_FAILED.translate(check.text()).withStyle(ChatFormatting.RED);
            tooltip.addAll(font.split(line, TOOLTIP_WIDTH));
        }
        return switch (row.state()) {
            case COUNTED -> {
                tooltip.addAll(font.split(QMLang.CHECKLIST_COUNTED_HINT.translate().withStyle(ChatFormatting.GREEN), TOOLTIP_WIDTH));
                yield new Line(QMLang.CHECKLIST_COUNTED.translate(number), GuiPanels.TEXT_MUTED, tooltip);
            }
            case PASSES -> {
                tooltip.addAll(font.split(QMLang.CHECKLIST_PASSES_HINT.translate().withStyle(ChatFormatting.DARK_AQUA), TOOLTIP_WIDTH));
                yield new Line(QMLang.CHECKLIST_PASSES.translate(number), GuiPanels.TEXT_SUCCESS, tooltip);
            }
            case OPEN -> {
                Diagnosis diagnosis = row.diagnosis();
                if (diagnosis == null) {
                    yield new Line(QMLang.CHECKLIST_OPEN.translate(number, Component.empty()), GuiPanels.TEXT, tooltip);
                }
                // The tooltip's dark background takes the bright chat colours, the panel's light grey the dark ones.
                tooltip.addAll(0, font.split(diagnosis.text().copy().withStyle(tooltipStyle(diagnosis.cause())), TOOLTIP_WIDTH));
                yield new Line(QMLang.CHECKLIST_OPEN.translate(number, diagnosis.action()), color(diagnosis.cause()), tooltip);
            }
        };
    }

    private static int color(Diagnosis.Cause cause) {
        return switch (cause) {
            case SETUP_FAULT -> GuiPanels.TEXT_PROBLEM;
            case WEAK_SIGNAL -> GuiPanels.TEXT_WARNING;
            case TOO_FEW_SAMPLES -> GuiPanels.TEXT_MUTED;
        };
    }

    private static ChatFormatting tooltipStyle(Diagnosis.Cause cause) {
        return switch (cause) {
            case SETUP_FAULT -> ChatFormatting.RED;
            case WEAK_SIGNAL -> ChatFormatting.GOLD;
            case TOO_FEW_SAMPLES -> ChatFormatting.GRAY;
        };
    }

    void render(GuiGraphics guiGraphics, Font font) {
        if (lines.isEmpty()) {
            return;
        }
        guiGraphics.fill(x, y - 4, x + width, y - 3, DIVIDER);
        for (int index = 0; index < lines.size(); index++) {
            Line line = lines.get(index);
            FormattedCharSequence text = line.text() != null ? fit(font, line.text()) : line.wrapped();
            guiGraphics.drawString(font, text, x, y + index * LINE, line.color(), false);
        }
    }

    private FormattedCharSequence fit(Font font, FormattedText text) {
        if (font.width(text) <= width) {
            return Language.getInstance().getVisualOrder(text);
        }
        FormattedText cut = font.substrByWidth(text, width - font.width(ELLIPSIS));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, ELLIPSIS));
    }

    List<FormattedCharSequence> tooltip(Font font, int mouseX, int mouseY) {
        if (mouseX < x || mouseX >= x + width || mouseY < y - 1) {
            return List.of();
        }
        int index = (mouseY - y + 1) / LINE;
        if (index >= lines.size()) {
            return List.of();
        }
        Line line = lines.get(index);
        List<FormattedCharSequence> tooltip = new ArrayList<>();
        if (line.text() != null && font.width(line.text()) > width) {
            tooltip.addAll(font.split(line.text(), TOOLTIP_WIDTH));
        }
        tooltip.addAll(line.tooltip());
        return tooltip;
    }

    private record Line(@Nullable Component text, @Nullable FormattedCharSequence wrapped, int color, List<FormattedCharSequence> tooltip) {

        Line(Component text, int color, List<FormattedCharSequence> tooltip) {
            this(text, null, color, tooltip);
        }

        Line(FormattedCharSequence wrapped, int color, List<FormattedCharSequence> tooltip) {
            this(null, wrapped, color, tooltip);
        }
    }
}
