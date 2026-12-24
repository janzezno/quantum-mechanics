package qmech.client.screen;

import java.text.NumberFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import qmech.common.QMLang;
import qmech.common.machine.MachineMenu;

/** The base of every machine screen: a drawn vanilla-coloured panel, the energy bar, redstone control and side config tab. */
public abstract class MachineScreen<M extends MachineMenu> extends AbstractContainerScreen<M> {

    protected static final ResourceLocation FURNACE_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    protected static final ResourceLocation LIT_PROGRESS_SPRITE = ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    protected static final ResourceLocation BURN_PROGRESS_SPRITE = ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    private static final int ENERGY_TOP = 0xFFFF6A3D;
    private static final int ENERGY_BOTTOM = 0xFFB3200C;

    private static final int ENERGY_X = 10;
    private static final int ENERGY_Y = 17;
    private static final int ENERGY_WIDTH = 12;
    private static final int ENERGY_HEIGHT = 54;

    private SideConfigPanel sideConfig;

    protected MachineScreen(M menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new RedstoneControlButton(leftPos + imageWidth - 22, topPos + 4, menu));
        boolean wasOpen = sideConfig != null && sideConfig.isOpen();
        sideConfig = addRenderableWidget(new SideConfigPanel(menu, font, leftPos + imageWidth + 2, topPos));
        sideConfig.setOpen(wasOpen);
    }

    /** Areas drawn outside the panel, for JEI and EMI to keep clear of. */
    public List<Rect2i> extraAreas() {
        return sideConfig == null ? List.of() : List.of(sideConfig.area());
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton) && !sideConfig.contains(mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty()) {
            sideConfig.renderTooltip(guiGraphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        GuiPanels.drawPanel(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiPanels.drawSlot(guiGraphics, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
        }
        drawEnergyBar(guiGraphics);
        renderMachine(guiGraphics, leftPos, topPos);
    }

    protected abstract void renderMachine(GuiGraphics guiGraphics, int x, int y);

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (hasEnergyBar() && isHovering(ENERGY_X, ENERGY_Y, ENERGY_WIDTH, ENERGY_HEIGHT, mouseX, mouseY)) {
            NumberFormat format = NumberFormat.getIntegerInstance();
            guiGraphics.renderTooltip(font, QMLang.ENERGY.translate(format.format(menu.energy()), format.format(menu.energyCapacity())), mouseX, mouseY);
        }
    }

    protected boolean hasEnergyBar() {
        return true;
    }

    private void drawEnergyBar(GuiGraphics guiGraphics) {
        if (!hasEnergyBar()) {
            return;
        }
        int x = leftPos + ENERGY_X;
        int y = topPos + ENERGY_Y;
        GuiPanels.drawSlot(guiGraphics, x, y, ENERGY_WIDTH, ENERGY_HEIGHT);
        int capacity = menu.energyCapacity();
        int inner = ENERGY_HEIGHT - 2;
        int filled = capacity > 0 ? (int) Math.ceil((double) inner * Math.min(menu.energy(), capacity) / capacity) : 0;
        if (filled > 0) {
            guiGraphics.fillGradient(x + 1, y + 1 + inner - filled, x + ENERGY_WIDTH - 1, y + 1 + inner, ENERGY_TOP, ENERGY_BOTTOM);
        }
    }
}
