package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.energy.BasicGeneratorMenu;

public class BasicGeneratorScreen extends MachineScreen<BasicGeneratorMenu> {

    private static final int FLAME_X = BasicGeneratorMenu.FUEL_SLOT_X + 1;
    private static final int FLAME_Y = BasicGeneratorMenu.FUEL_SLOT_Y - 17;
    private static final int FLAME_SIZE = 14;

    public BasicGeneratorScreen(BasicGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.blit(FURNACE_TEXTURE, x + FLAME_X, y + FLAME_Y, 56, 36, FLAME_SIZE, FLAME_SIZE);
        if (menu.isBurning()) {
            int height = Mth.ceil(menu.burnProgress() * (FLAME_SIZE - 1)) + 1;
            guiGraphics.blitSprite(LIT_PROGRESS_SPRITE, FLAME_SIZE, FLAME_SIZE, 0, FLAME_SIZE - height, x + FLAME_X, y + FLAME_Y + FLAME_SIZE - height,
                    FLAME_SIZE, height);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(FLAME_X, FLAME_Y, FLAME_SIZE, FLAME_SIZE, mouseX, mouseY)) {
            Component text = menu.isBurning() ? QMLang.GENERATING.translate(BasicGeneratorBlockEntity.GENERATION) : QMLang.IDLE.translate();
            guiGraphics.renderTooltip(font, text, mouseX, mouseY);
        }
    }
}
