package qmech.client.screen;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchMenu;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;

public class LaboratoryWorkbenchScreen extends MachineScreen<LaboratoryWorkbenchMenu> {

    private static final ResourceLocation BLOCKED_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/cancel");
    private static final int BLOCKED_SIZE = 16;

    /** JEI also makes the arrow a button that shows the workbench's recipes. */
    public static final int ARROW_X = 90;
    public static final int ARROW_Y = LaboratoryWorkbenchMenu.OUTPUT_Y;
    public static final int ARROW_WIDTH = 24;
    public static final int ARROW_HEIGHT = 16;

    public LaboratoryWorkbenchScreen(LaboratoryWorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        GuiPanels.drawSlot(guiGraphics, x + LaboratoryWorkbenchMenu.OUTPUT_X - 5, y + LaboratoryWorkbenchMenu.OUTPUT_Y - 5, 26, 26);
        guiGraphics.blit(FURNACE_TEXTURE, x + ARROW_X, y + ARROW_Y, 79, 34, ARROW_WIDTH, ARROW_HEIGHT + 1);
        int width = Mth.ceil(menu.craftProgress() * ARROW_WIDTH);
        if (width > 0) {
            guiGraphics.blitSprite(BURN_PROGRESS_SPRITE, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, x + ARROW_X, y + ARROW_Y, width, ARROW_HEIGHT);
        }
        if (missingResearch() != null) {
            guiGraphics.blitSprite(BLOCKED_SPRITE, x + ARROW_X + (ARROW_WIDTH - BLOCKED_SIZE) / 2, y + ARROW_Y, BLOCKED_SIZE, BLOCKED_SIZE);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            ResourceLocation research = missingResearch();
            if (research != null) {
                guiGraphics.renderComponentTooltip(font, List.of(QMLang.RESEARCH_REQUIRED.translate(ResearchDefinition.name(research)),
                        QMLang.RESEARCH_REQUIRED_HINT.translate().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            } else {
                guiGraphics.renderTooltip(font, QMLang.PROGRESS.translate(Math.round(menu.craftProgress() * 100)), mouseX, mouseY);
            }
        }
    }

    @Nullable
    private ResourceLocation missingResearch() {
        if (minecraft == null || minecraft.level == null) {
            return null;
        }
        return Research.fromMenuValue(minecraft.level.registryAccess(), menu.value(LaboratoryWorkbenchBlockEntity.DATA_MISSING_RESEARCH));
    }
}
