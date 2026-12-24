package qmech.client.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.network.MenuButtonPayload;
import qmech.common.research.ClientResearch;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchProgress;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.research.ResearchStationMenu;

public class ResearchStationScreen extends MachineScreen<ResearchStationMenu> {

    private static final int ARROW_X = 56;
    private static final int ARROW_Y = ResearchStationMenu.OUTPUT_Y;
    private static final int ARROW_WIDTH = 24;
    private static final int ARROW_HEIGHT = 16;

    private static final int LIST_X = 112;
    private static final int LIST_Y = 17;
    private static final int LIST_WIDTH = 128;
    private static final int ROW_HEIGHT = 20;
    private static final int ROWS = 3;
    private static final int SCROLLBAR_WIDTH = 3;

    private static final int STATUS_Y = 82;
    private static final int STATUS_LINE = 10;
    private static final int TOOLTIP_WIDTH = 200;

    private static final int LIST_BACKGROUND = 0xFFD8D8D8;
    private static final int ROW_HOVER = 0xFFE8E8E8;
    private static final int ROW_WRITING = 0xFF3F6FBF;
    private static final int SCROLLBAR = 0xFF707070;

    private List<ResourceLocation> tree = List.of();
    private final Map<ResourceLocation, List<ItemStack>> unlocks = new HashMap<>();
    private int scroll;

    public ResearchStationScreen(ResearchStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 248;
        imageHeight = 198;
        inventoryLabelX = ResearchStationMenu.INVENTORY_X;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        unlocks.clear();
        if (minecraft != null && minecraft.level != null) {
            tree = Research.inTreeOrder(registry().asLookup());
            for (ResourceLocation research : tree) {
                unlocks.put(research, Research.unlocks(minecraft.level.getRecipeManager(), research));
            }
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private Registry<ResearchDefinition> registry() {
        return Research.registry(minecraft.level.registryAccess());
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        GuiPanels.drawSlot(guiGraphics, x + ResearchStationMenu.OUTPUT_X - 5, y + ResearchStationMenu.OUTPUT_Y - 5, 26, 26);
        guiGraphics.blit(FURNACE_TEXTURE, x + ARROW_X, y + ARROW_Y, 79, 34, ARROW_WIDTH, ARROW_HEIGHT + 1);
        int width = Mth.ceil(menu.jobProgress() * ARROW_WIDTH);
        if (width > 0) {
            guiGraphics.blitSprite(BURN_PROGRESS_SPRITE, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, x + ARROW_X, y + ARROW_Y, width, ARROW_HEIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderLabels(guiGraphics, mouseX, mouseY);
        int width = imageWidth - 16;
        ResearchStationBlockEntity.Job job = menu.job();
        ResearchStationBlockEntity.Outcome outcome = menu.outcome();
        Component jobLine;
        int jobColor = GuiPanels.TEXT;
        if (job != ResearchStationBlockEntity.Job.NONE) {
            jobLine = job.describe(research(ResearchStationBlockEntity.DATA_JOB_RESEARCH));
        } else if (!menu.viewerIsOwner()) {
            jobLine = QMLang.STATION_NOT_OWNER.translate();
            jobColor = GuiPanels.TEXT_MUTED;
        } else if (outcome == ResearchStationBlockEntity.Outcome.NONE) {
            jobLine = QMLang.STATION_IDLE.translate();
            jobColor = GuiPanels.TEXT_MUTED;
        } else {
            jobLine = Component.empty();
        }
        guiGraphics.drawString(font, trim(jobLine, width), 8, STATUS_Y, jobColor, false);
        int outcomeColor = switch (outcome.tone()) {
            case SUCCESS -> GuiPanels.TEXT_SUCCESS;
            case PROBLEM -> GuiPanels.TEXT_PROBLEM;
            case NEUTRAL -> GuiPanels.TEXT;
        };
        Component outcomeLine = outcome.describe(research(ResearchStationBlockEntity.DATA_OUTCOME_RESEARCH));
        guiGraphics.drawString(font, trim(outcomeLine, width), 8, STATUS_Y + STATUS_LINE, outcomeColor, false);
    }

    private FormattedCharSequence trim(Component text, int width) {
        List<FormattedCharSequence> lines = font.split(text, width);
        return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.getFirst();
    }

    @Nullable
    private ResourceLocation research(int dataIndex) {
        return Research.fromMenuValue(minecraft.level.registryAccess(), menu.value(dataIndex));
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(guiGraphics, partialTick, mouseX, mouseY);
        int x = leftPos + LIST_X;
        int y = topPos + LIST_Y;
        GuiPanels.drawSlot(guiGraphics, x - 1, y - 1, LIST_WIDTH + 2, ROWS * ROW_HEIGHT + 2);
        guiGraphics.fill(x, y, x + LIST_WIDTH, y + ROWS * ROW_HEIGHT, LIST_BACKGROUND);
        ResearchProgress progress = ClientResearch.progress();
        ResourceLocation writing = research(ResearchStationBlockEntity.DATA_WRITE_RESEARCH);
        ResourceLocation hovered = rowAt(mouseX, mouseY);
        for (int row = 0; row < ROWS && scroll + row < tree.size(); row++) {
            ResourceLocation research = tree.get(scroll + row);
            renderRow(guiGraphics, research, progress, x, y + row * ROW_HEIGHT, research.equals(hovered), research.equals(writing));
        }
        if (tree.size() > ROWS) {
            int track = ROWS * ROW_HEIGHT;
            int thumb = Math.max(8, track * ROWS / tree.size());
            int top = y + (track - thumb) * scroll / maxScroll();
            guiGraphics.fill(x + LIST_WIDTH - SCROLLBAR_WIDTH, top, x + LIST_WIDTH, top + thumb, SCROLLBAR);
        }
    }

    private void renderRow(GuiGraphics guiGraphics, ResourceLocation research, ResearchProgress progress, int x, int y, boolean hovered, boolean writing) {
        int right = x + LIST_WIDTH - (tree.size() > ROWS ? SCROLLBAR_WIDTH + 1 : 0);
        if (hovered) {
            guiGraphics.fill(x, y, right, y + ROW_HEIGHT, ROW_HOVER);
        }
        if (writing) {
            guiGraphics.renderOutline(x, y, right - x, ROW_HEIGHT, ROW_WRITING);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(right - 10, y + 11, 0);
            guiGraphics.pose().scale(0.5F, 0.5F, 1);
            guiGraphics.renderItem(new ItemStack(Items.PAPER), 0, 0);
            guiGraphics.pose().popPose();
        }
        ResearchDefinition definition = registry().get(research);
        if (definition == null) {
            return;
        }
        guiGraphics.renderItem(new ItemStack(definition.icon()), x + 2, y + 2);
        int textWidth = right - x - 21 - 2;
        guiGraphics.drawString(font, trim(ResearchDefinition.name(research), textWidth), x + 21, y + 2, GuiPanels.TEXT, false);
        Component status;
        int color;
        if (progress.isComplete(research)) {
            status = QMLang.RESEARCH_COMPLETE.translate();
            color = GuiPanels.TEXT_SUCCESS;
        } else if (isAvailable(definition, progress)) {
            status = QMLang.RESEARCH_UNDER_WAY.translate(progress.metCriteria(research).size(), definition.criteria().size());
            color = GuiPanels.TEXT;
        } else {
            status = QMLang.RESEARCH_LOCKED.translate();
            color = GuiPanels.TEXT_MUTED;
        }
        guiGraphics.drawString(font, trim(status, writing ? textWidth - 8 : textWidth), x + 21, y + 11, color, false);
    }

    private static boolean isAvailable(ResearchDefinition definition, ResearchProgress progress) {
        return definition.prerequisites().stream().allMatch(progress::isComplete);
    }

    @Nullable
    private ResourceLocation rowAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos - LIST_X;
        double y = mouseY - topPos - LIST_Y;
        if (x < 0 || x >= LIST_WIDTH || y < 0 || y >= ROWS * ROW_HEIGHT) {
            return null;
        }
        int index = scroll + (int) (y / ROW_HEIGHT);
        return index < tree.size() ? tree.get(index) : null;
    }

    private int maxScroll() {
        return Math.max(0, tree.size() - ROWS);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isHovering(LIST_X, LIST_Y, LIST_WIDTH, ROWS * ROW_HEIGHT, mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ResourceLocation research = rowAt(mouseX, mouseY);
        if (button == 0 && research != null && menu.viewerIsOwner() && ClientResearch.progress().isComplete(research)) {
            boolean writing = research.equals(research(ResearchStationBlockEntity.DATA_WRITE_RESEARCH));
            int pick = writing ? 0 : Research.menuValue(minecraft.level.registryAccess(), research);
            PacketDistributor.sendToServer(new MenuButtonPayload(menu.containerId, pick));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        ResourceLocation research = rowAt(mouseX, mouseY);
        if (research != null) {
            guiGraphics.renderTooltip(font, researchTooltip(research), mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            // The station's slots come first in the menu, so their menu indices are their slot numbers.
            if (hoveredSlot.index == ResearchStationBlockEntity.INPUT_SLOT) {
                guiGraphics.renderTooltip(font, QMLang.STATION_INPUT_HINT.translate(), mouseX, mouseY);
            } else if (hoveredSlot.index == ResearchStationBlockEntity.PAPER_SLOT) {
                guiGraphics.renderTooltip(font, QMLang.STATION_PAPER_HINT.translate(), mouseX, mouseY);
            }
        }
    }

    private List<FormattedCharSequence> researchTooltip(ResourceLocation research) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(ResearchDefinition.name(research).getVisualOrderText());
        ResearchDefinition definition = registry().get(research);
        if (definition == null) {
            return lines;
        }
        Component description = ResearchDefinition.description(research);
        if (!description.getString().isEmpty()) {
            lines.addAll(font.split(description.copy().withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH));
        }
        ResearchProgress progress = ClientResearch.progress();
        boolean complete = progress.isComplete(research);
        if (complete) {
            lines.add(QMLang.RESEARCH_COMPLETE.translate().withStyle(ChatFormatting.GREEN).getVisualOrderText());
        } else if (isAvailable(definition, progress)) {
            Component counted = QMLang.RESEARCH_UNDER_WAY.translate(progress.metCriteria(research).size(), definition.criteria().size());
            lines.add(counted.copy().withStyle(ChatFormatting.YELLOW).getVisualOrderText());
        } else {
            List<Component> missing = definition.prerequisites().stream()
                    .filter(prerequisite -> !progress.isComplete(prerequisite))
                    .map(prerequisite -> (Component) ResearchDefinition.name(prerequisite))
                    .toList();
            Component needs = QMLang.RESEARCH_NEEDS.translate(ComponentUtils.formatList(missing, Component.literal(", ")));
            lines.addAll(font.split(needs.copy().withStyle(ChatFormatting.RED), TOOLTIP_WIDTH));
        }
        lines.add(QMLang.RESEARCH_RESULTS.translate().withStyle(ChatFormatting.GRAY).getVisualOrderText());
        Set<Integer> met = progress.metCriteria(research);
        for (int criterion = 0; criterion < definition.criteria().size(); criterion++) {
            Component text = definition.criteria().get(criterion).describe();
            MutableComponent line = complete || met.contains(criterion)
                    ? QMLang.RESEARCH_RESULT_MET.translate(text).withStyle(ChatFormatting.GREEN)
                    : QMLang.RESEARCH_RESULT_OPEN.translate(text).withStyle(ChatFormatting.GRAY);
            lines.addAll(font.split(line, TOOLTIP_WIDTH));
        }
        List<ItemStack> unlocked = unlocks.getOrDefault(research, List.of());
        if (!unlocked.isEmpty()) {
            Component names = ComponentUtils.formatList(unlocked.stream().map(ItemStack::getHoverName).toList(), Component.literal(", "));
            lines.addAll(font.split(QMLang.RESEARCH_UNLOCKS.translate(names).withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH));
        }
        if (complete && menu.viewerIsOwner()) {
            boolean writing = research.equals(research(ResearchStationBlockEntity.DATA_WRITE_RESEARCH));
            QMLang hint = writing ? QMLang.STATION_WRITE_STOP_HINT : QMLang.STATION_WRITE_HINT;
            lines.addAll(font.split(hint.translate().withStyle(ChatFormatting.DARK_AQUA), TOOLTIP_WIDTH));
        }
        return lines;
    }
}
