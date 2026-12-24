package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.QMLang;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.GateStationMenu;
import qmech.common.qubit.StationGate;

public class GateStationScreen extends MachineScreen<GateStationMenu> {

    private static final int GATE_Y = 24;
    private static final int ANGLE_Y = 46;

    private Button gateDown;
    private Button gateUp;
    private Button angleDown;
    private Button angleUp;

    public GateStationScreen(GateStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 202;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        gateDown = addRenderableWidget(GuiPanels.stepButton(menu, GateStationMenu.BUTTON_GATE_DOWN, false, leftPos + 130, topPos + GATE_Y));
        gateUp = addRenderableWidget(GuiPanels.stepButton(menu, GateStationMenu.BUTTON_GATE_UP, true, leftPos + 150, topPos + GATE_Y));
        angleDown = addRenderableWidget(GuiPanels.stepButton(menu, GateStationMenu.BUTTON_ANGLE_DOWN, false, leftPos + 130, topPos + ANGLE_Y));
        angleUp = addRenderableWidget(GuiPanels.stepButton(menu, GateStationMenu.BUTTON_ANGLE_UP, true, leftPos + 150, topPos + ANGLE_Y));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        StationGate gate = menu.gate();
        gateDown.active = gate.ordinal() > 0;
        gateUp.active = gate.ordinal() < StationGate.values().length - 1;
        angleDown.active = gate.adjustable() && menu.angle() > GateStationBlockEntity.ANGLES.min();
        angleUp.active = gate.adjustable() && menu.angle() < GateStationBlockEntity.ANGLES.max();
    }

    @Override
    protected void renderMachine(GuiGraphics guiGraphics, int x, int y) {
        StationGate gate = menu.gate();
        guiGraphics.drawString(font, QMLang.GATE_SELECTION.translate(gate.symbol()), x + 30, y + GATE_Y + 5, GuiPanels.TEXT, false);
        Component angle = gate.adjustable() ? QMLang.GATE_ANGLE.translate(menu.angle()) : QMLang.GATE_FIXED.translate();
        guiGraphics.drawString(font, angle, x + 30, y + ANGLE_Y + 5, GuiPanels.TEXT, false);
        guiGraphics.blit(FURNACE_TEXTURE, x + 84, y + 72, 79, 34, 24, 17);
        Component cost = QMLang.CELL_COST.translate(GateStationBlockEntity.ENERGY_PER_CELL);
        guiGraphics.drawString(font, cost, x + 96 - font.width(cost) / 2, y + 95, GuiPanels.TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderTooltip(guiGraphics, mouseX, mouseY);
        if (isHovering(30, GATE_Y, 98, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, menu.gate().hint(), mouseX, mouseY);
        } else if (isHovering(52, 72, 16, 16, mouseX, mouseY) && !menu.getSlot(GateStationBlockEntity.INPUT).hasItem()) {
            guiGraphics.renderTooltip(font, QMLang.GATE_INPUT.translate(), mouseX, mouseY);
        }
    }
}
