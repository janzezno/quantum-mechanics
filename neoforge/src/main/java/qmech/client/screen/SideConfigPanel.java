package qmech.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.machine.MachineMenu;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.network.SetSideConfigPayload;

/**
 * Two nets of the machine's six faces, for items and energy; a click picks the next mode, a right-click the previous.
 * Every click inside is consumed and counts as inside the screen, so it never drops the carried item.
 */
final class SideConfigPanel extends AbstractWidget {

    static final int TAB_SIZE = 22;

    private static final int GAP = 2;
    private static final int PAD = 6;
    private static final int CELL = 16;
    private static final int STEP = CELL + 2;
    private static final int LABEL = 11;
    private static final int NET = 3 * STEP - 2;
    private static final int SECTION = LABEL + NET;
    private static final int SECTION_GAP = 5;
    private static final int WIDTH = 2 * PAD + NET;

    private static final int HOVER = 0x60FFFFFF;
    private static final int FRONT_MARK = 0xFFFFFFFF;
    private static final int EJECT_ON = 0xFF5DAF3F;
    private static final int EJECT_OFF = 0xFF4A4A4A;
    private static final ItemStack TAB_ICON = new ItemStack(Items.HOPPER);
    private static final int CLEAR_SIZE = 10;
    private static final int CLEAR_MARK_SIZE = 6;
    private static final int CLEAR_MARK = 0xFFE0E0E0;
    private static final ResourceLocation BUTTON_SPRITE = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED_SPRITE = ResourceLocation.withDefaultNamespace("widget/button_highlighted");

    private final MachineMenu menu;
    private final Font font;
    private final int tabX;
    private final int tabY;
    private boolean open;

    SideConfigPanel(MachineMenu menu, Font font, int x, int y) {
        super(x, y, WIDTH, TAB_SIZE, QMLang.SIDE_CONFIG.translate());
        this.menu = menu;
        this.font = font;
        this.tabX = x;
        this.tabY = y;
    }

    boolean isOpen() {
        return open;
    }

    void setOpen(boolean open) {
        this.open = open;
    }

    Rect2i area() {
        return new Rect2i(getX(), getY(), open ? WIDTH : TAB_SIZE, open ? TAB_SIZE + GAP + panelHeight() : TAB_SIZE);
    }

    boolean contains(double mouseX, double mouseY) {
        Rect2i area = area();
        return mouseX >= area.getX() && mouseX < area.getX() + area.getWidth() && mouseY >= area.getY() && mouseY < area.getY() + area.getHeight();
    }

    private int panelTop() {
        return tabY + TAB_SIZE + GAP;
    }

    private int panelHeight() {
        SideConfig config = menu.sideConfig();
        int sections = sections(config).size();
        return 2 * PAD + sections * SECTION + Math.max(0, sections - 1) * SECTION_GAP;
    }

    private static List<SideConfig.Type> sections(SideConfig config) {
        List<SideConfig.Type> sections = new ArrayList<>();
        for (SideConfig.Type type : SideConfig.Type.values()) {
            if (config.configurable(type)) {
                sections.add(type);
            }
        }
        return sections;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        GuiPanels.drawPanel(guiGraphics, tabX, tabY, TAB_SIZE, TAB_SIZE);
        guiGraphics.renderItem(TAB_ICON, tabX + 3, tabY + 3);
        if (overTab(mouseX, mouseY)) {
            guiGraphics.fill(tabX + 3, tabY + 3, tabX + TAB_SIZE - 3, tabY + TAB_SIZE - 3, HOVER);
        }
        if (!open) {
            return;
        }
        SideConfig config = menu.sideConfig();
        int top = panelTop();
        GuiPanels.drawPanel(guiGraphics, getX(), top, WIDTH, panelHeight());
        @Nullable Hit hover = hit(mouseX, mouseY);
        int y = top + PAD;
        List<SideConfig.Type> sections = sections(config);
        for (SideConfig.Type type : sections) {
            guiGraphics.drawString(font, label(type), getX() + PAD, y, GuiPanels.TEXT, false);
            int netY = y + LABEL;
            for (RelativeSide face : RelativeSide.values()) {
                int cellX = getX() + PAD + column(face) * STEP;
                int cellY = netY + row(face) * STEP;
                drawCell(guiGraphics, cellX, cellY, config.mode(type, face).color());
                if (face == RelativeSide.FRONT) {
                    guiGraphics.fill(cellX + 6, cellY + 6, cellX + CELL - 6, cellY + CELL - 6, FRONT_MARK);
                }
                if (hover != null && hover.kind == Kind.FACE && hover.type == type && hover.face == face) {
                    guiGraphics.fill(cellX + 1, cellY + 1, cellX + CELL - 1, cellY + CELL - 1, HOVER);
                }
            }
            if (type == SideConfig.Type.ITEMS) {
                int cellY = netY + 2 * STEP;
                drawCell(guiGraphics, getX() + PAD, cellY, config.eject() ? EJECT_ON : EJECT_OFF);
                guiGraphics.renderItem(TAB_ICON, getX() + PAD, cellY);
                if (hover != null && hover.kind == Kind.EJECT) {
                    guiGraphics.fill(getX() + PAD + 1, cellY + 1, getX() + PAD + CELL - 1, cellY + CELL - 1, HOVER);
                }
            }
            if (type == sections.getFirst()) {
                boolean hovered = hover != null && hover.kind == Kind.CLEAR;
                guiGraphics.blitSprite(hovered ? BUTTON_HIGHLIGHTED_SPRITE : BUTTON_SPRITE, clearX(), netY, CLEAR_SIZE, CLEAR_SIZE);
                drawCross(guiGraphics, clearX() + (CLEAR_SIZE - CLEAR_MARK_SIZE) / 2, netY + (CLEAR_SIZE - CLEAR_MARK_SIZE) / 2);
            }
            y += SECTION + SECTION_GAP;
        }
    }

    private static void drawCross(GuiGraphics guiGraphics, int x, int y) {
        for (int i = 0; i < CLEAR_MARK_SIZE; i++) {
            guiGraphics.fill(x + i, y + i, x + i + 1, y + i + 1, CLEAR_MARK);
            guiGraphics.fill(x + CLEAR_MARK_SIZE - 1 - i, y + i, x + CLEAR_MARK_SIZE - i, y + i + 1, CLEAR_MARK);
        }
    }

    private static void drawCell(GuiGraphics guiGraphics, int x, int y, int color) {
        GuiPanels.drawSlot(guiGraphics, x, y, CELL, CELL);
        guiGraphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, color);
    }

    void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!visible) {
            return;
        }
        if (overTab(mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(font, List.of(QMLang.SIDE_CONFIG.translate(), muted(QMLang.SIDE_CONFIG_HINT.translate())), mouseX, mouseY);
            return;
        }
        Hit hit = open ? hit(mouseX, mouseY) : null;
        if (hit == null) {
            return;
        }
        SideConfig config = menu.sideConfig();
        if (hit.kind == Kind.CLEAR) {
            guiGraphics.renderComponentTooltip(font, List.of(QMLang.SIDE_CONFIG_CLEAR.translate(), muted(QMLang.SIDE_CONFIG_CLEAR_HINT.translate())), mouseX,
                    mouseY);
            return;
        }
        if (hit.kind == Kind.EJECT) {
            Component state = (config.eject() ? QMLang.EJECT_ON : QMLang.EJECT_OFF).translate();
            guiGraphics.renderComponentTooltip(font, List.of(QMLang.EJECT.translate(state), muted(QMLang.EJECT_HINT.translate())), mouseX, mouseY);
            return;
        }
        SideMode mode = config.mode(hit.type, hit.face);
        Component line = QMLang.SIDE_CONFIG_FACE.translate(hit.face.displayName(), mode.displayName());
        Component hint = switch (mode) {
            case OUTPUT_1 -> QMLang.SIDE_MODE_OUTPUT_1_HINT.translate();
            case OUTPUT_2 -> QMLang.SIDE_MODE_OUTPUT_2_HINT.translate();
            default -> (hit.type == SideConfig.Type.ITEMS ? QMLang.SIDE_CONFIG_ITEMS_HINT : QMLang.SIDE_CONFIG_ENERGY_HINT).translate();
        };
        guiGraphics.renderComponentTooltip(font, List.of(line, muted(hint), muted(QMLang.SIDE_CONFIG_FACE_HINT.translate())), mouseX, mouseY);
    }

    private static Component muted(Component text) {
        return text.copy().withStyle(style -> style.withColor(0xA0A0A0));
    }

    private static Component label(SideConfig.Type type) {
        return (type == SideConfig.Type.ITEMS ? QMLang.SIDE_CONFIG_ITEMS : QMLang.SIDE_CONFIG_ENERGY).translate();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !active || !contains(mouseX, mouseY)) {
            return false;
        }
        if (button != 0 && button != 1) {
            return true;
        }
        if (overTab(mouseX, mouseY)) {
            open = !open;
            playDownSound(Minecraft.getInstance().getSoundManager());
            return true;
        }
        Hit hit = hit(mouseX, mouseY);
        if (hit != null) {
            SideConfig config = menu.sideConfig();
            if (hit.kind == Kind.CLEAR) {
                config.clear();
            } else if (hit.kind == Kind.EJECT) {
                config.setEject(!config.eject());
            } else {
                config.setMode(hit.type, hit.face, config.cycled(hit.type, hit.face, button == 1));
            }
            PacketDistributor.sendToServer(new SetSideConfigPayload(menu.containerId, config.pack()));
            playDownSound(Minecraft.getInstance().getSoundManager());
        }
        // Clicks between the cells land on the panel too, never on what lies under it.
        return true;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && contains(mouseX, mouseY);
    }

    private boolean overTab(double mouseX, double mouseY) {
        return mouseX >= tabX && mouseX < tabX + TAB_SIZE && mouseY >= tabY && mouseY < tabY + TAB_SIZE;
    }

    @Nullable
    private Hit hit(double mouseX, double mouseY) {
        SideConfig config = menu.sideConfig();
        int y = panelTop() + PAD;
        List<SideConfig.Type> sections = sections(config);
        for (SideConfig.Type type : sections) {
            int netY = y + LABEL;
            for (RelativeSide face : RelativeSide.values()) {
                if (inCell(mouseX, mouseY, getX() + PAD + column(face) * STEP, netY + row(face) * STEP)) {
                    return new Hit(Kind.FACE, type, face);
                }
            }
            if (type == SideConfig.Type.ITEMS && inCell(mouseX, mouseY, getX() + PAD, netY + 2 * STEP)) {
                return new Hit(Kind.EJECT, type, RelativeSide.FRONT);
            }
            if (type == sections.getFirst() && mouseX >= clearX() && mouseX < clearX() + CLEAR_SIZE && mouseY >= netY && mouseY < netY + CLEAR_SIZE) {
                return new Hit(Kind.CLEAR, type, RelativeSide.FRONT);
            }
            y += SECTION + SECTION_GAP;
        }
        return null;
    }

    private static boolean inCell(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
    }

    private int clearX() {
        return getX() + PAD + 2 * STEP + CELL - CLEAR_SIZE;
    }

    /** Top above the front, left and right beside it, bottom below, the back beside the bottom. */
    private static int column(RelativeSide face) {
        return switch (face) {
            case LEFT -> 0;
            case TOP, FRONT, BOTTOM -> 1;
            case RIGHT, BACK -> 2;
        };
    }

    private static int row(RelativeSide face) {
        return switch (face) {
            case TOP -> 0;
            case LEFT, FRONT, RIGHT -> 1;
            case BOTTOM, BACK -> 2;
        };
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    private enum Kind {
        FACE,
        EJECT,
        CLEAR
    }

    private record Hit(Kind kind, SideConfig.Type type, RelativeSide face) {
    }
}
