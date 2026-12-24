package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.materials.MineralDigesterMenu;

public class MineralDigesterScreen extends MachineScreen<MineralDigesterMenu> {

    /** JEI also makes the arrow a button that shows the recipes. */
    public static final int ARROW_X = 78;
    public static final int ARROW_Y = (MineralDigesterMenu.TOP_Y + MineralDigesterMenu.BOTTOM_Y) / 2;
    public static final int ARROW_WIDTH = 24;
    public static final int ARROW_HEIGHT = 16;

    public MineralDigesterScreen(MineralDigesterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.blit(FURNACE_TEXTURE, x + ARROW_X, y + ARROW_Y, 79, 34, ARROW_WIDTH, ARROW_HEIGHT + 1);
        int width = Mth.ceil(menu.craftProgress() * ARROW_WIDTH);
        if (width > 0) {
            guiGraphics.blitSprite(BURN_PROGRESS_SPRITE, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, x + ARROW_X, y + ARROW_Y, width, ARROW_HEIGHT);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, QMLang.PROGRESS.translate(Math.round(menu.craftProgress() * 100)), mouseX, mouseY);
        }
    }
}
