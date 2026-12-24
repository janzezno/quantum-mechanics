package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.network.MenuButtonPayload;

final class GuiPanels {

    static final int TEXT = 0x404040;
    static final int TEXT_MUTED = 0x707070;
    /** The words say which too, for players who can't tell the colours apart. */
    static final int TEXT_SUCCESS = 0x2D7A2D;
    static final int TEXT_PROBLEM = 0xA02020;
    static final int TEXT_WARNING = 0x8A5A00;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_SHADOW = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;

    private static final int DIAL_RADIUS = 8;
    private static final int DIAL_RIM = 0xFF8B8B8B;
    private static final int FIELD = 0xFF404040;
    private static final int TIP = 0xFF2060C0;

    private GuiPanels() {
    }

    static void drawPanel(GuiGraphics guiGraphics, int x, int y, int width, int height) {
        guiGraphics.fill(x + 1, y, x + width - 1, y + height, OUTLINE);
        guiGraphics.fill(x, y + 1, x + width, y + height - 1, OUTLINE);
        guiGraphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL_LIGHT);
        guiGraphics.fill(x + 3, y + 3, x + width - 1, y + height - 1, PANEL_SHADOW);
        guiGraphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, PANEL);
    }

    static void drawSlot(GuiGraphics guiGraphics, int x, int y, int width, int height) {
        guiGraphics.fill(x, y, x + width, y + height, SLOT_SHADOW);
        guiGraphics.fill(x + 1, y + 1, x + width, y + height, PANEL_LIGHT);
        guiGraphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, SLOT);
    }

    /** The click only asks; what changes comes back through the menu's data. */
    static Button menuButton(AbstractContainerMenu menu, int button, Component label, int x, int y, int width, int height, @Nullable Component tooltip) {
        Button.Builder builder = Button.builder(label, pressed -> PacketDistributor.sendToServer(new MenuButtonPayload(menu.containerId, button)))
                .bounds(x, y, width, height);
        if (tooltip != null) {
            builder.tooltip(Tooltip.create(tooltip));
        }
        return builder.build();
    }

    static Button stepButton(AbstractContainerMenu menu, int button, boolean up, int x, int y) {
        return menuButton(menu, button, Component.literal(up ? "+" : "−"), x, y, 18, 18, null);
    }

    static void drawDial(GuiGraphics guiGraphics, int centerX, int centerY, int degrees) {
        for (int step = 0; step < 64; step++) {
            double around = step * Math.PI / 32;
            plot(guiGraphics, centerX + DIAL_RADIUS * Math.sin(around), centerY - DIAL_RADIUS * Math.cos(around), DIAL_RIM);
        }
        double angle = Math.toRadians(degrees);
        double dx = Math.sin(angle);
        double dy = -Math.cos(angle);
        for (double r = -(DIAL_RADIUS - 2); r <= DIAL_RADIUS - 2; r += 0.5) {
            plot(guiGraphics, centerX + r * dx, centerY + r * dy, FIELD);
        }
        int tipX = (int) Math.round(centerX + (DIAL_RADIUS - 2) * dx);
        int tipY = (int) Math.round(centerY + (DIAL_RADIUS - 2) * dy);
        guiGraphics.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, TIP);
    }

    private static void plot(GuiGraphics guiGraphics, double x, double y, int color) {
        int px = (int) Math.round(x);
        int py = (int) Math.round(y);
        guiGraphics.fill(px, py, px + 1, py + 1, color);
    }
}
