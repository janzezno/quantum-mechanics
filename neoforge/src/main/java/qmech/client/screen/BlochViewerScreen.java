package qmech.client.screen;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import qmech.client.render.BlochSphere;
import qmech.common.QMLang;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.BlochViewerMenu;

/** Orthographic, with signed coordinates to resolve depth even when looking along the vector. */
public class BlochViewerScreen extends MachineScreen<BlochViewerMenu> {

    private static final int PANEL_X = 118;
    private static final int PANEL_Y = 22;
    private static final int SIZE = 112;
    private static final int RADIUS = 42;

    public BlochViewerScreen(BlochViewerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = BlochViewerMenu.WIDTH;
        imageHeight = BlochViewerMenu.HEIGHT;
        inventoryLabelX = (imageWidth - 162) / 2;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(GuiPanels.menuButton(menu, BlochViewerMenu.BUTTON_CLEAR, QMLang.CLEAR.translate(),
                leftPos + 60, topPos + 109, 50, 20, QMLang.CLEAR_COUNTS_HINT.translate()));
    }

    @Override
    protected void renderMachine(GuiGraphics graphics, int x, int y) {
        graphics.blit(FURNACE_TEXTURE, x + 59, y + 22, 79, 34, 24, 17);
        Component cost = QMLang.CELL_COST.translate(BlochViewerBlockEntity.ENERGY_PER_CELL);
        graphics.drawString(font, cost, x + 71 - font.width(cost) / 2, y + 43, GuiPanels.TEXT, false);
        NumberFormat format = NumberFormat.getIntegerInstance();
        count(graphics, QMLang.VIEWER_FRESH.translate(format.format(menu.counted())), x + 29, y + 57);
        count(graphics, QMLang.NOT_COUNTED.translate(format.format(menu.notCounted())), x + 29, y + 69);

        Vec3 estimate = menu.estimate();
        if (estimate == null) {
            graphics.drawString(font, QMLang.VIEWER_WAITING.translate(3 - menu.counted()), x + 10, y + 89, GuiPanels.TEXT, false);
        } else {
            graphics.drawString(font, QMLang.VIEWER_ESTIMATE.translate(), x + 10, y + 84, GuiPanels.TEXT, false);
            int row = y + 96;
            for (BlochSphere.Axis axis : BlochSphere.AXES) {
                String value = String.format(Locale.ROOT, "%+.2f", axis.direction().dot(estimate));
                graphics.drawString(font, axis.basis().symbol() + "  " + value, x + 10, row, GuiPanels.TEXT, false);
                row += 11;
            }
        }
        drawSphere(graphics, x + PANEL_X, y + PANEL_Y, estimate);
    }

    private void count(GuiGraphics graphics, Component text, int x, int y) {
        float scale = Math.min(1, 86.0F / font.width(text));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, GuiPanels.TEXT, false);
        graphics.pose().popPose();
    }

    private void drawSphere(GuiGraphics graphics, int left, int top, @Nullable Vec3 estimate) {
        GuiPanels.drawSlot(graphics, left, top, SIZE, SIZE);
        graphics.fill(left + 1, top + 1, left + SIZE - 1, top + SIZE - 1, 0xFF101F32);
        graphics.pose().pushPose();
        graphics.pose().translate(left + SIZE / 2, top + SIZE / 2, 0);
        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer lines = graphics.bufferSource().getBuffer(RenderType.gui());
        for (BlochSphere.Segment segment : BlochSphere.GRID) {
            Vec3 a = segment.start();
            boolean near = 0.6 * a.x - 0.8 * a.y + a.z / Math.sqrt(3) > 0;
            line(lines, pose, a, segment.end(), 0.9F, near ? 0xFF519DB6 : 0xFF2D526F);
        }
        for (BlochSphere.Axis axis : BlochSphere.AXES) {
            line(lines, pose, axis.direction().reverse(), axis.direction(), 0.8F, 0xFF9AC7D9);
        }
        if (estimate != null) {
            line(lines, pose, Vec3.ZERO, estimate, 2, BlochSphere.GOLD);
        }
        graphics.flush();
        if (estimate != null) {
            int x = Math.round(horizontal(estimate));
            int y = Math.round(vertical(estimate));
            graphics.fill(x - 2, y - 2, x + 3, y + 3, BlochSphere.GOLD);
        }
        for (BlochSphere.Axis axis : BlochSphere.AXES) {
            Vec3 direction = axis.direction();
            Vec3 label = direction.scale(49 / Math.hypot(horizontal(direction), vertical(direction)));
            graphics.drawString(font, axis.basis().symbol(), Math.round(horizontal(label)) - 3, Math.round(vertical(label)) - 4, 0xFFFFFFFF, true);
        }
        graphics.pose().popPose();
    }

    // Look down 30° from the +X, −Y quadrant. The screen's vertical coordinate grows downwards.
    private static float horizontal(Vec3 p) {
        return (float) (RADIUS * (0.8 * p.x + 0.6 * p.y));
    }

    private static float vertical(Vec3 p) {
        return (float) (RADIUS * (0.3 * p.x - 0.4 * p.y - Math.sqrt(0.75) * p.z));
    }

    private static void line(VertexConsumer lines, Matrix4f pose, Vec3 a, Vec3 b, float width, int color) {
        float x = horizontal(a);
        float y = vertical(a);
        float u = horizontal(b);
        float v = vertical(b);
        double length = Math.hypot(u - x, v - y);
        if (length < 0.001) {
            return;
        }
        float dx = (float) ((y - v) * width / (2 * length));
        float dy = (float) ((u - x) * width / (2 * length));
        lines.addVertex(pose, x + dx, y + dy, 0).setColor(color);
        lines.addVertex(pose, u + dx, v + dy, 0).setColor(color);
        lines.addVertex(pose, u - dx, v - dy, 0).setColor(color);
        lines.addVertex(pose, x - dx, y - dy, 0).setColor(color);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(34, 22, 16, 16, mouseX, mouseY) && !menu.getSlot(BlochViewerBlockEntity.INPUT).hasItem()) {
            graphics.renderTooltip(font, QMLang.GATE_INPUT.translate(), mouseX, mouseY);
        } else if (isHovering(29, 68, 86, 11, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.NOT_COUNTED_HINT.translate(), 200), mouseX, mouseY);
        } else if (isHovering(PANEL_X, PANEL_Y, SIZE, SIZE, mouseX, mouseY) || isHovering(29, 56, 86, 11, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(QMLang.VIEWER_HINT.translate(), 200), mouseX, mouseY);
        }
    }
}
